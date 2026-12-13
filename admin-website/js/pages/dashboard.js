import { escapeHtml, fmtTaka, isToday } from "../firebase-init.js";
import { getAccessiblePages } from "../router.js";

export function renderDashboard(container, ctx) {
  const { data, isMainAdmin, navigateTo } = ctx;
  const users = data.users || [];
  const txs = data.transactions || [];
  const withdraws = data.withdraws || [];

  const todayNewUsers = users.filter((u) => isToday(u.createdAt)).length;
  const totalUsers = users.length;

  const todayCoinSale = txs
    .filter((t) => t.kind === "COIN" && isToday(t.createdAt))
    .reduce((sum, t) => sum + Number(t.amountTaka || 0), 0);

  const todaySubSale = txs
    .filter((t) => t.kind === "SUBSCRIBE" && isToday(t.createdAt))
    .reduce((sum, t) => sum + Number(t.amountTaka || 0), 0);

  const pendingWithdraws = withdraws.filter((w) => w.status === "PENDING").length;

  const totalUserBalance = users.reduce(
    (sum, u) => sum + Number(u.withdrawBalanceTaka || 0) + Number(u.lockedWithdrawBalanceTaka || 0),
    0
  );
  const totalRevenue = txs.reduce((sum, t) => sum + Number(t.amountTaka || 0), 0);

  const cards = [
    { label: "Today New Users", value: todayNewUsers, highlight: true },
    { label: "Total Users", value: totalUsers },
    { label: "Today Coin Sale Amount", value: isMainAdmin ? fmtTaka(todayCoinSale) : "Main Admin Only" },
    { label: "Today Subscribe Sale Amount", value: isMainAdmin ? fmtTaka(todaySubSale) : "Main Admin Only" },
    { label: "Pending Withdraw Requests", value: isMainAdmin ? pendingWithdraws : "Main Admin Only" },
    {
      label: "Total Balance",
      value: isMainAdmin ? fmtTaka(totalRevenue) : fmtTaka(totalUserBalance),
      sub: isMainAdmin ? `User wallets: ${fmtTaka(totalUserBalance)}` : "",
      highlight: true
    }
  ];

  const navButtons = getAccessiblePages(isMainAdmin).filter((p) => p.id !== "dashboard");

  container.innerHTML = `
    <div class="cards-6">
      ${cards
        .map(
          (c) => `
          <div class="big-card ${c.highlight ? "highlight" : ""}">
            <div class="card-label">${escapeHtml(c.label)}</div>
            <div class="card-value">${escapeHtml(c.value)}</div>
            ${c.sub ? `<div class="muted small" style="margin-top:4px">${escapeHtml(c.sub)}</div>` : ""}
          </div>
        `
        )
        .join("")}
    </div>

    <div class="panel">
      <h3>Management Modules</h3>
      <div class="quick-grid">
        ${navButtons
          .map(
            (p) => `
            <button class="quick-tile" data-nav="${escapeHtml(p.id)}">
              <span>${escapeHtml(p.title)}</span>
              <span class="sub">${escapeHtml(p.subtitle)}</span>
            </button>
          `
          )
          .join("")}
      </div>
    </div>
  `;

  container.querySelectorAll(".quick-tile").forEach((btn) => {
    btn.onclick = () => navigateTo(btn.dataset.nav);
  });
}
