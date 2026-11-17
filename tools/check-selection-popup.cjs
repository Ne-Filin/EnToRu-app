const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
class Element {
  constructor(tag) { this.tag = tag; this.style = {}; this.listeners = {}; this.children = []; this.contentWindow = {}; }
  setAttribute(name, value) { this[name] = value; }
  removeAttribute(name) { delete this[name]; }
  append(...items) { this.children.push(...items); }
  addEventListener(type, fn) { this.listeners[type] = fn; }
  attachShadow() { this.shadow = new Element('shadow'); return this.shadow; }
}
const documentListeners = {}, windowListeners = {};
const html = new Element('html');
const selection = { toString: () => 'book', rangeCount: 1, getRangeAt: () => ({ getBoundingClientRect: () => ({ left: 100, top: 100, bottom: 120, width: 30, height: 20 }) }) };
const document = { documentElement: html, createElement: tag => new Element(tag), addEventListener: (type, fn) => { documentListeners[type] = fn; } };
let onMessage;
const chrome = { runtime: { getURL: path => `chrome-extension://example/${path.replace(/^\//, '')}`, onMessage: { addListener: fn => { onMessage = fn; } } } };
const window = { getSelection: () => selection, addEventListener: (type, fn) => { windowListeners[type] = fn; } };
vm.runInNewContext(fs.readFileSync('prototype-extension/selection-popup.js', 'utf8'), { document, window, chrome, innerWidth: 800, innerHeight: 700, URLSearchParams });
const host = html.children[0], [trigger, panel] = host.shadow.children;
assert.equal(panel.allow, 'translator', 'The embedded translator must be delegated permission');
documentListeners.mouseup({ target: {} });
assert.equal(trigger.style.display, 'block');
trigger.listeners.click();
assert.equal(panel.style.display, 'block');
assert.match(panel.src, /word=book&embedded=1/);
windowListeners.message({ source: {}, origin: 'chrome-extension://example', data: { type: 'entoru-close' } });
assert.equal(panel.style.display, 'block', 'Other frames cannot close the popup');
windowListeners.message({ source: panel.contentWindow, origin: 'chrome-extension://example', data: { type: 'entoru-close' } });
assert.equal(panel.style.display, 'none', 'Saving closes the popup');
onMessage({ type: 'entoru-lookup', word: 'chair' }, {}, () => {});
assert.match(panel.src, /word=chair/);
documentListeners.pointerdown({ target: {} });
assert.equal(panel.style.display, 'none', 'Clicking outside closes the popup');
console.log('Selection trigger, embedded popup, message validation and dismissal verified.');
