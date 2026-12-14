import {
  db,
  doc,
  getDoc,
  writeBatch,
  serverTimestamp,
  escapeHtml,
  fmtTaka,
  toast
} from "../firebase-init.js";
import { t } from "../i18n.js";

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
      <h3>${escapeHtml(t("topHeading", { count: activeTopCount }))}</h3>
      <p class="muted small">${escapeHtml(t("topDesc"))}</p>
      ${
        !isMainAdmin
          ? `<div class="alert alert-info">${escapeHtml(t("topReadOnly"))}</div>`
          : ""
      }
      <div class="table-wrap" style="margin-top:12px">
        <table>
          <thead>
            <tr>
              <th>#</th>
              <th>${escapeHtml(t("commonUser"))}</th>
              <th>${escapeHtml(t("commonVerified"))}</th>
              <th>${escapeHtml(t("topMinutes"))}</th>
              <th>${escapeHtml(t("topGiftsRecv"))}</th>
              <th>${escapeHtml(t("topDiscount"))}</th>
              <th>${escapeHtml(t("commonAction"))}</th>
            </tr>
          </thead>
          <tbody>
            ${
              users.length === 0
                ? `<tr><td colspan="7" class="muted">${escapeHtml(t("topNone"))}</td></tr>`
                : users
                    .slice(0, 50)
                    .map((u, idx) => {
                      const uid = u.userId || u.id;
                      const isVer = Boolean(u.verified || u.isVerified);
                      const eligible = Boolean(u.topTalker && isVer);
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
                          <td>${isVer ? `<span class="pill pill-ok">${escapeHtml(t("commonVerified"))}</span>` : `<span class="pill pill-warn">${escapeHtml(t("commonNo"))}</span>`}</td>
                          <td>${Number(u.totalTalkMinutes || 0)} min</td>
                          <td>${fmtTaka(u.totalGiftsReceived || 0)}</td>
                          <td>${eligible ? `<span class="pill pill-purple">${escapeHtml(t("topActive"))}</span>` : u.topTalker ? `<span class="pill pill-warn">${escapeHtml(t("topNeedsVerify"))}</span>` : `<span class="muted small">${escapeHtml(t("topOff"))}</span>`}</td>
                          <td>
                            ${
                              isMainAdmin
                                ? `<button class="btn btn-sm ${u.topTalker ? "btn-danger" : "btn-success"} toggle-top-btn" data-uid="${escapeHtml(uid)}" data-next="${!u.topTalker}">
                                    ${escapeHtml(u.topTalker ? t("topRemoveBtn") : t("topAddBtn"))}
                                  </button>`
                                : `<span class="muted small">${escapeHtml(t("mainAdminOnly"))}</span>`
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

      btn.disabled = true;
      try {
        const pubRef = doc(db, "public_profiles", uid);
        const pubSnap = await getDoc(pubRef);
        const batch = writeBatch(db);
        batch.update(doc(db, "users", uid), {
          topTalker: nextVal,
          updatedAt: serverTimestamp()
        });
        if (pubSnap.exists()) {
          batch.update(pubRef, {
            topTalker: nextVal,
            updatedAt: serverTimestamp()
          });
        }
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
        toast(nextVal ? t("topActive") : t("topRemoveBtn"));
      } catch (err) {
        btn.disabled = false;
        toast(`${t("commonError")}: ${err.message}`);
      }
    };
  });
}
