import { escapeHtml, fmtTaka, isToday } from "../firebase-init.js";
import { t } from "../i18n.js";
import { getAccessiblePages, resolvePageTitle, resolvePageSubtitle } from "../router.js";

export function renderDashboard(container, ctx) {
  const { data, isMainAdmin, navigateTo } = ctx;
  const users = data.users || [];
  const paymentReqs = data.paymentRequests || [];
  const withdraws = data.withdraws || [];

  const todayNewUsers = users.filter((u) => isToday(u.createdAt)).length;
  const totalUsers = users.length;

  const todayCoinSale = paymentReqs
    .filter((r) => r.kind === "COIN" && r.status === "APPROVED" && isToday(r.updatedAt || r.createdAt))
    .reduce((sum, r) => sum + Number(r.amountTaka || 0), 0);

  const todaySubSale = paymentReqs
    .filter((r) => r.kind === "SUBSCRIBE" && r.status === "APPROVED" && isToday(r.updatedAt || r.createdAt))
    .reduce((sum, r) => sum + Number(r.amountTaka || 0), 0);

  const pendingWithdraws = withdraws.filter((w) => w.status === "PENDING").length;

  const availBalance = users.reduce((sum, u) => sum + Number(u.withdrawBalanceTaka || 0), 0);
  const lockedBalance = users.reduce((sum, u) => sum + Number(u.lockedWithdrawBalanceTaka || 0), 0);
  const totalBalance = availBalance + lockedBalance;

  const cards = [
    { label: t("dashTodayNewUsers"), value: todayNewUsers, highlight: true },
    { label: t("dashTotalUsers"), value: totalUsers },
    { label: t("dashTodayCoinSale"), value: isMainAdmin ? fmtTaka(todayCoinSale) : t("mainAdminOnly") },
    { label: t("dashTodaySubSale"), value: isMainAdmin ? fmtTaka(todaySubSale) : t("mainAdminOnly") },
    { label: t("dashPendingWithdraws"), value: isMainAdmin ? pendingWithdraws : t("mainAdminOnly") },
    {
      label: t("dashTotalBalance"),
      value: fmtTaka(totalBalance),
      sub: t("dashLockedSub", { avail: fmtTaka(availBalance), locked: fmtTaka(lockedBalance) }),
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
      <h3>${escapeHtml(t("dashModulesTitle"))}</h3>
      <div class="quick-grid">
        ${navButtons
          .map(
            (p) => `
            <button class="quick-tile" data-nav="${escapeHtml(p.id)}">
              <span>${escapeHtml(resolvePageTitle(p))}</span>
              <span class="sub">${escapeHtml(resolvePageSubtitle(p))}</span>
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
