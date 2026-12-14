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

export function renderPayments(container, ctx, filterKind = "COIN") {
  if (!ctx.isMainAdmin) {
    container.innerHTML = `<div class="alert alert-error">${escapeHtml(t("mainAdminOnly"))}</div>`;
    return;
  }

  const allReqs = [...(ctx.data.paymentRequests || [])]
    .filter((r) => (r.kind || "COIN") === filterKind)
    .sort((a, b) => {
      const tA = a.createdAt?.toMillis?.() || 0;
      const tB = b.createdAt?.toMillis?.() || 0;
      return tB - tA;
    });

  const pending = allReqs.filter((r) => r.status === "PENDING");
  const recent = allReqs.filter((r) => r.status !== "PENDING").slice(0, 25);

  const pendingTitle =
    filterKind === "SUBSCRIBE"
      ? t("paySubHeading", { count: pending.length })
      : t("payCoinHeading", { count: pending.length });
  const recentTitle =
    filterKind === "SUBSCRIBE"
      ? t("paySubRecentHeading")
      : t("payCoinRecentHeading");

  container.innerHTML = `
    <div class="panel">
      <h3>${escapeHtml(pendingTitle)}</h3>
      <p class="muted small">${escapeHtml(t("payInstructionsNote"))}</p>
      ${
        pending.length === 0
          ? `<p class="muted">${escapeHtml(t("payNoPending"))}</p>`
          : pending
              .map((r) => {
                const shotSrc = r.screenshotPhotoBase64 || r.screenshotPhotoURL || "";
                return `
                  <div class="panel" style="margin-top:12px" data-pay-id="${escapeHtml(r.id)}">
                    <div style="display:flex;justify-content:space-between;flex-wrap:wrap;gap:8px">
                      <div>
                        <strong>${escapeHtml(r.userName)}</strong> •
                        <span class="pill pill-purple">${escapeHtml(r.kind)}: ${escapeHtml(r.packageName)}</span> •
                        <strong>${fmtTaka(r.amountTaka)}</strong>
                      </div>
                      <span class="muted small">${fmtDate(r.createdAt)}</span>
                    </div>
                    <div class="small" style="margin:8px 0">
                      ${escapeHtml(t("commonMethod"))}: <strong>${escapeHtml(r.paymentMethod)} (${escapeHtml(r.paymentChannel)})</strong> •
                      ${escapeHtml(t("payTrxId"))}: <strong>${escapeHtml(r.trxId)}</strong> •
                      ${escapeHtml(t("paySender"))}: <strong>${escapeHtml(r.senderNumber || "-")}</strong>
                      ${
                        filterKind === "COIN"
                          ? ` • ${escapeHtml(t("payCoinsCredit"))}: <strong>${escapeHtml(r.coinsAdded || 0)}</strong>`
                          : ` • ${escapeHtml(t("payDays"))}: <strong>${escapeHtml(r.validityDays || 0)}</strong>`
                      }
                    </div>

                    <div style="margin:10px 0">
                      <div class="muted small" style="margin-bottom:6px"><strong>${escapeHtml(t("payScreenshotTitle"))}</strong></div>
                      ${
                        shotSrc
                          ? `<img class="payment-screenshot-img" src="${escapeHtml(shotSrc)}" alt="Payment Screenshot" />`
                          : `<div class="muted small" style="padding:14px;border:1px dashed var(--border);border-radius:10px">${escapeHtml(t("payNoScreenshot"))}</div>`
                      }
                    </div>

                    <div class="grid-2" style="margin-top:12px">
                      <input type="text" class="pay-reject-reason" placeholder="${escapeHtml(t("payRejectPlaceholder"))}" />
                      <div class="btn-row">
                        <button class="btn btn-success pay-approve-btn">${escapeHtml(t("payApproveBtn"))}</button>
                        <button class="btn btn-danger pay-reject-btn">${escapeHtml(t("payRejectBtn"))}</button>
                      </div>
                    </div>
                  </div>
                `;
              })
              .join("")
      }
    </div>

    <div class="panel">
      <h3>${escapeHtml(recentTitle)}</h3>
      <div class="table-wrap">
        <table>
          <thead><tr><th>${escapeHtml(t("commonUser"))}</th><th>${escapeHtml(t("commonPackage"))}</th><th>${escapeHtml(t("commonAmount"))}</th><th>${escapeHtml(t("commonMethod"))}</th><th>${escapeHtml(t("payTrxId"))}</th><th>${escapeHtml(t("paySender"))}</th><th>${escapeHtml(t("commonStatus"))}</th></tr></thead>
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
                <td>${escapeHtml(r.senderNumber || "-")}</td>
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

  container.querySelectorAll(".payment-screenshot-img").forEach((img) => {
    img.onclick = () => {
      openModal(
        `
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
            <h3 style="margin:0">${escapeHtml(t("payScreenshotTitle"))}</h3>
            <button id="close-shot-modal" class="btn btn-secondary btn-sm">${escapeHtml(t("commonClose"))}</button>
          </div>
          <img src="${escapeHtml(img.src)}" style="width:100%;max-height:78vh;object-fit:contain;border-radius:12px;background:#140f1f" alt="Payment Screenshot Full" />
        `,
        (root) => {
          root.querySelector("#close-shot-modal").onclick = closeModal;
        }
      );
    };
  });

  container.querySelectorAll(".pay-approve-btn").forEach((btn) => {
    btn.onclick = async () => {
      const card = btn.closest("[data-pay-id]");
      const req = pending.find((x) => x.id === card.dataset.payId);
      if (!req) return;
      btn.disabled = true;
      const rejectBtn = card.querySelector(".pay-reject-btn");
      if (rejectBtn) rejectBtn.disabled = true;
      try {
        const userRef = doc(db, "users", req.userId);
        const userSnap = await getDoc(userRef);
        const userData = userSnap.exists() ? userSnap.data() : {};
        const nowMs = Date.now();
        const batch = writeBatch(db);

        if (userSnap.exists()) {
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
        toast(t("payApprovedToast", { pkg: req.packageName, name: req.userName }));
      } catch (err) {
        btn.disabled = false;
        if (rejectBtn) rejectBtn.disabled = false;
        toast(`${t("commonError")}: ${err.message}`);
      }
    };
  });

  container.querySelectorAll(".pay-reject-btn").forEach((btn) => {
    btn.onclick = async () => {
      const card = btn.closest("[data-pay-id]");
      const req = pending.find((x) => x.id === card.dataset.payId);
      if (!req) return;
      const reasonInput = card.querySelector(".pay-reject-reason");
      const reason = reasonInput.value.trim();
      if (!reason) {
        toast(t("payNeedReason"));
        reasonInput.focus();
        return;
      }
      btn.disabled = true;
      const approveBtn = card.querySelector(".pay-approve-btn");
      if (approveBtn) approveBtn.disabled = true;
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
        reasonInput.value = "";
        toast(t("payRejectedToast", { name: req.userName }));
      } catch (err) {
        btn.disabled = false;
        if (approveBtn) approveBtn.disabled = false;
        toast(`${t("commonError")}: ${err.message}`);
      }
    };
  });
}
