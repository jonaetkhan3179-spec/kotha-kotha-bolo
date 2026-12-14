import {
  db,
  doc,
  updateDoc,
  serverTimestamp,
  escapeHtml,
  fmtTaka,
  fmtDate,
  openModal,
  closeModal,
  toast
} from "../firebase-init.js";
import { t } from "../i18n.js";

let searchQuery = "";

export function renderUsers(container, ctx) {
  const { data, isMainAdmin } = ctx;
  const users = data.users || [];

  const filtered = users.filter((u) => {
    if (!searchQuery.trim()) return true;
    const q = searchQuery.trim().toLowerCase();
    return (
      (u.displayName || "").toLowerCase().includes(q) ||
      (u.phoneNumber || "").toLowerCase().includes(q) ||
      (u.email || "").toLowerCase().includes(q)
    );
  });

  container.innerHTML = `
    <div class="panel">
      <div class="grid-2" style="align-items:end;margin-bottom:14px">
        <div class="field" style="margin-bottom:0">
          <label for="user-search-input">${escapeHtml(t("usersSearchLabel"))}</label>
          <input id="user-search-input" type="search" value="${escapeHtml(searchQuery)}" placeholder="${escapeHtml(t("usersSearchPlaceholder"))}" />
        </div>
        <div class="muted small" style="text-align:right">${escapeHtml(t("usersCountLabel", { shown: filtered.length, total: users.length }))}</div>
      </div>

      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>${escapeHtml(t("commonUser"))}</th>
              <th>${escapeHtml(t("verPhone"))}</th>
              <th>${escapeHtml(t("usersCountry"))}</th>
              <th>${escapeHtml(t("commonVerified"))}</th>
              <th>${escapeHtml(t("commonStatus"))}</th>
            </tr>
          </thead>
          <tbody>
            ${filtered
              .map((u) => {
                const isVerified = Boolean(u.verified || u.isVerified);
                const isBanned = Number(u.banLevel || 0) >= 3 || Number(u.bannedUntilMs || 0) > Date.now();
                return `
                  <tr class="clickable-row" data-uid="${escapeHtml(u.userId)}">
                    <td>
                      <div style="display:flex;align-items:center;gap:10px">
                        <img class="avatar-sm" src="${escapeHtml(u.avatarUrl || "")}" onerror="this.style.display='none'" alt="Photo" />
                        <div>
                          <strong>${escapeHtml(u.displayName)}</strong>
                          <div class="muted small">${escapeHtml(u.gender)} • ${escapeHtml(t("verAge"))} ${escapeHtml(u.age)}</div>
                        </div>
                      </div>
                    </td>
                    <td>${escapeHtml(u.phoneNumber || "-")}</td>
                    <td>${escapeHtml(u.country || "Bangladesh")}</td>
                    <td>
                      <span class="pill ${isVerified ? "pill-ok" : "pill-warn"}">
                        ${isVerified ? `${escapeHtml(t("commonVerified"))} ✓` : escapeHtml(u.verificationStatus || t("commonNotVerified"))}
                      </span>
                    </td>
                    <td>
                      <span class="pill ${isBanned ? "pill-danger" : "pill-ok"}">
                        ${escapeHtml(isBanned ? t("commonBanned") : t("commonActive"))}
                      </span>
                    </td>
                  </tr>
                `;
              })
              .join("")}
          </tbody>
        </table>
      </div>
    </div>
  `;

  const searchInput = document.getElementById("user-search-input");
  searchInput.oninput = (e) => {
    searchQuery = e.target.value;
    renderUsers(container, ctx);
    const nextInput = document.getElementById("user-search-input");
    if (nextInput) {
      nextInput.focus();
      nextInput.setSelectionRange(searchQuery.length, searchQuery.length);
    }
  };

  container.querySelectorAll("[data-uid]").forEach((row) => {
    row.onclick = () => {
      const u = users.find((x) => x.userId === row.dataset.uid);
      if (u) showUserDetailModal(u, data, isMainAdmin);
    };
  });
}

function showUserDetailModal(user, data, isMainAdmin) {
  const uid = user.userId;
  const userTxs = (data.transactions || []).filter((t) => t.userId === uid);
  const giftsSent = (data.giftTransactions || []).filter((g) => g.senderId === uid);
  const giftsRecv = (data.giftTransactions || []).filter((g) => g.receiverId === uid);
  const userWithdraws = (data.withdraws || []).filter((w) => w.userId === uid);
  const isVerified = Boolean(user.verified || user.isVerified);

  const coinsBoughtCount = userTxs
    .filter((tx) => tx.kind === "COIN")
    .reduce((s, tx) => s + Number(tx.coinsAdded || 0), 0);

  openModal(
    `
      <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:14px">
        <h3 style="margin:0">${escapeHtml(t("usersFullHistory", { name: user.displayName }))}</h3>
        <button id="close-user-modal" class="btn btn-secondary btn-sm">${escapeHtml(t("commonClose"))}</button>
      </div>

      <div class="grid-2" style="margin-bottom:14px">
        <div class="panel" style="margin:0">
          <div><strong>${escapeHtml(t("verPhone"))}:</strong> ${escapeHtml(user.phoneNumber || "-")}</div>
          <div><strong>${escapeHtml(t("usersCountry"))}:</strong> ${escapeHtml(user.country)}</div>
          <div><strong>${escapeHtml(t("commonVerified"))}:</strong> ${isVerified ? `${escapeHtml(t("commonYes"))} ✓` : escapeHtml(t("commonNo"))}</div>
          <div><strong>${escapeHtml(t("usersTalkTime"))}:</strong> ${escapeHtml(user.totalTalkMinutes || 0)} mins</div>
          <div><strong>${escapeHtml(t("usersFakeTrxCount"))}:</strong> ${escapeHtml(user.fakeTrxAttempts || 0)} / 3</div>
        </div>
        <div class="panel" style="margin:0">
          <div><strong>${escapeHtml(t("usersCoinsBalance"))}:</strong> ${escapeHtml(user.coinBalance || 0)}</div>
          <div><strong>${escapeHtml(t("usersCoinsBought"))}:</strong> ${isMainAdmin ? escapeHtml(coinsBoughtCount) : escapeHtml(t("mainAdminOnly"))}</div>
          <div><strong>${escapeHtml(t("usersGiftsSentRecv"))}:</strong> ${isMainAdmin ? `${giftsSent.length} / ${giftsRecv.length}` : `${user.totalGiftsReceived || 0}`}</div>
          <div><strong>${escapeHtml(t("usersWithdrawWallet"))}:</strong> ${fmtTaka(user.withdrawBalanceTaka || 0)} (${fmtTaka(user.lockedWithdrawBalanceTaka || 0)})</div>
        </div>
      </div>

      <div class="panel">
        <strong>${escapeHtml(t("usersBanControls"))}</strong>
        <div class="btn-row" style="margin-top:10px">
          <button class="btn btn-danger btn-sm mod-ban-btn" data-mode="1D">${escapeHtml(t("usersBan1d"))}</button>
          <button class="btn btn-danger btn-sm mod-ban-btn" data-mode="7D">${escapeHtml(t("usersBan7d"))}</button>
          <button class="btn btn-danger btn-sm mod-ban-btn" data-mode="PERM">${escapeHtml(t("usersBanPerm"))}</button>
          <button class="btn btn-success btn-sm mod-ban-btn" data-mode="UNBAN">${escapeHtml(t("usersUnban"))}</button>
        </div>
      </div>

      ${
        isMainAdmin
          ? `
            <div class="panel">
              <strong>${escapeHtml(t("usersPurchaseHistory", { count: userTxs.length }))}</strong>
              <ul class="small">
                ${
                  userTxs.length === 0
                    ? `<li class="muted">${escapeHtml(t("usersNoPurchases"))}</li>`
                    : userTxs.map((tx) => `<li>${escapeHtml(tx.kind)} • ${escapeHtml(tx.packageName)} • ${fmtTaka(tx.amountTaka)} (${escapeHtml(tx.paymentMethod)}) • ${fmtDate(tx.createdAt)}</li>`).join("")
                }
              </ul>
            </div>
            <div class="panel">
              <strong>${escapeHtml(t("usersGiftHistory", { sent: giftsSent.length, recv: giftsRecv.length }))}</strong>
              <ul class="small">
                ${giftsSent.map((g) => `<li>Sent ${escapeHtml(g.giftName)} (${escapeHtml(g.coinCost)}c) to ${escapeHtml(g.receiverName)}</li>`).join("")}
                ${giftsRecv.map((g) => `<li>Received ${escapeHtml(g.giftName)} (${fmtTaka(g.receiverTaka)}) from ${escapeHtml(g.senderName)}</li>`).join("")}
                ${giftsSent.length === 0 && giftsRecv.length === 0 ? `<li class="muted">${escapeHtml(t("usersNoGifts"))}</li>` : ""}
              </ul>
            </div>
            <div class="panel" style="margin-bottom:0">
              <strong>${escapeHtml(t("usersWithdrawHistory", { count: userWithdraws.length }))}</strong>
              <ul class="small">
                ${
                  userWithdraws.length === 0
                    ? `<li class="muted">${escapeHtml(t("usersNoWithdraws"))}</li>`
                    : userWithdraws.map((w) => `<li>${fmtTaka(w.amountTaka)} via ${escapeHtml(w.method)} (${escapeHtml(w.accountDetail)}) — <strong>${escapeHtml(w.status)}</strong></li>`).join("")
                }
              </ul>
            </div>
          `
          : ""
      }
    `,
    (root) => {
      root.querySelector("#close-user-modal").onclick = closeModal;
      root.querySelectorAll(".mod-ban-btn").forEach((btn) => {
        btn.onclick = async () => {
          const mode = btn.dataset.mode;
          const nowMs = Date.now();
          let updates;
          if (mode === "1D") {
            updates = { banLevel: 1, bannedUntilMs: nowMs + 24 * 3600 * 1000, warningMessage: "Account suspended for 1 day by Admin." };
          } else if (mode === "7D") {
            updates = { banLevel: 2, bannedUntilMs: nowMs + 7 * 24 * 3600 * 1000, warningMessage: "Account suspended for 7 days by Admin." };
          } else if (mode === "PERM") {
            updates = { banLevel: 3, bannedUntilMs: 0, warningMessage: "Account permanently banned by Admin." };
          } else {
            updates = { banLevel: 0, bannedUntilMs: 0, fakeTrxAttempts: 0, warningMessage: "" };
          }
          try {
            await updateDoc(doc(db, "users", uid), { ...updates, updatedAt: serverTimestamp() });
            toast(t("usersBanUpdated", { mode }));
            closeModal();
          } catch (err) {
            toast(`${t("commonError")}: ${err.message}`);
          }
        };
      });
    }
  );
}
