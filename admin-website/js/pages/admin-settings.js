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
import { t } from "../i18n.js";
import { getOrCreateDeviceId, sha256Password } from "../auth-otp.js";

export function renderAdminSettings(container, ctx) {
  if (!ctx.isMainAdmin) {
    container.innerHTML = `<div class="alert alert-error">${escapeHtml(t("mainAdminOnly"))}</div>`;
    return;
  }
  const { data, firebaseUser, adminDoc } = ctx;
  const cfg = data.appConfig || {};
  const currentDeviceId = getOrCreateDeviceId();
  const trustedDevices = adminDoc?.trustedDevices || {};
  const moderators = (data.admins || []).filter((a) => a.role === "MODERATOR");
  const users = data.users || [];

  container.innerHTML = `
    <div class="grid-2">
      <div class="panel">
        <h3>${escapeHtml(t("admSecHeading"))}</h3>
        <div class="field">
          <label for="adm-phone-input">${escapeHtml(t("admPhoneLabel"))}</label>
          <input id="adm-phone-input" type="tel" placeholder="+8801XXXXXXXXX" value="${escapeHtml(adminDoc?.adminPhone || "")}" />
        </div>
        <div class="field">
          <label for="adm-sms-url">${escapeHtml(t("admSmsLabel"))}</label>
          <input id="adm-sms-url" type="url" placeholder="https://your-sms-webhook.example/send" value="${escapeHtml(adminDoc?.smsWebhookUrl || "")}" />
        </div>
        <div class="field">
          <label for="adm-new-pass">${escapeHtml(t("admNewPassLabel"))}</label>
          <input id="adm-new-pass" type="password" placeholder="******" />
        </div>
        <button id="save-admin-sec-btn" class="btn btn-primary">${escapeHtml(t("admSaveSecBtn"))}</button>
      </div>

      <div class="panel">
        <h3>${escapeHtml(t("admLinkHeading"))}</h3>
        <p class="muted small">${escapeHtml(t("admLinkDesc"))}</p>
        <div class="field">
          <label for="adm-panel-url">${escapeHtml(t("admLinkLabel"))}</label>
          <input id="adm-panel-url" type="url" value="${escapeHtml(cfg.adminPanelUrl && !cfg.adminPanelUrl.includes("gen-lang-client-0470171997.web.app") ? cfg.adminPanelUrl : "https://jonaetkhan3179-spec.github.io/kotha-kotha-bolo/admin-website/")}" />
        </div>
        <button id="save-panel-url-btn" class="btn btn-primary">${escapeHtml(t("admLinkSaveBtn"))}</button>
      </div>
    </div>

    <div class="panel">
      <h3>${escapeHtml(t("admTrustedHeading"))}</h3>
      <p class="muted small">${escapeHtml(t("admTrustedDesc"))}</p>
      <div class="table-wrap">
        <table>
          <thead><tr><th>Device ID</th><th>Browser / Device</th><th>Trusted Until</th><th>${escapeHtml(t("commonAction"))}</th></tr></thead>
          <tbody>
            ${
              Object.keys(trustedDevices).length === 0
                ? `<tr><td colspan="4" class="muted">-</td></tr>`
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
      <h3>${escapeHtml(t("admModsHeading", { count: moderators.length }))}</h3>

      <div class="table-wrap" style="margin:12px 0">
        <table>
          <thead><tr><th>Email</th><th>Role</th><th>${escapeHtml(t("commonDate"))}</th><th>${escapeHtml(t("commonAction"))}</th></tr></thead>
          <tbody>
            ${
              moderators.length === 0
                ? `<tr><td colspan="4" class="muted">-</td></tr>`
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
          ? `<div class="alert alert-info">Maximum 2 moderators reached.</div>`
          : `
            <div class="field">
              <label for="mod-search-input">${escapeHtml(t("admModSearchLabel"))}</label>
              <input id="mod-search-input" type="text" placeholder="Gmail / Name..." />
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
      toast(t("authSetupInvalid"));
      return;
    }
    const patch = {
      adminPhone: phone,
      smsWebhookUrl: smsUrl,
      updatedAt: serverTimestamp()
    };
    if (newPass) {
      if (newPass.length < 6) {
        toast(t("authPassTooShort"));
        return;
      }
      patch.passwordHash = await sha256Password(firebaseUser.uid, newPass);
    }
    try {
      await updateDoc(doc(db, "admins", firebaseUser.uid), patch);
      document.getElementById("adm-new-pass").value = "";
      toast("Admin OTP phone & security settings saved!");
    } catch (err) {
      toast(`${t("commonError")}: ${err.message}`);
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
      toast(`${t("commonError")}: ${err.message}`);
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
        toast(`${t("commonError")}: ${err.message}`);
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
        toast(`${t("commonError")}: ${err.message}`);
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
                        ${escapeHtml(t("admMakeModBtn"))}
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
            toast(`Added ${email} as Moderator.`);
          } catch (err) {
            toast(`${t("commonError")}: ${err.message}`);
          }
        };
      });
    };

    searchInput.oninput = (e) => renderMatches(e.target.value);
  }
}
