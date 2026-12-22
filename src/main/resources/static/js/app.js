// HarvesterHUb browser usability enhancements (no authoritative financial math)
document.addEventListener("DOMContentLoaded", function () {
  // Mobile sidebar drawer toggle
  const toggleBtn = document.getElementById("sidebarToggle");
  const sidebar = document.getElementById("hhSidebar");
  const backdrop = document.getElementById("hhBackdrop");

  function closeSidebar() {
    if (sidebar) sidebar.classList.remove("open");
    if (backdrop) backdrop.classList.remove("open");
  }

  if (toggleBtn && sidebar) {
    toggleBtn.addEventListener("click", function () {
      sidebar.classList.toggle("open");
      if (backdrop) backdrop.classList.toggle("open");
    });
  }
  if (backdrop) {
    backdrop.addEventListener("click", closeSidebar);
  }

  // Live preview of work entry charge (server always recalculates authoritatively with BigDecimal)
  const areaInput = document.getElementById("workLandArea");
  const rateInput = document.getElementById("workAgreedRate");
  const previewEl = document.getElementById("workChargePreview");
  if (areaInput && rateInput && previewEl) {
    const updatePreview = () => {
      const a = parseFloat(areaInput.value) || 0;
      const r = parseFloat(rateInput.value) || 0;
      const total = a * r;
      previewEl.textContent = "Estimated charge: ₹" + total.toLocaleString("en-IN", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
      });
    };
    areaInput.addEventListener("input", updatePreview);
    rateInput.addEventListener("input", updatePreview);
    updatePreview();
  }

  // Confirmation dialogs for consequential forms
  document.querySelectorAll("form[data-confirm]").forEach(function (form) {
    form.addEventListener("submit", function (e) {
      const msg = form.getAttribute("data-confirm");
      if (msg && !window.confirm(msg)) {
        e.preventDefault();
      }
    });
  });

  // Auto-dismiss alerts cleanly after 7 seconds
  document.querySelectorAll(".hh-alert[data-autohide='true']").forEach(function (el) {
    setTimeout(function () {
      el.style.transition = "opacity 220ms ease";
      el.style.opacity = "0";
      setTimeout(function () { el.remove(); }, 240);
    }, 7000);
  });
});
