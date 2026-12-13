import {
  db,
  doc,
  setDoc,
  serverTimestamp,
  escapeHtml,
  toast
} from "../firebase-init.js";

export function renderPaymentSettings(container, ctx) {
  const cfg = ctx.data.appConfig || {};

  container.innerHTML = `
    <div class="panel">
      <h3>Payment Settings (All 8 Methods)</h3>
      <p class="muted small">
        Configure your live receiving numbers / accounts and withdraw fee percentages. All fields start empty until you enter and save your real accounts. Buying Coins or VIP always has 0% fee.
      </p>

      <div class="grid-2" style="margin-top:16px">
        <div class="panel" style="margin-bottom:0">
          <h3>bKash (Domestic)</h3>
          <div class="field">
            <label for="ps-bkash-merchant">bKash Merchant Number (Auto-Add Coins/VIP)</label>
            <input id="ps-bkash-merchant" type="text" placeholder="Enter bKash Merchant number" value="${escapeHtml(cfg.bkashMerchant || "")}" />
          </div>
          <div class="field">
            <label for="ps-bkash-personal">bKash Personal Number (Send Money + TrxID)</label>
            <input id="ps-bkash-personal" type="text" placeholder="Enter bKash Personal number" value="${escapeHtml(cfg.bkashPersonal || "")}" />
          </div>
          <div class="field">
            <label for="ps-bkash-fee">Withdraw Fee % (0 - 50)</label>
            <input id="ps-bkash-fee" type="number" step="0.5" min="0" max="50" value="${Number(cfg.bkashFeePercent ?? 4)}" />
          </div>
        </div>

        <div class="panel" style="margin-bottom:0">
          <h3>Nagad (Domestic)</h3>
          <div class="field">
            <label for="ps-nagad-merchant">Nagad Merchant Number (Auto-Add Coins/VIP)</label>
            <input id="ps-nagad-merchant" type="text" placeholder="Enter Nagad Merchant number" value="${escapeHtml(cfg.nagadMerchant || "")}" />
          </div>
          <div class="field">
            <label for="ps-nagad-personal">Nagad Personal Number (Send Money + TrxID)</label>
            <input id="ps-nagad-personal" type="text" placeholder="Enter Nagad Personal number" value="${escapeHtml(cfg.nagadPersonal || "")}" />
          </div>
          <div class="field">
            <label for="ps-nagad-fee">Withdraw Fee % (0 - 50)</label>
            <input id="ps-nagad-fee" type="number" step="0.5" min="0" max="50" value="${Number(cfg.nagadFeePercent ?? 3)}" />
          </div>
        </div>

        <div class="panel" style="margin-bottom:0">
          <h3>Rocket (Domestic)</h3>
          <div class="field">
            <label for="ps-rocket-merchant">Rocket Merchant Number (Auto-Add Coins/VIP)</label>
            <input id="ps-rocket-merchant" type="text" placeholder="Enter Rocket Merchant number" value="${escapeHtml(cfg.rocketMerchant || "")}" />
          </div>
          <div class="field">
            <label for="ps-rocket-personal">Rocket Personal Number (Send Money + TrxID)</label>
            <input id="ps-rocket-personal" type="text" placeholder="Enter Rocket Personal number" value="${escapeHtml(cfg.rocketPersonal || "")}" />
          </div>
          <div class="field">
            <label for="ps-rocket-fee">Withdraw Fee % (0 - 50)</label>
            <input id="ps-rocket-fee" type="number" step="0.5" min="0" max="50" value="${Number(cfg.rocketFeePercent ?? 3.5)}" />
          </div>
        </div>

        <div class="panel" style="margin-bottom:0">
          <h3>Bank Account (Domestic)</h3>
          <div class="field">
            <label for="ps-bank-account">Bank Account Name, Number & Branch</label>
            <input id="ps-bank-account" type="text" placeholder="Enter Bank account details" value="${escapeHtml(cfg.bankAccount || "")}" />
          </div>
          <div class="field">
            <label for="ps-bank-fee">Withdraw Fee % (0 - 50)</label>
            <input id="ps-bank-fee" type="number" step="0.5" min="0" max="50" value="${Number(cfg.bankFeePercent ?? 2.5)}" />
          </div>
        </div>

        <div class="panel" style="margin-bottom:0">
          <h3>mCash (Domestic)</h3>
          <div class="field">
            <label for="ps-mcash-number">mCash Personal Number</label>
            <input id="ps-mcash-number" type="text" placeholder="Enter mCash number" value="${escapeHtml(cfg.mcashNumber || "")}" />
          </div>
          <div class="field">
            <label for="ps-mcash-fee">Withdraw Fee % (0 - 50)</label>
            <input id="ps-mcash-fee" type="number" step="0.5" min="0" max="50" value="${Number(cfg.mcashFeePercent ?? 4.5)}" />
          </div>
        </div>

        <div class="panel" style="margin-bottom:0">
          <h3>Upay (Domestic)</h3>
          <div class="field">
            <label for="ps-upay-number">Upay Personal Number</label>
            <input id="ps-upay-number" type="text" placeholder="Enter Upay number" value="${escapeHtml(cfg.upayNumber || "")}" />
          </div>
          <div class="field">
            <label for="ps-upay-fee">Withdraw Fee % (0 - 50)</label>
            <input id="ps-upay-fee" type="number" step="0.5" min="0" max="50" value="${Number(cfg.upayFeePercent ?? 5)}" />
          </div>
        </div>

        <div class="panel" style="margin-bottom:0">
          <h3>Tap (Domestic)</h3>
          <div class="field">
            <label for="ps-tap-number">Tap Personal Number</label>
            <input id="ps-tap-number" type="text" placeholder="Enter Tap number" value="${escapeHtml(cfg.tapNumber || "")}" />
          </div>
          <div class="field">
            <label for="ps-tap-fee">Withdraw Fee % (0 - 50)</label>
            <input id="ps-tap-fee" type="number" step="0.5" min="0" max="50" value="${Number(cfg.tapFeePercent ?? 5)}" />
          </div>
        </div>

        <div class="panel" style="margin-bottom:0">
          <h3>Payoneer (Foreign Withdraw)</h3>
          <div class="field">
            <label for="ps-payoneer-email">Payoneer Payout Email / Reference</label>
            <input id="ps-payoneer-email" type="email" placeholder="Enter Payoneer email" value="${escapeHtml(cfg.payoneerEmail || "")}" />
          </div>
          <div class="field">
            <label for="ps-payoneer-fee">Payoneer Withdraw Fee % (0 - 50)</label>
            <input id="ps-payoneer-fee" type="number" step="0.5" min="0" max="50" value="${Number(cfg.payoneerFeePercent ?? 7)}" />
          </div>
          <p class="muted small">Withdraw requests require Main Admin approval before sending payout.</p>
        </div>

        <div class="panel" style="margin-bottom:0;grid-column:1 / -1">
          <h3>Visa &amp; Mastercard Card Details (In-App Coin / Subscribe)</h3>
          <p class="muted small" style="margin-bottom:10px">
            Users see these details when paying via Visa Card Payment or Mastercard Payment and submit a TrxID / Reference ID for your approval.
          </p>
          <div class="grid-2">
            <div class="field">
              <label for="ps-visa-card">Admin Visa Card Number (16 digit full number)</label>
              <input id="ps-visa-card" type="text" inputmode="numeric" maxlength="23" placeholder="Enter 16-digit Visa card number" value="${escapeHtml(cfg.visaCardNumber || "")}" />
            </div>
            <div class="field">
              <label for="ps-mastercard-num">Admin Mastercard Number (16 digit full number)</label>
              <input id="ps-mastercard-num" type="text" inputmode="numeric" maxlength="23" placeholder="Enter 16-digit Mastercard number" value="${escapeHtml(cfg.mastercardNumber || "")}" />
            </div>
            <div class="field">
              <label for="ps-card-holder">Admin Card Holder Name</label>
              <input id="ps-card-holder" type="text" maxlength="80" placeholder="Enter Card Holder Name" value="${escapeHtml(cfg.cardHolderName || "")}" />
            </div>
            <div class="field">
              <label for="ps-card-bank">Admin Bank Name (Example: Islami Bank)</label>
              <input id="ps-card-bank" type="text" maxlength="80" placeholder="Islami Bank" value="${escapeHtml(cfg.cardBankName || "")}" />
            </div>
            <div class="field">
              <label for="ps-card-swift">Admin SWIFT Code (Example: IBBLBDDH)</label>
              <input id="ps-card-swift" type="text" maxlength="20" placeholder="IBBLBDDH" value="${escapeHtml(cfg.cardSwiftCode || "")}" />
            </div>
          </div>
        </div>
      </div>

      <div style="margin-top:16px">
        <button id="save-payment-settings-btn" class="btn btn-primary">Save Payment Settings</button>
      </div>
    </div>
  `;

  const parseFee = (id, fallback) => {
    const num = parseFloat(document.getElementById(id).value);
    if (Number.isNaN(num)) return fallback;
    return Math.min(50, Math.max(0, num));
  };

  document.getElementById("save-payment-settings-btn").onclick = async () => {
    const visaDigits = document.getElementById("ps-visa-card").value.replace(/\D/g, "");
    const masterDigits = document.getElementById("ps-mastercard-num").value.replace(/\D/g, "");
    if (visaDigits && visaDigits.length !== 16) {
      toast("Admin Visa Card Number must be exactly 16 digits (or leave empty).");
      return;
    }
    if (masterDigits && masterDigits.length !== 16) {
      toast("Admin Mastercard Number must be exactly 16 digits (or leave empty).");
      return;
    }
    try {
      await setDoc(
        doc(db, "app_config", "global"),
        {
          maintenanceMode: Boolean(cfg.maintenanceMode),
          bkashMerchant: document.getElementById("ps-bkash-merchant").value.trim(),
          bkashPersonal: document.getElementById("ps-bkash-personal").value.trim(),
          bkashFeePercent: parseFee("ps-bkash-fee", 4),
          nagadMerchant: document.getElementById("ps-nagad-merchant").value.trim(),
          nagadPersonal: document.getElementById("ps-nagad-personal").value.trim(),
          nagadFeePercent: parseFee("ps-nagad-fee", 3),
          rocketMerchant: document.getElementById("ps-rocket-merchant").value.trim(),
          rocketPersonal: document.getElementById("ps-rocket-personal").value.trim(),
          rocketFeePercent: parseFee("ps-rocket-fee", 3.5),
          bankAccount: document.getElementById("ps-bank-account").value.trim(),
          bankFeePercent: parseFee("ps-bank-fee", 2.5),
          mcashNumber: document.getElementById("ps-mcash-number").value.trim(),
          mcashFeePercent: parseFee("ps-mcash-fee", 4.5),
          upayNumber: document.getElementById("ps-upay-number").value.trim(),
          upayFeePercent: parseFee("ps-upay-fee", 5),
          tapNumber: document.getElementById("ps-tap-number").value.trim(),
          tapFeePercent: parseFee("ps-tap-fee", 5),
          payoneerEmail: document.getElementById("ps-payoneer-email").value.trim(),
          payoneerFeePercent: parseFee("ps-payoneer-fee", 7),
          visaCardNumber: visaDigits,
          mastercardNumber: masterDigits,
          cardHolderName: document.getElementById("ps-card-holder").value.trim(),
          cardBankName: document.getElementById("ps-card-bank").value.trim(),
          cardSwiftCode: document.getElementById("ps-card-swift").value.trim().toUpperCase(),
          updatedAt: serverTimestamp()
        },
        { merge: true }
      );
      toast("Payment numbers, Visa/Mastercard details & fees synced live to app!");
    } catch (err) {
      toast(`Error: ${err.message}`);
    }
  };
}
