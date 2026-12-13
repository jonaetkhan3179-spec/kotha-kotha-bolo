import { escapeHtml, fmtTaka, fmtDate, isToday } from "../firebase-init.js";

export function renderMoneyReport(container, ctx) {
  if (!ctx.isMainAdmin) {
    container.innerHTML = `<div class="alert alert-error">Main Admin only. Moderators cannot view Money Report.</div>`;
    return;
  }

  const txs = ctx.data.transactions || [];
  const gifts = ctx.data.giftTransactions || [];
  const withdraws = ctx.data.withdraws || [];

  const coinSales = txs.filter((t) => t.kind === "COIN").reduce((s, t) => s + Number(t.amountTaka || 0), 0);
  const subSales = txs.filter((t) => t.kind === "SUBSCRIBE").reduce((s, t) => s + Number(t.amountTaka || 0), 0);
  const todaySales = txs.filter((t) => isToday(t.createdAt)).reduce((s, t) => s + Number(t.amountTaka || 0), 0);

  const giftReceiver40 = gifts.reduce((s, g) => s + Number(g.receiverTaka || 0), 0);
  const giftOwner60 = gifts.reduce((s, g) => s + Number(g.ownerTaka || 0), 0);
  const sentWithdraws = withdraws
    .filter((w) => w.status === "MONEY_SENT")
    .reduce((s, w) => s + Number(w.netAmountTaka || w.amountTaka || 0), 0);

  container.innerHTML = `
    <div class="cards-6">
      <div class="big-card highlight"><div class="card-label">Total Revenue (Coins + VIP)</div><div class="card-value">${fmtTaka(coinSales + subSales)}</div></div>
      <div class="big-card"><div class="card-label">Today Total Sales</div><div class="card-value">${fmtTaka(todaySales)}</div></div>
      <div class="big-card"><div class="card-label">Coin Package Sales</div><div class="card-value">${fmtTaka(coinSales)}</div></div>
      <div class="big-card"><div class="card-label">Subscribe Package Sales</div><div class="card-value">${fmtTaka(subSales)}</div></div>
      <div class="big-card"><div class="card-label">Gift 40% User Earnings</div><div class="card-value">${fmtTaka(giftReceiver40)}</div></div>
      <div class="big-card highlight"><div class="card-label">Gift 60% Owner Share</div><div class="card-value">${fmtTaka(giftOwner60)}</div><div class="muted small">Paid Withdraws: ${fmtTaka(sentWithdraws)}</div></div>
    </div>

    <div class="panel">
      <h3>Recent Revenue Transactions (${txs.length})</h3>
      <div class="table-wrap">
        <table>
          <thead><tr><th>User</th><th>Type</th><th>Package</th><th>Amount</th><th>Method</th><th>Channel</th><th>Date</th></tr></thead>
          <tbody>
            ${txs
              .slice(0, 30)
              .map(
                (t) => `
              <tr>
                <td>${escapeHtml(t.userName || t.userId)}</td>
                <td><span class="pill pill-purple">${escapeHtml(t.kind)}</span></td>
                <td>${escapeHtml(t.packageName)}</td>
                <td><strong>${fmtTaka(t.amountTaka)}</strong></td>
                <td>${escapeHtml(t.paymentMethod)}</td>
                <td>${escapeHtml(t.paymentChannel || "-")}</td>
                <td>${fmtDate(t.createdAt)}</td>
              </tr>
            `
              )
              .join("")}
          </tbody>
        </table>
      </div>
    </div>
  `;
}
