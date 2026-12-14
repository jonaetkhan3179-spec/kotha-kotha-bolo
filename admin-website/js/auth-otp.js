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
import { t } from "./i18n.js";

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

export function renderAuthGate({ onAuthenticated }) {
  const container = document.getElementById("auth-step-container");
  const errorBox = document.getElementById("auth-error");
  let lastViewFn = null;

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
    lastViewFn = () => renderEmailSignIn();
    setError("");
    container.innerHTML = `
      <p class="muted small">${escapeHtml(t("authStep1Desc"))}</p>
      <div class="field">
        <label for="login-email-input">${escapeHtml(t("authEmailLabel"))}</label>
        <input id="login-email-input" type="email" placeholder="jonaetkhan3179@gmail.com" value="${MAIN_ADMIN_EMAIL}" />
      </div>
      <button id="google-verify-btn" class="btn btn-primary btn-full">${escapeHtml(t("authVerifyEmailBtn"))}</button>
    `;

    document.getElementById("google-verify-btn").onclick = async () => {
      const enteredEmail = document.getElementById("login-email-input").value.trim().toLowerCase();
      if (!enteredEmail) {
        setError(t("authEnterValidEmail"));
        return;
      }
      try {
        const res = await signInWithPopup(auth, googleProvider);
        const user = res.user;
        if ((user.email || "").toLowerCase() !== enteredEmail) {
          await signOut(auth);
          setError(t("authEmailMismatch", { email: user.email, expected: enteredEmail }));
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
        setError(t("authAccessDenied"));
        renderEmailSignIn();
        return;
      }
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
    lastViewFn = () => renderFirstTimeMainAdminSetup(firebaseUser, adminRef);
    container.innerHTML = `
      <div class="alert alert-info">${escapeHtml(t("authFirstTimeSetup", { email: firebaseUser.email }))}</div>
      <div class="field" style="margin-top:12px">
        <label for="setup-phone">${escapeHtml(t("authPhoneLabel"))}</label>
        <input id="setup-phone" type="tel" placeholder="+8801XXXXXXXXX" />
      </div>
      <div class="field">
        <label for="setup-pass">${escapeHtml(t("authCreatePassLabel"))}</label>
        <input id="setup-pass" type="password" placeholder="******" />
      </div>
      <button id="setup-save-btn" class="btn btn-primary btn-full">${escapeHtml(t("authSaveSetupBtn"))}</button>
    `;

    document.getElementById("setup-save-btn").onclick = async () => {
      const phone = document.getElementById("setup-phone").value.trim();
      const pass = document.getElementById("setup-pass").value;
      if (phone.length < 7 || pass.length < 6) {
        setError(t("authSetupInvalid"));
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
    lastViewFn = () => renderSetPasswordScreen(firebaseUser, adminRef, adminData);
    container.innerHTML = `
      <div class="alert alert-info">${escapeHtml(t("authSetPassTitle", { email: firebaseUser.email }))}</div>
      <div class="field" style="margin-top:12px">
        <label for="mod-phone">${escapeHtml(t("authPhoneShortLabel"))}</label>
        <input id="mod-phone" type="tel" value="${escapeHtml(adminData.adminPhone || "")}" placeholder="+8801XXXXXXXXX" />
      </div>
      <div class="field">
        <label for="mod-pass">${escapeHtml(t("authCreatePassShort"))}</label>
        <input id="mod-pass" type="password" placeholder="******" />
      </div>
      <button id="mod-save-btn" class="btn btn-primary btn-full">${escapeHtml(t("authSavePassBtn"))}</button>
    `;

    document.getElementById("mod-save-btn").onclick = async () => {
      const phone = document.getElementById("mod-phone").value.trim();
      const pass = document.getElementById("mod-pass").value;
      if (pass.length < 6) {
        setError(t("authPassTooShort"));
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
    lastViewFn = () => renderPasswordStep(firebaseUser, adminRef, adminData);
    setError("");
    const deviceId = getOrCreateDeviceId();
    const trusted = isDeviceTrusted(adminData, deviceId);

    container.innerHTML = `
      <p class="muted small">
        ${escapeHtml(t("authSignedInAs"))} <strong>${escapeHtml(firebaseUser.email)}</strong> (${escapeHtml(adminData.role)}).<br/>
        ${escapeHtml(t("authDeviceStatus"))} <strong>${escapeHtml(trusted ? t("authDeviceTrusted") : t("authDeviceUntrusted"))}</strong>
      </p>
      <div class="field">
        <label for="admin-password-input">${escapeHtml(t("authPasswordLabel"))}</label>
        <input id="admin-password-input" type="password" placeholder="${escapeHtml(t("authPasswordPlaceholder"))}" />
      </div>
      <div class="btn-row">
        <button id="verify-password-btn" class="btn btn-primary" style="flex:1">${escapeHtml(t("authLoginBtn"))}</button>
        <button id="switch-account-btn" class="btn btn-secondary">${escapeHtml(t("authSwitchBtn"))}</button>
      </div>
    `;

    document.getElementById("switch-account-btn").onclick = async () => {
      await signOut(auth);
      renderEmailSignIn();
    };

    document.getElementById("verify-password-btn").onclick = async () => {
      const pass = document.getElementById("admin-password-input").value;
      if (!pass) {
        setError(t("authEnterPass"));
        return;
      }
      const hash = await sha256Password(firebaseUser.uid, pass);
      if (hash !== adminData.passwordHash) {
        setError(t("authWrongPass"));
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

    let targetPhone = adminData.adminPhone || "";
    if (!targetPhone && adminData.role === "MODERATOR") {
      targetPhone = adminData.email;
    }
    if (!targetPhone) {
      setError(t("authNoPhone"));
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

    const drawOtpView = () => {
      lastViewFn = drawOtpView;
      const setupNotice =
        dispatchResult.mode === "SESSION_SETUP"
          ? `<div class="alert alert-info">${escapeHtml(t("authOtpSetupNotice", { code: dispatchResult.code, phone: maskPhone(targetPhone) }))}</div>`
          : `<div class="alert alert-info">${escapeHtml(t("authOtpSentNotice", { phone: maskPhone(targetPhone) }))}</div>`;

      container.innerHTML = `
        ${setupNotice}
        <div class="field" style="margin-top:12px">
          <label for="otp-code-input">${escapeHtml(t("authEnterOtpLabel"))}</label>
          <input id="otp-code-input" type="text" inputmode="numeric" maxlength="6" placeholder="${escapeHtml(t("authOtpPlaceholder"))}" />
        </div>
        <div class="btn-row">
          <button id="verify-otp-btn" class="btn btn-primary" style="flex:1">${escapeHtml(t("authVerifyOtpBtn"))}</button>
          <button id="resend-otp-btn" class="btn btn-secondary">${escapeHtml(t("authResendBtn"))}</button>
        </div>
      `;

      document.getElementById("resend-otp-btn").onclick = () => startOtpIfRequired(firebaseUser, adminRef, adminData);

      document.getElementById("verify-otp-btn").onclick = async () => {
        const entered = document.getElementById("otp-code-input").value.trim();
        if (entered !== otpCode) {
          setError(t("authInvalidOtp"));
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
        toast(t("authDeviceVerifiedToast"));
        sessionStorage.setItem("baatkiya_admin_session_ok", firebaseUser.uid);
        onAuthenticated({
          firebaseUser,
          adminDoc: { ...adminData, trustedDevices: updatedDevices }
        });
      };
    };

    drawOtpView();
  }

  return {
    start(existingUser) {
      if (existingUser) {
        handleSignedInFirebaseUser(existingUser);
      } else {
        renderEmailSignIn();
      }
    },
    rerender() {
      if (lastViewFn) lastViewFn();
    }
  };
}
