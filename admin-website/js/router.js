import { renderDashboard } from "./pages/dashboard.js";
import { renderVerifications } from "./pages/verifications.js";
import { renderReports } from "./pages/reports.js";
import { renderUsers } from "./pages/users.js";
import { renderWithdraws } from "./pages/withdraws.js";
import { renderPayments } from "./pages/payments.js";
import { renderLiveUsers } from "./pages/live.js";
import { renderMoneyReport } from "./pages/money.js";
import { renderNotice } from "./pages/notice.js";
import { renderPrices } from "./pages/prices.js";
import { renderTopTalkers } from "./pages/toptalkers.js";
import { renderPaymentSettings } from "./pages/payment-settings.js";
import { renderAppStatus } from "./pages/app-status.js";
import { renderAdminSettings } from "./pages/admin-settings.js";

/**
 * Modular Page Registry.
 * To add more pages later, create js/pages/<name>.js and append an entry here.
 */
export const PAGES = [
  {
    id: "dashboard",
    title: "Dashboard",
    subtitle: "Overview & quick actions",
    mainAdminOnly: false,
    render: renderDashboard
  },
  {
    id: "verifications",
    title: "Verification Requests",
    subtitle: "NID, Birth Cert & Live Selfie review",
    mainAdminOnly: false,
    render: renderVerifications
  },
  {
    id: "reports",
    title: "Report List",
    subtitle: "Reported excerpts & safety actions",
    mainAdminOnly: false,
    render: renderReports
  },
  {
    id: "users",
    title: "User List",
    subtitle: "Search users, history & ban control",
    mainAdminOnly: false,
    render: renderUsers
  },
  {
    id: "withdraws",
    title: "Withdraw Requests",
    subtitle: "Approve, Money Sent or Reject payouts",
    mainAdminOnly: true,
    render: renderWithdraws
  },
  {
    id: "payments",
    title: "Coin / Subscribe Requests",
    subtitle: "Check Personal TrxID & activate packs",
    mainAdminOnly: true,
    render: renderPayments
  },
  {
    id: "live",
    title: "Live Users",
    subtitle: "Online count & member status",
    mainAdminOnly: false,
    render: renderLiveUsers
  },
  {
    id: "money",
    title: "Money Report",
    subtitle: "Coins, Subscribe & 40/60 Gift split",
    mainAdminOnly: true,
    render: renderMoneyReport
  },
  {
    id: "notice",
    title: "Notice / Banner",
    subtitle: "Update in-app notice banner",
    mainAdminOnly: false,
    render: renderNotice
  },
  {
    id: "prices",
    title: "Price Change",
    subtitle: "Edit Coin & Subscribe prices",
    mainAdminOnly: false,
    render: renderPrices
  },
  {
    id: "toptalkers",
    title: "Top Talker List",
    subtitle: "10% Discount eligibility toggle",
    mainAdminOnly: false,
    render: renderTopTalkers
  },
  {
    id: "payment-settings",
    title: "Payment Settings",
    subtitle: "Payment methods, Visa/Mastercard & fees",
    mainAdminOnly: true,
    render: renderPaymentSettings
  },
  {
    id: "app-status",
    title: "App ON / OFF",
    subtitle: "Maintenance toggle & message",
    mainAdminOnly: false,
    render: renderAppStatus
  },
  {
    id: "admin-settings",
    title: "Admin Settings",
    subtitle: "Phone OTP, Password, Devices & Mods",
    mainAdminOnly: true,
    render: renderAdminSettings
  }
];

export function getAccessiblePages(isMainAdmin) {
  return PAGES.filter((p) => !p.mainAdminOnly || isMainAdmin);
}
