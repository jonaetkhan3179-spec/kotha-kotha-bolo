import {
  db,
  doc,
  collection,
  writeBatch,
  serverTimestamp,
  escapeHtml,
  fmtDate,
  toast
} from "../firebase-init.js";

export function renderVerifications(container, ctx) {
  const { data, firebaseUser } = ctx;
  const pending = (data.verifications || []).filter((v) => v.status === "PENDING");
  const history = (data.verifications || [])
    .filter((v) => v.status !== "PENDING")
    .slice(0, 15);

  container.innerHTML = `
    <div class="panel">
      <h3>Pending Verification Requests (${pending.length})</h3>
      <p class="muted small">Compare Document Name = Profile Name, Age 18+, and Selfie Face = Document Face. Photos are strictly view-only and permanently wiped once Approved or Rejected.</p>
      ${
        pending.length === 0
          ? `<p class="muted">No pending verification requests right now.</p>`
          : pending
              .map((req) => {
                const nameMatches =
                  (req.docFullName || "").trim().toLowerCase() === (req.userName || "").trim().toLowerCase();
                const ageOk = Number(req.age || 0) >= 18;
                return `
                  <div class="panel" style="margin-top:12px" data-ver-id="${escapeHtml(req.id)}">
                    <div style="display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:12px">
                      <div style="display:flex;align-items:center;gap:12px">
                        <img class="avatar-sm" src="${escapeHtml(req.profileAvatar || "")}" onerror="this.style.display='none'" alt="Avatar" />
                        <div>
                          <strong>${escapeHtml(req.userName)}</strong> (Age: <strong>${escapeHtml(req.age)}</strong>)
                          <div class="muted small">
                            Doc Type: <strong>${escapeHtml(req.docType)}</strong> •
                            Full Name on Doc: <strong>${escapeHtml(req.docFullName || "-")}</strong> •
                            Last 4 Digits: <strong>${escapeHtml(req.nidLast4 || "-")}</strong>
                          </div>
                          <div class="small" style="margin-top:4px">
                            <span class="pill ${nameMatches ? "pill-ok" : "pill-warn"}">Name Match: ${nameMatches ? "YES" : "CHECK"}</span>
                            <span class="pill ${ageOk ? "pill-ok" : "pill-danger"}">Age 18+: ${ageOk ? "YES" : "NO"}</span>
                          </div>
                        </div>
                      </div>
                      <span class="muted small">${fmtDate(req.createdAt)}</span>
                    </div>

                    <div class="verify-photos" oncontextmenu="return false">
                      <div class="protected-photo-box">
                        <div class="muted small" style="margin-bottom:6px;color:#fff">NID / Birth Certificate Photo (No Download)</div>
                        <div class="protected-overlay" oncontextmenu="return false"></div>
                        ${
                          req.docPhotoBase64
                            ? `<img class="protected-photo" src="${escapeHtml(req.docPhotoBase64)}" draggable="false" alt="Document Photo" />`
                            : `<div class="muted small" style="color:#ccc">No document photo</div>`
                        }
                      </div>
                      <div class="protected-photo-box">
                        <div class="muted small" style="margin-bottom:6px;color:#fff">Live Selfie (No Download)</div>
                        <div class="protected-overlay" oncontextmenu="return false"></div>
                        ${
                          req.selfiePhotoBase64
                            ? `<img class="protected-photo" src="${escapeHtml(req.selfiePhotoBase64)}" draggable="false" alt="Live Selfie" />`
                            : `<div class="muted small" style="color:#ccc">No selfie photo</div>`
                        }
                      </div>
                    </div>

                    ${req.aiAssessment ? `<div class="alert alert-info">${escapeHtml(req.aiAssessment)}</div>` : ""}

                    <div class="grid-2" style="margin-top:12px">
                      <input type="text" class="reject-reason-input" placeholder="Rejection reason (required if rejecting)" />
                      <div class="btn-row">
                        <button class="btn btn-success approve-ver-btn">Approve & Grant Blue Tick</button>
                        <button class="btn btn-danger reject-ver-btn">Reject with Reason</button>
                      </div>
                    </div>
                  </div>
                `;
              })
              .join("")
      }
    </div>

    <div class="panel">
      <h3>Recent Decisions (Photos Wiped)</h3>
      <div class="table-wrap">
        <table>
          <thead><tr><th>User</th><th>Document</th><th>Last 4</th><th>Status</th><th>Reason</th></tr></thead>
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
      try {
        const batch = writeBatch(db);
        batch.update(doc(db, "verifications", req.id), {
          status: "APPROVED",
          rejectReason: "",
          docPhotoBase64: "",
          selfiePhotoBase64: "",
          reviewedBy: firebaseUser.uid,
          updatedAt: serverTimestamp()
        });
        batch.update(doc(db, "users", req.userId), {
          verified: true,
          verificationStatus: "APPROVED",
          verificationRejectReason: "",
          updatedAt: serverTimestamp()
        });
        batch.update(doc(db, "public_profiles", req.userId), {
          verified: true,
          updatedAt: serverTimestamp()
        });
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
        toast(`Approved ${req.userName} & wiped private photos.`);
      } catch (err) {
        toast(`Error: ${err.message}`);
      }
    };
  });

  container.querySelectorAll(".reject-ver-btn").forEach((btn) => {
    btn.onclick = async () => {
      const card = btn.closest("[data-ver-id]");
      const req = pending.find((p) => p.id === card.dataset.verId);
      const reason = card.querySelector(".reject-reason-input").value.trim();
      if (!reason) {
        toast("Please enter a rejection reason.");
        return;
      }
      try {
        const batch = writeBatch(db);
        batch.update(doc(db, "verifications", req.id), {
          status: "REJECTED",
          rejectReason: reason,
          docPhotoBase64: "",
          selfiePhotoBase64: "",
          reviewedBy: firebaseUser.uid,
          updatedAt: serverTimestamp()
        });
        batch.update(doc(db, "users", req.userId), {
          verified: false,
          verificationStatus: "REJECTED",
          verificationRejectReason: reason,
          updatedAt: serverTimestamp()
        });
        batch.update(doc(db, "public_profiles", req.userId), {
          verified: false,
          updatedAt: serverTimestamp()
        });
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
        toast(`Rejected ${req.userName} & wiped private photos.`);
      } catch (err) {
        toast(`Error: ${err.message}`);
      }
    };
  });
}
