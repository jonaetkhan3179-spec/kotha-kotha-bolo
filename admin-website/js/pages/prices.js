import { db, doc, setDoc, serverTimestamp, escapeHtml, toast } from "../firebase-init.js";
import { t } from "../i18n.js";

const COIN_PACKS = [
  { id: "coin_80", label: "100 Coins (7 Days)" },
  { id: "coin_100", label: "130 Coins (10 Days)" },
  { id: "coin_200", label: "250 Coins (15 Days)" },
  { id: "coin_350", label: "420 Coins (20 Days)" },
  { id: "coin_500", label: "600 Coins (30 Days)" },
  { id: "coin_1000", label: "1300 Coins (60 Days)" }
];
const SUB_PACKS = [
  { id: "sub_3", label: "3 Days VIP" },
  { id: "sub_7", label: "7 Days VIP" },
  { id: "sub_15", label: "15 Days VIP" },
  { id: "sub_30", label: "30 Days VIP" }
];

export function renderPrices(container, ctx) {
  const cfg = ctx.data.appConfig || {};
  const coinPrices = cfg.coinPackagePrices || [80, 100, 200, 350, 500, 1000];
  const subPrices = cfg.subscribePackagePrices || [500, 1000, 2000, 3000];

  container.innerHTML = `
    <div class="grid-2">
      <div class="panel">
        <h3>${escapeHtml(t("pricesCoinHeading"))}</h3>
        ${COIN_PACKS.map(
          (p, i) => `
          <div class="field">
            <label>${p.label}</label>
            <input type="number" id="coin-price-${i}" class="coin-price-input" min="1" value="${Number(coinPrices[i] ?? 100)}" />
          </div>
        `
        ).join("")}
      </div>
      <div class="panel">
        <h3>${escapeHtml(t("pricesSubHeading"))}</h3>
        ${SUB_PACKS.map(
          (p, i) => `
          <div class="field">
            <label>${p.label}</label>
            <input type="number" id="sub-price-${i}" class="sub-price-input" min="1" value="${Number(subPrices[i] ?? 500)}" />
          </div>
        `
        ).join("")}
      </div>
    </div>
    <button id="save-prices-btn" class="btn btn-primary">${escapeHtml(t("pricesSaveBtn"))}</button>
  `;

  document.getElementById("save-prices-btn").onclick = async () => {
    const newCoins = Array.from(container.querySelectorAll(".coin-price-input")).map((el) =>
      Math.max(1, parseInt(el.value || "80", 10))
    );
    const newSubs = Array.from(container.querySelectorAll(".sub-price-input")).map((el) =>
      Math.max(1, parseInt(el.value || "500", 10))
    );
    try {
      await setDoc(
        doc(db, "app_config", "global"),
        {
          coinPackagePrices: newCoins,
          subscribePackagePrices: newSubs,
          maintenanceMode: Boolean(cfg.maintenanceMode),
          updatedAt: serverTimestamp()
        },
        { merge: true }
      );
      toast(t("pricesSavedToast"));
    } catch (err) {
      toast(`${t("commonError")}: ${err.message}`);
    }
  };
}
