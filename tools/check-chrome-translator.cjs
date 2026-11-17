const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const script = fs.readFileSync('prototype-extension/chrome-translator.js', 'utf8');
function element() { return { value: '', disabled: false, hidden: false, textContent: '', listeners: {}, addEventListener(name, callback) { this.listeners[name] = callback; } }; }
function setup(translator, search = '', allowed = true) {
  const wordInput = element(), translationInput = element(), form = element();
  const items = Object.fromEntries(['#chrome-translate', '#chrome-translation-status', '#use-chrome-translation', '#chrome-translate-open'].map(id => [id, element()]));
  const context = { wordInput, translationInput, form, Translator: translator, URL, URLSearchParams, location: { search },
    chrome: { runtime: { getURL: path => `chrome-extension://example/${path}` } },
    document: { querySelector: id => items[id], permissionsPolicy: { allowsFeature: () => allowed } } };
  vm.runInNewContext(script, context);
  return { context, wordInput, translationInput, items };
}
(async () => {
  let createCalls = 0, releaseAvailability;
  const available = new Promise(resolve => { releaseAvailability = resolve; });
  const model = { availability: () => available, create: () => { createCalls++; return Promise.resolve({ translate: async () => 'книга', destroy() {} }); } };
  const app = setup(model);
  app.wordInput.value = 'book';
  const clicked = app.items['#chrome-translate'].listeners.click();
  assert.equal(createCalls, 1, 'A click must call create immediately while the browser still has user activation');
  releaseAvailability('available');
  await clicked;
  await Promise.resolve();
  assert.equal(createCalls, 1, 'The pending automatic check must not start another download');
  assert.match(app.items['#chrome-translation-status'].textContent, /книга/);
  app.items['#use-chrome-translation'].listeners.click();
  assert.equal(app.translationInput.value, 'книга');
  app.wordInput.value = 'chair'; app.wordInput.listeners.input();
  assert.equal(app.items['#use-chrome-translation'].hidden, true);

  const denied = setup({ availability: async () => 'unavailable', create: async () => { const error = new Error('blocked'); error.name = 'NotAllowedError'; throw error; } }, '?embedded=1', false);
  denied.wordInput.value = 'book';
  await denied.items['#chrome-translate'].listeners.click();
  assert.equal(denied.items['#chrome-translate-open'].hidden, false, 'A blocked embedded translator must provide a top-level fallback');
  assert.match(denied.items['#chrome-translate-open'].href, /result\.html\?word=book/);

  const missing = setup(undefined);
  missing.wordInput.value = 'book';
  await missing.items['#chrome-translate'].listeners.click();
  assert.match(missing.items['#chrome-translation-status'].textContent, /недоступен/);
  console.log('Translator activation, automatic-start race, blocked-frame fallback and unavailable state verified.');
})().catch(error => { console.error(error); process.exitCode = 1; });
