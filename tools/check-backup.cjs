const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const elements = Object.fromEntries(['#backup-status', '#backup-file', '#backup-export', '#backup-choose'].map(id => [id, { addEventListener() {} }]));
const context = { document: { querySelector: id => elements[id] }, chrome: {}, console };
vm.runInNewContext(fs.readFileSync('prototype-extension/backup.js', 'utf8') + '\nthis.mergeForTest = mergeBackup;', context);
const existing = [{ word: 'book', translation: 'книга' }];
const input = { format: 'entoru-words', version: 1, words: [
  { word: 'book', translation: 'книга' },
  { word: 'book', translation: 'другой перевод' },
  { word: 'run', translation: 'бежать' },
] };
const result = context.mergeForTest(existing, input);
assert.equal(result.added, 1);
assert.equal(result.duplicates, 1);
assert.equal(result.conflicts, 1);
assert.equal(result.words[0].translation, 'книга');
assert.equal(existing.length, 1, 'original array is not modified');
assert.throws(() => context.mergeForTest(existing, { format: 'entoru-words', version: 1, words: [{ word: 'bad!', translation: 'ошибка' }] }), /некорректные/);
assert.equal(existing.length, 1);
console.log('Backup merge, conflict preservation and invalid-file handling verified.');
