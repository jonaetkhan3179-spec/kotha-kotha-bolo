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
      ${
        !isMainAdmin
          ? `<div class="alert alert-info">${escapeHtml(t("mainAdminOnly"))}</div>`
          : `
            <div class="grid-2">
              <div class="field">
                <label for="upd-ver-code">${escapeHtml(t("appUpdateCodeLabel"))}</label>
                <input id="upd-ver-code" type="number" min="1" step="1" placeholder="1006" value="${escapeHtml(cfg.latestVersionCode ?? 1001)}" />
              </div>
              <div class="field">
                <label for="upd-ver-name">${escapeHtml(t("appUpdateNameLabel"))}</label>
                <input id="upd-ver-name" type="text" maxlength="40" placeholder="1.0.1006" value="${escapeHtml(cfg.latestVersionName || "1.0.1001")}" />
              </div>
            </div>
            <div class="field">
              <label for="upd-apk-url">${escapeHtml(t("appUpdateUrlLabel"))}</label>
              <input id="upd-apk-url" type="url" maxlength="500" placeholder="${escapeHtml(DEFAULT_APK_URL)}" value="${escapeHtml(cfg.apkDownloadUrl || DEFAULT_APK_URL)}" />
            </div>
            <div class="field">
              <label for="upd-notes">${escapeHtml(t("appUpdateNotesLabel"))}</label>
              <input id="upd-notes" type="text" maxlength="500" placeholder="Bug fixes & performance improvements" value="${escapeHtml(cfg.updateNotes || "")}" />
            </div>
            <div class="btn-row">
              <button id="fetch-gh-release-btn" type="button" class="btn btn-secondary">${escapeHtml(t("appUpdateFetchGhBtn"))}</button>
              <button id="publish-update-btn" type="button" class="btn btn-primary">${escapeHtml(t("appUpdatePublishBtn"))}</button>
            </div>
          `
      }
    </div>
  `;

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

  document.getElementById("fetch-gh-release-btn").onclick = async () => {
    const btn = document.getElementById("fetch-gh-release-btn");
    btn.disabled = true;
    try {
      const res = await fetch(GITHUB_RELEASES_API, {
        headers: { Accept: "application/vnd.github+json" }
      });
      if (!res.ok) throw new Error(`GitHub HTTP ${res.status}`);
      const rel = await res.json();
      const tag = String(rel.tag_name || rel.name || "");
      const nums = (tag.match(/\d+/g) || []).map((n) => parseInt(n, 10));
      const parsedCode = nums.length >= 3 ? nums[2] : (nums.length === 1 ? nums[0] : 1001);
      const parsedName = tag.replace(/^v/i, "").replace("-", ".") || `1.0.${parsedCode}`;
      const apkAsset = (rel.assets || []).find((a) => String(a.name || "").toLowerCase().endsWith(".apk"));
      document.getElementById("upd-ver-code").value = String(parsedCode);
      document.getElementById("upd-ver-name").value = parsedName;
      document.getElementById("upd-apk-url").value = apkAsset?.browser_download_url || DEFAULT_APK_URL;
      toast(t("appUpdateFetchedToast", { ver: parsedName }));
    } catch (err) {
      toast(`${t("commonError")}: ${err.message}`);
    } finally {
      btn.disabled = false;
    }
  };

  document.getElementById("publish-update-btn").onclick = async () => {
    const verCode = parseInt(document.getElementById("upd-ver-code").value, 10);
    const verName = document.getElementById("upd-ver-name").value.trim();
    const apkUrl = document.getElementById("upd-apk-url").value.trim() || DEFAULT_APK_URL;
    const notes = document.getElementById("upd-notes").value.trim();

    if (!Number.isInteger(verCode) || verCode < 1 || !verName || !apkUrl.startsWith("https://")) {
      toast(t("appUpdateInvalid"));
      return;
    }

    try {
      const batch = writeBatch(db);
      const updatePayload = {
        maintenanceMode: Boolean(cfg.maintenanceMode),
        latestVersionCode: verCode,
        latestVersionName: verName,
        apkDownloadUrl: apkUrl,
        updateNotes: notes,
        updatedAt: serverTimestamp()
      };
      batch.set(doc(db, "app_config", "global"), updatePayload, { merge: true });
      batch.set(
        doc(db, "app_config", "status"),
        {
          maintenanceMode: Boolean(cfg.maintenanceMode),
          maintenanceMessage: cfg.maintenanceMessage || "",
          latestVersionCode: verCode,
          latestVersionName: verName,
          apkDownloadUrl: apkUrl,
          updateNotes: notes,
          updatedAt: serverTimestamp()
        },
        { merge: true }
      );
      await batch.commit();
      toast(t("appUpdatePublishedToast", { ver: verName }));
    } catch (err) {
      toast(`${t("commonError")}: ${err.message}`);
    }
  };
}
