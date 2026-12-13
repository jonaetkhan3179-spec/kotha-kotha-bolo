import { escapeHtml } from "../firebase-init.js";

export function renderLiveUsers(container, ctx) {
  const online = (ctx.data.publicProfiles || []).filter((p) => p.online);

  container.innerHTML = `
    <div class="big-card highlight" style="margin-bottom:18px">
      <div class="card-label">Live Online Users Right Now</div>
      <div class="card-value">${online.length}</div>
      <div class="muted small" style="margin-top:4px">Privacy enforced: shows only user names & online availability — zero private chats or calls.</div>
    </div>

    <div class="panel">
      <h3>Online Members</h3>
      <div class="table-wrap">
        <table>
          <thead><tr><th>Name</th><th>Country</th><th>Language</th><th>Verified</th><th>Status</th></tr></thead>
          <tbody>
            ${
              online.length === 0
                ? `<tr><td colspan="5" class="muted">No members currently online.</td></tr>`
                : online
                    .map(
                      (p) => `
                  <tr>
                    <td><strong>${escapeHtml(p.displayName)}</strong></td>
                    <td>${escapeHtml(p.country)}</td>
                    <td>${escapeHtml(p.ownLanguage)}</td>
                    <td>${p.verified ? "Yes ✓" : "No"}</td>
                    <td><span class="pill ${p.freeNow ? "pill-ok" : "pill-warn"}">${p.freeNow ? "Free" : "Busy"}</span></td>
                  </tr>
                `
                    )
                    .join("")
            }
          </tbody>
        </table>
      </div>
    </div>
  `;
}
