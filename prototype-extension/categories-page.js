const CAT_API = 'https://www.googleapis.com/drive/v3/files';
const CAT_UPLOAD = 'https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name';
const categoryStatus = document.querySelector('#list-status');
const nameInput = document.querySelector('#list-name');
const listSelect = document.querySelector('#list-select');
const mergeTarget = document.querySelector('#merge-target');
const members = document.querySelector('#list-members');
const resolveLists = document.querySelector('#resolve-lists');
let categoryState = null;
let categoryBusy = false;
let localWords = [];

async function categoryToken(interactive = true) {
  const { token } = await chrome.identity.getAuthToken({ interactive });
  if (!token) throw new Error('Google не предоставил доступ.');
  return token;
}
async function categoryRequest(url, token, options = {}) {
  const response = await fetch(url, { ...options, headers: { ...options.headers, Authorization: `Bearer ${token}` } });
  if (!response.ok) throw new Error(`Google Диск вернул HTTP ${response.status}.`);
  return response.json();
}
async function categoryFiles(token, query) {
  const all = [];
  let pageToken;
  do {
    const params = new URLSearchParams({ spaces: 'appDataFolder', q: query, fields: 'nextPageToken,files(id,name)', pageSize: '100' });
    if (pageToken) params.set('pageToken', pageToken);
    const page = await categoryRequest(`${CAT_API}?${params}`, token);
    if (!Array.isArray(page.files)) throw new Error('Не удалось получить список файлов.');
    all.push(...page.files); pageToken = page.nextPageToken;
  } while (pageToken);
  return all;
}
async function categoryUpload(token, name, data) {
  const boundary = `entoru_${crypto.randomUUID().replaceAll('-', '')}`;
  const metadata = { name, parents: ['appDataFolder'], mimeType: 'application/json' };
  const body = `--${boundary}\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n${JSON.stringify(metadata)}\r\n--${boundary}\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n${JSON.stringify(data)}\r\n--${boundary}--`;
  await categoryRequest(CAT_UPLOAD, token, { method: 'POST', headers: { 'Content-Type': `multipart/related; boundary=${boundary}` }, body });
}
async function readCategories(token) {
  const files = await categoryFiles(token, `name contains '${CATEGORY_EVENT_PREFIX}' and trashed = false`);
  const events = [];
  for (const file of files) {
    const match = /^entoru-categories-v1-([0-9a-f-]{36})\.json$/.exec(file.name);
    if (!match) throw new Error('Некорректное имя файла списков на Диске.');
    const data = await categoryRequest(`${CAT_API}/${encodeURIComponent(file.id)}?alt=media`, token);
    if (data.opId !== match[1]) throw new Error('Повреждена история списков.');
    events.push(data);
  }
  return analyzeCategories(events);
}
async function writeCategories(token, parents, lists) {
  validateCategories(lists);
  const opId = crypto.randomUUID();
  await categoryUpload(token, `${CATEGORY_EVENT_PREFIX}${opId}.json`, { schemaVersion: 1, opId, parents, lists });
  const state = await readCategories(token);
  if (state.conflict || state.head !== opId) throw new Error('Изменение ещё не подтверждено или возник конфликт. Обновите списки.');
  return state;
}
async function categoryUpdate(token, lists) {
  const current = await readCategories(token);
  if (current.conflict || !categoryState || categoryState.conflict || current.head !== categoryState.head) throw new Error('Списки изменились на другом устройстве. Обновите их и повторите действие.');
  categoryState = await writeCategories(token, [current.head], lists);
  await renderCategories();
}
async function renderCategories() {
  const old = listSelect.value;
  listSelect.replaceChildren(); mergeTarget.replaceChildren(); members.replaceChildren();
  const { words = [] } = await chrome.storage.local.get('words');
  localWords = words;
  if (!categoryState || categoryState.conflict) return;
  for (const list of categoryState.lists) listSelect.add(new Option(`${list.name} (${list.words.length})`, list.id));
  if (categoryState.lists.some(x => x.id === old)) listSelect.value = old;
  for (const list of categoryState.lists.filter(x => x.id !== listSelect.value)) mergeTarget.add(new Option(list.name, list.id));
  const selected = categoryState.lists.find(x => x.id === listSelect.value);
  document.querySelector('#selected-list-hint').textContent = selected ? 'Отметьте слова, которые входят в выбранный список.' : 'Создайте список или обновите данные.';
  if (selected) for (const item of localWords) {
    const label = document.createElement('label');
    const checkbox = document.createElement('input'); checkbox.type = 'checkbox'; checkbox.value = item.word; checkbox.checked = selected.words.includes(item.word);
    label.append(checkbox, document.createTextNode(` ${item.word} — ${item.translation}`)); members.append(label);
  }
}
async function runCategory(task, interactive = true) {
  if (categoryBusy) return;
  categoryBusy = true;
  categoryStatus.textContent = 'Обращаемся к Google Диску…';
  try { await task(await categoryToken(interactive)); }
  catch (error) { categoryStatus.textContent = interactive ? `${error.message || 'Ошибка.'} Локальный словарь не очищен.` : 'Не удалось автоматически загрузить списки. Нажмите «Обновить списки».'; }
  finally { categoryBusy = false; }
}
async function loadCategoryLists(token) {
  categoryState = await readCategories(token);
  resolveLists.hidden = !categoryState.conflict;
  if (categoryState.conflict) { categoryStatus.textContent = 'Найден конфликт списков. Нажмите «Разрешить конфликт списков».'; return; }
  await renderCategories(); categoryStatus.textContent = `Загружено списков: ${categoryState.lists.length}.`;
}
document.querySelector('#load-lists').addEventListener('click', () => runCategory(loadCategoryLists));
runCategory(loadCategoryLists, false);
listSelect.addEventListener('change', renderCategories);
document.querySelector('#create-list').addEventListener('click', () => runCategory(async token => {
  const name = nameInput.value.trim();
  if (!name || name.length > 60) throw new Error('Введите название списка до 60 символов.');
  if (!categoryState || categoryState.conflict) throw new Error('Сначала обновите списки.');
  const id = crypto.randomUUID();
  await categoryUpdate(token, [...categoryState.lists, { id, name, words: [] }]);
  listSelect.value = id; nameInput.value = ''; await renderCategories(); categoryStatus.textContent = 'Список создан.';
}));
document.querySelector('#rename-list').addEventListener('click', () => runCategory(async token => {
  const name = nameInput.value.trim(), id = listSelect.value;
  if (!name || name.length > 60 || !id || !categoryState?.lists.some(x => x.id === id)) throw new Error('Выберите список и введите новое название.');
  await categoryUpdate(token, categoryState.lists.map(x => x.id === id ? { ...x, name } : x));
  nameInput.value = ''; categoryStatus.textContent = 'Название сохранено.';
}));
document.querySelector('#save-list-members').addEventListener('click', () => runCategory(async token => {
  const id = listSelect.value;
  const selected = categoryState?.lists.find(x => x.id === id);
  if (!selected) throw new Error('Выберите список.');
  const checked = [...members.querySelectorAll('input:checked')].map(x => x.value);
  // Do not silently drop words that are not currently present on this device.
  const known = new Set(localWords.map(x => x.word));
  const unseen = selected.words.filter(word => !known.has(word));
  await categoryUpdate(token, categoryState.lists.map(x => x.id === id ? { ...x, words: [...new Set([...unseen, ...checked])] } : x));
  categoryStatus.textContent = 'Состав списка сохранён.';
}));
document.querySelector('#merge-lists').addEventListener('click', () => runCategory(async token => {
  const from = categoryState?.lists.find(x => x.id === listSelect.value);
  const to = categoryState?.lists.find(x => x.id === mergeTarget.value);
  if (!from || !to || from.id === to.id) throw new Error('Выберите два разных списка.');
  await categoryUpdate(token, categoryState.lists.map(x => x.id === to.id ? { ...x, words: [...new Set([...x.words, ...from.words])] } : x));
  categoryStatus.textContent = 'Слова добавлены в целевой список. Исходный список сохранён.';
}));

async function readCategoryWord(token, word) {
  const bases = await categoryFiles(token, `name = 'entoru-word-v1-${word}.json' and trashed = false`);
  const revisionFiles = await categoryFiles(token, `name contains 'entoru-rev-v1-${word}-' and trashed = false`);
  if (!bases.length && revisionFiles.length) throw new Error(`Не найдена исходная запись слова «${word}».`);
  if (!bases.length) return null;
  let base;
  for (const file of bases) {
    const data = await categoryRequest(`${CAT_API}/${encodeURIComponent(file.id)}?alt=media`, token);
    if (data.schemaVersion !== 1 || data.word !== word || typeof data.translation !== 'string' || (base !== undefined && base !== data.translation)) throw new Error(`Повреждена исходная запись «${word}».`);
    base = data.translation;
  }
  const revisions = [];
  for (const file of revisionFiles) {
    const match = new RegExp(`^entoru-rev-v1-${word}-([0-9a-f-]{36})\\.json$`).exec(file.name);
    if (!match) throw new Error(`Повреждена история «${word}».`);
    const data = await categoryRequest(`${CAT_API}/${encodeURIComponent(file.id)}?alt=media`, token);
    if (data.opId !== match[1]) throw new Error(`Повреждена история «${word}».`);
    revisions.push(data);
  }
  return latestWordRevision(analyzeWordRevisions(word, base, revisions));
}
const deleteDialog = document.querySelector('#delete-category-dialog');
document.querySelector('#delete-list').addEventListener('click', () => {
  const list = categoryState?.lists.find(x => x.id === listSelect.value);
  if (!list || categoryState.conflict) { categoryStatus.textContent = 'Сначала обновите и выберите список.'; return; }
  const exclusive = exclusiveCategoryWords(categoryState.lists, list.id);
  document.querySelector('#delete-category-description').textContent = `Список «${list.name}». Слова только в этом списке (${exclusive.length}): ${exclusive.join(', ') || 'нет'}.`;
  document.querySelector('#delete-exclusive').checked = false;
  document.querySelector('#delete-category-error').textContent = '';
  deleteDialog.showModal();
});
document.querySelector('#cancel-delete-category').addEventListener('click', () => deleteDialog.close());
document.querySelector('#delete-category-form').addEventListener('submit', async event => {
  event.preventDefault();
  if (categoryBusy) return;
  categoryBusy = true;
  let completed = 0;
  try {
    const token = await categoryToken();
    const current = await readCategories(token);
    if (current.conflict || !categoryState || current.head !== categoryState.head) throw new Error('Списки изменились. Закройте окно и обновите их.');
    const id = listSelect.value;
    const selected = current.lists.find(x => x.id === id);
    if (!selected) throw new Error('Список уже изменён.');
    const exclusive = document.querySelector('#delete-exclusive').checked ? exclusiveCategoryWords(current.lists, id) : [];
    const { words = [], syncKnown = {} } = await chrome.storage.local.get(['words', 'syncKnown']);
    const states = new Map();
    for (const word of exclusive) {
      const state = await readCategoryWord(token, word);
      if (!state && Object.hasOwn(syncKnown, word)) throw new Error(`Не найдена синхронизированная запись «${word}».`);
      const local = words.find(x => x.word === word);
      const known = Object.hasOwn(syncKnown, word) ? syncKnown[word] : undefined;
      if (state && local && ((known && (known.head !== state.head || known.translation !== local.translation || state.translation !== local.translation)) || (!known && state.translation !== local.translation))) throw new Error(`Слово «${word}» изменилось на другом устройстве. Сначала синхронизируйте словарь.`);
      states.set(word, state);
    }
    for (const [word, state] of states) if (state && state.translation !== null) {
      const latestCategories = await readCategories(token);
      const latestWord = await readCategoryWord(token, word);
      if (latestCategories.conflict || latestCategories.head !== current.head || !latestWord || latestWord.head !== state.head) throw new Error(`Списки или слово «${word}» изменились. Обновите данные.`);
      const opId = crypto.randomUUID();
      await categoryUpload(token, `entoru-rev-v1-${word}-${opId}.json`, { schemaVersion: 1, word, opId, parent: state.head, translation: null, changedAt: Date.now() });
      completed++;
      if ((await readCategoryWord(token, word))?.head !== opId) throw new Error(`Удаление слова «${word}» ещё не подтверждено.`);
    }
    const latest = await readCategories(token);
    if (latest.conflict || latest.head !== current.head) throw new Error('Списки изменились во время удаления.');
    categoryState = await writeCategories(token, [current.head], current.lists.filter(x => x.id !== id));
    const localOnly = new Set([...states].filter(([, state]) => !state).map(([word]) => word));
    if (localOnly.size) await withWordStoreLock(async () => {
      const latest = await chrome.storage.local.get('words');
      if (JSON.stringify(latest.words || []) !== JSON.stringify(words)) throw new Error('Локальный словарь изменился. Проверьте оставшиеся слова вручную.');
      await chrome.storage.local.set({ words: words.filter(item => !localOnly.has(item.word)) });
    });
    deleteDialog.close(); await renderCategories();
    categoryStatus.textContent = `Список удалён. Удалено записей слов: ${completed + localOnly.size}. Синхронизируйте словарь в расширении и на телефоне.`;
  } catch (error) {
    document.querySelector('#delete-category-error').textContent = `${error.message || 'Ошибка удаления.'} Уже отправлено удалений слов: ${completed}. Обновите списки и синхронизируйте словарь перед повтором.`;
  } finally { categoryBusy = false; }
});
const conflictDialog = document.querySelector('#category-conflict-dialog');
const conflictChoice = document.querySelector('#category-conflict-choice');
function showCategoryConflictDetails() {
  const choice = categoryState?.candidates[Number(conflictChoice.value)];
  document.querySelector('#category-conflict-details').textContent = choice?.lists.map(list => `${list.name}: ${list.words.join(', ') || 'пустой список'}`).join('\n') || 'Нет списков.';
}
conflictChoice.addEventListener('change', showCategoryConflictDetails);
document.querySelector('#resolve-lists').addEventListener('click', () => {
  if (!categoryState?.conflict) return;
  conflictChoice.replaceChildren();
  categoryState.candidates.forEach((candidate, index) => conflictChoice.add(new Option(`Вариант ${index + 1}: ${candidate.lists.map(x => `${x.name} (${x.words.length})`).join(', ') || 'нет списков'}`, String(index))));
  showCategoryConflictDetails();
  document.querySelector('#category-conflict-error').textContent = '';
  conflictDialog.showModal();
});
document.querySelector('#cancel-category-conflict').addEventListener('click', () => conflictDialog.close());
document.querySelector('#category-conflict-form').addEventListener('submit', async event => {
  event.preventDefault();
  if (categoryBusy || !categoryState?.conflict) return;
  categoryBusy = true;
  try {
    const token = await categoryToken();
    const current = await readCategories(token);
    const expected = categoryState.candidates.map(x => x.head).sort().join(',');
    if (!current.conflict || current.candidates.map(x => x.head).sort().join(',') !== expected) throw new Error('Варианты изменились. Обновите списки и выберите снова.');
    const choice = categoryState.candidates[Number(conflictChoice.value)];
    if (!choice) throw new Error('Выберите вариант.');
    categoryState = await writeCategories(token, current.candidates.map(x => x.head), choice.lists);
    resolveLists.hidden = true; conflictDialog.close(); await renderCategories(); categoryStatus.textContent = 'Выбранный вариант списков сохранён.';
  } catch (error) { document.querySelector('#category-conflict-error').textContent = error.message || 'Не удалось сохранить вариант.'; }
  finally { categoryBusy = false; }
});
