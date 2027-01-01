// 🛑 One button. Click it on a site: that site holds still from now on. Click again: back to normal.
const nameOf = (host) => `still-${host}`;
const isOn = async (host) => (await chrome.scripting.getRegisteredContentScripts({ ids: [nameOf(host)] })).length > 0;
const badge = (tabId, on) => {
  chrome.action.setBadgeText({ tabId, text: on ? "ON" : "" });
  chrome.action.setBadgeBackgroundColor({ tabId, color: "#7c3aed" });
};

chrome.action.onClicked.addListener((tab) => {
  if (!/^https?:/.test(tab.url ?? "")) return;
  const { host, hostname, protocol } = new URL(tab.url);
  const origins = [`${protocol}//${hostname}/*`];
  // Asked for first, before anything else waits: Chrome only allows it right after a click.
  chrome.permissions.request({ origins }, async (yes) => {
    if (!yes) return;
    if (await isOn(host)) {
      await chrome.scripting.unregisterContentScripts({ ids: [nameOf(host)] });
      await chrome.permissions.remove({ origins });
    } else {
      await chrome.scripting.registerContentScripts([{
        id: nameOf(host), matches: origins, css: ["still.css"], js: ["still.js"],
        runAt: "document_start", allFrames: true, persistAcrossSessions: true,
      }]);
    }
    chrome.tabs.reload(tab.id);
  });
});

chrome.tabs.onUpdated.addListener(async (tabId, change, tab) => {
  if (change.status === "complete" && /^https?:/.test(tab.url ?? "")) badge(tabId, await isOn(new URL(tab.url).host));
});
