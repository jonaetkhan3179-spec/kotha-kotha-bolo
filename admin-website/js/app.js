import {
  auth,
  db,
  onAuthStateChanged,
  collection,
  doc,
  setDoc,
  writeBatch,
  serverTimestamp,
  onSnapshot,
  toast
} from "./firebase-init.js";
import { t, getLang, setLang } from "./i18n.js";
import { renderAuthGate, logoutAdminSession, isDeviceTrusted, getOrCreateDeviceId } from "./auth-otp.js";
import { getAccessiblePages, resolvePageTitle } from "./router.js";
import { parseGitHubReleasePayload } from "./pages/app-updates.js";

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
const dbStatusChipEl = document.getElementById("db-status-chip");
const langToggleBtn = document.getElementById("lang-toggle-btn");
const authLangToggleBtn = document.getElementById("auth-lang-toggle-btn");

setLang(getLang());

const state = {
  firebaseUser: null,
  adminDoc: null,
  isMainAdmin: false,
  currentPageId: "dashboard",
  syncStatus: "syncing", // "live" | "syncing" | "error"
  syncErrorMsg: "",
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
let mainAdminListenersAttached = false;
let releaseAutoSyncedThisSession = false;

function clearListeners() {
  unsubscribers.forEach((u) => {
    try {
      u();
    } catch (_) {}
  });
  unsubscribers = [];
  mainAdminListenersAttached = false;
}

function updateSyncChip(status, errorMsg = "") {
  state.syncStatus = status;
  state.syncErrorMsg = errorMsg;
  if (!dbStatusChipEl) return;
  dbStatusChipEl.classList.remove("warn", "error");
  if (status === "error") {
    dbStatusChipEl.classList.add("error");
    dbStatusChipEl.textContent = t("syncError");
    dbStatusChipEl.title = errorMsg || t("syncError");
  } else if (status === "syncing") {
    dbStatusChipEl.classList.add("warn");
    dbStatusChipEl.textContent = t("syncSyncing");
    dbStatusChipEl.title = "";
  } else {
    dbStatusChipEl.textContent = t("syncLive");
    dbStatusChipEl.title = "";
  }
}

function applyShellTranslations() {
  const authBrandTitle = document.getElementById("auth-brand-title");
  const authBrandPortal = document.getElementById("auth-brand-portal");
  const sidebarBrandTitle = document.getElementById("sidebar-brand-title");
  if (authBrandTitle) authBrandTitle.textContent = t("brandTitle");
  if (authBrandPortal) authBrandPortal.textContent = t("brandPortal");
  if (sidebarBrandTitle) sidebarBrandTitle.textContent = t("adminShort");
  if (langToggleBtn) langToggleBtn.textContent = t("langToggleBtn");
  if (authLangToggleBtn) authLangToggleBtn.textContent = t("langToggleBtn");
  if (logoutBtn) logoutBtn.textContent = t("logoutBtn");
  if (rolePillEl) {
    rolePillEl.textContent = state.isMainAdmin ? t("roleMainAdmin") : t("roleModerator");
  }
  updateSyncChip(state.syncStatus, state.syncErrorMsg);
}

function renderSidebar() {
  const pages = getAccessiblePages(state.isMainAdmin);
  sidebarNavEl.innerHTML = pages
    .map(
      (p) => `
      <button class="nav-btn ${p.id === state.currentPageId ? "active" : ""}" data-page="${p.id}">
        <span>${resolvePageTitle(p)}</span>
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

function normalizePageId(pageId) {
  if (pageId === "payments") return "coin-requests";
  return pageId;
}

export function navigateTo(pageId) {
  const normalized = normalizePageId(pageId);
  const pages = getAccessiblePages(state.isMainAdmin);
  const found = pages.find((p) => p.id === normalized) || pages[0];
  state.currentPageId = found.id;
  if (window.location.hash !== `#${found.id}`) {
    window.location.hash = `#${found.id}`;
  }
  pageTitleEl.textContent = resolvePageTitle(found);
  renderSidebar();
  renderCurrentPage();
}

/**
 * Preserves in-progress typed text, drafts, and focus across live Firestore snapshot updates.
 */
function preserveDraftsAndFocus(container, renderFn) {
  const activeEl = document.activeElement;
  let activeInfo = null;
  const savedDrafts = [];

  if (container && activeEl && container.contains(activeEl)) {
    const verCard = activeEl.closest?.("[data-ver-id]");
    const payCard = activeEl.closest?.("[data-pay-id]");
    activeInfo = {
      id: activeEl.id || null,
      verId: verCard?.dataset?.verId || null,
      payId: payCard?.dataset?.payId || null,
      className: activeEl.className || null,
      value: "value" in activeEl ? activeEl.value : undefined,
      selStart: typeof activeEl.selectionStart === "number" ? activeEl.selectionStart : null,
      selEnd: typeof activeEl.selectionEnd === "number" ? activeEl.selectionEnd : null
    };
  }

  container.querySelectorAll(".reject-reason-input").forEach((el) => {
    const verId = el.closest("[data-ver-id]")?.dataset?.verId;
    if (verId && el.value) savedDrafts.push({ type: "ver", key: verId, value: el.value });
  });
  container.querySelectorAll(".pay-reject-reason").forEach((el) => {
    const payId = el.closest("[data-pay-id]")?.dataset?.payId;
    if (payId && el.value) savedDrafts.push({ type: "pay", key: payId, value: el.value });
  });
  container.querySelectorAll("input[id], textarea[id], select[id]").forEach((el) => {
    if (el.type === "checkbox") {
      if (el.checked !== el.defaultChecked || el === activeEl) {
        savedDrafts.push({ type: "checkbox", key: el.id, checked: el.checked });
      }
    } else if (el.value !== el.defaultValue || el === activeEl) {
      savedDrafts.push({ type: "id", key: el.id, value: el.value });
    }
  });

  renderFn();

  savedDrafts.forEach((d) => {
    let target = null;
    if (d.type === "ver") {
      target = container.querySelector(`[data-ver-id="${d.key}"] .reject-reason-input`);
    } else if (d.type === "pay") {
      target = container.querySelector(`[data-pay-id="${d.key}"] .pay-reject-reason`);
    } else if (d.type === "checkbox") {
      target = container.querySelector(`#${CSS.escape(d.key)}`);
      if (target && target.type === "checkbox") target.checked = d.checked;
      return;
    } else if (d.type === "id") {
      target = container.querySelector(`#${CSS.escape(d.key)}`);
    }
    if (target && "value" in target) {
      target.value = d.value;
    }
  });

  if (activeInfo) {
    let focusTarget = null;
    if (activeInfo.id) {
      focusTarget = container.querySelector(`#${CSS.escape(activeInfo.id)}`);
    } else if (activeInfo.verId) {
      focusTarget = container.querySelector(`[data-ver-id="${activeInfo.verId}"] .reject-reason-input`);
    } else if (activeInfo.payId) {
      focusTarget = container.querySelector(`[data-pay-id="${activeInfo.payId}"] .pay-reject-reason`);
    }
    if (focusTarget) {
      if (activeInfo.value !== undefined && "value" in focusTarget) {
        focusTarget.value = activeInfo.value;
      }
      focusTarget.focus({ preventScroll: true });
      if (
        activeInfo.selStart !== null &&
        typeof focusTarget.setSelectionRange === "function"
      ) {
        try {
          focusTarget.setSelectionRange(activeInfo.selStart, activeInfo.selEnd ?? activeInfo.selStart);
        } catch (_) {}
      }
    }
  }
}

export function renderCurrentPage() {
  if (!state.firebaseUser || !state.adminDoc) return;
  const pages = getAccessiblePages(state.isMainAdmin);
  const page = pages.find((p) => p.id === state.currentPageId) || pages[0];
  pageTitleEl.textContent = resolvePageTitle(page);
  preserveDraftsAndFocus(pageContentEl, () => {
    pageContentEl.onclick = null;
    page.render(pageContentEl, {
      state,
      data: state.data,
      isMainAdmin: state.isMainAdmin,
      firebaseUser: state.firebaseUser,
      adminDoc: state.adminDoc,
      navigateTo,
      rerender: renderCurrentPage
    });
  });
}

function attachCollectionListener(colName, targetKey) {
  const unsub = onSnapshot(
    collection(db, colName),
    (snap) => {
      state.data[targetKey] = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      updateSyncChip("live");
      renderCurrentPage();
    },
    (err) => {
      console.error(`Firestore sync error on ${colName}:`, err);
      updateSyncChip("error", `${colName}: ${err.message}`);
    }
  );
  unsubscribers.push(unsub);
}

function attachMainAdminListenersIfNeeded() {
  if (!state.isMainAdmin || mainAdminListenersAttached) return;
  mainAdminListenersAttached = true;
  attachCollectionListener("withdraw_requests", "withdraws");
  attachCollectionListener("payment_requests", "paymentRequests");
  attachCollectionListener("transactions", "transactions");
  attachCollectionListener("gift_transactions", "giftTransactions");
  attachCollectionListener("admins", "admins");
}

function startLiveFirestoreSync() {
  clearListeners();
  updateSyncChip("syncing");

  attachCollectionListener("users", "users");
  attachCollectionListener("public_profiles", "publicProfiles");
  attachCollectionListener("verifications", "verifications");
  attachCollectionListener("reports", "reports");

  unsubscribers.push(
    onSnapshot(
      doc(db, "app_config", "global"),
      (snap) => {
        updateSyncChip("live");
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
          if (state.isMainAdmin && !releaseAutoSyncedThisSession) {
            releaseAutoSyncedThisSession = true;
            fetch(`https://api.github.com/repos/jonaetkhan3179-spec/kotha-kotha-bolo/releases/latest?t=${Date.now()}`, {
              headers: { Accept: "application/vnd.github+json" },
              cache: "no-store"
            })
              .then((r) => (r.ok ? r.json() : null))
              .then(async (rel) => {
                if (!rel) return;
                const parsed = parseGitHubReleasePayload(rel);
                const curCode = Number(state.data.appConfig.latestVersionCode || 0);
                if (parsed.versionCode > curCode) {
                  const batch = writeBatch(db);
                  const payload = {
                    maintenanceMode: Boolean(state.data.appConfig.maintenanceMode),
                    latestVersionCode: parsed.versionCode,
                    latestVersionName: parsed.versionName,
                    apkUrl: parsed.apkUrl,
                    apkDownloadUrl: parsed.apkUrl,
                    forceUpdate: false,
                    updateMessage: "New update available",
                    updateNotes: `New update available (v${parsed.versionName})`,
                    updatedAt: serverTimestamp()
                  };
                  batch.set(doc(db, "app_config", "global"), payload, { merge: true });
                  batch.set(
                    doc(db, "app_config", "status"),
                    { ...payload, maintenanceMessage: state.data.appConfig.maintenanceMessage || "" },
                    { merge: true }
                  );
                  await batch.commit();
                  toast(t("appUpdatePublishedToast", { ver: parsed.versionName }));
                }
              })
              .catch(() => {});
          }
          renderCurrentPage();
        }
      },
      (err) => {
        console.error("app_config listener error:", err);
        updateSyncChip("error", err.message);
      }
    )
  );

  unsubscribers.push(
    onSnapshot(
      doc(db, "admins", state.firebaseUser.uid),
      (snap) => {
        if (snap.exists()) {
          const prevMain = state.isMainAdmin;
          state.adminDoc = { id: snap.id, ...snap.data() };
          state.isMainAdmin = state.adminDoc.role === "MAIN_ADMIN";
          applyShellTranslations();
          if (state.isMainAdmin && !prevMain) {
            attachMainAdminListenersIfNeeded();
            renderSidebar();
          }
          renderCurrentPage();
        }
      },
      (err) => {
        console.error("admins/{uid} listener error:", err);
        updateSyncChip("error", err.message);
      }
    )
  );

  attachMainAdminListenersIfNeeded();
}

function enterDashboard({ firebaseUser, adminDoc }) {
  state.firebaseUser = firebaseUser;
  state.adminDoc = adminDoc;
  state.isMainAdmin = adminDoc.role === "MAIN_ADMIN";

  authGateEl.classList.add("hidden");
  adminShellEl.classList.remove("hidden");

  applyShellTranslations();
  adminEmailEl.textContent = firebaseUser.email || "";

  const hashPage = normalizePageId(window.location.hash.replace(/^#/, ""));
  const accessible = getAccessiblePages(state.isMainAdmin);
  state.currentPageId = accessible.some((p) => p.id === hashPage) ? hashPage : "dashboard";

  startLiveFirestoreSync();
  navigateTo(state.currentPageId);
}

function handleToggleLanguage() {
  const next = getLang() === "EN" ? "BN" : "EN";
  setLang(next);
  applyShellTranslations();
  if (state.firebaseUser && state.adminDoc) {
    renderSidebar();
    renderCurrentPage();
  } else {
    authGate.rerender();
  }
}

if (langToggleBtn) langToggleBtn.onclick = handleToggleLanguage;
if (authLangToggleBtn) authLangToggleBtn.onclick = handleToggleLanguage;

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
  applyShellTranslations();
  authGate.start(null);
};

window.addEventListener("hashchange", () => {
  if (!state.firebaseUser) return;
  const pageId = normalizePageId(window.location.hash.replace(/^#/, ""));
  if (pageId && pageId !== state.currentPageId) {
    navigateTo(pageId);
  }
});

applyShellTranslations();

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
    applyShellTranslations();
    authGate.start(null);
    return;
  }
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
  applyShellTranslations();
  authGate.start(user);
});
