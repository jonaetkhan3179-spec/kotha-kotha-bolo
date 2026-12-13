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
          <label for="user-search-input">Search by Name / Phone</label>
          <input id="user-search-input" type="search" value="${escapeHtml(searchQuery)}" placeholder="Search name or phone..." />
        </div>
        <div class="muted small" style="text-align:right">Showing ${filtered.length} of ${users.length} users (Click any row for History & Ban options)</div>
      </div>

      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>User</th>
              <th>Phone</th>
              <th>Country</th>
              <th>Verified</th>
              <th>Status</th>
            </tr>
          </thead>
          <tbody>
            ${filtered
              .map((u) => {
                const isBanned = Number(u.banLevel || 0) >= 3 || Number(u.bannedUntilMs || 0) > Date.now();
                return `
                  <tr class="clickable-row" data-uid="${escapeHtml(u.userId)}">
                    <td>
                      <div style="display:flex;align-items:center;gap:10px">
                        <img class="avatar-sm" src="${escapeHtml(u.avatarUrl || "")}" onerror="this.style.display='none'" alt="Photo" />
                        <div>
                          <strong>${escapeHtml(u.displayName)}</strong>
                          <div class="muted small">${escapeHtml(u.gender)} • Age ${escapeHtml(u.age)}</div>
                        </div>
                      </div>
                    </td>
                    <td>${escapeHtml(u.phoneNumber || "-")}</td>
                    <td>${escapeHtml(u.country || "Bangladesh")}</td>
                    <td>
                      <span class="pill ${u.verified ? "pill-ok" : "pill-warn"}">
                        ${u.verified ? "Verified ✓" : escapeHtml(u.verificationStatus || "Not Verified")}
                      </span>
                    </td>
                    <td>
                      <span class="pill ${isBanned ? "pill-danger" : "pill-ok"}">
                        ${isBanned ? "Banned" : "Active"}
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

  const coinsBoughtCount = userTxs
    .filter((t) => t.kind === "COIN")
    .reduce((s, t) => s + Number(t.coinsAdded || 0), 0);

  openModal(
    `
      <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:14px">
        <h3 style="margin:0">${escapeHtml(user.displayName)} — Full History</h3>
        <button id="close-user-modal" class="btn btn-secondary btn-sm">Close</button>
      </div>

      <div class="grid-2" style="margin-bottom:14px">
        <div class="panel" style="margin:0">
          <div><strong>Phone:</strong> ${escapeHtml(user.phoneNumber || "Not set")}</div>
          <div><strong>Country:</strong> ${escapeHtml(user.country)}</div>
          <div><strong>Verified:</strong> ${user.verified ? "Yes ✓" : "No"}</div>
          <div><strong>Talk Time:</strong> ${escapeHtml(user.totalTalkMinutes || 0)} mins</div>
        </div>
        <div class="panel" style="margin:0">
          <div><strong>Coins Balance:</strong> ${escapeHtml(user.coinBalance || 0)}</div>
          <div><strong>Total Coins Bought:</strong> ${isMainAdmin ? escapeHtml(coinsBoughtCount) : "Main Admin Only"}</div>
          <div><strong>Gifts Sent / Received:</strong> ${isMainAdmin ? `${giftsSent.length} / ${giftsRecv.length}` : `${user.totalGiftsReceived || 0} received`}</div>
          <div><strong>Withdraw Wallet:</strong> ${fmtTaka(user.withdrawBalanceTaka || 0)} (Pending: ${fmtTaka(user.lockedWithdrawBalanceTaka || 0)})</div>
        </div>
      </div>

      <div class="panel">
        <strong>Ban / Unban Controls</strong>
        <div class="btn-row" style="margin-top:10px">
          <button class="btn btn-danger btn-sm mod-ban-btn" data-mode="1D">1 Day Ban</button>
          <button class="btn btn-danger btn-sm mod-ban-btn" data-mode="7D">7 Day Ban</button>
          <button class="btn btn-danger btn-sm mod-ban-btn" data-mode="PERM">Perm Ban</button>
          <button class="btn btn-success btn-sm mod-ban-btn" data-mode="UNBAN">Unban</button>
        </div>
      </div>

      ${
        isMainAdmin
          ? `
            <div class="panel">
              <strong>Purchase History (${userTxs.length})</strong>
              <ul class="small">
                ${
                  userTxs.length === 0
                    ? `<li class="muted">No purchases yet.</li>`
                    : userTxs.map((t) => `<li>${escapeHtml(t.kind)} • ${escapeHtml(t.packageName)} • ${fmtTaka(t.amountTaka)} (${escapeHtml(t.paymentMethod)}) • ${fmtDate(t.createdAt)}</li>`).join("")
                }
              </ul>
            </div>
            <div class="panel">
              <strong>Gifts Sent (${giftsSent.length}) & Received (${giftsRecv.length})</strong>
              <ul class="small">
                ${giftsSent.map((g) => `<li>Sent ${escapeHtml(g.giftName)} (${escapeHtml(g.coinCost)}c) to ${escapeHtml(g.receiverName)}</li>`).join("")}
                ${giftsRecv.map((g) => `<li>Received ${escapeHtml(g.giftName)} (${fmtTaka(g.receiverTaka)}) from ${escapeHtml(g.senderName)}</li>`).join("")}
                ${giftsSent.length === 0 && giftsRecv.length === 0 ? `<li class="muted">No gift activity yet.</li>` : ""}
              </ul>
            </div>
            <div class="panel" style="margin-bottom:0">
              <strong>Withdraw History (${userWithdraws.length})</strong>
              <ul class="small">
                ${
                  userWithdraws.length === 0
                    ? `<li class="muted">No withdrawals yet.</li>`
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
            updates = { banLevel: 0, bannedUntilMs: 0, warningMessage: "" };
          }
          try {
            await updateDoc(doc(db, "users", uid), { ...updates, updatedAt: serverTimestamp() });
            toast(`Updated user status: ${mode}`);
            closeModal();
          } catch (err) {
            toast(`Error: ${err.message}`);
          }
        };
      });
    }
  );
}
