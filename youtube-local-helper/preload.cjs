const {contextBridge, ipcRenderer}=require("electron");
contextBridge.exposeInMainWorld("yoump3", {chooseFolder:()=>ipcRenderer.invoke("choose-download-folder"),openFolder:path=>ipcRenderer.invoke("open-download-folder",path)});
