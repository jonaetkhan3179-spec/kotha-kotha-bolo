import { escapeHtml, fmtTaka, fmtDate, isToday } from "../firebase-init.js";
import { t } from "../i18n.js";

export function renderMoneyReport(container, ctx) {
  if (!ctx.isMainAdmin) {
    container.innerHTML = `<div class="alert alert-error">${escapeHtml(t("mainAdminOnly"))}</div>`;
    return;
  }

  const txs = ctx.data.transactions || [];
  const gifts = ctx.data.giftTransactions || [];
  const withdraws = ctx.data.withdraws || [];

  const coinSales = txs.filter((tx) => tx.kind === "COIN").reduce((s, tx) => s + Number(tx.amountTaka || 0), 0);
  const subSales = txs.filter((tx) => tx.kind === "SUBSCRIBE").reduce((s, tx) => s + Number(tx.amountTaka || 0), 0);
  const todaySales = txs.filter((tx) => isToday(tx.createdAt)).reduce((s, tx) => s + Number(tx.amountTaka || 0), 0);

  const giftReceiver40 = gifts.reduce((s, g) => s + Number(g.receiverTaka || 0), 0);
  const giftOwner60 = gifts.reduce((s, g) => s + Number(g.ownerTaka || 0), 0);
  const sentWithdraws = withdraws
    .filter((w) => w.status === "MONEY_SENT")
    .reduce((s, w) => s + Number(w.netAmountTaka || w.amountTaka || 0), 0);

  container.innerHTML = `
    <div class="cards-6">
      <div class="big-card highlight"><div class="card-label">${escapeHtml(t("moneyTotalRev"))}</div><div class="card-value">${fmtTaka(coinSales + subSales)}</div></div>
      <div class="big-card"><div class="card-label">${escapeHtml(t("moneyTodaySales"))}</div><div class="card-value">${fmtTaka(todaySales)}</div></div>
      <div class="big-card"><div class="card-label">${escapeHtml(t("moneyCoinSales"))}</div><div class="card-value">${fmtTaka(coinSales)}</div></div>
      <div class="big-card"><div class="card-label">${escapeHtml(t("moneySubSales"))}</div><div class="card-value">${fmtTaka(subSales)}</div></div>
      <div class="big-card"><div class="card-label">${escapeHtml(t("moneyGift40"))}</div><div class="card-value">${fmtTaka(giftReceiver40)}</div></div>
      <div class="big-card highlight"><div class="card-label">${escapeHtml(t("moneyGift60"))}</div><div class="card-value">${fmtTaka(giftOwner60)}</div><div class="muted small">${escapeHtml(t("moneyPaidWithdraws", { amt: fmtTaka(sentWithdraws) }))}</div></div>
    </div>

    <div class="panel">
      <h3>${escapeHtml(t("moneyRecentTx", { count: txs.length }))}</h3>
      <div class="table-wrap">
        <table>
          <thead><tr><th>${escapeHtml(t("commonUser"))}</th><th>${escapeHtml(t("verDocType"))}</th><th>${escapeHtml(t("commonPackage"))}</th><th>${escapeHtml(t("commonAmount"))}</th><th>${escapeHtml(t("commonMethod"))}</th><th>${escapeHtml(t("moneyChannel"))}</th><th>${escapeHtml(t("commonDate"))}</th></tr></thead>
          <tbody>
            ${txs
              .slice(0, 30)
              .map(
                (tx) => `
              <tr>
                <td>${escapeHtml(tx.userName || tx.userId)}</td>
                <td><span class="pill pill-purple">${escapeHtml(tx.kind)}</span></td>
                <td>${escapeHtml(tx.packageName)}</td>
                <td><strong>${fmtTaka(tx.amountTaka)}</strong></td>
                <td>${escapeHtml(tx.paymentMethod)}</td>
                <td>${escapeHtml(tx.paymentChannel || "-")}</td>
                <td>${fmtDate(tx.createdAt)}</td>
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
