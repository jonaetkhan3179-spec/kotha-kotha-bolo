import {
  db,
  doc,
  getDoc,
  writeBatch,
  serverTimestamp,
  escapeHtml,
  fmtDate,
  toast
} from "../firebase-init.js";
import { t } from "../i18n.js";

export function renderReports(container, ctx) {
  const reports = ctx.data.reports || [];
  const openReports = reports.filter((r) => r.status === "OPEN");

  container.innerHTML = `
    <div class="panel">
      <h3>${escapeHtml(t("repHeading", { count: openReports.length }))}</h3>
      <p class="muted small">${escapeHtml(t("repPrivacyNote"))}</p>
      ${
        openReports.length === 0
          ? `<p class="muted">${escapeHtml(t("repNoOpen"))}</p>`
          : openReports
              .map(
                (r) => `
              <div class="panel" style="margin-top:12px" data-report-id="${escapeHtml(r.id)}">
                <div style="display:flex;justify-content:space-between;flex-wrap:wrap;gap:8px">
                  <div>
                    <strong>${escapeHtml(r.reportedUserName || r.reportedUserId)}</strong>
                    <span class="pill pill-danger">${escapeHtml(r.reason)}</span>
                    <span class="pill pill-purple">${escapeHtml(r.source)}</span>
                  </div>
                  <span class="muted small">${fmtDate(r.createdAt)}</span>
                </div>
                ${
                  r.reportedChatExcerpt
                    ? `<pre style="background:var(--surface-2);padding:10px;border-radius:10px;white-space:pre-wrap;font-size:0.84rem">${escapeHtml(r.reportedChatExcerpt)}</pre>`
                    : `<p class="muted small">${escapeHtml(t("repNoExcerpt"))}</p>`
                }
                <div class="btn-row">
                  <button class="btn btn-secondary btn-sm act-btn" data-action="WARN">${escapeHtml(t("repWarnBtn"))}</button>
                  <button class="btn btn-danger btn-sm act-btn" data-action="BAN_1D">${escapeHtml(t("repBan1dBtn"))}</button>
                  <button class="btn btn-danger btn-sm act-btn" data-action="BAN_7D">${escapeHtml(t("repBan7dBtn"))}</button>
                  <button class="btn btn-danger btn-sm act-btn" data-action="BAN_PERM">${escapeHtml(t("repBanPermBtn"))}</button>
                  <button class="btn btn-secondary btn-sm act-btn" data-action="DISMISS">${escapeHtml(t("repDismissBtn"))}</button>
                </div>
              </div>
            `
              )
              .join("")
      }
    </div>
  `;

  container.querySelectorAll(".act-btn").forEach((btn) => {
    btn.onclick = async () => {
      const card = btn.closest("[data-report-id]");
      const report = openReports.find((r) => r.id === card.dataset.reportId);
      if (!report) return;
      const action = btn.dataset.action;
      const nowMs = Date.now();
      btn.disabled = true;
      try {
        const userRef = doc(db, "users", report.reportedUserId);
        const userSnap = action !== "DISMISS" ? await getDoc(userRef) : null;

        const batch = writeBatch(db);
        if (userSnap && userSnap.exists()) {
          if (action === "WARN") {
            batch.update(userRef, {
              warningMessage: `Admin Warning (${report.reason}): Please follow community guidelines.`,
              updatedAt: serverTimestamp()
            });
          } else if (action === "BAN_1D") {
            batch.update(userRef, {
              banLevel: 1,
              bannedUntilMs: nowMs + 24 * 3600 * 1000,
              warningMessage: `Banned for 1 day (${report.reason}).`,
              updatedAt: serverTimestamp()
            });
          } else if (action === "BAN_7D") {
            batch.update(userRef, {
              banLevel: 2,
              bannedUntilMs: nowMs + 7 * 24 * 3600 * 1000,
              warningMessage: `Banned for 7 days (${report.reason}).`,
              updatedAt: serverTimestamp()
            });
          } else if (action === "BAN_PERM") {
            batch.update(userRef, {
              banLevel: 3,
              bannedUntilMs: 0,
              warningMessage: `Permanently banned (${report.reason}).`,
              updatedAt: serverTimestamp()
            });
          }
        }
        batch.update(doc(db, "reports", report.id), {
          status: action === "DISMISS" ? "DISMISSED" : "ACTIONED",
          updatedAt: serverTimestamp()
        });
        await batch.commit();
        toast(t("repAppliedToast", { action }));
      } catch (err) {
        btn.disabled = false;
        toast(`${t("commonError")}: ${err.message}`);
      }
    };
  });
}
