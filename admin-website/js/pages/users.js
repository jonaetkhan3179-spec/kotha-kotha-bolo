import {
  db,
  doc,
  getDoc,
  collection,
  writeBatch,
  serverTimestamp,
  escapeHtml,
  fmtTaka,
  fmtDate,
  openModal,
  closeModal,
  toast
} from "../firebase-init.js";
import { t } from "../i18n.js";
import { openImageLightbox } from "../lightbox.js";

let searchQuery = "";

function resolveUserVerState(u) {
  const statusUpper = String(u?.verificationStatus || "").trim().toUpperCase();
  const isVerified = Boolean(
    u?.verified || u?.isVerified || statusUpper === "APPROVED" || statusUpper === "VERIFIED"
  );
  const displayStatus = isVerified ? "VERIFIED" : (statusUpper || "NONE");
  return { isVerified, statusUpper, displayStatus };
}

export function renderUsers(container, ctx) {
  const { data } = ctx;
  const users = data.users || [];

  const filtered = users.filter((u) => {
    if (!searchQuery.trim()) return true;
    const q = searchQuery.trim().toLowerCase();
    return (
      (u.displayName || "").toLowerCase().includes(q) ||
      (u.phoneNumber || "").toLowerCase().includes(q) ||
      (u.email || "").toLowerCase().includes(q)
    );
  });

  container.innerHTML = `
    <div class="panel">
      <div class="grid-2" style="align-items:end;margin-bottom:14px">
        <div class="field" style="margin-bottom:0">
          <label for="user-search-input">${escapeHtml(t("usersSearchLabel"))}</label>
          <input id="user-search-input" type="search" value="${escapeHtml(searchQuery)}" placeholder="${escapeHtml(t("usersSearchPlaceholder"))}" />
        </div>
        <div class="muted small" style="text-align:right">${escapeHtml(t("usersCountLabel", { shown: filtered.length, total: users.length }))}</div>
      </div>

      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>${escapeHtml(t("commonUser"))}</th>
              <th>${escapeHtml(t("verPhone"))}</th>
              <th>${escapeHtml(t("usersCountry"))}</th>
              <th>${escapeHtml(t("commonVerified"))}</th>
              <th>${escapeHtml(t("commonStatus"))}</th>
              <th>${escapeHtml(t("commonAction"))}</th>
            </tr>
          </thead>
          <tbody id="users-table-body">
            ${
              filtered.length === 0
                ? `<tr><td colspan="6" class="muted">${escapeHtml(t("topNone"))}</td></tr>`
                : filtered
                    .map((u) => {
                      const uid = u.userId || u.id || "";
                      const { isVerified, statusUpper, displayStatus } = resolveUserVerState(u);
                      const isBanned = Number(u.banLevel || 0) >= 3 || Number(u.bannedUntilMs || 0) > Date.now();
                      const verPillClass = isVerified
                        ? "pill-ok"
                        : statusUpper === "REJECTED"
                          ? "pill-danger"
                          : "pill-warn";
                      const verLabel = isVerified
                        ? `VERIFIED ✓`
                        : statusUpper === "NONE" || !statusUpper
                          ? t("commonNotVerified")
                          : displayStatus;
                      return `
                        <tr class="clickable-row" data-uid="${escapeHtml(uid)}">
                          <td>
                            <div style="display:flex;align-items:center;gap:10px">
                              <img class="avatar-sm" src="${escapeHtml(u.avatarUrl || "")}" onerror="this.style.display='none'" alt="Photo" />
                              <div>
                                <strong>${escapeHtml(u.displayName || "User")}</strong>
                                <div class="muted small">${escapeHtml(u.gender || "-")} • ${escapeHtml(t("verAge"))} ${escapeHtml(u.age ?? "-")}</div>
                              </div>
                            </div>
                          </td>
                          <td>${escapeHtml(u.phoneNumber || "-")}</td>
                          <td>${escapeHtml(u.country || "Bangladesh")}</td>
                          <td>
                            <span class="pill ${verPillClass}">
                              ${escapeHtml(verLabel)}
                            </span>
                          </td>
                          <td>
                            <span class="pill ${isBanned ? "pill-danger" : "pill-ok"}">
                              ${escapeHtml(isBanned ? t("commonBanned") : t("commonActive"))}
                            </span>
                          </td>
                          <td>
                            <button type="button" class="btn btn-secondary btn-sm view-user-btn" data-uid="${escapeHtml(uid)}">
                              ${escapeHtml(t("usersViewBtn"))}
                            </button>
                          </td>
                        </tr>
                      `;
                    })
                    .join("")
            }
          </tbody>
        </table>
      </div>
    </div>
  `;

  const searchInput = document.getElementById("user-search-input");
  searchInput.oninput = (e) => {
    searchQuery = e.target.value;
    renderUsers(container, ctx);
    const nextInput = document.getElementById("user-search-input");
    if (nextInput) {
      nextInput.focus();
      nextInput.setSelectionRange(searchQuery.length, searchQuery.length);
    }
  };

  const openByUid = (uid) => {
    if (!uid) return;
    const u = users.find((x) => (x.userId || x.id) === uid);
    if (u) showUserDetailModal(u, ctx);
  };

  const tbody = document.getElementById("users-table-body");
  if (tbody) {
    tbody.onclick = (e) => {
      const btn = e.target.closest?.(".view-user-btn");
      if (btn) {
        openByUid(btn.dataset.uid);
        return;
      }
      const row = e.target.closest?.("tr[data-uid]");
      if (row) {
        openByUid(row.dataset.uid);
      }
    };
  }
}

function showUserDetailModal(user, ctx) {
  const { data, isMainAdmin, firebaseUser, rerender } = ctx;
  const uid = user.userId || user.id;
  const userTxs = (data.transactions || []).filter((tx) => tx.userId === uid);
  const giftsSent = (data.giftTransactions || []).filter((g) => g.senderId === uid);
  const giftsRecv = (data.giftTransactions || []).filter((g) => g.receiverId === uid);
  const userWithdraws = (data.withdraws || []).filter((w) => w.userId === uid);
  const userVers = (data.verifications || [])
    .filter((v) => v.userId === uid || v.id === uid)
    .sort((a, b) => (b.createdAt?.toMillis?.() || 0) - (a.createdAt?.toMillis?.() || 0));
  const pendingVers = userVers.filter((v) => String(v.status || "").trim().toUpperCase() === "PENDING");
  const latestVer = pendingVers[0] || userVers[0] || null;

  const { isVerified, statusUpper, displayStatus } = resolveUserVerState(user);
  const docSrc = latestVer
    ? (latestVer.nidImage || latestVer.docPhotoBase64 || latestVer.documentPhotoURL || "")
    : "";
  const selfieSrc = latestVer
    ? (latestVer.selfieImage || latestVer.selfiePhotoBase64 || latestVer.selfiePhotoURL || "")
    : "";

  const coinsBoughtCount = userTxs
    .filter((tx) => tx.kind === "COIN")
    .reduce((s, tx) => s + Number(tx.coinsAdded || 0), 0);

  openModal(
    `
      <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:14px">
        <h3 style="margin:0">${escapeHtml(t("usersFullHistory", { name: user.displayName || "User" }))}</h3>
        <button id="close-user-modal" type="button" class="btn btn-secondary btn-sm">${escapeHtml(t("commonClose"))}</button>
      </div>

      <div class="grid-2" style="margin-bottom:14px">
        <div class="panel" style="margin:0">
          <div><strong>${escapeHtml(t("verPhone"))}:</strong> ${escapeHtml(user.phoneNumber || "-")}</div>
          <div><strong>Email:</strong> ${escapeHtml(user.email || "-")}</div>
          <div><strong>${escapeHtml(t("usersCountry"))}:</strong> ${escapeHtml(user.country || "Bangladesh")}</div>
          <div><strong>${escapeHtml(t("commonVerified"))}:</strong> ${isVerified ? `VERIFIED ✓` : escapeHtml(displayStatus)}</div>
          <div><strong>${escapeHtml(t("usersTalkTime"))}:</strong> ${escapeHtml(user.totalTalkMinutes || 0)} mins</div>
          <div><strong>${escapeHtml(t("usersFakeTrxCount"))}:</strong> ${escapeHtml(user.fakeTrxAttempts || 0)} / 3</div>
        </div>
        <div class="panel" style="margin:0">
          <div><strong>${escapeHtml(t("usersCoinsBalance"))}:</strong> ${escapeHtml(user.coinBalance || 0)}</div>
          <div><strong>${escapeHtml(t("usersCoinsBought"))}:</strong> ${isMainAdmin ? escapeHtml(coinsBoughtCount) : escapeHtml(t("mainAdminOnly"))}</div>
          <div><strong>${escapeHtml(t("usersGiftsSentRecv"))}:</strong> ${isMainAdmin ? `${giftsSent.length} / ${giftsRecv.length}` : `${user.totalGiftsReceived || 0}`}</div>
          <div><strong>${escapeHtml(t("usersWithdrawWallet"))}:</strong> ${fmtTaka(user.withdrawBalanceTaka || 0)} (${fmtTaka(user.lockedWithdrawBalanceTaka || 0)})</div>
        </div>
      </div>

      <div class="panel">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;margin-bottom:8px">
          <strong>${escapeHtml(t("usersVerifyReviewTitle"))}</strong>
          <span class="pill ${isVerified ? "pill-ok" : statusUpper === "REJECTED" ? "pill-danger" : "pill-warn"}">
            ${escapeHtml(isVerified ? `VERIFIED ✓` : displayStatus)}
          </span>
        </div>
        ${
          latestVer
            ? `
              <div class="muted small" style="margin-bottom:8px">
                ${escapeHtml(t("verDocType"))}: <strong>${escapeHtml(latestVer.docType || "-")}</strong> •
                ${escapeHtml(t("verFullNameDoc"))}: <strong>${escapeHtml(latestVer.docFullName || "-")}</strong> •
                ${escapeHtml(t("verLast4"))}: <strong>${escapeHtml(latestVer.nidLast4 || "-")}</strong> •
                ${escapeHtml(t("verDob"))}: <strong>${escapeHtml(latestVer.dob || user.dateOfBirth || "-")}</strong> •
                ${escapeHtml(t("verAge"))}: <strong>${escapeHtml(latestVer.age ?? user.age ?? "-")}</strong>
              </div>
              <div class="verify-photos" oncontextmenu="return false">
                <div class="photo-card-wrap">
                  <div class="protected-photo-box ${docSrc ? "has-photo" : ""}" data-modal-photo-key="doc">
                    <div class="muted small" style="margin-bottom:6px;color:#fff">${escapeHtml(t("verDocPhotoTitle"))}</div>
                    <div class="protected-overlay" oncontextmenu="return false"></div>
                    ${
                      docSrc
                        ? `<img class="protected-photo" src="${escapeHtml(docSrc)}" draggable="false" alt="Document Photo" />
                           <div class="muted small" style="color:#d6cce6;margin-top:4px">${escapeHtml(t("verClickHint"))}</div>`
                        : `<div class="muted small" style="color:#ccc;padding:24px 0">${escapeHtml(t("verNoDocPhoto"))}</div>`
                    }
                  </div>
                  ${
                    docSrc
                      ? `<button type="button" class="btn btn-secondary btn-sm btn-full modal-view-full-img-btn" data-modal-photo-key="doc">&#128269; ${escapeHtml(t("verViewFullImgBtn"))}</button>`
                      : ""
                  }
                </div>
                <div class="photo-card-wrap">
                  <div class="protected-photo-box ${selfieSrc ? "has-photo" : ""}" data-modal-photo-key="selfie">
                    <div class="muted small" style="margin-bottom:6px;color:#fff">${escapeHtml(t("verSelfiePhotoTitle"))}</div>
                    <div class="protected-overlay" oncontextmenu="return false"></div>
                    ${
                      selfieSrc
                        ? `<img class="protected-photo" src="${escapeHtml(selfieSrc)}" draggable="false" alt="Live Selfie" />
                           <div class="muted small" style="color:#d6cce6;margin-top:4px">${escapeHtml(t("verClickHint"))}</div>`
                        : `<div class="muted small" style="color:#ccc;padding:24px 0">${escapeHtml(t("verNoSelfiePhoto"))}</div>`
                    }
                  </div>
                  ${
                    selfieSrc
                      ? `<button type="button" class="btn btn-secondary btn-sm btn-full modal-view-full-img-btn" data-modal-photo-key="selfie">&#128269; ${escapeHtml(t("verViewFullImgBtn"))}</button>`
                      : ""
                  }
                </div>
              </div>
              ${latestVer.aiAssessment ? `<div class="alert alert-info" style="margin-bottom:10px">${escapeHtml(latestVer.aiAssessment)}</div>` : ""}
            `
            : `<p class="muted small">${escapeHtml(t("usersNoVerDocNote"))}</p>`
        }
        <div class="grid-2" style="margin-top:10px">
          <input id="modal-ver-reject-reason" type="text" placeholder="${escapeHtml(t("verRejectPlaceholder"))}" />
          <div class="btn-row">
            <button id="modal-ver-approve-btn" type="button" class="btn btn-success btn-sm">${escapeHtml(t("verApproveBtn"))}</button>
            <button id="modal-ver-reject-btn" type="button" class="btn btn-danger btn-sm">${escapeHtml(t("verRejectBtn"))}</button>
          </div>
        </div>
      </div>

      <div class="panel">
        <strong>${escapeHtml(t("usersBanControls"))}</strong>
        <div class="btn-row" style="margin-top:10px">
          <button type="button" class="btn btn-danger btn-sm mod-ban-btn" data-mode="1D">${escapeHtml(t("usersBan1d"))}</button>
          <button type="button" class="btn btn-danger btn-sm mod-ban-btn" data-mode="7D">${escapeHtml(t("usersBan7d"))}</button>
          <button type="button" class="btn btn-danger btn-sm mod-ban-btn" data-mode="PERM">${escapeHtml(t("usersBanPerm"))}</button>
          <button type="button" class="btn btn-success btn-sm mod-ban-btn" data-mode="UNBAN">${escapeHtml(t("usersUnban"))}</button>
        </div>
      </div>

      ${
        isMainAdmin
          ? `
            <div class="panel">
              <strong>${escapeHtml(t("usersPurchaseHistory", { count: userTxs.length }))}</strong>
              <ul class="small">
                ${
                  userTxs.length === 0
                    ? `<li class="muted">${escapeHtml(t("usersNoPurchases"))}</li>`
                    : userTxs.map((tx) => `<li>${escapeHtml(tx.kind)} • ${escapeHtml(tx.packageName)} • ${fmtTaka(tx.amountTaka)} (${escapeHtml(tx.paymentMethod)}) • ${fmtDate(tx.createdAt)}</li>`).join("")
                }
              </ul>
            </div>
            <div class="panel">
              <strong>${escapeHtml(t("usersGiftHistory", { sent: giftsSent.length, recv: giftsRecv.length }))}</strong>
              <ul class="small">
                ${giftsSent.map((g) => `<li>Sent ${escapeHtml(g.giftName)} (${escapeHtml(g.coinCost)}c) to ${escapeHtml(g.receiverName)}</li>`).join("")}
                ${giftsRecv.map((g) => `<li>Received ${escapeHtml(g.giftName)} (${fmtTaka(g.receiverTaka)}) from ${escapeHtml(g.senderName)}</li>`).join("")}
                ${giftsSent.length === 0 && giftsRecv.length === 0 ? `<li class="muted">${escapeHtml(t("usersNoGifts"))}</li>` : ""}
              </ul>
            </div>
            <div class="panel" style="margin-bottom:0">
              <strong>${escapeHtml(t("usersWithdrawHistory", { count: userWithdraws.length }))}</strong>
              <ul class="small">
                ${
                  userWithdraws.length === 0
                    ? `<li class="muted">${escapeHtml(t("usersNoWithdraws"))}</li>`
                    : userWithdraws.map((w) => `<li>${fmtTaka(w.amountTaka)} via ${escapeHtml(w.method)} (${escapeHtml(w.accountDetail)}) — <strong>${escapeHtml(w.status)}</strong></li>`).join("")
                }
              </ul>
            </div>
          `
          : ""
      }
    `,
    (root) => {
      root.querySelector("#close-user-modal").onclick = closeModal;

      const modalImgList = [];
      if (docSrc) modalImgList.push({ key: "doc", src: docSrc, title: t("verDocPhotoTitle") });
      if (selfieSrc) modalImgList.push({ key: "selfie", src: selfieSrc, title: t("verSelfiePhotoTitle") });
      root.querySelectorAll(".protected-photo-box.has-photo, .modal-view-full-img-btn").forEach((el) => {
        el.onclick = () => {
          const key = el.dataset.modalPhotoKey;
          const idx = Math.max(0, modalImgList.findIndex((item) => item.key === key));
          openImageLightbox(modalImgList, idx);
        };
      });

      const handleModalVerification = async (isApproved) => {
        const reasonInput = root.querySelector("#modal-ver-reject-reason");
        let reason = (reasonInput?.value || "").trim();
        if (!isApproved && !reason) {
          const prompted = window.prompt(t("verNeedReason"), "");
          reason = (prompted || "").trim();
          if (!reason) {
            toast(t("verNeedReason"));
            reasonInput?.focus();
            return;
          }
          if (reasonInput) reasonInput.value = reason;
        }

        const approveBtn = root.querySelector("#modal-ver-approve-btn");
        const rejectBtn = root.querySelector("#modal-ver-reject-btn");
        approveBtn.disabled = true;
        rejectBtn.disabled = true;
        if (isApproved) approveBtn.textContent = t("verApprovingBtn");
        else rejectBtn.textContent = t("verRejectingBtn");

        try {
          console.log("[UserModal] Verification decision started:", { uid, isApproved, reason });
          const userRef = doc(db, "users", uid);
          const pubRef = doc(db, "public_profiles", uid);
          const [userSnap, pubSnap] = await Promise.all([getDoc(userRef), getDoc(pubRef)]);
          console.log("[UserModal] Docs exist:", { userExists: userSnap.exists(), pubExists: pubSnap.exists() });
          if (!userSnap.exists()) {
            throw new Error(`User document users/${uid} not found in Firestore.`);
          }

          const batch = writeBatch(db);
          const verStatus = isApproved ? "approved" : "rejected";
          const userVerStatus = isApproved ? "verified" : "rejected";

          const targets = pendingVers.length > 0 ? pendingVers : (latestVer ? [latestVer] : []);
          targets.forEach((verDoc) => {
            console.log("[UserModal] Queuing verifications update:", verDoc.id, "->", verStatus);
            batch.update(doc(db, "verifications", verDoc.id), {
              status: verStatus,
              rejectReason: isApproved ? "" : reason,
              docPhotoBase64: "",
              selfiePhotoBase64: "",
              nidImage: "",
              selfieImage: "",
              documentPhotoURL: "",
              selfiePhotoURL: "",
              reviewedBy: firebaseUser.uid,
              updatedAt: serverTimestamp()
            });
          });

          console.log("[UserModal] Queuing users update:", uid, "->", userVerStatus);
          batch.update(userRef, {
            verified: isApproved,
            isVerified: isApproved,
            verificationStatus: userVerStatus,
            verifiedAt: isApproved ? serverTimestamp() : null,
            verificationRejectReason: isApproved ? "" : reason,
            updatedAt: serverTimestamp()
          });

          if (pubSnap.exists()) {
            batch.update(pubRef, {
              verified: isApproved,
              isVerified: isApproved,
              updatedAt: serverTimestamp()
            });
          }

          batch.set(doc(collection(db, "notifications")), {
            userId: uid,
            type: isApproved ? "VERIFICATION_APPROVED" : "VERIFICATION_REJECTED",
            title: isApproved ? "Verification Approved" : "Verification Rejected",
            message: isApproved
              ? "Your verification is approved"
              : `Your verification was rejected. Reason: ${reason}`,
            reason: isApproved ? "" : reason,
            read: false,
            createdAt: serverTimestamp()
          });

          await batch.commit();
          console.log("[UserModal] Batch committed successfully!");

          const targetIds = new Set(targets.map((x) => x.id));
          data.verifications = (data.verifications || []).map((v) =>
            targetIds.has(v.id)
              ? {
                  ...v,
                  status: verStatus,
                  rejectReason: isApproved ? "" : reason,
                  docPhotoBase64: "",
                  selfiePhotoBase64: "",
                  nidImage: "",
                  selfieImage: "",
                  documentPhotoURL: "",
                  selfiePhotoURL: ""
                }
              : v
          );
          data.users = (data.users || []).map((u) =>
            (u.userId || u.id) === uid
              ? {
                  ...u,
                  verified: isApproved,
                  isVerified: isApproved,
                  verificationStatus: userVerStatus,
                  verificationRejectReason: isApproved ? "" : reason
                }
              : u
          );

          const msg = isApproved ? "Approved Successfully" : "Rejected Successfully";
          toast(msg);
          closeModal();
          if (typeof rerender === "function") rerender();
          window.alert(msg);
        } catch (err) {
          console.error("[UserModal] Verification decision FAILED:", err);
          approveBtn.disabled = false;
          rejectBtn.disabled = false;
          approveBtn.textContent = t("verApproveBtn");
          rejectBtn.textContent = t("verRejectBtn");
          const errMsg = `${t("commonError")}: ${err?.code ? `[${err.code}] ` : ""}${err?.message || err}`;
          toast(errMsg);
          window.alert(errMsg);
        }
      };

      root.querySelector("#modal-ver-approve-btn").onclick = () => handleModalVerification(true);
      root.querySelector("#modal-ver-reject-btn").onclick = () => handleModalVerification(false);

      root.querySelectorAll(".mod-ban-btn").forEach((btn) => {
        btn.onclick = async () => {
          const mode = btn.dataset.mode;
          const nowMs = Date.now();
          let updates;
          if (mode === "1D") {
            updates = { banLevel: 1, bannedUntilMs: nowMs + 24 * 3600 * 1000, warningMessage: "Account suspended for 1 day by Admin." };
          } else if (mode === "7D") {
            updates = { banLevel: 2, bannedUntilMs: nowMs + 7 * 24 * 3600 * 1000, warningMessage: "Account suspended for 7 days by Admin." };
          } else if (mode === "PERM") {
            updates = { banLevel: 3, bannedUntilMs: 0, warningMessage: "Account permanently banned by Admin." };
          } else {
            updates = { banLevel: 0, bannedUntilMs: 0, fakeTrxAttempts: 0, warningMessage: "" };
          }
          try {
            const pubRef = doc(db, "public_profiles", uid);
            const pubSnap = await getDoc(pubRef);
            const batch = writeBatch(db);
            batch.update(doc(db, "users", uid), { ...updates, updatedAt: serverTimestamp() });
            if (pubSnap.exists() && mode !== "UNBAN") {
              batch.update(pubRef, { online: false, freeNow: false, updatedAt: serverTimestamp() });
            }
            await batch.commit();
            toast(t("usersBanUpdated", { mode }));
            closeModal();
          } catch (err) {
            const errMsg = `${t("commonError")}: ${err?.message || err}`;
            toast(errMsg);
            window.alert(errMsg);
          }
        };
      });
    }
  );
}
