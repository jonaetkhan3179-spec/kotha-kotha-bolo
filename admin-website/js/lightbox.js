import { escapeHtml } from "./firebase-init.js";
import { t } from "./i18n.js";

let keyHandler = null;
let moveHandler = null;
let upHandler = null;

export function closeImageLightbox() {
  const root = document.getElementById("lightbox-root");
  if (keyHandler) {
    window.removeEventListener("keydown", keyHandler);
    keyHandler = null;
  }
  if (moveHandler) {
    window.removeEventListener("mousemove", moveHandler);
    moveHandler = null;
  }
  if (upHandler) {
    window.removeEventListener("mouseup", upHandler);
    upHandler = null;
  }
  if (!root) return;
  root.classList.add("hidden");
  root.innerHTML = "";
}

/**
 * Opens a fullscreen zoomable lightbox supporting buttons, mouse wheel, drag pan,
 * and mobile pinch-to-zoom + double-tap zoom.
 * @param {Array<{src: string, title?: string}>} rawImages
 * @param {number} startIndex
 */
export function openImageLightbox(rawImages, startIndex = 0) {
  const root = document.getElementById("lightbox-root");
  if (!root) return;

  const images = (rawImages || []).filter((item) => item && item.src);
  if (images.length === 0) return;

  closeImageLightbox();

  let index = Math.max(0, Math.min(startIndex, images.length - 1));
  let scale = 1;
  let tx = 0;
  let ty = 0;

  const MIN_SCALE = 0.5;
  const MAX_SCALE = 5;

  const hasMultiple = images.length > 1;
  root.innerHTML = `
    <div class="lightbox-topbar">
      <div class="lightbox-title-wrap">
        <span id="lb-title" class="lightbox-title"></span>
        ${hasMultiple ? `<span id="lb-counter" class="lightbox-counter"></span>` : ""}
      </div>
      <button id="lb-close-btn" type="button" class="lightbox-close-btn" aria-label="${escapeHtml(t("commonClose"))}">&#10005;</button>
    </div>

    <div id="lb-stage" class="lightbox-stage">
      ${
        hasMultiple
          ? `<button id="lb-prev-btn" type="button" class="lightbox-nav-btn lightbox-nav-prev" aria-label="${escapeHtml(t("lbPrev"))}">&#8249;</button>`
          : ""
      }
      <img id="lb-img" class="lightbox-img" src="" alt="Full preview" draggable="false" />
      ${
        hasMultiple
          ? `<button id="lb-next-btn" type="button" class="lightbox-nav-btn lightbox-nav-next" aria-label="${escapeHtml(t("lbNext"))}">&#8250;</button>`
          : ""
      }
    </div>

    <div class="lightbox-toolbar">
      <div class="lightbox-controls">
        <button id="lb-zoom-out" type="button" class="lightbox-ctrl-btn">&minus; ${escapeHtml(t("lbZoomOut"))}</button>
        <span id="lb-zoom-badge" class="lightbox-zoom-badge">100%</span>
        <button id="lb-zoom-in" type="button" class="lightbox-ctrl-btn">+ ${escapeHtml(t("lbZoomIn"))}</button>
        <button id="lb-zoom-reset" type="button" class="lightbox-ctrl-btn">${escapeHtml(t("lbResetZoom"))}</button>
      </div>
      <div class="small" style="color:#c9bfd8;text-align:center">${escapeHtml(t("lbPinchHint"))}</div>
    </div>
  `;

  root.classList.remove("hidden");

  const titleEl = root.querySelector("#lb-title");
  const counterEl = root.querySelector("#lb-counter");
  const imgEl = root.querySelector("#lb-img");
  const stageEl = root.querySelector("#lb-stage");
  const zoomBadgeEl = root.querySelector("#lb-zoom-badge");
  const prevBtn = root.querySelector("#lb-prev-btn");
  const nextBtn = root.querySelector("#lb-next-btn");

  function applyTransform() {
    if (scale <= 1) {
      tx = 0;
      ty = 0;
    } else {
      const maxOffsetX = (window.innerWidth * (scale - 1)) / 2 + 80;
      const maxOffsetY = (window.innerHeight * (scale - 1)) / 2 + 80;
      tx = Math.max(-maxOffsetX, Math.min(maxOffsetX, tx));
      ty = Math.max(-maxOffsetY, Math.min(maxOffsetY, ty));
    }
    imgEl.style.transform = `translate3d(${tx}px, ${ty}px, 0) scale(${scale})`;
    zoomBadgeEl.textContent = `${Math.round(scale * 100)}%`;
  }

  function resetTransform() {
    scale = 1;
    tx = 0;
    ty = 0;
    applyTransform();
  }

  function setScale(nextScale) {
    scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, nextScale));
    applyTransform();
  }

  function showSlide(nextIdx) {
    index = (nextIdx + images.length) % images.length;
    const item = images[index];
    imgEl.src = item.src;
    imgEl.alt = item.title || "Image";
    titleEl.textContent = item.title || "";
    if (counterEl) {
      counterEl.textContent = `${index + 1} / ${images.length}`;
    }
    resetTransform();
  }

  root.querySelector("#lb-close-btn").onclick = closeImageLightbox;
  root.querySelector("#lb-zoom-in").onclick = () => setScale(scale + 0.5);
  root.querySelector("#lb-zoom-out").onclick = () => setScale(scale - 0.5);
  root.querySelector("#lb-zoom-reset").onclick = resetTransform;

  if (prevBtn) {
    prevBtn.onclick = (e) => {
      e.stopPropagation();
      showSlide(index - 1);
    };
  }
  if (nextBtn) {
    nextBtn.onclick = (e) => {
      e.stopPropagation();
      showSlide(index + 1);
    };
  }

  // Wheel zoom on desktop
  stageEl.addEventListener(
    "wheel",
    (e) => {
      e.preventDefault();
      const delta = e.deltaY < 0 ? 0.25 : -0.25;
      setScale(scale + delta);
    },
    { passive: false }
  );

  // Double click zoom toggle on desktop
  stageEl.addEventListener("dblclick", (e) => {
    if (e.target.closest(".lightbox-nav-btn")) return;
    if (scale > 1.1) {
      resetTransform();
    } else {
      setScale(2.5);
    }
  });

  // Mouse drag pan on desktop
  let mouseDragging = false;
  let dragStartX = 0;
  let dragStartY = 0;
  let startTx = 0;
  let startTy = 0;

  stageEl.addEventListener("mousedown", (e) => {
    if (e.target.closest(".lightbox-nav-btn")) return;
    if (scale <= 1) return;
    mouseDragging = true;
    stageEl.classList.add("grabbing");
    dragStartX = e.clientX;
    dragStartY = e.clientY;
    startTx = tx;
    startTy = ty;
  });

  moveHandler = (e) => {
    if (!mouseDragging) return;
    tx = startTx + (e.clientX - dragStartX);
    ty = startTy + (e.clientY - dragStartY);
    applyTransform();
  };
  window.addEventListener("mousemove", moveHandler);

  upHandler = () => {
    mouseDragging = false;
    stageEl.classList.remove("grabbing");
  };
  window.addEventListener("mouseup", upHandler);

  // Touch pinch-to-zoom, 1-finger pan, and double-tap on mobile
  let pinchStartDist = 0;
  let pinchStartScale = 1;
  let touchDragging = false;
  let touchStartX = 0;
  let touchStartY = 0;
  let touchStartTx = 0;
  let touchStartTy = 0;
  let lastTapAt = 0;

  function touchDistance(t1, t2) {
    return Math.hypot(t2.clientX - t1.clientX, t2.clientY - t1.clientY);
  }

  stageEl.addEventListener(
    "touchstart",
    (e) => {
      if (e.target.closest(".lightbox-nav-btn")) return;
      if (e.touches.length === 2) {
        touchDragging = false;
        pinchStartDist = touchDistance(e.touches[0], e.touches[1]);
        pinchStartScale = scale;
      } else if (e.touches.length === 1) {
        const now = Date.now();
        if (now - lastTapAt < 280) {
          lastTapAt = 0;
          if (scale > 1.1) resetTransform();
          else setScale(2.5);
          return;
        }
        lastTapAt = now;
        if (scale > 1) {
          touchDragging = true;
          touchStartX = e.touches[0].clientX;
          touchStartY = e.touches[0].clientY;
          touchStartTx = tx;
          touchStartTy = ty;
        }
      }
    },
    { passive: false }
  );

  stageEl.addEventListener(
    "touchmove",
    (e) => {
      if (e.touches.length === 2 && pinchStartDist > 0) {
        e.preventDefault();
        const dist = touchDistance(e.touches[0], e.touches[1]);
        setScale(pinchStartScale * (dist / pinchStartDist));
      } else if (e.touches.length === 1 && touchDragging && scale > 1) {
        e.preventDefault();
        tx = touchStartTx + (e.touches[0].clientX - touchStartX);
        ty = touchStartTy + (e.touches[0].clientY - touchStartY);
        applyTransform();
      }
    },
    { passive: false }
  );

  stageEl.addEventListener("touchend", (e) => {
    if (e.touches.length < 2) {
      pinchStartDist = 0;
    }
    if (e.touches.length === 0) {
      touchDragging = false;
    }
  });

  stageEl.addEventListener("touchcancel", () => {
    pinchStartDist = 0;
    touchDragging = false;
  });

  // Keyboard shortcuts
  keyHandler = (e) => {
    if (e.key === "Escape") closeImageLightbox();
    else if (e.key === "ArrowLeft" && hasMultiple) showSlide(index - 1);
    else if (e.key === "ArrowRight" && hasMultiple) showSlide(index + 1);
    else if (e.key === "+" || e.key === "=") setScale(scale + 0.5);
    else if (e.key === "-") setScale(scale - 0.5);
    else if (e.key === "0") resetTransform();
  };
  window.addEventListener("keydown", keyHandler);

  showSlide(index);
}
