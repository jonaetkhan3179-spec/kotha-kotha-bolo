import {
  db,
  doc,
  writeBatch,
  serverTimestamp,
  escapeHtml,
  toast
} from "../firebase-init.js";
import { t } from "../i18n.js";

const DEFAULT_MAINT_MSG = "Server kaj cholche, 1 ghonta por aso";
const GITHUB_RELEASES_API = "https://api.github.com/repos/jonaetkhan3179-spec/kotha-kotha-bolo/releases/latest";
const DEFAULT_APK_URL = "https://github.com/jonaetkhan3179-spec/kotha-kotha-bolo/releases/latest/download/BaatKiya-Video-Chat.apk";

export function renderAppStatus(container, ctx) {
  const { data, isMainAdmin } = ctx;
  const cfg = data.appConfig || {};
  const isMaintenance = Boolean(cfg.maintenanceMode);

  container.innerHTML = `
    <div class="panel">
      <h3>${escapeHtml(t("appStatusHeading"))}</h3>
      <div style="margin:14px 0">
        ${escapeHtml(t("appStatusCurrent"))}
        ${
          isMaintenance
            ? `<span class="pill pill-danger">${escapeHtml(t("appStatusOffPill"))}</span>`
            : `<span class="pill pill-ok">${escapeHtml(t("appStatusOnPill"))}</span>`
        }
      </div>

      ${
        !isMainAdmin
          ? `<div class="alert alert-info">${escapeHtml(t("appStatusReadOnly"))}</div>`
          : `
            <div class="field">
              <label for="maint-msg-input">${escapeHtml(t("appStatusMsgLabel"))}</label>
              <input id="maint-msg-input" type="text" maxlength="200" placeholder="${escapeHtml(DEFAULT_MAINT_MSG)}" value="${escapeHtml(cfg.maintenanceMessage || DEFAULT_MAINT_MSG)}" />
            </div>
            <div class="btn-row">
              <button id="turn-app-on-btn" class="btn btn-success">${escapeHtml(t("appStatusTurnOn"))}</button>
              <button id="turn-app-off-btn" class="btn btn-danger">${escapeHtml(t("appStatusTurnOff"))}</button>
            </div>
          `
      }
    </div>

    <div class="panel">
      <h3>${escapeHtml(t("appUpdateHeading"))}</h3>
      <p class="muted small">${escapeHtml(t("appUpdateDesc"))}</p>
      <div class="btn-row">
        <button id="goto-app-updates-btn" type="button" class="btn btn-primary">${escapeHtml(t("appUpdateOpenCtrlBtn"))}</button>
      </div>
    </div>
  `;

  document.getElementById("goto-app-updates-btn").onclick = () => ctx.navigateTo("app-updates");

  if (!isMainAdmin) return;

  async function saveStatus(nextMaint) {
    const rawMsg = document.getElementById("maint-msg-input").value.trim();
    const msg = nextMaint ? (rawMsg || DEFAULT_MAINT_MSG) : rawMsg;
    try {
      const batch = writeBatch(db);
      batch.set(
        doc(db, "app_config", "global"),
        {
          maintenanceMode: nextMaint,
          maintenanceMessage: msg,
          updatedAt: serverTimestamp()
        },
        { merge: true }
      );
      batch.set(
        doc(db, "app_config", "status"),
        {
          maintenanceMode: nextMaint,
          maintenanceMessage: msg,
          updatedAt: serverTimestamp()
        },
        { merge: true }
      );
      await batch.commit();
      toast(nextMaint ? t("appStatusOffToast") : t("appStatusOnToast"));
    } catch (err) {
      toast(`${t("commonError")}: ${err.message}`);
    }
  }

  document.getElementById("turn-app-on-btn").onclick = () => saveStatus(false);
  document.getElementById("turn-app-off-btn").onclick = () => saveStatus(true);
}
