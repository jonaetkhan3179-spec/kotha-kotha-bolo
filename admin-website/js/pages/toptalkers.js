import {
  db,
  doc,
  writeBatch,
  serverTimestamp,
  escapeHtml,
  fmtTaka,
  toast
} from "../firebase-init.js";

export function renderTopTalkers(container, ctx) {
  const { data, isMainAdmin } = ctx;
  const users = [...(data.users || [])].sort((a, b) => {
    const scoreA = Number(a.totalTalkMinutes || 0) * 10 + Number(a.totalGiftsReceived || 0);
    const scoreB = Number(b.totalTalkMinutes || 0) * 10 + Number(b.totalGiftsReceived || 0);
    return scoreB - scoreA;
  });

  const activeTopCount = users.filter((u) => u.topTalker).length;

  container.innerHTML = `
    <div class="panel">
      <h3>Top Talker List (${activeTopCount} active)</h3>
      <p class="muted small">
        Users ranked by talk minutes and gifts received. Verified Top Talkers automatically receive <strong>10% OFF</strong> on Coin & Subscribe purchases inside the app.
      </p>
      ${
        !isMainAdmin
          ? `<div class="alert alert-info">Read-only view: Only Main Admin can toggle Top Talker status and 10% discount eligibility.</div>`
          : ""
      }
      <div class="table-wrap" style="margin-top:12px">
        <table>
          <thead>
            <tr>
              <th>#</th>
              <th>User</th>
              <th>Verified</th>
              <th>Talk Minutes</th>
              <th>Gifts Received</th>
              <th>10% Discount</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            ${
              users.length === 0
                ? `<tr><td colspan="7" class="muted">No users found.</td></tr>`
                : users
                    .slice(0, 50)
                    .map((u, idx) => {
                      const uid = u.userId || u.id;
                      const eligible = Boolean(u.topTalker && u.verified);
                      return `
                        <tr>
                          <td><strong>#${idx + 1}</strong></td>
                          <td>
                            <div style="display:flex;align-items:center;gap:8px">
                              <img class="avatar-sm" src="${escapeHtml(u.avatarUrl || "")}" onerror="this.style.display='none'" alt="" />
                              <div>
                                <strong>${escapeHtml(u.displayName || "User")}</strong>
                                <div class="muted small">${escapeHtml(u.country || "")}</div>
                              </div>
                            </div>
                          </td>
                          <td>${u.verified ? `<span class="pill pill-ok">Blue Tick</span>` : `<span class="pill pill-warn">No</span>`}</td>
                          <td>${Number(u.totalTalkMinutes || 0)} min</td>
                          <td>${fmtTaka(u.totalGiftsReceived || 0)}</td>
                          <td>${eligible ? `<span class="pill pill-purple">10% OFF Active</span>` : u.topTalker ? `<span class="pill pill-warn">Needs Verify</span>` : `<span class="muted small">Off</span>`}</td>
                          <td>
                            ${
                              isMainAdmin
                                ? `<button class="btn btn-sm ${u.topTalker ? "btn-danger" : "btn-success"} toggle-top-btn" data-uid="${escapeHtml(uid)}" data-next="${!u.topTalker}">
                                    ${u.topTalker ? "Remove Top Talker" : "Mark Top Talker"}
                                  </button>`
                                : `<span class="muted small">Main Admin Only</span>`
                            }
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
  `;

  if (!isMainAdmin) return;

  container.querySelectorAll(".toggle-top-btn").forEach((btn) => {
    btn.onclick = async () => {
      const uid = btn.dataset.uid;
      const nextVal = btn.dataset.next === "true";
      const cfg = data.appConfig || {};
      const currentTopUids = new Set((cfg.topTalkerUids || []).filter(Boolean));
      if (nextVal) {
        currentTopUids.add(uid);
      } else {
        currentTopUids.delete(uid);
      }

      try {
        const batch = writeBatch(db);
        batch.update(doc(db, "users", uid), {
          topTalker: nextVal,
          updatedAt: serverTimestamp()
        });
        batch.update(doc(db, "public_profiles", uid), {
          topTalker: nextVal,
          updatedAt: serverTimestamp()
        });
        batch.set(
          doc(db, "app_config", "global"),
          {
            maintenanceMode: Boolean(cfg.maintenanceMode),
            topTalkerUids: Array.from(currentTopUids).slice(0, 50),
            updatedAt: serverTimestamp()
          },
          { merge: true }
        );
        await batch.commit();
        toast(nextVal ? "Marked as Top Talker (10% discount enabled for verified user)" : "Removed from Top Talker list");
      } catch (err) {
        toast(`Error: ${err.message}`);
      }
    };
  });
}
