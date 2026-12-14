import { initializeApp } from "https://www.gstatic.com/firebasejs/11.1.0/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signOut,
  onAuthStateChanged
} from "https://www.gstatic.com/firebasejs/11.1.0/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  addDoc,
  deleteDoc,
  query,
  where,
  orderBy,
  limit,
  onSnapshot,
  serverTimestamp,
  increment,
  writeBatch
} from "https://www.gstatic.com/firebasejs/11.1.0/firebase-firestore.js";
import {
  getStorage,
  ref as storageRef,
  deleteObject
} from "https://www.gstatic.com/firebasejs/11.1.0/firebase-storage.js";

export const MAIN_ADMIN_EMAIL = "jonaetkhan3179@gmail.com";
export const FIRESTORE_DATABASE_ID = "ai-studio-android-kothakot-af970815-54ec-4dc3-90e8-273b9aa57afc";

// Matches app/google-services.json project gen-lang-client-0470171997
// Note: Firebase web client API key is a public project identifier protected by Firestore Security Rules.
const firebaseConfig = {
  apiKey: "AIzaSyAnFjpmBHtfc1i5kKa-pEOBirpPdoZhiZg",
  authDomain: "gen-lang-client-0470171997.firebaseapp.com",
  projectId: "gen-lang-client-0470171997",
  storageBucket: "gen-lang-client-0470171997.firebasestorage.app",
  messagingSenderId: "438473925850",
  appId: "1:438473925850:web:baatkiyaadmin"
};

export const app = initializeApp(firebaseConfig);
export const auth = getAuth(app);
export const db = getFirestore(app, FIRESTORE_DATABASE_ID);
export const storage = getStorage(app);
export const googleProvider = new GoogleAuthProvider();
googleProvider.setCustomParameters({ prompt: "select_account" });

export {
  signInWithPopup,
  signOut,
  onAuthStateChanged,
  collection,
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  addDoc,
  deleteDoc,
  query,
  where,
  orderBy,
  limit,
  onSnapshot,
  serverTimestamp,
  increment,
  writeBatch,
  storageRef,
  deleteObject
};

export function escapeHtml(str) {
  return String(str ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

export function fmtTaka(val) {
  const num = Number(val || 0);
  return `${num.toLocaleString("en-US")} Tk`;
}

export function fmtDate(ts) {
  if (!ts) return "-";
  const date = typeof ts.toDate === "function" ? ts.toDate() : new Date(Number(ts));
  if (Number.isNaN(date.getTime())) return "-";
  return date.toLocaleString();
}

export function isToday(ts) {
  if (!ts) return false;
  const date = typeof ts.toDate === "function" ? ts.toDate() : new Date(Number(ts));
  const now = new Date();
  return (
    date.getFullYear() === now.getFullYear() &&
    date.getMonth() === now.getMonth() &&
    date.getDate() === now.getDate()
  );
}

export function toast(message) {
  const root = document.getElementById("toast-root");
  if (!root) return;
  const el = document.createElement("div");
  el.className = "toast";
  el.textContent = message;
  root.appendChild(el);
  setTimeout(() => el.remove(), 3500);
}

export function openModal(html, onBind) {
  const root = document.getElementById("modal-root");
  if (!root) return;
  root.innerHTML = `<div class="modal-box">${html}</div>`;
  root.classList.remove("hidden");
  root.onclick = (e) => {
    if (e.target === root) closeModal();
  };
  if (onBind) onBind(root);
}

export function closeModal() {
  const root = document.getElementById("modal-root");
  if (!root) return;
  root.classList.add("hidden");
  root.innerHTML = "";
}
