const { app, BrowserWindow, WebContentsView, ipcMain, shell, Menu, nativeTheme } = require("electron");
const path = require("path");

const TABS = [
  { title: "Portal", url: "https://imsnsit.org/imsnsit/" },
  { title: "Notices", url: "https://www.imsnsit.org/imsnsit/notifications.php" },
];
const TOP = 60; // height of the app bar in the shell UI

let win = null;
const views = [];
const loaded = [false, false];
let active = 0;

function isOurs(u) {
  try {
    const h = new URL(u).hostname;
    return h === "imsnsit.org" || h.endsWith(".imsnsit.org");
  } catch {
    return false;
  }
}

function layout() {
  if (!win || win.isDestroyed()) return;
  const [w, h] = win.getContentSize();
  views.forEach((v, i) => {
    v.setVisible(i === active);
    v.setBounds({ x: 0, y: TOP, width: Math.max(w, 0), height: Math.max(h - TOP, 0) });
  });
}

function sendState() {
  if (!win || win.isDestroyed() || !views[active]) return;
  const wc = views[active].webContents;
  win.webContents.send("state", {
    active,
    loading: wc.isLoading(),
    canGoBack: wc.navigationHistory.canGoBack(),
  });
}

function select(i) {
  if (i < 0 || i >= views.length) return;
  active = i;
  if (!loaded[i]) {
    loaded[i] = true;
    views[i].webContents.loadURL(TABS[i].url);
  }
  layout();
  sendState();
}

function goBack() {
  const h = views[active].webContents.navigationHistory;
  if (h.canGoBack()) h.goBack();
}

function reload() {
  const wc = views[active].webContents;
  const u = wc.getURL();
  if (!u || u.startsWith("file:")) wc.loadURL(TABS[active].url);
  else wc.reload();
}

function hotkeys(wc) {
  wc.on("before-input-event", (e, input) => {
    if (input.type !== "keyDown") return;
    const ctrl = input.control || input.meta;
    const k = (input.key || "").toLowerCase();
    if (ctrl && k === "1") { select(0); e.preventDefault(); }
    else if (ctrl && k === "2") { select(1); e.preventDefault(); }
    else if ((ctrl && k === "r") || input.key === "F5") { reload(); e.preventDefault(); }
    else if (input.alt && input.key === "ArrowLeft") { goBack(); e.preventDefault(); }
  });
}

function wire(wc, i) {
  wc.setWindowOpenHandler(({ url }) => {
    if (isOurs(url)) wc.loadURL(url);
    else if (/^https?:/i.test(url)) shell.openExternal(url);
    return { action: "deny" };
  });

  wc.on("will-navigate", (e, url) => {
    if (url.startsWith("file:")) return;
    if (/^https?:/i.test(url) && !isOurs(url)) {
      e.preventDefault();
      shell.openExternal(url);
    }
  });

  wc.on("did-fail-load", (_e, code, desc, url, isMain) => {
    if (!isMain || code === -3 || String(url).startsWith("file:")) return;
    wc.loadFile(path.join(__dirname, "ui", "error.html"), {
      query: { u: url, d: desc },
    });
  });

  ["did-start-loading", "did-stop-loading", "did-navigate", "did-navigate-in-page"].forEach((ev) =>
    wc.on(ev, () => { if (i === active) sendState(); })
  );

  hotkeys(wc);
}

function createWindow() {
  win = new BrowserWindow({
    width: 1100,
    height: 760,
    minWidth: 720,
    minHeight: 520,
    title: "NSIT Portal",
    backgroundColor: nativeTheme.shouldUseDarkColors ? "#161a23" : "#ffffff",
    autoHideMenuBar: true,
    webPreferences: { preload: path.join(__dirname, "preload.js") },
  });
  win.setMenuBarVisibility(false);
  win.loadFile(path.join(__dirname, "ui", "index.html"));
  hotkeys(win.webContents);

  TABS.forEach((_t, i) => {
    const v = new WebContentsView({ webPreferences: { partition: "persist:nsit" } });
    win.contentView.addChildView(v);
    views.push(v);
    wire(v.webContents, i);
  });

  win.on("resize", layout);
  win.webContents.on("did-finish-load", sendState);
  win.on("closed", () => { win = null; });

  select(0);
}

ipcMain.on("select", (_e, i) => select(Number(i)));
ipcMain.on("back", goBack);
ipcMain.on("reload", reload);

if (!app.requestSingleInstanceLock()) {
  app.quit();
} else {
  app.on("second-instance", () => {
    if (win) { if (win.isMinimized()) win.restore(); win.focus(); }
  });
  app.whenReady().then(() => {
    Menu.setApplicationMenu(null);
    createWindow();
  });
  app.on("window-all-closed", () => app.quit());
}
