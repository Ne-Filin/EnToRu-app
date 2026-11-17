const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const { randomUUID } = require('node:crypto');
const elements = new Map();
function element(id) {
  if (!elements.has(id)) elements.set(id, { disabled: false, value: '', textContent: '', children: [], listeners: {}, addEventListener(name, fn) { this.listeners[name] = fn; }, close() {}, showModal() {}, replaceChildren() { this.children = []; }, add(option) { this.children.push(option); if (this.children.length === 1) this.value = option.value; } });
  return elements.get(id);
}
const files = new Map();
let store = { words: [{ word: 'book', translation: 'книга' }, { word: 'dog', translation: 'собака' }] };
let writes = 0;
let silentAuthAttempts = 0;
const clone = value => JSON.parse(JSON.stringify(value));
const context = {
  URLSearchParams, crypto: { randomUUID }, renderSaved: async () => {},
  Option: class { constructor(text, value) { this.text = text; this.value = value; } },
  document: { querySelector: element },
  chrome: { storage: { local: {
    get: async keys => Object.fromEntries(keys.filter(k => Object.hasOwn(store, k)).map(k => [k, clone(store[k])])),
    set: async values => { store = { ...store, ...clone(values) }; },
  } }, identity: { getAuthToken: async ({ interactive }) => { if (!interactive) { silentAuthAttempts++; throw new Error('Not signed in yet'); } return { token: 'test-token' }; } } },
  fetch: async (url, options) => {
    assert.equal(options.headers.Authorization, 'Bearer test-token');
    if (url.startsWith('https://www.googleapis.com/upload/')) {
      const [metadata, data] = options.body.split('\r\n').filter(line => line.startsWith('{')).map(line => JSON.parse(line));
      assert.equal(metadata.parents[0], 'appDataFolder');
      const id = randomUUID();
      files.set(id, { name: metadata.name, data });
      writes++;
      return { ok: true, json: async () => ({ id, name: metadata.name }) };
    }
    const urlObj = new URL(url);
    if (urlObj.searchParams.get('alt') === 'media') {
      const id = decodeURIComponent(urlObj.pathname.split('/').pop());
      return { ok: true, json: async () => clone(files.get(id).data) };
    }
    assert.equal(urlObj.searchParams.get('spaces'), 'appDataFolder');
    const query = urlObj.searchParams.get('q');
    const exact = query.match(/name = '([^']+)'/);
    const found = [...files].filter(([, file]) => exact ? file.name === exact[1] : file.name.includes('entoru-')).map(([id, file]) => ({ id, name: file.name }));
    return { ok: true, json: async () => ({ files: found }) };
  },
};
vm.runInNewContext(fs.readFileSync('prototype-extension/word-revisions.js', 'utf8') + '\n' + fs.readFileSync('prototype-extension/sync.js', 'utf8') + '\nthis.api = { synchronize, uploadRevision, editSyncedWord, deleteSyncedWord };', context);
(async () => {
  assert.equal(silentAuthAttempts, 1, 'Opening the extension attempts synchronization without an authorization prompt');
  await context.api.synchronize('test-token');
  assert.equal(writes, 2);
  assert.equal(store.syncKnown.book.head, 'base');
  await context.api.synchronize('test-token');
  assert.equal(writes, 2, 'Repeated sync must not duplicate base files');
  const originalStore = clone(store);
  await context.api.uploadRevision('test-token', 'book', 'base', 'том');
  store = { words: originalStore.words };
  await context.api.synchronize('test-token');
  assert.equal(store.words.find(x => x.word === 'book').translation, 'том', 'Pre-upgrade words should adopt changes based on their original translation');
  context.api.editSyncedWord(store.words.find(x => x.word === 'book'));
  element('#word-dialog-translation').value = 'учебник';
  await element('#word-dialog-form').listeners.submit({ preventDefault() {} });
  assert.equal(store.words.find(x => x.word === 'book').translation, 'учебник');
  context.api.deleteSyncedWord(store.words.find(x => x.word === 'dog'));
  await element('#word-dialog-form').listeners.submit({ preventDefault() {} });
  assert.equal(store.words.some(x => x.word === 'dog'), false);
  await context.api.uploadRevision('test-token', 'book', store.syncKnown.book.head, 'книга в переплёте');
  await context.api.synchronize('test-token');
  assert.equal(store.words.find(x => x.word === 'book').translation, 'книга в переплёте');
  assert.equal(store.words.some(x => x.word === 'dog'), false);
  assert.equal(store.syncKnown.dog.translation, null);
  store.words.push({ word: 'dog', translation: 'пёс' });
  await context.api.synchronize('test-token');
  assert.equal(store.words.find(x => x.word === 'dog').translation, 'пёс');
  await context.api.uploadRevision('test-token', 'book', 'base', 'роман', 9999999999999);
  await context.api.synchronize('test-token');
  assert.equal(store.words.find(x => x.word === 'book').translation, 'роман', 'The newest concurrent edit wins');
  await element('#resolve-conflicts').listeners.click();
  assert.equal(element('#conflict-choice').children.length, 2);
  await element('#conflict-form').listeners.submit({ preventDefault() {} });
  assert.match(element('#sync-status').textContent, /Вариант сохранён/);
  await context.api.synchronize('test-token');
  store.words.find(x => x.word === 'book').translation = 'локальный вариант';
  await assert.rejects(context.api.synchronize('test-token'), /Локальный перевод/);
  await element('#resolve-conflicts').listeners.click();
  assert.match(element('#conflict-choice').children[0].text, /В браузере/);
  element('#conflict-choice').value = '0';
  await element('#conflict-form').listeners.submit({ preventDefault() {} });
  assert.match(element('#sync-status').textContent, /Вариант сохранён/);
  assert.equal(store.words.find(x => x.word === 'book').translation, 'локальный вариант');
  await context.api.synchronize('test-token');
  console.log('Sync, remote edits, deletion, re-adding and concurrent conflict protection verified with a simulated Drive.');
})().catch(error => { console.error(error); process.exitCode = 1; });
