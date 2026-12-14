import { escapeHtml, fmtTaka, fmtDate } from "../firebase-init.js";
import { t } from "../i18n.js";

let giftSearch = "";

export function renderGifts(container, ctx) {
  if (!ctx.isMainAdmin) {
    container.innerHTML = `<div class="alert alert-error">${escapeHtml(t("mainAdminOnly"))}</div>`;
    return;
  }

  const allGifts = [...(ctx.data.giftTransactions || [])].sort((a, b) => {
    const tA = a.createdAt?.toMillis?.() || 0;
    const tB = b.createdAt?.toMillis?.() || 0;
    return tB - tA;
  });

  const totalCoins = allGifts.reduce((s, g) => s + Number(g.coinCost || 0), 0);
  const totalUserTaka = allGifts.reduce((s, g) => s + Number(g.receiverTaka || 0), 0);
  const totalOwnerTaka = allGifts.reduce((s, g) => s + Number(g.ownerTaka || 0), 0);

  const q = giftSearch.trim().toLowerCase();
  const filtered = allGifts.filter((g) => {
    if (!q) return true;
    return (
      (g.senderName || "").toLowerCase().includes(q) ||
      (g.receiverName || "").toLowerCase().includes(q) ||
      (g.giftName || "").toLowerCase().includes(q)
    );
  });

  container.innerHTML = `
    <div class="cards-6" style="grid-template-columns:repeat(4, minmax(0, 1fr))">
      <div class="big-card highlight"><div class="card-label">${escapeHtml(t("giftTotalCount"))}</div><div class="card-value">${allGifts.length}</div></div>
      <div class="big-card"><div class="card-label">${escapeHtml(t("giftTotalCoins"))}</div><div class="card-value">${totalCoins}</div></div>
      <div class="big-card"><div class="card-label">${escapeHtml(t("giftUserShare"))}</div><div class="card-value">${fmtTaka(totalUserTaka)}</div></div>
      <div class="big-card highlight"><div class="card-label">${escapeHtml(t("giftOwnerShare"))}</div><div class="card-value">${fmtTaka(totalOwnerTaka)}</div></div>
    </div>

    <div class="panel">
      <div class="grid-2" style="align-items:end;margin-bottom:14px">
        <h3 style="margin:0">${escapeHtml(t("giftLogHeading", { count: filtered.length }))}</h3>
        <input id="gift-search-input" type="search" value="${escapeHtml(giftSearch)}" placeholder="${escapeHtml(t("giftSearchPlaceholder"))}" />
      </div>
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>${escapeHtml(t("giftSender"))}</th>
              <th>${escapeHtml(t("giftReceiver"))}</th>
              <th>${escapeHtml(t("giftName"))}</th>
              <th>${escapeHtml(t("giftCoins"))}</th>
              <th>${escapeHtml(t("giftUserTk"))}</th>
              <th>${escapeHtml(t("giftOwnerTk"))}</th>
              <th>${escapeHtml(t("commonDate"))}</th>
            </tr>
          </thead>
          <tbody>
            ${
              filtered.length === 0
                ? `<tr><td colspan="7" class="muted">${escapeHtml(t("giftNone"))}</td></tr>`
                : filtered
                    .slice(0, 100)
                    .map(
                      (g) => `
                        <tr>
                          <td><strong>${escapeHtml(g.senderName || g.senderId)}</strong></td>
                          <td><strong>${escapeHtml(g.receiverName || g.receiverId)}</strong></td>
                          <td><span class="pill pill-purple">${escapeHtml(g.giftName)}</span></td>
                          <td>${escapeHtml(g.coinCost || 0)}</td>
                          <td>${fmtTaka(g.receiverTaka || 0)}</td>
                          <td><strong>${fmtTaka(g.ownerTaka || 0)}</strong></td>
                          <td>${fmtDate(g.createdAt)}</td>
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

  const searchInput = document.getElementById("gift-search-input");
  searchInput.oninput = (e) => {
    giftSearch = e.target.value;
    renderGifts(container, ctx);
    const next = document.getElementById("gift-search-input");
    if (next) {
      next.focus();
      next.setSelectionRange(giftSearch.length, giftSearch.length);
    }
  };
}
