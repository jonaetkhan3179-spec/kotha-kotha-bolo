import {
  db,
  storage,
  doc,
  getDoc,
  collection,
  writeBatch,
  serverTimestamp,
  storageRef,
  deleteObject,
  escapeHtml,
  fmtDate,
  toast
} from "../firebase-init.js";
import { t } from "../i18n.js";

async function cleanupVerificationStorage(userId) {
  if (!userId) return;
  const paths = [
    `verification/${userId}/document.jpg`,
    `verification/${userId}/selfie.jpg`
  ];
  await Promise.all(
    paths.map(async (path) => {
      try {
        await deleteObject(storageRef(storage, path));
      } catch (_) {
        // Ignore if file already absent or legacy base64-only submission
      }
    })
  );
}

export function renderVerifications(container, ctx) {
  const { data, firebaseUser } = ctx;
  const all = [...(data.verifications || [])].sort((a, b) => {
    const tA = a.createdAt?.toMillis?.() || 0;
    const tB = b.createdAt?.toMillis?.() || 0;
    return tB - tA;
  });
  const pending = all.filter((v) => v.status === "PENDING");
  const history = all.filter((v) => v.status !== "PENDING").slice(0, 15);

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
                const docSrc = req.documentPhotoURL || req.docPhotoBase64 || "";
                const selfieSrc = req.selfiePhotoURL || req.selfiePhotoBase64 || "";
                return `
                  <div class="panel" style="margin-top:12px" data-ver-id="${escapeHtml(req.id)}">
                    <div style="display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:12px">
                      <div style="display:flex;align-items:center;gap:12px">
                        <img class="avatar-sm" src="${escapeHtml(req.profileAvatar || "")}" onerror="this.style.display='none'" alt="Avatar" />
                        <div>
                          <strong>${escapeHtml(req.userName || req.docFullName)}</strong>
                          (${escapeHtml(t("verAge"))}: <strong>${escapeHtml(req.age)}</strong> • ${escapeHtml(t("verDob"))}: <strong>${escapeHtml(req.dob || "-")}</strong>)
                          <div class="muted small">
                            ${escapeHtml(t("verDocType"))}: <strong>${escapeHtml(req.docType)}</strong> •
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
                      <div class="protected-photo-box">
                        <div class="muted small" style="margin-bottom:6px;color:#fff">${escapeHtml(t("verDocPhotoTitle"))}</div>
                        <div class="protected-overlay" oncontextmenu="return false"></div>
                        ${
                          docSrc
                            ? `<img class="protected-photo" src="${escapeHtml(docSrc)}" draggable="false" alt="Document Photo" />`
                            : `<div class="muted small" style="color:#ccc;padding:24px 0">${escapeHtml(t("verNoDocPhoto"))}</div>`
                        }
                      </div>
                      <div class="protected-photo-box">
                        <div class="muted small" style="margin-bottom:6px;color:#fff">${escapeHtml(t("verSelfiePhotoTitle"))}</div>
                        <div class="protected-overlay" oncontextmenu="return false"></div>
                        ${
                          selfieSrc
                            ? `<img class="protected-photo" src="${escapeHtml(selfieSrc)}" draggable="false" alt="Live Selfie" />`
                            : `<div class="muted small" style="color:#ccc;padding:24px 0">${escapeHtml(t("verNoSelfiePhoto"))}</div>`
                        }
                      </div>
                    </div>

                    ${req.aiAssessment ? `<div class="alert alert-info">${escapeHtml(req.aiAssessment)}</div>` : ""}

                    <div class="grid-2" style="margin-top:12px">
                      <input type="text" class="reject-reason-input" placeholder="${escapeHtml(t("verRejectPlaceholder"))}" />
                      <div class="btn-row">
                        <button class="btn btn-success approve-ver-btn">${escapeHtml(t("verApproveBtn"))}</button>
                        <button class="btn btn-danger reject-ver-btn">${escapeHtml(t("verRejectBtn"))}</button>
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
              .map(
                (h) => `
              <tr>
                <td>${escapeHtml(h.userName)}</td>
                <td>${escapeHtml(h.docFullName || h.docType)}</td>
                <td>${escapeHtml(h.nidLast4 || "-")}</td>
                <td><span class="pill ${h.status === "APPROVED" ? "pill-ok" : "pill-danger"}">${escapeHtml(h.status)}</span></td>
                <td>${escapeHtml(h.rejectReason || "-")}</td>
              </tr>
            `
              )
              .join("")}
          </tbody>
        </table>
      </div>
    </div>
  `;

  container.querySelectorAll(".approve-ver-btn").forEach((btn) => {
    btn.onclick = async () => {
      const card = btn.closest("[data-ver-id]");
      const req = pending.find((p) => p.id === card.dataset.verId);
      if (!req) return;
      btn.disabled = true;
      const rejectBtn = card.querySelector(".reject-ver-btn");
      if (rejectBtn) rejectBtn.disabled = true;
      try {
        const pubRef = doc(db, "public_profiles", req.userId);
        const pubSnap = await getDoc(pubRef);

        const batch = writeBatch(db);
        batch.update(doc(db, "verifications", req.id), {
          status: "APPROVED",
          rejectReason: "",
          docPhotoBase64: "",
          selfiePhotoBase64: "",
          documentPhotoURL: "",
          selfiePhotoURL: "",
          reviewedBy: firebaseUser.uid,
          updatedAt: serverTimestamp()
        });
        batch.update(doc(db, "users", req.userId), {
          verified: true,
          isVerified: true,
          verificationStatus: "APPROVED",
          verificationRejectReason: "",
          updatedAt: serverTimestamp()
        });
        if (pubSnap.exists()) {
          batch.update(pubRef, {
            verified: true,
            isVerified: true,
            updatedAt: serverTimestamp()
          });
        }
        batch.set(doc(collection(db, "notifications")), {
          userId: req.userId,
          type: "VERIFICATION_APPROVED",
          title: "Verification Approved",
          message: "Your verification is approved",
          reason: "",
          read: false,
          createdAt: serverTimestamp()
        });
        await batch.commit();
        await cleanupVerificationStorage(req.userId);
        toast(t("verApprovedToast", { name: req.userName || req.docFullName }));
      } catch (err) {
        btn.disabled = false;
        if (rejectBtn) rejectBtn.disabled = false;
        toast(`${t("commonError")}: ${err.message}`);
      }
    };
  });

  container.querySelectorAll(".reject-ver-btn").forEach((btn) => {
    btn.onclick = async () => {
      const card = btn.closest("[data-ver-id]");
      const req = pending.find((p) => p.id === card.dataset.verId);
      if (!req) return;
      const reasonInput = card.querySelector(".reject-reason-input");
      const reason = reasonInput.value.trim();
      if (!reason) {
        toast(t("verNeedReason"));
        reasonInput.focus();
        return;
      }
      btn.disabled = true;
      const approveBtn = card.querySelector(".approve-ver-btn");
      if (approveBtn) approveBtn.disabled = true;
      try {
        const pubRef = doc(db, "public_profiles", req.userId);
        const pubSnap = await getDoc(pubRef);

        const batch = writeBatch(db);
        batch.update(doc(db, "verifications", req.id), {
          status: "REJECTED",
          rejectReason: reason,
          docPhotoBase64: "",
          selfiePhotoBase64: "",
          documentPhotoURL: "",
          selfiePhotoURL: "",
          reviewedBy: firebaseUser.uid,
          updatedAt: serverTimestamp()
        });
        batch.update(doc(db, "users", req.userId), {
          verified: false,
          isVerified: false,
          verificationStatus: "REJECTED",
          verificationRejectReason: reason,
          updatedAt: serverTimestamp()
        });
        if (pubSnap.exists()) {
          batch.update(pubRef, {
            verified: false,
            isVerified: false,
            updatedAt: serverTimestamp()
          });
        }
        batch.set(doc(collection(db, "notifications")), {
          userId: req.userId,
          type: "VERIFICATION_REJECTED",
          title: "Verification Rejected",
          message: `Your verification was rejected. Reason: ${reason}`,
          reason,
          read: false,
          createdAt: serverTimestamp()
        });
        await batch.commit();
        await cleanupVerificationStorage(req.userId);
        reasonInput.value = "";
        toast(t("verRejectedToast", { name: req.userName || req.docFullName }));
      } catch (err) {
        btn.disabled = false;
        if (approveBtn) approveBtn.disabled = false;
        toast(`${t("commonError")}: ${err.message}`);
      }
    };
  });
}
