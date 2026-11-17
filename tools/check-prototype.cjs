const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');

const dictionary = JSON.parse(fs.readFileSync('prototype-extension/dictionary.json', 'utf8'));
assert.ok(dictionary.book.includes('книга'));
assert.ok(dictionary.run.length > 1);
assert.equal(dictionary.went, undefined);
assert.equal(dictionary.qwertyy, undefined);

const elements = new Map();
class Element {
  constructor() { this.value = ''; this.hidden = false; this.textContent = ''; this.listeners = {}; this.children = []; }
  addEventListener(name, fn) { this.listeners[name] = fn; }
  replaceChildren() { this.children = []; }
  add(value) { this.children.push(value); }
  append(value) { this.children.push(value); }
}
for (const id of ['search-form', 'word', 'status', 'result', 'translations', 'translation', 'saved', 'save', 'forms', 'forms-group']) elements.set(`#${id}`, new Element());
const store = {};
const context = {
  document: { querySelector: id => elements.get(id), createElement: () => new Element() },
  chrome: { storage: { local: {
    get: async key => ({ [key]: store[key] }),
    set: async values => Object.assign(store, values),
  } } },
  fetch: async () => ({ ok: true, json: async () => dictionary }),
  Option: class { constructor(text, value) { this.text = text; this.value = value; } },
  URLSearchParams, location: { search: '' }, console,
};
vm.runInNewContext(fs.readFileSync('prototype-extension/word-revisions.js', 'utf8') + '\n' + fs.readFileSync('prototype-extension/result.js', 'utf8'), context);
const tick = () => new Promise(resolve => setImmediate(resolve));

(async () => {
  const word = elements.get('#word');
  const form = elements.get('#search-form');
  word.value = 'Book';
  form.listeners.submit({ preventDefault() {} });
  await tick();
  assert.equal(word.value, 'book');
  assert.ok(elements.get('#translations').children.some(x => x.value === 'книга'));
  elements.get('#translation').value = 'книга';
  await elements.get('#save').listeners.click();
  await elements.get('#save').listeners.click();
  assert.equal(store.words.length, 1);
  assert.equal(store.words[0].translation, 'книга');
  word.value = 'went';
  form.listeners.submit({ preventDefault() {} });
  await tick();
  assert.match(elements.get('#status').textContent, /Возможная форма: go/);
  assert.ok(elements.get('#forms').children.some(x => x.value === 'go'));
  assert.ok(elements.get('#translations').children.length > 0);
  word.value = 'dogs';
  form.listeners.submit({ preventDefault() {} });
  await tick();
  assert.ok(elements.get('#forms').children.some(x => x.value === 'dog'));
  word.value = 'running';
  form.listeners.submit({ preventDefault() {} });
  await tick();
  assert.ok(elements.get('#forms').children.some(x => x.value === 'run'));
  word.value = 'qwertyy';
  form.listeners.submit({ preventDefault() {} });
  await tick();
  assert.match(elements.get('#status').textContent, /не найдено/);
  assert.equal(elements.get('#result').hidden, false);
  elements.get('#translation').value = 'проверка';
  await elements.get('#save').listeners.click();
  assert.equal(store.words.length, 2);
  assert.equal(store.words[1].translation, 'проверка');
  console.log(`Проверено: ${Object.keys(dictionary).length} слов, поиск, ручной ввод и защита от дублей.`);
})().catch(error => { console.error(error); process.exitCode = 1; });
