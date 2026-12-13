import {
  db,
  doc,
  setDoc,
  updateDoc,
  deleteDoc,
  serverTimestamp,
  escapeHtml,
  fmtDate,
  toast
} from "../firebase-init.js";
import { getOrCreateDeviceId, sha256Password } from "../auth-otp.js";

export function renderAdminSettings(container, ctx) {
  const { data, firebaseUser, adminDoc } = ctx;
  const cfg = data.appConfig || {};
  const currentDeviceId = getOrCreateDeviceId();
  const trustedDevices = adminDoc?.trustedDevices || {};
  const moderators = (data.admins || []).filter((a) => a.role === "MODERATOR");
  const users = data.users || [];

  container.innerHTML = `
    <div class="grid-2">
      <div class="panel">
        <h3>Admin OTP Phone & Security</h3>
        <div class="field">
          <label for="adm-phone-input">Saved Admin Phone Number (Receives OTP)</label>
          <input id="adm-phone-input" type="tel" placeholder="+8801XXXXXXXXX" value="${escapeHtml(adminDoc?.adminPhone || "")}" />
        </div>
        <div class="field">
          <label for="adm-sms-url">SMS Gateway Webhook URL (Optional)</label>
          <input id="adm-sms-url" type="url" placeholder="https://your-sms-webhook.example/send" value="${escapeHtml(adminDoc?.smsWebhookUrl || "")}" />
        </div>
        <div class="field">
          <label for="adm-new-pass">Change Admin Password (leave blank to keep current)</label>
          <input id="adm-new-pass" type="password" placeholder="New password (min 6 chars)" />
        </div>
        <button id="save-admin-sec-btn" class="btn btn-primary">Save Admin Credentials</button>
      </div>

      <div class="panel">
        <h3>Website Link Sync (App Settings -> Admin Panel)</h3>
        <p class="muted small">
          This URL is opened when the Admin Gmail taps "Admin Panel" inside BaatKiya - Video Chat Settings.
        </p>
        <div class="field">
          <label for="adm-panel-url">Admin Panel Website URL</label>
          <input id="adm-panel-url" type="url" value="${escapeHtml(cfg.adminPanelUrl && !cfg.adminPanelUrl.includes("gen-lang-client-0470171997.web.app") ? cfg.adminPanelUrl : "https://jonaetkhan3179-spec.github.io/kotha-kotha-bolo/admin-website/")}" />
        </div>
        <button id="save-panel-url-btn" class="btn btn-primary">Save Website URL to App</button>
      </div>
    </div>

    <div class="panel">
      <h3>Trusted Devices (30-Day OTP Rule)</h3>
      <p class="muted small">
        OTP is requested ONLY on 1st login, after Logout, on a new device, or after 30 days. Revoke a device below to require OTP on its next login.
      </p>
      <div class="table-wrap">
        <table>
          <thead><tr><th>Device ID</th><th>Browser / Device</th><th>Trusted Until</th><th>Action</th></tr></thead>
          <tbody>
            ${
              Object.keys(trustedDevices).length === 0
                ? `<tr><td colspan="4" class="muted">No trusted devices recorded.</td></tr>`
                : Object.entries(trustedDevices)
                    .map(([devId, info]) => {
                      const isCurrent = devId === currentDeviceId;
                      return `
                        <tr>
                          <td><code>${escapeHtml(devId.slice(0, 18))}</code> ${isCurrent ? `<span class="pill pill-ok">This Device</span>` : ""}</td>
                          <td class="small">${escapeHtml(info?.label || "Unknown")}</td>
                          <td class="small">${fmtDate(info?.expiresAtMs)}</td>
                          <td>
                            <button class="btn btn-danger btn-sm revoke-dev-btn" data-dev="${escapeHtml(devId)}">Revoke</button>
                          </td>
                        </tr>
                      `;
                    })
                    .join("")
            }
          </tbody>
        </table>
      </div>
    </div>

    <div class="panel">
      <h3>Moderators (${moderators.length} / 2 Max)</h3>
      <p class="muted small">
        Moderators can access Verification Requests, Report List, User List (Warn/Ban), Live Users, Notice, Prices, and App Status. Moderators are blocked from Withdraws, Payment Requests, Payment Settings, and Money Report.
      </p>

      <div class="table-wrap" style="margin:12px 0">
        <table>
          <thead><tr><th>Email</th><th>Role</th><th>Added</th><th>Action</th></tr></thead>
          <tbody>
            ${
              moderators.length === 0
                ? `<tr><td colspan="4" class="muted">No moderators added yet.</td></tr>`
                : moderators
                    .map(
                      (m) => `
                        <tr>
                          <td><strong>${escapeHtml(m.email)}</strong></td>
                          <td><span class="pill pill-purple">${escapeHtml(m.role)}</span></td>
                          <td class="small">${fmtDate(m.createdAt)}</td>
                          <td><button class="btn btn-danger btn-sm remove-mod-btn" data-uid="${escapeHtml(m.id)}">Remove</button></td>
                        </tr>
                      `
                    )
                    .join("")
            }
          </tbody>
        </table>
      </div>

      ${
        moderators.length >= 2
          ? `<div class="alert alert-info">Maximum 2 moderators reached. Remove one moderator before adding another.</div>`
          : `
            <div class="field">
              <label for="mod-search-input">Add Moderator from Registered Users (Search Name or Email)</label>
              <input id="mod-search-input" type="text" placeholder="Type Gmail or display name..." />
            </div>
            <div id="mod-search-results"></div>
          `
      }
    </div>
  `;

  document.getElementById("save-admin-sec-btn").onclick = async () => {
    const phone = document.getElementById("adm-phone-input").value.trim();
    const smsUrl = document.getElementById("adm-sms-url").value.trim();
    const newPass = document.getElementById("adm-new-pass").value;

    if (phone.length < 7) {
      toast("Enter a valid Admin phone number for OTP.");
      return;
    }
    const patch = {
      adminPhone: phone,
      smsWebhookUrl: smsUrl,
      updatedAt: serverTimestamp()
    };
    if (newPass) {
      if (newPass.length < 6) {
        toast("Password must be at least 6 characters.");
        return;
      }
      patch.passwordHash = await sha256Password(firebaseUser.uid, newPass);
    }
    try {
      await updateDoc(doc(db, "admins", firebaseUser.uid), patch);
      document.getElementById("adm-new-pass").value = "";
      toast("Admin OTP phone & security settings saved!");
    } catch (err) {
      toast(`Error: ${err.message}`);
    }
  };

  document.getElementById("save-panel-url-btn").onclick = async () => {
    const url = document.getElementById("adm-panel-url").value.trim();
    if (!url.startsWith("http")) {
      toast("Please enter a valid https:// website URL.");
      return;
    }
    try {
      await setDoc(
        doc(db, "app_config", "global"),
        {
          maintenanceMode: Boolean(cfg.maintenanceMode),
          adminPanelUrl: url,
          updatedAt: serverTimestamp()
        },
        { merge: true }
      );
      toast("Admin Panel Website URL synced to app!");
    } catch (err) {
      toast(`Error: ${err.message}`);
    }
  };

  container.querySelectorAll(".revoke-dev-btn").forEach((btn) => {
    btn.onclick = async () => {
      const devId = btn.dataset.dev;
      const updated = { ...(adminDoc?.trustedDevices || {}) };
      delete updated[devId];
      try {
        await updateDoc(doc(db, "admins", firebaseUser.uid), {
          trustedDevices: updated,
          updatedAt: serverTimestamp()
        });
        toast("Device trust revoked. Next login will ask for OTP.");
      } catch (err) {
        toast(`Error: ${err.message}`);
      }
    };
  });

  container.querySelectorAll(".remove-mod-btn").forEach((btn) => {
    btn.onclick = async () => {
      const targetUid = btn.dataset.uid;
      try {
        await deleteDoc(doc(db, "admins", targetUid));
        toast("Moderator removed.");
      } catch (err) {
        toast(`Error: ${err.message}`);
      }
    };
  });

  const searchInput = document.getElementById("mod-search-input");
  const resultsEl = document.getElementById("mod-search-results");
  if (searchInput && resultsEl) {
    const renderMatches = (term) => {
      const q = term.trim().toLowerCase();
      if (!q) {
        resultsEl.innerHTML = "";
        return;
      }
      const existingIds = new Set((data.admins || []).map((a) => a.id));
      const matches = users
        .filter((u) => {
          const uid = u.userId || u.id;
          if (uid === firebaseUser.uid || existingIds.has(uid)) return false;
          return (
            (u.email || "").toLowerCase().includes(q) ||
            (u.displayName || "").toLowerCase().includes(q)
          );
        })
        .slice(0, 8);

      resultsEl.innerHTML =
        matches.length === 0
          ? `<p class="muted small">No matching eligible user found.</p>`
          : `<div class="table-wrap"><table><tbody>${matches
              .map(
                (u) => `
                  <tr>
                    <td><strong>${escapeHtml(u.displayName)}</strong> (${escapeHtml(u.email)})</td>
                    <td>
                      <button class="btn btn-primary btn-sm add-mod-btn" data-uid="${escapeHtml(u.userId || u.id)}" data-email="${escapeHtml(u.email)}" data-phone="${escapeHtml(u.phoneNumber || "")}">
                        Make Moderator
                      </button>
                    </td>
                  </tr>
                `
              )
              .join("")}</tbody></table></div>`;

      resultsEl.querySelectorAll(".add-mod-btn").forEach((btn) => {
        btn.onclick = async () => {
          const uid = btn.dataset.uid;
          const email = btn.dataset.email;
          const phone = btn.dataset.phone;
          try {
            await setDoc(doc(db, "admins", uid), {
              userId: uid,
              email,
              role: "MODERATOR",
              adminPhone: phone,
              passwordHash: "",
              smsWebhookUrl: "",
              trustedDevices: {},
              createdAt: serverTimestamp(),
              updatedAt: serverTimestamp()
            });
            toast(`Added ${email} as Moderator. They will create their password on first login.`);
          } catch (err) {
            toast(`Error: ${err.message}`);
          }
        };
      });
    };

    searchInput.oninput = (e) => renderMatches(e.target.value);
  }
}
