/* Remember the language someone picks in the menu, so the English page does not send them back to Japanese. */
document.querySelectorAll(".langs a[hreflang]").forEach(function (a) {
  a.addEventListener("click", function () {
    try { localStorage.setItem("saipen-site-lang", a.getAttribute("hreflang").slice(0, 2)); } catch (e) {}
  });
});
