const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');

const elements = Object.fromEntries(['#status', '#result', '#write', '#read'].map(id => [id, {
  hidden: false, disabled: false, textContent: '', addEventListener() {},
}]));
let file;
let writes = 0;
const context = {
  URLSearchParams,
  document: {
    querySelector: id => elements[id],
    querySelectorAll: () => [elements['#write'], elements['#read']],
  },
  chrome: { runtime: { getManifest: () => ({ oauth2: { client_id: 'test-client' } }) }, identity: {} },
  fetch: async (url, options) => {
    assert.equal(options.headers.Authorization, 'Bearer test-token');
    if (url.startsWith('https://www.googleapis.com/upload/')) {
      writes++;
      assert.match(options.body, /"word":"book"/);
      assert.match(options.body, /"parents":\["appDataFolder"\]/);
      file = { id: 'test-id', name: 'entoru-drive-prototype-v1.json' };
      return { ok: true, json: async () => file };
    }
    if (url.includes('alt=media')) return { ok: true, json: async () => ({ schemaVersion: 1, word: 'book', translation: 'книга' }) };
    assert.match(url, /spaces=appDataFolder/);
    return { ok: true, json: async () => ({ files: file ? [file] : [] }) };
  },
};
vm.runInNewContext(fs.readFileSync('prototype-extension/drive-test.js', 'utf8') + '\nthis.testAPI = {createTestFile, readTestFile};', context);
(async () => {
  await assert.rejects(context.testAPI.readTestFile('test-token'), /не найден/);
  await context.testAPI.createTestFile('test-token');
  await context.testAPI.createTestFile('test-token');
  assert.equal(writes, 1);
  assert.match(await context.testAPI.readTestFile('test-token'), /прочитана/);
  assert.equal(elements['#result'].textContent, 'book — книга');
  console.log('Проверены подготовка, чтение и защита тестового файла от повторной записи; Google API заменён имитацией.');
})().catch(error => { console.error(error); process.exitCode = 1; });
