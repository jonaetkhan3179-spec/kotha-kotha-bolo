import { db, doc, setDoc, serverTimestamp, escapeHtml, toast } from "../firebase-init.js";

export function renderNotice(container, ctx) {
  const cfg = ctx.data.appConfig || {};
  container.innerHTML = `
    <div class="panel">
      <h3>App-Wide Notice / Banner</h3>
      <p class="muted small">Shown prominently on the Home screen of BaatKiya - Video Chat for all users.</p>
      <div class="field">
        <label for="notice-input">Banner Text (leave empty to hide)</label>
        <textarea id="notice-input" rows="3" maxlength="300" placeholder="Write important announcement...">${escapeHtml(cfg.noticeBanner || "")}</textarea>
      </div>
      <div class="btn-row">
        <button id="save-notice-btn" class="btn btn-primary">Save Notice Banner</button>
        <button id="clear-notice-btn" class="btn btn-secondary">Clear Banner</button>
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
      toast("Notice banner updated!");
    } catch (err) {
      toast(`Error: ${err.message}`);
    }
  }

  document.getElementById("save-notice-btn").onclick = () =>
    saveText(document.getElementById("notice-input").value);
  document.getElementById("clear-notice-btn").onclick = () => saveText("");
}
