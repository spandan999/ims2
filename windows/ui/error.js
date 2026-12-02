const q = new URLSearchParams(location.search);
const target = q.get("u") || "";
document.getElementById("detail").textContent = q.get("d") || "";
document.getElementById("retry").addEventListener("click", () => {
  if (/^https?:\/\//i.test(target)) location.replace(target);
});
