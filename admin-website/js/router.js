import { t } from "./i18n.js";
import { renderDashboard } from "./pages/dashboard.js";
import { renderVerifications } from "./pages/verifications.js";
import { renderReports } from "./pages/reports.js";
import { renderUsers } from "./pages/users.js";
import { renderWithdraws } from "./pages/withdraws.js";
import { renderPayments } from "./pages/payments.js";
import { renderGifts } from "./pages/gifts.js";
import { renderLiveUsers } from "./pages/live.js";
import { renderMoneyReport } from "./pages/money.js";
import { renderNotice } from "./pages/notice.js";
import { renderPrices } from "./pages/prices.js";
import { renderTopTalkers } from "./pages/toptalkers.js";
import { renderPaymentSettings } from "./pages/payment-settings.js";
import { renderAppStatus } from "./pages/app-status.js";
import { renderAppUpdates } from "./pages/app-updates.js";
import { renderAdminSettings } from "./pages/admin-settings.js";

/**
 * Modular Page Registry with bilingual titles and separate Coin, Subscribe & Gift views.
 */
export const PAGES = [
  {
    id: "dashboard",
    title: () => t("page_dashboard_title"),
    subtitle: () => t("page_dashboard_sub"),
    mainAdminOnly: false,
    render: renderDashboard
  },
  {
    id: "verifications",
    title: () => t("page_verifications_title"),
    subtitle: () => t("page_verifications_sub"),
    mainAdminOnly: false,
    render: renderVerifications
  },
  {
    id: "reports",
    title: () => t("page_reports_title"),
    subtitle: () => t("page_reports_sub"),
    mainAdminOnly: false,
    render: renderReports
  },
  {
    id: "users",
    title: () => t("page_users_title"),
    subtitle: () => t("page_users_sub"),
    mainAdminOnly: false,
    render: renderUsers
  },
  {
    id: "coin-requests",
    title: () => t("page_coinRequests_title"),
    subtitle: () => t("page_coinRequests_sub"),
    mainAdminOnly: true,
    render: (container, ctx) => renderPayments(container, ctx, "COIN")
  },
  {
    id: "subscribe-requests",
    title: () => t("page_subscribeRequests_title"),
    subtitle: () => t("page_subscribeRequests_sub"),
    mainAdminOnly: true,
    render: (container, ctx) => renderPayments(container, ctx, "SUBSCRIBE")
  },
  {
    id: "withdraws",
    title: () => t("page_withdraws_title"),
    subtitle: () => t("page_withdraws_sub"),
    mainAdminOnly: true,
    render: renderWithdraws
  },
  {
    id: "gifts",
    title: () => t("page_gifts_title"),
    subtitle: () => t("page_gifts_sub"),
    mainAdminOnly: true,
    render: renderGifts
  },
  {
    id: "money",
    title: () => t("page_money_title"),
    subtitle: () => t("page_money_sub"),
    mainAdminOnly: true,
    render: renderMoneyReport
  },
  {
    id: "live",
    title: () => t("page_live_title"),
    subtitle: () => t("page_live_sub"),
    mainAdminOnly: false,
    render: renderLiveUsers
  },
  {
    id: "notice",
    title: () => t("page_notice_title"),
    subtitle: () => t("page_notice_sub"),
    mainAdminOnly: false,
    render: renderNotice
  },
  {
    id: "prices",
    title: () => t("page_prices_title"),
    subtitle: () => t("page_prices_sub"),
    mainAdminOnly: false,
    render: renderPrices
  },
  {
    id: "toptalkers",
    title: () => t("page_toptalkers_title"),
    subtitle: () => t("page_toptalkers_sub"),
    mainAdminOnly: false,
    render: renderTopTalkers
  },
  {
    id: "payment-settings",
    title: () => t("page_paymentSettings_title"),
    subtitle: () => t("page_paymentSettings_sub"),
    mainAdminOnly: true,
    render: renderPaymentSettings
  },
  {
    id: "app-status",
    title: () => t("page_appStatus_title"),
    subtitle: () => t("page_appStatus_sub"),
    mainAdminOnly: false,
    render: renderAppStatus
  },
  {
    id: "app-updates",
    title: () => t("page_appUpdates_title"),
    subtitle: () => t("page_appUpdates_sub"),
    mainAdminOnly: false,
    render: renderAppUpdates
  },
  {
    id: "admin-settings",
    title: () => t("page_adminSettings_title"),
    subtitle: () => t("page_adminSettings_sub"),
    mainAdminOnly: true,
    render: renderAdminSettings
  }
];

export function resolvePageTitle(page) {
  return typeof page.title === "function" ? page.title() : page.title;
}

export function resolvePageSubtitle(page) {
  return typeof page.subtitle === "function" ? page.subtitle() : page.subtitle;
}

export function getAccessiblePages(isMainAdmin) {
  return PAGES.filter((p) => !p.mainAdminOnly || isMainAdmin);
}
