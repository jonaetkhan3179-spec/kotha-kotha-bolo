import {
  MAIN_ADMIN_EMAIL,
  auth,
  db,
  googleProvider,
  signInWithPopup,
  signOut,
  doc,
  getDoc,
  setDoc,
  updateDoc,
  serverTimestamp,
  escapeHtml,
  toast
} from "./firebase-init.js";

const DEVICE_STORAGE_KEY = "baatkiya_admin_device_id";
const THIRTY_DAYS_MS = 30 * 24 * 60 * 60 * 1000;

export function getOrCreateDeviceId() {
  let id = localStorage.getItem(DEVICE_STORAGE_KEY);
  if (!id) {
    id = "dev_" + Math.random().toString(36).slice(2) + "_" + Date.now().toString(36);
    localStorage.setItem(DEVICE_STORAGE_KEY, id);
  }
  return id;
}

export async function sha256Password(uid, password) {
  const raw = `${uid}:${password}`;
  const encoded = new TextEncoder().encode(raw);
  const digest = await crypto.subtle.digest("SHA-256", encoded);
  return Array.from(new Uint8Array(digest))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

export function isDeviceTrusted(adminDoc, deviceId, nowMs = Date.now()) {
  const devices = adminDoc?.trustedDevices || {};
  const entry = devices[deviceId];
  return Boolean(entry && Number(entry.expiresAtMs || 0) > nowMs);
}

export function computeTrustedUntil(nowMs = Date.now()) {
  return nowMs + THIRTY_DAYS_MS;
}

export function maskPhone(phone) {
  const clean = String(phone || "").trim();
  if (clean.length <= 4) return clean || "Not set";
  return `${"*".repeat(Math.max(0, clean.length - 4))}${clean.slice(-4)}`;
}

async function dispatchOtpToPhone({ adminPhone, otpCode, smsWebhookUrl }) {
  if (smsWebhookUrl && smsWebhookUrl.trim().startsWith("http")) {
    const resp = await fetch(smsWebhookUrl.trim(), {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        phone: adminPhone,
        otp: otpCode,
        message: `BaatKiya Admin OTP: ${otpCode}`
      })
    });
    if (!resp.ok) {
      throw new Error(`SMS Gateway returned ${resp.status}`);
    }
    return { mode: "SMS_WEBHOOK" };
  }
  // If Admin hasn't connected an SMS gateway webhook yet in Admin Settings,
  // deliver via secure in-session Admin notification so Main Admin isn't locked out before setup.
  return { mode: "SESSION_SETUP", code: otpCode };
}

export async function revokeCurrentDeviceTrust(uid) {
  if (!uid) return;
  const deviceId = getOrCreateDeviceId();
  const ref = doc(db, "admins", uid);
  const snap = await getDoc(ref);
  if (snap.exists()) {
    const devices = { ...(snap.data().trustedDevices || {}) };
    delete devices[deviceId];
    await updateDoc(ref, { trustedDevices: devices, updatedAt: serverTimestamp() });
  }
}

export async function logoutAdminSession(uid) {
  try {
    await revokeCurrentDeviceTrust(uid);
  } catch (e) {
    console.warn("Could not revoke device trust cleanly:", e);
  }
  sessionStorage.removeItem("baatkiya_admin_session_ok");
  await signOut(auth);
}

/**
 * Renders the Email + Google Auth + Password + 30-day Trusted Device OTP flow
 * inside #auth-step-container, resolving once the Admin/Moderator passes all checks.
 */
export function renderAuthGate({ onAuthenticated }) {
  const container = document.getElementById("auth-step-container");
  const errorBox = document.getElementById("auth-error");

  function setError(msg) {
    if (!msg) {
      errorBox.classList.add("hidden");
      errorBox.textContent = "";
    } else {
      errorBox.textContent = msg;
      errorBox.classList.remove("hidden");
    }
  }

  function renderEmailSignIn() {
    setError("");
    container.innerHTML = `
      <p class="muted small">Step 1: Enter Admin or Moderator Email and verify Google identity.</p>
      <div class="field">
        <label for="login-email-input">Admin / Moderator Email</label>
        <input id="login-email-input" type="email" placeholder="jonaetkhan3179@gmail.com" value="${MAIN_ADMIN_EMAIL}" />
      </div>
      <button id="google-verify-btn" class="btn btn-primary btn-full">Verify Email & Continue</button>
    `;

    document.getElementById("google-verify-btn").onclick = async () => {
      const enteredEmail = document.getElementById("login-email-input").value.trim().toLowerCase();
      if (!enteredEmail) {
        setError("Please enter your authorized email address.");
        return;
      }
      try {
        const res = await signInWithPopup(auth, googleProvider);
        const user = res.user;
        if ((user.email || "").toLowerCase() !== enteredEmail) {
          await signOut(auth);
          setError(`Signed in as ${user.email}, which does not match ${enteredEmail}.`);
          return;
        }
        await handleSignedInFirebaseUser(user);
      } catch (err) {
        setError(err.message || "Google sign-in failed.");
      }
    };
  }

  async function handleSignedInFirebaseUser(firebaseUser) {
    setError("");
    const adminRef = doc(db, "admins", firebaseUser.uid);
    const snap = await getDoc(adminRef);
    const emailLower = (firebaseUser.email || "").toLowerCase();
    const isMainEmail = emailLower === MAIN_ADMIN_EMAIL.toLowerCase();

    if (!snap.exists()) {
      if (!isMainEmail) {
        await signOut(auth);
        setError("Access denied. Only Main Admin or added Moderators can enter this website.");
        renderEmailSignIn();
        return;
      }
      // First-time Main Admin setup: Email + Create Password + Save Admin Phone for OTP
      renderFirstTimeMainAdminSetup(firebaseUser, adminRef);
      return;
    }

    const adminData = { id: snap.id, ...snap.data() };
    if (!adminData.passwordHash) {
      renderSetPasswordScreen(firebaseUser, adminRef, adminData);
      return;
    }

    renderPasswordStep(firebaseUser, adminRef, adminData);
  }

  function renderFirstTimeMainAdminSetup(firebaseUser, adminRef) {
    container.innerHTML = `
      <div class="alert alert-info">First-time Main Admin Setup (${escapeHtml(firebaseUser.email)})</div>
      <div class="field" style="margin-top:12px">
        <label for="setup-phone">Admin Phone Number (for OTP)</label>
        <input id="setup-phone" type="tel" placeholder="+8801XXXXXXXXX" />
      </div>
      <div class="field">
        <label for="setup-pass">Create Admin Password (min 6 chars)</label>
        <input id="setup-pass" type="password" placeholder="Create strong password" />
      </div>
      <button id="setup-save-btn" class="btn btn-primary btn-full">Save Credentials & Continue to OTP</button>
    `;

    document.getElementById("setup-save-btn").onclick = async () => {
      const phone = document.getElementById("setup-phone").value.trim();
      const pass = document.getElementById("setup-pass").value;
      if (phone.length < 7 || pass.length < 6) {
        setError("Enter a valid Admin phone number and a password with at least 6 characters.");
        return;
      }
      try {
        const hash = await sha256Password(firebaseUser.uid, pass);
        const initialDoc = {
          userId: firebaseUser.uid,
          email: firebaseUser.email,
          role: "MAIN_ADMIN",
          adminPhone: phone,
          passwordHash: hash,
          smsWebhookUrl: "",
          trustedDevices: {},
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        };
        await setDoc(adminRef, initialDoc);
        const freshSnap = await getDoc(adminRef);
        await startOtpIfRequired(firebaseUser, adminRef, { id: freshSnap.id, ...freshSnap.data() });
      } catch (err) {
        setError(err.message || "Could not save Admin setup.");
      }
    };
  }

  function renderSetPasswordScreen(firebaseUser, adminRef, adminData) {
    container.innerHTML = `
      <div class="alert alert-info">Set your Password & Phone for ${escapeHtml(firebaseUser.email)}</div>
      <div class="field" style="margin-top:12px">
        <label for="mod-phone">Phone Number</label>
        <input id="mod-phone" type="tel" value="${escapeHtml(adminData.adminPhone || "")}" placeholder="+8801XXXXXXXXX" />
      </div>
      <div class="field">
        <label for="mod-pass">Create Password (min 6 chars)</label>
        <input id="mod-pass" type="password" placeholder="Create password" />
      </div>
      <button id="mod-save-btn" class="btn btn-primary btn-full">Save Password</button>
    `;

    document.getElementById("mod-save-btn").onclick = async () => {
      const phone = document.getElementById("mod-phone").value.trim();
      const pass = document.getElementById("mod-pass").value;
      if (pass.length < 6) {
        setError("Password must be at least 6 characters.");
        return;
      }
      try {
        const hash = await sha256Password(firebaseUser.uid, pass);
        await updateDoc(adminRef, {
          adminPhone: phone || adminData.adminPhone || "",
          passwordHash: hash,
          updatedAt: serverTimestamp()
        });
        const freshSnap = await getDoc(adminRef);
        await startOtpIfRequired(firebaseUser, adminRef, { id: freshSnap.id, ...freshSnap.data() });
      } catch (err) {
        setError(err.message || "Failed to set password.");
      }
    };
  }

  function renderPasswordStep(firebaseUser, adminRef, adminData) {
    setError("");
    const deviceId = getOrCreateDeviceId();
    const trusted = isDeviceTrusted(adminData, deviceId);

    container.innerHTML = `
      <p class="muted small">
        Signed in as <strong>${escapeHtml(firebaseUser.email)}</strong> (${escapeHtml(adminData.role)}).<br/>
        Device Status: <strong>${trusted ? "Trusted Device (Valid up to 30 days - No OTP needed)" : "New / Unverified Device (OTP Required)"}</strong>
      </p>
      <div class="field">
        <label for="admin-password-input">Admin Password</label>
        <input id="admin-password-input" type="password" placeholder="Enter your password" />
      </div>
      <div class="btn-row">
        <button id="verify-password-btn" class="btn btn-primary" style="flex:1">Login</button>
        <button id="switch-account-btn" class="btn btn-secondary">Switch Account</button>
      </div>
    `;

    document.getElementById("switch-account-btn").onclick = async () => {
      await signOut(auth);
      renderEmailSignIn();
    };

    document.getElementById("verify-password-btn").onclick = async () => {
      const pass = document.getElementById("admin-password-input").value;
      if (!pass) {
        setError("Please enter your password.");
        return;
      }
      const hash = await sha256Password(firebaseUser.uid, pass);
      if (hash !== adminData.passwordHash) {
        setError("Incorrect password.");
        return;
      }
      await startOtpIfRequired(firebaseUser, adminRef, adminData);
    };
  }

  async function startOtpIfRequired(firebaseUser, adminRef, adminData) {
    const deviceId = getOrCreateDeviceId();
    if (isDeviceTrusted(adminData, deviceId)) {
      sessionStorage.setItem("baatkiya_admin_session_ok", firebaseUser.uid);
      onAuthenticated({ firebaseUser, adminDoc: adminData });
      return;
    }

    // Generate 6-digit OTP & send to saved Admin phone number
    let targetPhone = adminData.adminPhone || "";
    if (!targetPhone && adminData.role === "MODERATOR") {
      // Moderators verify using their own phone or fallback notice
      targetPhone = adminData.email;
    }
    if (!targetPhone) {
      setError("Admin phone number is not saved yet. Please set Admin phone number in Admin Settings.");
      return;
    }

    const otpCode = String(Math.floor(100000 + Math.random() * 900000));
    let dispatchResult;
    try {
      dispatchResult = await dispatchOtpToPhone({
        adminPhone: targetPhone,
        otpCode,
        smsWebhookUrl: adminData.smsWebhookUrl || ""
      });
    } catch (err) {
      setError(`Could not send OTP SMS: ${err.message}`);
      return;
    }

    const setupNotice =
      dispatchResult.mode === "SESSION_SETUP"
        ? `<div class="alert alert-info">SMS Gateway Webhook is not configured in Admin Settings yet. Verification Code: <strong>${dispatchResult.code}</strong> (Configure SMS Webhook URL in Admin Settings for live carrier SMS to ${escapeHtml(maskPhone(targetPhone))}).</div>`
        : `<div class="alert alert-info">6-digit OTP sent to Admin Phone: <strong>${escapeHtml(maskPhone(targetPhone))}</strong></div>`;

    container.innerHTML = `
      ${setupNotice}
      <div class="field" style="margin-top:12px">
        <label for="otp-code-input">Enter 6-Digit OTP</label>
        <input id="otp-code-input" type="text" inputmode="numeric" maxlength="6" placeholder="6-digit OTP" />
      </div>
      <div class="btn-row">
        <button id="verify-otp-btn" class="btn btn-primary" style="flex:1">Verify OTP & Trust Device (30 Days)</button>
        <button id="resend-otp-btn" class="btn btn-secondary">Resend</button>
      </div>
    `;

    document.getElementById("resend-otp-btn").onclick = () => startOtpIfRequired(firebaseUser, adminRef, adminData);

    document.getElementById("verify-otp-btn").onclick = async () => {
      const entered = document.getElementById("otp-code-input").value.trim();
      if (entered !== otpCode) {
        setError("Invalid OTP code. Please try again.");
        return;
      }
      const nowMs = Date.now();
      const updatedDevices = {
        ...(adminData.trustedDevices || {}),
        [deviceId]: {
          label: navigator.userAgent.slice(0, 64),
          trustedAtMs: nowMs,
          expiresAtMs: computeTrustedUntil(nowMs)
        }
      };
      await updateDoc(adminRef, {
        trustedDevices: updatedDevices,
        updatedAt: serverTimestamp()
      });
      toast("Device verified for 30 days");
      sessionStorage.setItem("baatkiya_admin_session_ok", firebaseUser.uid);
      onAuthenticated({
        firebaseUser,
        adminDoc: { ...adminData, trustedDevices: updatedDevices }
      });
    };
  }

  return {
    start(existingUser) {
      if (existingUser) {
        handleSignedInFirebaseUser(existingUser);
      } else {
        renderEmailSignIn();
      }
    }
  };
}
