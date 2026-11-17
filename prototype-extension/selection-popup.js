(() => {
  const host = document.createElement('div');
  const root = host.attachShadow({ mode: 'closed' });
  Object.assign(host.style, { position: 'fixed', inset: '0', zIndex: '2147483647', pointerEvents: 'none' });
  const trigger = document.createElement('button');
  trigger.type = 'button';
  trigger.setAttribute('aria-label', 'Перевести выделенное слово в EnToRu');
  trigger.title = 'Перевести в EnToRu';
  Object.assign(trigger.style, { display: 'none', position: 'fixed', pointerEvents: 'auto', width: '36px', height: '36px', border: '2px solid white', borderRadius: '12px', background: '#315d50', color: 'white', boxShadow: '0 4px 18px #0003', cursor: 'pointer', font: '700 17px system-ui' });
  trigger.textContent = 'E↗';
  const panel = document.createElement('iframe');
  panel.title = 'EnToRu — перевод слова';
  panel.setAttribute('allow', 'translator');
  Object.assign(panel.style, { display: 'none', position: 'fixed', pointerEvents: 'auto', width: 'min(390px, calc(100vw - 20px))', height: 'min(560px, calc(100vh - 20px))', border: '1px solid #dce4dc', borderRadius: '18px', background: '#f7f9f5', boxShadow: '0 16px 50px #182f2438' });
  root.append(trigger, panel);
  (document.documentElement || document).append(host);
  let word = '';
  let anchor = null;
  function close() { trigger.style.display = 'none'; panel.style.display = 'none'; panel.removeAttribute('src'); }
  function position(element, rect, width, height) {
    const left = Math.max(10, Math.min(rect.left, innerWidth - width - 10));
    const below = rect.bottom + 8;
    const top = below + height <= innerHeight - 10 ? below : Math.max(10, rect.top - height - 8);
    element.style.left = `${left}px`; element.style.top = `${top}px`;
  }
  function open(selected, rect) {
    if (!/^[a-z]{1,100}$/i.test(selected)) return;
    word = selected.toLowerCase(); anchor = rect || { left: innerWidth / 2 - 195, top: 10, bottom: 10 };
    trigger.style.display = 'none';
    position(panel, anchor, Math.min(390, innerWidth - 20), Math.min(560, innerHeight - 20));
    panel.src = chrome.runtime.getURL(`result.html?${new URLSearchParams({ word, embedded: '1' })}`);
    panel.style.display = 'block';
  }
  function selectionChanged(event) {
    if (event.target === host || event.target?.closest?.('input, textarea, [contenteditable="true"]')) return;
    const selection = window.getSelection();
    const value = selection?.toString().trim() || '';
    if (!/^[a-z]{1,100}$/i.test(value) || !selection.rangeCount) { if (panel.style.display === 'none') trigger.style.display = 'none'; return; }
    const rect = selection.getRangeAt(0).getBoundingClientRect();
    if (!rect.width && !rect.height) return;
    close(); word = value; anchor = rect;
    position(trigger, rect, 36, 36); trigger.style.display = 'block';
  }
  trigger.addEventListener('pointerdown', event => event.preventDefault());
  trigger.addEventListener('click', () => open(word, anchor));
  document.addEventListener('mouseup', selectionChanged);
  document.addEventListener('keyup', event => { if (event.key === 'Escape') close(); else if (event.shiftKey) selectionChanged(event); });
  document.addEventListener('pointerdown', event => { if (event.target !== host) close(); }, true);
  window.addEventListener('message', event => {
    if (event.source === panel.contentWindow && event.origin === chrome.runtime.getURL('/').replace(/\/$/, '') && event.data?.type === 'entoru-close') close();
  });
  chrome.runtime.onMessage.addListener((message, _sender, sendResponse) => {
    if (message?.type !== 'entoru-lookup') return;
    const selection = window.getSelection();
    const rect = selection?.rangeCount ? selection.getRangeAt(0).getBoundingClientRect() : null;
    open((message.word || '').trim(), rect); sendResponse({ opened: true });
  });
})();
