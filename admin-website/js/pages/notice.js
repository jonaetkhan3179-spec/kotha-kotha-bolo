import { db, doc, setDoc, serverTimestamp, escapeHtml, toast } from "../firebase-init.js";
import { t } from "../i18n.js";

export function renderNotice(container, ctx) {
  const cfg = ctx.data.appConfig || {};
  container.innerHTML = `
    <div class="panel">
      <h3>${escapeHtml(t("noticeHeading"))}</h3>
      <p class="muted small">${escapeHtml(t("noticeDesc"))}</p>
      <div class="field">
        <label for="notice-input">${escapeHtml(t("noticeLabel"))}</label>
        <textarea id="notice-input" rows="3" maxlength="300" placeholder="${escapeHtml(t("noticePlaceholder"))}">${escapeHtml(cfg.noticeBanner || "")}</textarea>
      </div>
      <div class="btn-row">
        <button id="save-notice-btn" class="btn btn-primary">${escapeHtml(t("noticeSaveBtn"))}</button>
        <button id="clear-notice-btn" class="btn btn-secondary">${escapeHtml(t("noticeClearBtn"))}</button>
      </div>
    </div>
  `;

  async function saveText(txt) {
    try {
      await setDoc(
        doc(db, "app_config", "global"),
        { noticeBanner: txt.trim(), maintenanceMode: Boolean(cfg.maintenanceMode), updatedAt: serverTimestamp() },
        { merge: true }
      );
      toast(t("noticeSavedToast"));
    } catch (err) {
      toast(`${t("commonError")}: ${err.message}`);
    }
  }

  document.getElementById("save-notice-btn").onclick = () =>
    saveText(document.getElementById("notice-input").value);
  document.getElementById("clear-notice-btn").onclick = () => {
    document.getElementById("notice-input").value = "";
    saveText("");
  };
}
