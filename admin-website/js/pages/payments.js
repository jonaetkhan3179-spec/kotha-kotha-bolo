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
  toast
} from "../firebase-init.js";

export function renderPayments(container, ctx) {
  if (!ctx.isMainAdmin) {
    container.innerHTML = `<div class="alert alert-error">Main Admin only.</div>`;
    return;
  }

  const reqs = ctx.data.paymentRequests || [];
  const pending = reqs.filter((r) => r.status === "PENDING");
  const recent = reqs.filter((r) => r.status !== "PENDING").slice(0, 20);

  container.innerHTML = `
    <div class="panel">
      <h3>Pending Coin / Subscribe Requests (${pending.length})</h3>
      <p class="muted small">Personal &amp; Visa/Mastercard card transfer requests submit TrxID / Reference ID for Admin approval. Merchant purchases auto-add immediately.</p>
      ${
        pending.length === 0
          ? `<p class="muted">No pending manual payment checks.</p>`
          : pending
              .map(
                (r) => `
              <div class="panel" style="margin-top:10px" data-pay-id="${escapeHtml(r.id)}">
                <div style="display:flex;justify-content:space-between;flex-wrap:wrap;gap:8px">
                  <div>
                    <strong>${escapeHtml(r.userName)}</strong> •
                    <span class="pill pill-purple">${escapeHtml(r.kind)}: ${escapeHtml(r.packageName)}</span> •
                    <strong>${fmtTaka(r.amountTaka)}</strong>
                  </div>
                  <span class="muted small">${fmtDate(r.createdAt)}</span>
                </div>
                <div class="small" style="margin:8px 0">
                  Method: <strong>${escapeHtml(r.paymentMethod)} (${escapeHtml(r.paymentChannel)})</strong> •
                  TrxID / Ref: <strong>${escapeHtml(r.trxId)}</strong> •
                  Sender / Note: <strong>${escapeHtml(r.senderNumber || "Card Transfer")}</strong>
                </div>
                <div class="grid-2">
                  <input type="text" class="pay-reject-reason" placeholder="Reason if rejecting (required on reject)" />
                  <div class="btn-row">
                    <button class="btn btn-success pay-approve-btn">Approve & Activate</button>
                    <button class="btn btn-danger pay-reject-btn">Reject</button>
                  </div>
                </div>
              </div>
            `
              )
              .join("")
      }
    </div>

    <div class="panel">
      <h3>Recent Manual Payment Checks</h3>
      <div class="table-wrap">
        <table>
          <thead><tr><th>User</th><th>Package</th><th>Amount</th><th>Method</th><th>TrxID</th><th>Sender</th><th>Status</th></tr></thead>
          <tbody>
            ${recent
              .map(
                (r) => `
              <tr>
                <td>${escapeHtml(r.userName)}</td>
                <td>${escapeHtml(r.packageName)}</td>
                <td>${fmtTaka(r.amountTaka)}</td>
                <td>${escapeHtml(r.paymentMethod)}</td>
                <td>${escapeHtml(r.trxId)}</td>
                <td>${escapeHtml(r.senderNumber || "Card Transfer")}</td>
                <td><span class="pill ${r.status === "APPROVED" ? "pill-ok" : "pill-danger"}">${escapeHtml(r.status)}</span></td>
              </tr>
            `
              )
              .join("")}
          </tbody>
        </table>
      </div>
    </div>
  `;

  container.querySelectorAll(".pay-approve-btn").forEach((btn) => {
    btn.onclick = async () => {
      const card = btn.closest("[data-pay-id]");
      const req = pending.find((x) => x.id === card.dataset.payId);
      if (!req) return;
      try {
        const userRef = doc(db, "users", req.userId);
        const userSnap = await getDoc(userRef);
        const userData = userSnap.exists() ? userSnap.data() : {};
        const nowMs = Date.now();
        const batch = writeBatch(db);

        if (req.kind === "COIN") {
          const prevExp = Number(userData.coinExpiresAtMs || 0);
          const baseCoins = prevExp > 0 && prevExp <= nowMs ? 0 : Number(userData.coinBalance || 0);
          const nextExp = Math.max(prevExp, nowMs + Number(req.validityDays || 7) * 24 * 3600 * 1000);
          batch.update(userRef, {
            coinBalance: baseCoins + Number(req.coinsAdded || 0),
            coinExpiresAtMs: nextExp,
            updatedAt: serverTimestamp()
          });
        } else {
          const prevSubEnd = Number(userData.subscriptionEndDateMs || 0);
          const baseSub = userData.subscriptionActive && prevSubEnd > nowMs ? prevSubEnd : nowMs;
          const nextSubEnd = baseSub + Number(req.validityDays || 3) * 24 * 3600 * 1000;
          batch.update(userRef, {
            subscriptionActive: true,
            subscriptionPlanDays: Number(req.validityDays || 3),
            subscriptionEndDateMs: nextSubEnd,
            subscriptionCancelled: false,
            updatedAt: serverTimestamp()
          });
        }

        batch.update(doc(db, "payment_requests", req.id), {
          status: "APPROVED",
          rejectReason: "",
          reviewedBy: ctx.firebaseUser.uid,
          updatedAt: serverTimestamp()
        });

        batch.set(doc(collection(db, "transactions")), {
          userId: req.userId,
          userName: req.userName || "",
          kind: req.kind,
          packageName: req.packageName,
          amountTaka: Number(req.amountTaka || 0),
          coinsAdded: Number(req.coinsAdded || 0),
          validityDays: Number(req.validityDays || 0),
          paymentMethod: req.paymentMethod,
          paymentChannel: req.paymentChannel || "PERSONAL",
          trxId: req.trxId,
          senderNumber: req.senderNumber || "",
          discountApplied: Boolean(req.discountApplied),
          createdAt: serverTimestamp()
        });

        batch.set(doc(collection(db, "notifications")), {
          userId: req.userId,
          type: "PAYMENT_APPROVED",
          title: "Payment Approved",
          message: `Your payment for ${req.packageName} was approved and added to your account.`,
          reason: "",
          read: false,
          createdAt: serverTimestamp()
        });

        await batch.commit();
        toast(`Approved & activated ${req.packageName} for ${req.userName}.`);
      } catch (err) {
        toast(`Error: ${err.message}`);
      }
    };
  });

  container.querySelectorAll(".pay-reject-btn").forEach((btn) => {
    btn.onclick = async () => {
      const card = btn.closest("[data-pay-id]");
      const req = pending.find((x) => x.id === card.dataset.payId);
      const reason = card.querySelector(".pay-reject-reason").value.trim();
      if (!req) return;
      if (!reason) {
        toast("Please enter a rejection reason.");
        return;
      }
      try {
        const batch = writeBatch(db);
        batch.update(doc(db, "payment_requests", req.id), {
          status: "REJECTED",
          rejectReason: reason,
          reviewedBy: ctx.firebaseUser.uid,
          updatedAt: serverTimestamp()
        });
        batch.set(doc(collection(db, "notifications")), {
          userId: req.userId,
          type: "PAYMENT_REJECTED",
          title: "Payment Rejected",
          message: `Payment rejected for ${req.packageName}. Reason: ${reason}`,
          reason,
          read: false,
          createdAt: serverTimestamp()
        });
        await batch.commit();
        toast(`Rejected payment request from ${req.userName}.`);
      } catch (err) {
        toast(`Error: ${err.message}`);
      }
    };
  });
}
