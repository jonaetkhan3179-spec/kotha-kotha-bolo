import {
  db,
  doc,
  setDoc,
  serverTimestamp,
  escapeHtml,
  toast
} from "../firebase-init.js";

export function renderAppStatus(container, ctx) {
  const { data, isMainAdmin } = ctx;
  const cfg = data.appConfig || {};
  const isMaintenance = Boolean(cfg.maintenanceMode);

  container.innerHTML = `
    <div class="panel">
      <h3>App ON / OFF (Maintenance Control)</h3>
      <div style="margin:14px 0">
        Current App Status:
        ${
          isMaintenance
            ? `<span class="pill pill-danger">APP OFF (Maintenance Mode)</span>`
            : `<span class="pill pill-ok">APP ON (Live for All Users)</span>`
        }
      </div>

      ${
        !isMainAdmin
          ? `<div class="alert alert-info">Only Main Admin can switch App ON / OFF.</div>`
          : `
            <div class="field">
              <label for="maint-msg-input">Maintenance Message Shown to Users (when OFF)</label>
              <input id="maint-msg-input" type="text" maxlength="200" placeholder="BaatKiya - Video Chat is under maintenance. Please check back soon." value="${escapeHtml(cfg.maintenanceMessage || "")}" />
            </div>
            <div class="btn-row">
              <button id="turn-app-on-btn" class="btn btn-success">Turn APP ON</button>
              <button id="turn-app-off-btn" class="btn btn-danger">Turn APP OFF (Maintenance)</button>
            </div>
          `
      }
    </div>
  `;

  if (!isMainAdmin) return;

  async function saveStatus(nextMaint) {
    const msg = document.getElementById("maint-msg-input").value.trim();
    try {
      await setDoc(
        doc(db, "app_config", "global"),
        {
          maintenanceMode: nextMaint,
          maintenanceMessage: msg,
          updatedAt: serverTimestamp()
        },
        { merge: true }
      );
      toast(nextMaint ? "App turned OFF (Maintenance Mode active)" : "App turned ON (Live)");
    } catch (err) {
      toast(`Error: ${err.message}`);
    }
  }

  document.getElementById("turn-app-on-btn").onclick = () => saveStatus(false);
  document.getElementById("turn-app-off-btn").onclick = () => saveStatus(true);
}
