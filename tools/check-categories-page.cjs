const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const { randomUUID } = require('node:crypto');
class Element {
  constructor() { this.value = ''; this.textContent = ''; this.checked = false; this.hidden = false; this.children = []; this.listeners = {}; }
  addEventListener(event, fn) { this.listeners[event] = fn; }
  replaceChildren() { this.children = []; this.value = ''; }
  add(item) { this.children.push(item); if (this.children.length === 1) this.value = item.value; }
  append(...items) { this.children.push(...items); }
  showModal() {}
  close() {}
  querySelectorAll(query) { return query === 'input:checked' ? this.children.flatMap(label => label.children).filter(x => x.type === 'checkbox' && x.checked) : []; }
}
const elements = new Map();
const el = id => { if (!elements.has(id)) elements.set(id, new Element()); return elements.get(id); };
const files = new Map();
let storage = { words: [{ word: 'chair', translation: 'стул' }, { word: 'table', translation: 'стол' }], syncKnown: { chair: { head: 'base', translation: 'стул' }, table: { head: 'base', translation: 'стол' } } };
for (const item of storage.words) files.set(randomUUID(), { name: `entoru-word-v1-${item.word}.json`, data: { schemaVersion: 1, ...item } });
const context = {
  URLSearchParams, crypto: { randomUUID },
  Option: class { constructor(text, value) { this.text = text; this.value = value; } },
  document: { querySelector: el, createElement: () => new Element(), createTextNode: text => ({ textContent: text }) },
  chrome: { identity: { getAuthToken: async () => ({ token: 'test' }) }, storage: { local: {
    get: async keys => Object.fromEntries((Array.isArray(keys) ? keys : [keys]).filter(key => key in storage).map(key => [key, structuredClone(storage[key])])),
    set: async values => Object.assign(storage, structuredClone(values)),
  } } },
  fetch: async (url, options) => {
    assert.equal(options.headers.Authorization, 'Bearer test');
    if (url.startsWith('https://www.googleapis.com/upload/')) {
      const [metadata, data] = options.body.split('\r\n').filter(line => line.startsWith('{')).map(line => JSON.parse(line));
      const id = randomUUID(); files.set(id, { name: metadata.name, data });
      return { ok: true, json: async () => ({ id, name: metadata.name }) };
    }
    const u = new URL(url);
    if (u.searchParams.get('alt') === 'media') return { ok: true, json: async () => structuredClone(files.get(decodeURIComponent(u.pathname.split('/').pop())).data) };
    const q = u.searchParams.get('q');
    const exact = q.match(/name = '([^']+)'/), prefix = q.match(/name contains '([^']+)'/);
    const found = [...files].filter(([, file]) => exact ? file.name === exact[1] : file.name.startsWith(prefix[1])).map(([id, file]) => ({ id, name: file.name }));
    return { ok: true, json: async () => ({ files: found }) };
  },
};
vm.runInNewContext(['word-revisions.js', 'categories-core.js', 'categories-page.js'].map(f => fs.readFileSync(`prototype-extension/${f}`, 'utf8')).join('\n') + '\nthis.api = { readCategories, readCategoryWord };', context);
const click = id => el(id).listeners.click();
const tick = () => new Promise(resolve => setImmediate(resolve));
(async () => {
  await tick(); // Let the automatic, non-interactive initial load finish.
  await click('#load-lists');
  el('#list-name').value = 'Мебель'; await click('#create-list');
  for (const label of el('#list-members').children) label.children[0].checked = true;
  await click('#save-list-members');
  el('#list-name').value = 'Быт'; await click('#create-list');
  for (const label of el('#list-members').children) label.children[0].checked = label.children[0].value === 'chair';
  await click('#save-list-members');
  let state = await context.api.readCategories('test');
  assert.equal(state.lists.length, 2);
  const furniture = state.lists.find(x => x.name === 'Мебель');
  const home = state.lists.find(x => x.name === 'Быт');
  el('#list-select').value = furniture.id; await el('#list-select').listeners.change();
  el('#merge-target').value = home.id; await click('#merge-lists');
  state = await context.api.readCategories('test');
  assert.equal(state.lists.find(x => x.id === home.id).words.length, 2);
  // Undo the merge with the normal membership editor, leaving chair in both lists.
  el('#list-select').value = home.id; await el('#list-select').listeners.change();
  for (const label of el('#list-members').children) label.children[0].checked = label.children[0].value === 'chair';
  await click('#save-list-members');
  el('#list-select').value = furniture.id; await el('#list-select').listeners.change();
  click('#delete-list'); el('#delete-exclusive').checked = true;
  await el('#delete-category-form').listeners.submit({ preventDefault() {} });
  state = await context.api.readCategories('test');
  assert.equal(state.lists.length, 1);
  assert.equal((await context.api.readCategoryWord('test', 'table')).translation, null);
  assert.equal((await context.api.readCategoryWord('test', 'chair')).translation, 'стул');
  assert.match(el('#list-status').textContent, /Список удалён/);
  const prior = state.head;
  for (const lists of [state.lists, []]) {
    const opId = randomUUID();
    files.set(randomUUID(), { name: `entoru-categories-v1-${opId}.json`, data: { schemaVersion: 1, opId, parents: [prior], lists } });
  }
  await click('#load-lists');
  assert.equal(el('#resolve-lists').hidden, false);
  click('#resolve-lists');
  const keepIndex = el('#category-conflict-choice').children.findIndex(option => option.text.includes('Быт'));
  assert.notEqual(keepIndex, -1);
  el('#category-conflict-choice').value = String(keepIndex);
  await el('#category-conflict-form').listeners.submit({ preventDefault() {} });
  state = await context.api.readCategories('test');
  assert.equal(state.conflict, false);
  assert.equal(state.lists[0].name, 'Быт');
  fs.mkdirSync('.test-out', { recursive: true });
  fs.writeFileSync('.test-out/categories-from-chrome.json', JSON.stringify([...files.values()].filter(file => file.name.startsWith('entoru-categories-v1-')).map(file => file.data)));
  console.log('Chrome categories: create, membership, merge, exclusive deletion and shared-word preservation verified with a simulated Drive.');
})().catch(error => { console.error(error); process.exitCode = 1; });
