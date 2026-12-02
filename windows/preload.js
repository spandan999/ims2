const { contextBridge, ipcRenderer } = require("electron");

contextBridge.exposeInMainWorld("api", {
  select: (i) => ipcRenderer.send("select", i),
  back: () => ipcRenderer.send("back"),
  reload: () => ipcRenderer.send("reload"),
  onState: (cb) => ipcRenderer.on("state", (_e, s) => cb(s)),
});
