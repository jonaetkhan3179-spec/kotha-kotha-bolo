import {
  db,
  doc,
  writeBatch,
  serverTimestamp,
  escapeHtml,
  toast
} from "../firebase-init.js";
import { t } from "../i18n.js";

const GITHUB_RELEASES_API = "https://api.github.com/repos/jonaetkhan3179-spec/kotha-kotha-bolo/releases/latest";
const DEFAULT_APK_URL = "https://github.com/jonaetkhan3179-spec/kotha-kotha-bolo/releases/latest/download/BaatKiya-Video-Chat.apk";
const DEFAULT_UPDATE_MSG = "New update available";

export function parseGitHubReleasePayload(rel) {
  const tag = String(rel?.tag_name || rel?.name || "");
  const nums = (tag.match(/\d+/g) || []).map((n) => parseInt(n, 10));
  const code = nums.length >= 3 ? nums[2] : (nums.length === 1 ? nums[0] : 1012);
  const name = tag.replace(/^v/i, "").replace("-", ".") || `1.0.${code}`;
  const apkAsset = (rel?.assets || []).find((a) => String(a.name || "").toLowerCase().endsWith(".apk"));
  return {
    versionCode: code,
    versionName: name,
    apkUrl: apkAsset?.browser_download_url || DEFAULT_APK_URL
  };
}

export function renderAppUpdates(container, ctx) {
  const { data, isMainAdmin } = ctx;
  const cfg = data.appConfig || {};
  const currentCode = Number(cfg.latestVersionCode || 1011);
  const currentName = cfg.latestVersionName || `1.0.${currentCode}`;
  const currentApkUrl = (cfg.apkUrl || cfg.apkDownloadUrl || DEFAULT_APK_URL).trim();
  const currentForce = Boolean(cfg.forceUpdate);
  const currentMsg = (cfg.updateMessage || cfg.updateNotes || DEFAULT_UPDATE_MSG).trim();

  container.innerHTML = `
    <div class="panel">
      <h3>${escapeHtml(t("appUpdateHeading"))}</h3>
      <p class="muted small">${escapeHtml(t("appUpdateDesc"))}</p>

      <div class="grid-3" style="margin:14px 0">
        <div class="big-card highlight">
          <div class="card-label">${escapeHtml(t("appUpdateCurrentVersionLabel"))}</div>
          <div class="card-value" style="font-size:18px">v${escapeHtml(currentName)}</div>
          <div class="muted small">Code: ${escapeHtml(currentCode)}</div>
        </div>
        <div class="big-card">
          <div class="card-label">${escapeHtml(t("appUpdateForceStatusLabel"))}</div>
          <div style="margin-top:8px">
            ${
              currentForce
                ? `<span class="pill pill-danger">${escapeHtml(t("appUpdateForceOn"))}</span>`
                : `<span class="pill pill-ok">${escapeHtml(t("appUpdateForceOff"))}</span>`
            }
          </div>
        </div>
        <div class="big-card">
          <div class="card-label">${escapeHtml(t("appUpdateUrlShortLabel"))}</div>
          <div class="small" style="margin-top:6px;word-break:break-all">
            <a href="${escapeHtml(currentApkUrl)}" target="_blank" rel="noopener">${escapeHtml(currentApkUrl)}</a>
          </div>
        </div>
      </div>

      ${
        !isMainAdmin
          ? `<div class="alert alert-info">${escapeHtml(t("mainAdminOnly"))}</div>`
          : `
            <div class="grid-2">
              <div class="field">
                <label for="upd-ctrl-code">${escapeHtml(t("appUpdateCodeLabel"))}</label>
                <input id="upd-ctrl-code" type="number" min="1" step="1" placeholder="1012" value="${escapeHtml(currentCode)}" />
              </div>
              <div class="field">
                <label for="upd-ctrl-name">${escapeHtml(t("appUpdateNameLabel"))}</label>
                <input id="upd-ctrl-name" type="text" maxlength="40" placeholder="1.0.1012" value="${escapeHtml(currentName)}" />
              </div>
            </div>

            <div class="field">
              <label for="upd-ctrl-url">${escapeHtml(t("appUpdateUrlLabel"))}</label>
              <input id="upd-ctrl-url" type="url" maxlength="500" placeholder="${escapeHtml(DEFAULT_APK_URL)}" value="${escapeHtml(currentApkUrl)}" />
            </div>

            <div class="field">
              <label for="upd-ctrl-msg">${escapeHtml(t("appUpdateNotesLabel"))}</label>
              <input id="upd-ctrl-msg" type="text" maxlength="500" placeholder="${escapeHtml(DEFAULT_UPDATE_MSG)}" value="${escapeHtml(currentMsg)}" />
            </div>

            <div class="panel" style="padding:12px 14px;margin:12px 0;background:var(--surface-2, #f8f5fc)">
              <label style="display:flex;align-items:center;gap:10px;cursor:pointer;margin:0">
                <input id="upd-ctrl-force" type="checkbox" ${currentForce ? "checked" : ""} style="width:20px;height:20px" />
                <div>
                  <div style="font-weight:700">${escapeHtml(t("appUpdateForceLabel"))}</div>
                  <div class="muted small">${escapeHtml(t("appUpdateForceHint"))}</div>
                </div>
              </label>
            </div>

            <div class="btn-row">
              <button id="ctrl-fetch-gh-btn" type="button" class="btn btn-secondary">${escapeHtml(t("appUpdateFetchGhBtn"))}</button>
              <button id="ctrl-save-update-btn" type="button" class="btn btn-primary">${escapeHtml(t("appUpdatePublishBtn"))}</button>
            </div>
          `
      }
    </div>
  `;

  if (!isMainAdmin) return;

  document.getElementById("ctrl-fetch-gh-btn").onclick = async () => {
    const btn = document.getElementById("ctrl-fetch-gh-btn");
    btn.disabled = true;
    try {
      const res = await fetch(`${GITHUB_RELEASES_API}?t=${Date.now()}`, {
        headers: { Accept: "application/vnd.github+json" },
        cache: "no-store"
      });
      if (!res.ok) throw new Error(`GitHub HTTP ${res.status}`);
      const rel = await res.json();
      const parsed = parseGitHubReleasePayload(rel);
      document.getElementById("upd-ctrl-code").value = String(parsed.versionCode);
      document.getElementById("upd-ctrl-name").value = parsed.versionName;
      document.getElementById("upd-ctrl-url").value = parsed.apkUrl;
      if (!document.getElementById("upd-ctrl-msg").value.trim()) {
        document.getElementById("upd-ctrl-msg").value = DEFAULT_UPDATE_MSG;
      }
      toast(t("appUpdateFetchedToast", { ver: parsed.versionName }));
    } catch (err) {
      toast(`${t("commonError")}: ${err.message}`);
    } finally {
      btn.disabled = false;
    }
  };

  document.getElementById("ctrl-save-update-btn").onclick = async () => {
    const btn = document.getElementById("ctrl-save-update-btn");
    const verCode = parseInt(document.getElementById("upd-ctrl-code").value, 10);
    const verName = document.getElementById("upd-ctrl-name").value.trim();
    const apkUrl = document.getElementById("upd-ctrl-url").value.trim() || DEFAULT_APK_URL;
    const msg = document.getElementById("upd-ctrl-msg").value.trim() || DEFAULT_UPDATE_MSG;
    const forceUpdate = Boolean(document.getElementById("upd-ctrl-force").checked);

    if (
      !Number.isInteger(verCode) ||
      verCode < 1 ||
      !verName ||
      !(apkUrl.startsWith("https://") || apkUrl.startsWith("market://"))
    ) {
      toast(t("appUpdateInvalid"));
      return;
    }

    btn.disabled = true;
    try {
      const batch = writeBatch(db);
      const sharedFields = {
        maintenanceMode: Boolean(cfg.maintenanceMode),
        latestVersionCode: verCode,
        latestVersionName: verName,
        apkUrl,
        apkDownloadUrl: apkUrl,
        forceUpdate,
        updateMessage: msg,
        updateNotes: msg,
        updatedAt: serverTimestamp()
      };
      batch.set(doc(db, "app_config", "global"), sharedFields, { merge: true });
      batch.set(
        doc(db, "app_config", "status"),
        {
          ...sharedFields,
          maintenanceMessage: cfg.maintenanceMessage || ""
        },
        { merge: true }
      );
      await batch.commit();
      toast(t("appUpdatePublishedToast", { ver: verName }));
    } catch (err) {
      toast(`${t("commonError")}: ${err.message}`);
    } finally {
      btn.disabled = false;
    }
  };
}
