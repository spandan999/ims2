const tabs = Array.from(document.querySelectorAll(".tab"));
const back = document.getElementById("back");
const reload = document.getElementById("reload");
const prog = document.getElementById("prog");

tabs.forEach((t, i) => t.addEventListener("click", () => window.api.select(i)));
back.addEventListener("click", () => window.api.back());
reload.addEventListener("click", () => window.api.reload());

window.api.onState((s) => {
  tabs.forEach((t, i) => t.classList.toggle("active", i === s.active));
  back.disabled = !s.canGoBack;
  prog.classList.toggle("on", !!s.loading);
});
