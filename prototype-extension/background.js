chrome.runtime.onInstalled.addListener(() => {
  chrome.contextMenus.create({ id: 'lookup', title: 'Найти в EnToRu', contexts: ['selection'] });
});

let fallbackWindowId;
let fallbackWork = Promise.resolve();
async function openFallback(word) {
  const url = chrome.runtime.getURL(`result.html?${new URLSearchParams({ word, standalone: '1' })}`);
  if (!fallbackWindowId) {
    const windows = await chrome.windows.getAll({ populate: true, windowTypes: ['popup'] });
    const existing = windows.find(window => window.tabs?.some(tab => tab.url?.startsWith(chrome.runtime.getURL('result.html?')) && new URL(tab.url).searchParams.get('standalone') === '1'));
    fallbackWindowId = existing?.id;
  }
  if (fallbackWindowId) {
    try {
      const window = await chrome.windows.get(fallbackWindowId, { populate: true });
      if (window.tabs?.[0]) {
        await chrome.tabs.update(window.tabs[0].id, { url });
        await chrome.windows.update(fallbackWindowId, { focused: true });
        return;
      }
    } catch { fallbackWindowId = undefined; }
  }
  const window = await chrome.windows.create({ url, type: 'popup', width: 450, height: 600 });
  fallbackWindowId = window.id;
}
chrome.windows.onRemoved.addListener(id => { if (id === fallbackWindowId) fallbackWindowId = undefined; });
chrome.contextMenus.onClicked.addListener(async (info, tab) => {
  if (info.menuItemId !== 'lookup') return;
  const word = (info.selectionText || '').trim().slice(0, 100);
  try { if (tab?.id && (await chrome.tabs.sendMessage(tab.id, { type: 'entoru-lookup', word }, { frameId: info.frameId ?? 0 }))?.opened) return; } catch { /* Browser pages cannot host content scripts. */ }
  fallbackWork = fallbackWork.catch(() => {}).then(() => openFallback(word));
  await fallbackWork;
});
