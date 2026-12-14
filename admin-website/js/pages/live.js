import { escapeHtml } from "../firebase-init.js";
import { t } from "../i18n.js";

export function renderLiveUsers(container, ctx) {
  const online = (ctx.data.publicProfiles || []).filter((p) => p.online);

  container.innerHTML = `
    <div class="big-card highlight" style="margin-bottom:18px">
      <div class="card-label">${escapeHtml(t("liveCountTitle"))}</div>
      <div class="card-value">${online.length}</div>
      <div class="muted small" style="margin-top:4px">${escapeHtml(t("livePrivacyNote"))}</div>
    </div>

    <div class="panel">
      <h3>${escapeHtml(t("liveMembersTitle"))}</h3>
      <div class="table-wrap">
        <table>
          <thead><tr><th>${escapeHtml(t("liveName"))}</th><th>${escapeHtml(t("usersCountry"))}</th><th>${escapeHtml(t("liveLanguage"))}</th><th>${escapeHtml(t("commonVerified"))}</th><th>${escapeHtml(t("commonStatus"))}</th></tr></thead>
          <tbody>
            ${
              online.length === 0
                ? `<tr><td colspan="5" class="muted">${escapeHtml(t("liveNone"))}</td></tr>`
                : online
                    .map((p) => {
                      const isVer = Boolean(p.verified || p.isVerified);
                      return `
                        <tr>
                          <td><strong>${escapeHtml(p.displayName)}</strong></td>
                          <td>${escapeHtml(p.country)}</td>
                          <td>${escapeHtml(p.ownLanguage)}</td>
                          <td>${isVer ? `${escapeHtml(t("commonYes"))} ✓` : escapeHtml(t("commonNo"))}</td>
                          <td><span class="pill ${p.freeNow ? "pill-ok" : "pill-warn"}">${escapeHtml(p.freeNow ? t("liveFree") : t("liveBusy"))}</span></td>
                        </tr>
                      `;
                    })
                    .join("")
            }
          </tbody>
        </table>
      </div>
    </div>
  `;
}
