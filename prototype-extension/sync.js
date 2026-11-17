const SYNC_API = 'https://www.googleapis.com/drive/v3/files';
const SYNC_UPLOAD = 'https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name';
const WORD_PREFIX = 'entoru-word-v1-';
const REV_PREFIX = 'entoru-rev-v1-';
const syncButton = document.querySelector('#sync');
const syncStatus = document.querySelector('#sync-status');
const wordDialog = document.querySelector('#word-dialog');
const dialogForm = document.querySelector('#word-dialog-form');
const dialogTitle = document.querySelector('#word-dialog-title');
const dialogMessage = document.querySelector('#word-dialog-message');
const dialogTranslation = document.querySelector('#word-dialog-translation');
const dialogLabel = document.querySelector('#word-dialog-label');
const dialogError = document.querySelector('#word-dialog-error');
const dialogSave = document.querySelector('#word-dialog-save');
let dialogItem = null;
let dialogDeleting = false;
let syncBusy = false;

async function syncRequest(url, token, options = {}) {
  const response = await fetch(url, { ...options, headers: { ...options.headers, Authorization: `Bearer ${token}` } });
  if (!response.ok) throw new Error(`Google Диск вернул ошибку HTTP ${response.status}.`);
  return response.json();
}

async function syncToken(interactive = true) {
  const { token } = await chrome.identity.getAuthToken({ interactive });
  if (!token) throw new Error('Google не выдал разрешение на доступ.');
  return token;
}

async function driveList(token, query) {
  const files = [];
  let pageToken;
  do {
    const params = new URLSearchParams({ spaces: 'appDataFolder', q: query, fields: 'nextPageToken,files(id,name)', pageSize: '100' });
    if (pageToken) params.set('pageToken', pageToken);
    const page = await syncRequest(`${SYNC_API}?${params}`, token);
    if (!Array.isArray(page.files)) throw new Error('Не удалось прочитать список файлов на Диске.');
    files.push(...page.files);
    pageToken = page.nextPageToken;
  } while (pageToken);
  return files;
}

async function uploadJson(token, filename, data) {
  const boundary = `entoru_${crypto.randomUUID().replaceAll('-', '')}`;
  const metadata = { name: filename, parents: ['appDataFolder'], mimeType: 'application/json' };
  const body = `--${boundary}\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n${JSON.stringify(metadata)}\r\n--${boundary}\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n${JSON.stringify(data)}\r\n--${boundary}--`;
  return syncRequest(SYNC_UPLOAD, token, { method: 'POST', headers: { 'Content-Type': `multipart/related; boundary=${boundary}` }, body });
}

async function uploadWord(token, word, translation) {
  const filename = `${WORD_PREFIX}${word}.json`;
  const files = await driveList(token, `name = '${filename}' and trashed = false`);
  for (const file of files) {
    const previous = await syncRequest(`${SYNC_API}/${encodeURIComponent(file.id)}?alt=media`, token);
    if (previous.schemaVersion !== 1 || previous.word !== word || previous.translation !== translation) throw new Error(`Для слова «${word}» на Диске уже есть другая запись. Она не изменена.`);
  }
  if (files.length) return false;
  await uploadJson(token, filename, { schemaVersion: 1, word, translation });
  return true;
}

async function uploadRevision(token, word, parent, translation, changedAt = Date.now()) {
  const opId = crypto.randomUUID();
  await uploadJson(token, `${REV_PREFIX}${word}-${opId}.json`, { schemaVersion: 1, word, opId, parent, translation, changedAt });
  return opId;
}

async function loadRemoteWords(token, allowConflicts = false) {
  const files = await driveList(token, "name contains 'entoru-' and trashed = false");
  const bases = new Map();
  const revisions = new Map();
  for (const file of files) {
    if (!file.name.startsWith(WORD_PREFIX) && !file.name.startsWith(REV_PREFIX)) continue;
    const baseMatch = /^entoru-word-v1-([a-z]{1,100})\.json$/.exec(file.name);
    const revisionMatch = /^entoru-rev-v1-([a-z]{1,100})-([0-9a-f-]{36})\.json$/.exec(file.name);
    if (!baseMatch && !revisionMatch) throw new Error('На Диске найдена запись EnToRu с некорректным именем.');
    const data = await syncRequest(`${SYNC_API}/${encodeURIComponent(file.id)}?alt=media`, token);
    if (baseMatch) {
      const word = baseMatch[1];
      if (data.schemaVersion !== 1 || data.word !== word || typeof data.translation !== 'string' || !data.translation.trim() || data.translation.length > 200) throw new Error(`Повреждена исходная запись слова «${word}».`);
      if (bases.has(word) && bases.get(word) !== data.translation) throw new Error(`Для слова «${word}» найдены разные исходные переводы.`);
      bases.set(word, data.translation);
    } else {
      const word = revisionMatch[1];
      if (data.word !== word || data.opId !== revisionMatch[2]) throw new Error(`Повреждена история слова «${word}».`);
      if (!revisions.has(word)) revisions.set(word, []);
      revisions.get(word).push(data);
    }
  }
  for (const word of revisions.keys()) if (!bases.has(word)) throw new Error(`Для слова «${word}» не найдена исходная запись.`);
  const resolved = new Map();
  for (const [word, translation] of bases) {
    const state = analyzeWordRevisions(word, translation, revisions.get(word) || []);
    resolved.set(word, allowConflicts ? state : latestWordRevision(state));
  }
  return resolved;
}

function validateLocal(words, known) {
  if (!Array.isArray(words) || words.some(item => !item || typeof item.word !== 'string' || !/^[a-z]{1,100}$/.test(item.word) || typeof item.translation !== 'string' || !item.translation.trim() || item.translation.length > 200)) throw new Error('В локальном списке найдена некорректная запись.');
  if (!known || typeof known !== 'object' || Array.isArray(known)) throw new Error('Повреждены сведения о синхронизации.');
  if (new Set(words.map(item => item.word)).size !== words.length) throw new Error('В локальном списке найдены повторяющиеся слова.');
}

async function synchronize(token, expectedRevision = null) {
  const { words = [], syncKnown = {} } = await chrome.storage.local.get(['words', 'syncKnown']);
  validateLocal(words, syncKnown);
  const snapshot = JSON.stringify({ words, syncKnown });
  const remote = await loadRemoteWords(token);
  if (expectedRevision && remote.get(expectedRevision.word)?.head !== expectedRevision.head) throw new Error('Изменение ещё не подтверждено при чтении с Диска. Подождите и повторите синхронизацию.');
  const local = new Map(words.map(item => [item.word, item.translation]));
  // Validate everything before making remote changes.
  for (const [word, translation] of local) {
    const state = remote.get(word);
    const known = Object.hasOwn(syncKnown, word) ? syncKnown[word] : undefined;
    if (!state && known) throw new Error(`Исходная запись «${word}» исчезла с Диска. Локальные данные сохранены.`);
    if (!state) continue;
    if (known && known.translation !== null && known.translation !== translation) throw new Error(`Локальный перевод «${word}» изменился. Данные сохранены; требуется проверка.`);
    if (!known && state.translation !== translation && state.baseTranslation !== translation) throw new Error(`Разные данные для «${word}» на Диске и в браузере. Данные сохранены; требуется проверка.`);
    if (known && known.translation === null && state.translation !== null && state.translation !== translation) throw new Error(`Слово «${word}» изменилось после удаления. Данные сохранены; требуется проверка.`);
  }
  for (const word of Object.keys(syncKnown)) if (!remote.has(word)) throw new Error(`Исходная запись «${word}» исчезла с Диска. Локальные данные сохранены.`);

  let created = 0;
  for (const [word, translation] of local) {
    const state = remote.get(word);
    if (!state) {
      await uploadWord(token, word, translation);
      remote.set(word, { word, head: 'base', translation, baseTranslation: translation });
      created++;
    } else if (Object.hasOwn(syncKnown, word) && syncKnown[word].translation === null && state.translation === null) {
      const head = await uploadRevision(token, word, state.head, translation);
      remote.set(word, { word, head, translation });
      created++;
    }
  }
  const nextWords = [];
  const nextKnown = Object.create(null);
  for (const [word, state] of remote) {
    nextKnown[word] = { head: state.head, translation: state.translation };
    if (state.translation !== null) nextWords.push({ word, translation: state.translation });
  }
  await withWordStoreLock(async () => {
    const current = await chrome.storage.local.get(['words', 'syncKnown']);
    if (JSON.stringify({ words: current.words || [], syncKnown: current.syncKnown || {} }) !== snapshot) throw new Error('Локальный словарь изменился во время синхронизации. Данные сохранены; повторите синхронизацию.');
    await chrome.storage.local.set({ words: nextWords, syncKnown: nextKnown });
  });
  await renderSaved();
  return { total: nextWords.length, created };
}

async function syncWords(interactive = true) {
  if (syncBusy) return;
  syncBusy = true;
  syncButton.disabled = true;
  syncStatus.textContent = 'Синхронизируем слова с Google Диском…';
  try {
    const token = await syncToken(interactive);
    const result = await (globalThis.navigator?.locks ? navigator.locks.request('entoru-sync', () => synchronize(token)) : synchronize(token));
    syncStatus.textContent = `Синхронизация завершена. Слов: ${result.total}; новых: ${result.created}.`;
  } catch (error) {
    syncStatus.textContent = interactive ? `Синхронизация прервана. ${error.message || 'Попробуйте ещё раз.'}` : 'Автоматическая синхронизация не удалась. Нажмите кнопку синхронизации.';
  } finally {
    syncBusy = false;
    syncButton.disabled = false;
  }
}

function openWordDialog(item, deleting) {
  if (syncBusy) return;
  dialogItem = item;
  dialogDeleting = deleting;
  dialogTitle.textContent = deleting ? `Удалить «${item.word}»?` : `Изменить «${item.word}»`;
  dialogMessage.textContent = deleting ? 'Удаление будет доступно на других устройствах после синхронизации.' : 'Изменение будет доступно на других устройствах после синхронизации.';
  dialogTranslation.value = item.translation;
  dialogTranslation.hidden = deleting;
  dialogLabel.hidden = deleting;
  dialogError.textContent = '';
  dialogSave.textContent = deleting ? 'Удалить' : 'Сохранить';
  wordDialog.showModal();
}
function editSyncedWord(item) { openWordDialog(item, false); }
function deleteSyncedWord(item) { openWordDialog(item, true); }
document.querySelector('#word-dialog-cancel').addEventListener('click', () => wordDialog.close());
dialogForm.addEventListener('submit', async event => {
  event.preventDefault();
  if (syncBusy || !dialogItem) return;
  const translation = dialogDeleting ? null : dialogTranslation.value.trim();
  if (!dialogDeleting && !translation) { dialogError.textContent = 'Введите перевод.'; return; }
  if (!dialogDeleting && translation === dialogItem.translation) { wordDialog.close(); return; }
  const changedAt = Date.now();
  syncBusy = true;
  dialogSave.disabled = true;
  dialogError.textContent = 'Сохраняем изменение на Google Диске…';
  try {
    const { words = [], syncKnown = {} } = await chrome.storage.local.get(['words', 'syncKnown']);
    validateLocal(words, syncKnown);
    const local = words.find(item => item.word === dialogItem.word);
    const known = Object.hasOwn(syncKnown, dialogItem.word) ? syncKnown[dialogItem.word] : undefined;
    if (!local || local.translation !== dialogItem.translation) throw new Error('Слово изменилось. Обновите список и попробуйте снова.');
    if (!known || known.translation !== local.translation) throw new Error('Сначала нажмите «Синхронизировать слова» и повторите действие.');
    const token = await syncToken();
    const remote = await loadRemoteWords(token);
    const state = remote.get(local.word);
    if (!state) throw new Error('Исходная запись слова не найдена. Локальные данные сохранены.');
    await uploadRevision(token, local.word, known.head, translation, changedAt);
    await synchronize(token);
    wordDialog.close();
    syncStatus.textContent = 'Изменение сохранено. На другом устройстве обновите словарь с Google Диска.';
  } catch (error) {
    dialogError.textContent = `${error.message || 'Не удалось сохранить изменение.'} Если связь прервалась, сначала синхронизируйте список.`;
  } finally {
    syncBusy = false;
    dialogSave.disabled = false;
  }
});
syncButton.addEventListener('click', () => syncWords(true));
syncWords(false);

const conflictDialog = document.querySelector('#conflict-dialog');
const conflictChoice = document.querySelector('#conflict-choice');
const conflictError = document.querySelector('#conflict-error');
const conflictSave = document.querySelector('#conflict-save');
let selectedConflict = null;
document.querySelector('#resolve-conflicts').addEventListener('click', async () => {
  if (syncBusy) return;
  syncBusy = true;
  syncStatus.textContent = 'Проверяем конфликты…';
  try {
    const remote = await loadRemoteWords(await syncToken(), true);
    const remoteConflict = [...remote.values()].find(state => state.conflict);
    selectedConflict = remoteConflict ? { ...remoteConflict, kind: 'remote' } : null;
    if (!selectedConflict) {
      const { words = [], syncKnown = {} } = await chrome.storage.local.get(['words', 'syncKnown']);
      validateLocal(words, syncKnown);
      for (const item of words) {
        const state = remote.get(item.word);
        if (!state) continue;
        const known = Object.hasOwn(syncKnown, item.word) ? syncKnown[item.word] : undefined;
        const divergent = (known && known.translation !== null && known.translation !== item.translation) ||
          (!known && state.translation !== item.translation && state.baseTranslation !== item.translation) ||
          (known && known.translation === null && state.translation !== null && state.translation !== item.translation);
        if (divergent) {
          selectedConflict = { word: item.word, kind: 'local', remoteHead: state.head, localTranslation: item.translation,
            candidates: [{ head: 'local', translation: item.translation }, { head: state.head, translation: state.translation }] };
          break;
        }
      }
    }
    if (!selectedConflict) { syncStatus.textContent = 'Конфликтов слов на Диске не найдено.'; return; }
    document.querySelector('#conflict-title').textContent = `Конфликт слова «${selectedConflict.word}»`;
    document.querySelector('#conflict-description').textContent = selectedConflict.kind === 'local'
      ? 'Выбранный вариант станет общим. Чтобы сохранить другой вариант из браузера, сначала скачайте резервную копию.'
      : 'Выберите вариант, который останется общим. Остальные сохранятся в истории на Диске.';
    conflictChoice.replaceChildren();
    selectedConflict.candidates.forEach((candidate, i) => {
      const where = selectedConflict.kind === 'local' ? (i === 0 ? 'В браузере' : 'На Диске') : `Вариант ${i + 1}`;
      conflictChoice.add(new Option(candidate.translation === null ? `${where}: слово удалено` : `${where}: ${candidate.translation}`, String(i)));
    });
    conflictError.textContent = '';
    conflictDialog.showModal();
    syncStatus.textContent = 'Выберите нужный вариант в открывшемся окне.';
  } catch (error) { syncStatus.textContent = error.message || 'Не удалось проверить конфликты.'; }
  finally { syncBusy = false; }
});
document.querySelector('#conflict-cancel').addEventListener('click', () => conflictDialog.close());
document.querySelector('#conflict-form').addEventListener('submit', async event => {
  event.preventDefault();
  if (syncBusy || !selectedConflict) return;
  const choice = selectedConflict.candidates[Number(conflictChoice.value)];
  if (!choice) { conflictError.textContent = 'Выберите вариант.'; return; }
  syncBusy = true;
  conflictSave.disabled = true;
  try {
    const token = await syncToken();
    const current = (await loadRemoteWords(token, true)).get(selectedConflict.word);
    if (selectedConflict.kind === 'local') {
      if (!current || current.conflict || current.head !== selectedConflict.remoteHead) throw new Error('Данные на Диске изменились. Закройте окно и проверьте конфликты ещё раз.');
      const before = await chrome.storage.local.get(['words', 'syncKnown']);
      const existing = (before.words || []).find(item => item.word === current.word);
      if (!existing || existing.translation !== selectedConflict.localTranslation) throw new Error('Локальное слово изменилось. Проверьте конфликты ещё раз.');
      let head = current.head;
      let value = current.translation;
      if (choice.head === 'local' && choice.translation !== current.translation) {
        head = await uploadRevision(token, current.word, current.head, choice.translation);
        const confirmed = (await loadRemoteWords(token)).get(current.word);
        if (!confirmed || confirmed.head !== head || confirmed.translation !== choice.translation) throw new Error('Изменение ещё не подтверждено на Диске. Повторите проверку.');
        value = choice.translation;
      }
      await withWordStoreLock(async () => {
        const now = await chrome.storage.local.get(['words', 'syncKnown']);
        if (JSON.stringify(now) !== JSON.stringify(before)) throw new Error('Локальный словарь изменился. Проверьте конфликты ещё раз.');
        const words = (now.words || []).filter(item => item.word !== current.word);
        if (value !== null) words.push({ word: current.word, translation: value });
        const known = { ...(now.syncKnown || {}) };
        Object.defineProperty(known, current.word, { value: { head, translation: value }, enumerable: true, configurable: true, writable: true });
        await chrome.storage.local.set({ words, syncKnown: known });
      });
      const result = await synchronize(token);
      conflictDialog.close();
      syncStatus.textContent = `Вариант сохранён. Слов: ${result.total}. На телефоне обновите словарь.`;
      return;
    }
    const expected = selectedConflict.candidates.map(x => x.head).sort().join(',');
    if (!current?.conflict || current.candidates.map(x => x.head).sort().join(',') !== expected) throw new Error('Варианты изменились. Закройте окно и проверьте конфликты ещё раз.');
    const opId = crypto.randomUUID();
    await uploadJson(token, `${REV_PREFIX}${current.word}-${opId}.json`, { schemaVersion: 1, word: current.word, opId, parents: current.candidates.map(x => x.head), translation: choice.translation });
    const result = await synchronize(token, { word: current.word, head: opId });
    conflictDialog.close();
    syncStatus.textContent = `Вариант сохранён. Слов: ${result.total}. На телефоне обновите словарь.`;
  } catch (error) { conflictError.textContent = `${error.message || 'Не удалось сохранить вариант.'} Если связь прервалась, проверьте конфликты и синхронизацию ещё раз.`; }
  finally { syncBusy = false; conflictSave.disabled = false; }
});
