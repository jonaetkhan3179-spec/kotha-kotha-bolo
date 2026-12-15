import {
  db,
  doc,
  getDoc,
  collection,
  writeBatch,
  serverTimestamp,
  escapeHtml,
  fmtDate,
  toast
} from "../firebase-init.js";
import { t } from "../i18n.js";
import { openImageLightbox } from "../lightbox.js";

// Survives live Firestore snapshot re-renders while an Approve/Reject request is committing
const inFlightVerDecisions = new Map(); // verId -> "approving" | "rejecting"

function normalizeStatus(status) {
  return String(status || "").trim().toUpperCase();
}

function buildVerImages(req) {
  const docSrc = req.nidImage || req.docPhotoBase64 || req.documentPhotoURL || "";
  const selfieSrc = req.selfieImage || req.selfiePhotoBase64 || req.selfiePhotoURL || "";
  const list = [];
  if (docSrc) list.push({ key: "doc", src: docSrc, title: t("verDocPhotoTitle") });
  if (selfieSrc) list.push({ key: "selfie", src: selfieSrc, title: t("verSelfiePhotoTitle") });
  return { docSrc, selfieSrc, list };
}

export function renderVerifications(container, ctx) {
  const { data, firebaseUser, rerender } = ctx;
  const all = [...(data.verifications || [])].sort((a, b) => {
    const tA = a.createdAt?.toMillis?.() || 0;
    const tB = b.createdAt?.toMillis?.() || 0;
    return tB - tA;
  });
  const pending = all.filter((v) => normalizeStatus(v.status) === "PENDING");
  const history = all.filter((v) => normalizeStatus(v.status) !== "PENDING").slice(0, 15);

  container.innerHTML = `
    <div class="panel">
      <h3>${escapeHtml(t("verPendingHeading", { count: pending.length }))}</h3>
      <p class="muted small">${escapeHtml(t("verRulesNote"))}</p>
      ${
        pending.length === 0
          ? `<p class="muted">${escapeHtml(t("verNoPending"))}</p>`
          : pending
              .map((req) => {
                const nameMatches =
                  (req.docFullName || "").trim().toLowerCase() === (req.userName || "").trim().toLowerCase();
                const ageOk = Number(req.age || 0) >= 18;
                const { docSrc, selfieSrc } = buildVerImages(req);
                const flightState = inFlightVerDecisions.get(req.id) || "";
                const isBusy = Boolean(flightState);
                return `
                  <div class="panel" style="margin-top:12px" data-ver-id="${escapeHtml(req.id)}">
                    <div style="display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:12px">
                      <div style="display:flex;align-items:center;gap:12px">
                        <img class="avatar-sm" src="${escapeHtml(req.profileAvatar || "")}" onerror="this.style.display='none'" alt="Avatar" />
                        <div>
                          <strong>${escapeHtml(req.userName || req.docFullName || req.userId || req.id)}</strong>
                          (${escapeHtml(t("verAge"))}: <strong>${escapeHtml(req.age ?? "-")}</strong> • ${escapeHtml(t("verDob"))}: <strong>${escapeHtml(req.dob || "-")}</strong>)
                          <div class="muted small">
                            ${escapeHtml(t("verDocType"))}: <strong>${escapeHtml(req.docType || "-")}</strong> •
                            ${escapeHtml(t("verFullNameDoc"))}: <strong>${escapeHtml(req.docFullName || "-")}</strong> •
                            ${escapeHtml(t("verLast4"))}: <strong>${escapeHtml(req.nidLast4 || "-")}</strong> •
                            ${escapeHtml(t("verPhone"))}: <strong>${escapeHtml(req.phone || "-")}</strong>
                          </div>
                          <div class="small" style="margin-top:4px">
                            <span class="pill ${nameMatches ? "pill-ok" : "pill-warn"}">${escapeHtml(t("verNameMatch"))}: ${escapeHtml(nameMatches ? t("commonYes") : t("commonNo"))}</span>
                            <span class="pill ${ageOk ? "pill-ok" : "pill-danger"}">${escapeHtml(t("verAge18Plus"))}: ${escapeHtml(ageOk ? t("commonYes") : t("commonNo"))}</span>
                          </div>
                        </div>
                      </div>
                      <span class="muted small">${fmtDate(req.createdAt)}</span>
                    </div>

                    <div class="verify-photos" oncontextmenu="return false">
                      <div class="photo-card-wrap">
                        <div class="protected-photo-box ${docSrc ? "has-photo" : ""}" data-ver-id="${escapeHtml(req.id)}" data-photo-key="doc">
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
                            ? `<button type="button" class="btn btn-secondary btn-sm btn-full view-full-img-btn" data-ver-id="${escapeHtml(req.id)}" data-photo-key="doc">&#128269; ${escapeHtml(t("verViewFullImgBtn"))}</button>`
                            : ""
                        }
                      </div>

                      <div class="photo-card-wrap">
                        <div class="protected-photo-box ${selfieSrc ? "has-photo" : ""}" data-ver-id="${escapeHtml(req.id)}" data-photo-key="selfie">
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
                            ? `<button type="button" class="btn btn-secondary btn-sm btn-full view-full-img-btn" data-ver-id="${escapeHtml(req.id)}" data-photo-key="selfie">&#128269; ${escapeHtml(t("verViewFullImgBtn"))}</button>`
                            : ""
                        }
                      </div>
                    </div>

                    ${req.aiAssessment ? `<div class="alert alert-info">${escapeHtml(req.aiAssessment)}</div>` : ""}

                    <div class="grid-2" style="margin-top:12px">
                      <input type="text" class="reject-reason-input" placeholder="${escapeHtml(t("verRejectPlaceholder"))}" ${isBusy ? "disabled" : ""} />
                      <div class="btn-row">
                        <button type="button" class="btn btn-success approve-ver-btn" data-ver-id="${escapeHtml(req.id)}" ${isBusy ? "disabled" : ""}>
                          ${escapeHtml(flightState === "approving" ? t("verApprovingBtn") : t("verApproveBtn"))}
                        </button>
                        <button type="button" class="btn btn-danger reject-ver-btn" data-ver-id="${escapeHtml(req.id)}" ${isBusy ? "disabled" : ""}>
                          ${escapeHtml(flightState === "rejecting" ? t("verRejectingBtn") : t("verRejectBtn"))}
                        </button>
                      </div>
                    </div>
                  </div>
                `;
              })
              .join("")
      }
    </div>

    <div class="panel">
      <h3>${escapeHtml(t("verRecentHeading"))}</h3>
      <div class="table-wrap">
        <table>
          <thead><tr><th>${escapeHtml(t("commonUser"))}</th><th>${escapeHtml(t("verFullNameDoc"))}</th><th>${escapeHtml(t("verLast4"))}</th><th>${escapeHtml(t("commonStatus"))}</th><th>${escapeHtml(t("commonReason"))}</th></tr></thead>
          <tbody>
            ${history
              .map((h) => {
                const st = normalizeStatus(h.status);
                const isOk = st === "APPROVED" || st === "VERIFIED";
                return `
              <tr>
                <td>${escapeHtml(h.userName || h.userId || h.id)}</td>
                <td>${escapeHtml(h.docFullName || h.docType || "-")}</td>
                <td>${escapeHtml(h.nidLast4 || "-")}</td>
                <td><span class="pill ${isOk ? "pill-ok" : "pill-danger"}">${escapeHtml(st || "-")}</span></td>
                <td>${escapeHtml(h.rejectReason || "-")}</td>
              </tr>
            `;
              })
              .join("")}
          </tbody>
        </table>
      </div>
    </div>
  `;

  async function applyVerificationDecision(req, isApproved, reason) {
    const targetUid = String(req.userId || req.uid || req.id || "").trim();
    console.log("[Verification] Starting decision:", {
      verDocId: req.id,
      targetUid,
      isApproved,
      reason,
      reviewerUid: firebaseUser?.uid
    });
    if (!targetUid) {
      throw new Error("Missing target userId on verification document.");
    }

    const userRef = doc(db, "users", targetUid);
    const pubRef = doc(db, "public_profiles", targetUid);
    const [userSnap, pubSnap] = await Promise.all([getDoc(userRef), getDoc(pubRef)]);
    console.log("[Verification] Snapshot check:", {
      userExists: userSnap.exists(),
      publicProfileExists: pubSnap.exists()
    });

    if (!userSnap.exists()) {
      throw new Error(`User document users/${targetUid} not found in Firestore.`);
    }

    const batch = writeBatch(db);
    const verStatus = isApproved ? "approved" : "rejected";
    const userVerStatus = isApproved ? "verified" : "rejected";

    const sameUserPending = pending.filter((p) => (p.userId || p.uid || p.id) === targetUid);
    const targets = sameUserPending.some((p) => p.id === req.id)
      ? sameUserPending
      : [req, ...sameUserPending];

    targets.forEach((verDoc) => {
      console.log("[Verification] Queuing verifications update:", verDoc.id, "->", verStatus);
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

    console.log("[Verification] Queuing users update:", targetUid, "->", userVerStatus);
    batch.update(userRef, {
      verified: isApproved,
      isVerified: isApproved,
      verificationStatus: userVerStatus,
      verifiedAt: isApproved ? serverTimestamp() : null,
      verificationRejectReason: isApproved ? "" : reason,
      updatedAt: serverTimestamp()
    });

    if (pubSnap.exists()) {
      console.log("[Verification] Queuing public_profiles update:", targetUid);
      batch.update(pubRef, {
        verified: isApproved,
        isVerified: isApproved,
        updatedAt: serverTimestamp()
      });
    }

    batch.set(doc(collection(db, "notifications")), {
      userId: targetUid,
      type: isApproved ? "VERIFICATION_APPROVED" : "VERIFICATION_REJECTED",
      title: isApproved ? "Verification Approved" : "Verification Rejected",
      message: isApproved
        ? "Your verification is approved"
        : `Your verification was rejected. Reason: ${reason}`,
      reason: isApproved ? "" : reason,
      read: false,
      createdAt: serverTimestamp()
    });

    console.log("[Verification] Committing batch...");
    await batch.commit();
    console.log("[Verification] Batch committed successfully for", targetUid);

    // Optimistic local state update so Pending list & User List reflect instantly even before snapshot arrives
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
      (u.userId || u.id) === targetUid
        ? {
            ...u,
            verified: isApproved,
            isVerified: isApproved,
            verificationStatus: userVerStatus,
            verificationRejectReason: isApproved ? "" : reason
          }
        : u
    );
  }

  // Event delegation survives live snapshot DOM updates
  container.onclick = async (e) => {
    const zoomTrigger =
      e.target.closest?.(".view-full-img-btn") ||
      e.target.closest?.(".protected-photo-box.has-photo");
    if (zoomTrigger) {
      const verId = zoomTrigger.dataset.verId;
      const photoKey = zoomTrigger.dataset.photoKey;
      const req =
        pending.find((p) => p.id === verId) ||
        (data.verifications || []).find((p) => p.id === verId);
      if (req) {
        const { list } = buildVerImages(req);
        const startIdx = Math.max(0, list.findIndex((item) => item.key === photoKey));
        openImageLightbox(list, startIdx);
      }
      return;
    }

    const approveBtn = e.target.closest?.(".approve-ver-btn");
    const rejectBtn = e.target.closest?.(".reject-ver-btn");
    if (!approveBtn && !rejectBtn) return;

    const btn = approveBtn || rejectBtn;
    const card = btn.closest("[data-ver-id]");
    const verId = btn.dataset.verId || card?.dataset?.verId;
    if (!verId) {
      console.error("[Verification] Click missing data-ver-id");
      return;
    }
    if (inFlightVerDecisions.has(verId)) {
      console.log("[Verification] Ignoring duplicate click while in flight:", verId);
      return;
    }

    const req = pending.find((p) => p.id === verId) || (data.verifications || []).find((p) => p.id === verId);
    if (!req) {
      console.error("[Verification] Request not found in state for id:", verId);
      window.alert(`Verification request (${verId}) not found.`);
      return;
    }

    const isApproved = Boolean(approveBtn);
    let reason = "";
    if (!isApproved) {
      const reasonInput = card?.querySelector(".reject-reason-input");
      reason = (reasonInput?.value || "").trim();
      if (!reason) {
        const prompted = window.prompt(t("verNeedReason"), "");
        reason = (prompted || "").trim();
        if (!reason) {
          toast(t("verNeedReason"));
          reasonInput?.focus();
          return;
        }
        if (reasonInput) reasonInput.value = reason;
      }
    }

    console.log(`[Verification] ${isApproved ? "Approve" : "Reject"} button clicked for`, verId);
    inFlightVerDecisions.set(verId, isApproved ? "approving" : "rejecting");
    if (card) {
      const aBtn = card.querySelector(".approve-ver-btn");
      const rBtn = card.querySelector(".reject-ver-btn");
      if (aBtn) {
        aBtn.disabled = true;
        if (isApproved) aBtn.textContent = t("verApprovingBtn");
      }
      if (rBtn) {
        rBtn.disabled = true;
        if (!isApproved) rBtn.textContent = t("verRejectingBtn");
      }
    }

    try {
      await applyVerificationDecision(req, isApproved, reason);
      inFlightVerDecisions.delete(verId);
      const msg = isApproved ? "Approved Successfully" : "Rejected Successfully";
      toast(msg);
      if (typeof rerender === "function") rerender();
      window.alert(msg);
    } catch (err) {
      inFlightVerDecisions.delete(verId);
      console.error("[Verification] Decision FAILED:", err);
      const errMsg = `${t("commonError")}: ${err?.code ? `[${err.code}] ` : ""}${err?.message || err}`;
      if (card) {
        const aBtn = card.querySelector(".approve-ver-btn");
        const rBtn = card.querySelector(".reject-ver-btn");
        if (aBtn) {
          aBtn.disabled = false;
          aBtn.textContent = t("verApproveBtn");
        }
        if (rBtn) {
          rBtn.disabled = false;
          rBtn.textContent = t("verRejectBtn");
        }
      }
      toast(errMsg);
      window.alert(errMsg);
    }
  };
}
