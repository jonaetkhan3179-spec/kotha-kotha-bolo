import {
  auth,
  db,
  onAuthStateChanged,
  collection,
  doc,
  setDoc,
  serverTimestamp,
  onSnapshot
} from "./firebase-init.js";
import { renderAuthGate, logoutAdminSession, isDeviceTrusted, getOrCreateDeviceId } from "./auth-otp.js";
import { getAccessiblePages } from "./router.js";

const authGateEl = document.getElementById("auth-gate");
const adminShellEl = document.getElementById("admin-shell");
const sidebarEl = document.getElementById("sidebar");
const sidebarNavEl = document.getElementById("sidebar-nav");
const pageTitleEl = document.getElementById("page-title");
const pageContentEl = document.getElementById("page-content");
const rolePillEl = document.getElementById("role-pill");
const adminEmailEl = document.getElementById("admin-email-label");
const logoutBtn = document.getElementById("logout-btn");
const mobileMenuBtn = document.getElementById("mobile-menu-btn");

const state = {
  firebaseUser: null,
  adminDoc: null,
  isMainAdmin: false,
  currentPageId: "dashboard",
  data: {
    users: [],
    publicProfiles: [],
    verifications: [],
    reports: [],
    withdraws: [],
    paymentRequests: [],
    transactions: [],
    giftTransactions: [],
    admins: [],
    appConfig: {
      maintenanceMode: false,
      maintenanceMessage: "",
      noticeBanner: "",
      adminPanelUrl: "https://jonaetkhan3179-spec.github.io/kotha-kotha-bolo/admin-website/",
      coinPackagePrices: [80, 100, 200, 350, 500, 1000],
      subscribePackagePrices: [500, 1000, 2000, 3000],
      topTalkerUids: []
    }
  }
};

let unsubscribers = [];

function clearListeners() {
  unsubscribers.forEach((u) => {
    try {
      u();
    } catch (_) {}
  });
  unsubscribers = [];
}

function renderSidebar() {
  const pages = getAccessiblePages(state.isMainAdmin);
  sidebarNavEl.innerHTML = pages
    .map(
      (p) => `
      <button class="nav-btn ${p.id === state.currentPageId ? "active" : ""}" data-page="${p.id}">
        <span>${p.title}</span>
      </button>
    `
    )
    .join("");

  sidebarNavEl.querySelectorAll(".nav-btn").forEach((btn) => {
    btn.onclick = () => {
      navigateTo(btn.dataset.page);
      sidebarEl.classList.remove("open");
    };
  });
}

export function navigateTo(pageId) {
  const pages = getAccessiblePages(state.isMainAdmin);
  const found = pages.find((p) => p.id === pageId) || pages[0];
  state.currentPageId = found.id;
  if (window.location.hash !== `#${found.id}`) {
    window.location.hash = `#${found.id}`;
  }
  pageTitleEl.textContent = found.title;
  renderSidebar();
  renderCurrentPage();
}

function renderCurrentPage() {
  if (!state.firebaseUser || !state.adminDoc) return;
  const pages = getAccessiblePages(state.isMainAdmin);
  const page = pages.find((p) => p.id === state.currentPageId) || pages[0];
  page.render(pageContentEl, {
    state,
    data: state.data,
    isMainAdmin: state.isMainAdmin,
    firebaseUser: state.firebaseUser,
    adminDoc: state.adminDoc,
    navigateTo
  });
}

function startLiveFirestoreSync() {
  clearListeners();

  const attachCol = (colName, targetKey) => {
    const unsub = onSnapshot(collection(db, colName), (snap) => {
      state.data[targetKey] = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      renderCurrentPage();
    });
    unsubscribers.push(unsub);
  };

  attachCol("users", "users");
  attachCol("public_profiles", "publicProfiles");
  attachCol("verifications", "verifications");
  attachCol("reports", "reports");

  unsubscribers.push(
    onSnapshot(doc(db, "app_config", "global"), (snap) => {
      if (snap.exists()) {
        state.data.appConfig = { id: snap.id, ...snap.data() };
        const curUrl = (state.data.appConfig.adminPanelUrl || "").trim();
        if (
          state.isMainAdmin &&
          (!curUrl || curUrl.includes("gen-lang-client-0470171997.web.app"))
        ) {
          setDoc(
            doc(db, "app_config", "global"),
            {
              maintenanceMode: Boolean(state.data.appConfig.maintenanceMode),
              adminPanelUrl: "https://jonaetkhan3179-spec.github.io/kotha-kotha-bolo/admin-website/",
              updatedAt: serverTimestamp()
            },
            { merge: true }
          ).catch(() => {});
        }
        renderCurrentPage();
      }
    })
  );

  unsubscribers.push(
    onSnapshot(doc(db, "admins", state.firebaseUser.uid), (snap) => {
      if (snap.exists()) {
        state.adminDoc = { id: snap.id, ...snap.data() };
        state.isMainAdmin = state.adminDoc.role === "MAIN_ADMIN";
        renderCurrentPage();
      }
    })
  );

  // Main-Admin-only financial & moderator management collections
  if (state.isMainAdmin) {
    attachCol("withdraw_requests", "withdraws");
    attachCol("payment_requests", "paymentRequests");
    attachCol("transactions", "transactions");
    attachCol("gift_transactions", "giftTransactions");
    attachCol("admins", "admins");
  }
}

function enterDashboard({ firebaseUser, adminDoc }) {
  state.firebaseUser = firebaseUser;
  state.adminDoc = adminDoc;
  state.isMainAdmin = adminDoc.role === "MAIN_ADMIN";

  authGateEl.classList.add("hidden");
  adminShellEl.classList.remove("hidden");

  rolePillEl.textContent = state.isMainAdmin ? "MAIN ADMIN" : "MODERATOR";
  adminEmailEl.textContent = firebaseUser.email || "";

  const hashPage = window.location.hash.replace(/^#/, "");
  const accessible = getAccessiblePages(state.isMainAdmin);
  state.currentPageId = accessible.some((p) => p.id === hashPage) ? hashPage : "dashboard";

  startLiveFirestoreSync();
  navigateTo(state.currentPageId);
}

mobileMenuBtn.onclick = () => {
  sidebarEl.classList.toggle("open");
};

logoutBtn.onclick = async () => {
  clearListeners();
  await logoutAdminSession(state.firebaseUser?.uid);
  state.firebaseUser = null;
  state.adminDoc = null;
  adminShellEl.classList.add("hidden");
  authGateEl.classList.remove("hidden");
  authGate.start(null);
};

window.addEventListener("hashchange", () => {
  if (!state.firebaseUser) return;
  const pageId = window.location.hash.replace(/^#/, "");
  if (pageId && pageId !== state.currentPageId) {
    navigateTo(pageId);
  }
});

const authGate = renderAuthGate({
  onAuthenticated: enterDashboard
});

onAuthStateChanged(auth, async (user) => {
  if (!user) {
    clearListeners();
    state.firebaseUser = null;
    state.adminDoc = null;
    adminShellEl.classList.add("hidden");
    authGateEl.classList.remove("hidden");
    authGate.start(null);
    return;
  }
  // If same browser tab already verified password + OTP in this session and device is still trusted
  if (sessionStorage.getItem("baatkiya_admin_session_ok") === user.uid) {
    try {
      const snap = await import("./firebase-init.js").then((m) => m.getDoc(m.doc(db, "admins", user.uid)));
      if (snap.exists() && isDeviceTrusted(snap.data(), getOrCreateDeviceId())) {
        enterDashboard({ firebaseUser: user, adminDoc: { id: snap.id, ...snap.data() } });
        return;
      }
    } catch (_) {}
  }
  adminShellEl.classList.add("hidden");
  authGateEl.classList.remove("hidden");
  authGate.start(user);
});
