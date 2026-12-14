import {
  db,
  doc,
  collection,
  writeBatch,
  updateDoc,
  increment,
  serverTimestamp,
  escapeHtml,
  fmtTaka,
  fmtDate,
  toast
} from "../firebase-init.js";
import { t } from "../i18n.js";

export function renderWithdraws(container, ctx) {
  if (!ctx.isMainAdmin) {
    container.innerHTML = `<div class="alert alert-error">${escapeHtml(t("mainAdminOnly"))}</div>`;
    return;
  }

  const withdraws = ctx.data.withdraws || [];
  const pending = withdraws.filter((w) => w.status === "PENDING" || w.status === "APPROVED");
  const done = withdraws.filter((w) => w.status === "MONEY_SENT" || w.status === "REJECTED").slice(0, 20);

  container.innerHTML = `
    <div class="panel">
      <h3>${escapeHtml(t("wdPendingHeading", { count: pending.length }))}</h3>
      ${
        pending.length === 0
          ? `<p class="muted">${escapeHtml(t("wdNoPending"))}</p>`
          : `<div class="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>${escapeHtml(t("wdName"))}</th>
                    <th>${escapeHtml(t("commonAmount"))}</th>
                    <th>${escapeHtml(t("commonMethod"))}</th>
                    <th>${escapeHtml(t("wdAccount"))}</th>
                    <th>${escapeHtml(t("wdFee"))}</th>
                    <th>${escapeHtml(t("wdNetPayout"))}</th>
                    <th>${escapeHtml(t("commonStatus"))}</th>
                    <th>${escapeHtml(t("commonActions"))}</th>
                  </tr>
                </thead>
                <tbody>
                  ${pending
                    .map(
                      (w) => `
                    <tr data-withdraw-id="${escapeHtml(w.id)}">
                      <td><strong>${escapeHtml(w.userName)}</strong><div class="muted small">${fmtDate(w.createdAt)}</div></td>
                      <td>${fmtTaka(w.amountTaka)}</td>
                      <td>${escapeHtml(w.method)}</td>
                      <td>${escapeHtml(w.accountDetail)}</td>
                      <td>${escapeHtml(w.feePercent ?? 0)}% (${fmtTaka(w.feeTaka ?? 0)})</td>
                      <td><strong>${fmtTaka(w.netAmountTaka ?? w.amountTaka)}</strong></td>
                      <td><span class="pill pill-warn">${escapeHtml(w.status)}</span></td>
                      <td>
                        <div class="btn-row">
                          ${w.status === "PENDING" ? `<button class="btn btn-secondary btn-sm wd-approve">${escapeHtml(t("wdApproveBtn"))}</button>` : ""}
                          <button class="btn btn-success btn-sm wd-sent">${escapeHtml(t("wdSentBtn"))}</button>
                          <button class="btn btn-danger btn-sm wd-reject">${escapeHtml(t("wdRejectBtn"))}</button>
                        </div>
                      </td>
                    </tr>
                  `
                    )
                    .join("")}
                </tbody>
              </table>
            </div>`
      }
    </div>

    <div class="panel">
      <h3>${escapeHtml(t("wdCompletedHeading"))}</h3>
      <div class="table-wrap">
        <table>
          <thead><tr><th>${escapeHtml(t("wdName"))}</th><th>${escapeHtml(t("commonAmount"))}</th><th>${escapeHtml(t("wdNetPayout"))}</th><th>${escapeHtml(t("commonMethod"))}</th><th>${escapeHtml(t("wdAccount"))}</th><th>${escapeHtml(t("commonStatus"))}</th></tr></thead>
          <tbody>
            ${done
              .map(
                (w) => `
              <tr>
                <td>${escapeHtml(w.userName)}</td>
                <td>${fmtTaka(w.amountTaka)}</td>
                <td>${fmtTaka(w.netAmountTaka ?? w.amountTaka)}</td>
                <td>${escapeHtml(w.method)}</td>
                <td>${escapeHtml(w.accountDetail)}</td>
                <td><span class="pill ${w.status === "MONEY_SENT" ? "pill-ok" : "pill-danger"}">${escapeHtml(w.status)}</span></td>
              </tr>
            `
              )
              .join("")}
          </tbody>
        </table>
      </div>
    </div>
  `;

  container.querySelectorAll(".wd-approve").forEach((btn) => {
    btn.onclick = async () => {
      const id = btn.closest("[data-withdraw-id]").dataset.withdrawId;
      btn.disabled = true;
      try {
        await updateDoc(doc(db, "withdraw_requests", id), {
          status: "APPROVED",
          updatedAt: serverTimestamp()
        });
        toast(t("wdApprovedToast"));
      } catch (err) {
        btn.disabled = false;
        toast(`${t("commonError")}: ${err.message}`);
      }
    };
  });

  container.querySelectorAll(".wd-sent").forEach((btn) => {
    btn.onclick = async () => {
      const id = btn.closest("[data-withdraw-id]").dataset.withdrawId;
      const w = pending.find((x) => x.id === id);
      if (!w) return;
      btn.disabled = true;
      try {
        const batch = writeBatch(db);
        batch.update(doc(db, "withdraw_requests", id), {
          status: "MONEY_SENT",
          updatedAt: serverTimestamp()
        });
        batch.update(doc(db, "users", w.userId), {
          lockedWithdrawBalanceTaka: increment(-Number(w.amountTaka || 0)),
          updatedAt: serverTimestamp()
        });
        batch.set(doc(collection(db, "notifications")), {
          userId: w.userId,
          type: "WITHDRAW_SENT",
          title: "Withdraw Sent",
          message: `Your withdrawal of ${w.amountTaka} Taka (${w.method}) has been sent.`,
          reason: "",
          read: false,
          createdAt: serverTimestamp()
        });
        await batch.commit();
        toast(t("wdSentToast", { name: w.userName }));
      } catch (err) {
        btn.disabled = false;
        toast(`${t("commonError")}: ${err.message}`);
      }
    };
  });

  container.querySelectorAll(".wd-reject").forEach((btn) => {
    btn.onclick = async () => {
      const id = btn.closest("[data-withdraw-id]").dataset.withdrawId;
      const w = pending.find((x) => x.id === id);
      if (!w) return;
      btn.disabled = true;
      try {
        const batch = writeBatch(db);
        batch.update(doc(db, "withdraw_requests", id), {
          status: "REJECTED",
          updatedAt: serverTimestamp()
        });
        batch.update(doc(db, "users", w.userId), {
          withdrawBalanceTaka: increment(Number(w.amountTaka || 0)),
          lockedWithdrawBalanceTaka: increment(-Number(w.amountTaka || 0)),
          updatedAt: serverTimestamp()
        });
        batch.set(doc(collection(db, "notifications")), {
          userId: w.userId,
          type: "WITHDRAW_REJECTED",
          title: "Withdraw Rejected",
          message: "Your withdrawal was rejected and funds were returned to your balance.",
          reason: "",
          read: false,
          createdAt: serverTimestamp()
        });
        await batch.commit();
        toast(t("wdRejectedToast", { amt: fmtTaka(w.amountTaka), name: w.userName }));
      } catch (err) {
        btn.disabled = false;
        toast(`${t("commonError")}: ${err.message}`);
      }
    };
  });
}
