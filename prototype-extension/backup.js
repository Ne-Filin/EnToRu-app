const backupStatus = document.querySelector('#backup-status');
const backupFile = document.querySelector('#backup-file');

function validateBackupWord(item) {
  return item && typeof item.word === 'string' && /^[a-z]{1,100}$/.test(item.word) &&
    typeof item.translation === 'string' && item.translation.trim().length > 0 && item.translation.length <= 200;
}

function mergeBackup(existing, backup) {
  if (!Array.isArray(existing) || existing.some(item => !validateBackupWord(item))) throw new Error('Текущий словарь содержит некорректную запись.');
  if (!backup || backup.format !== 'entoru-words' || backup.version !== 1 || !Array.isArray(backup.words) || backup.words.length > 100000 || backup.words.some(item => !validateBackupWord(item))) {
    throw new Error('Файл не похож на резервную копию EnToRu или содержит некорректные данные.');
  }
  const merged = existing.slice();
  const seen = new Map(existing.map(item => [item.word, item.translation]));
  let added = 0, conflicts = 0, duplicates = 0;
  for (const item of backup.words) {
    if (seen.has(item.word)) {
      if (seen.get(item.word) === item.translation) duplicates++; else conflicts++;
      continue;
    }
    merged.push({ word: item.word, translation: item.translation });
    seen.set(item.word, item.translation);
    added++;
  }
  return { words: merged, added, conflicts, duplicates };
}

document.querySelector('#backup-export').addEventListener('click', async () => {
  try {
    const { words = [] } = await chrome.storage.local.get('words');
    mergeBackup(words, { format: 'entoru-words', version: 1, words: [] });
    const data = JSON.stringify({ format: 'entoru-words', version: 1, words }, null, 2);
    const url = URL.createObjectURL(new Blob([data], { type: 'application/json' }));
    const link = document.createElement('a');
    link.href = url;
    link.download = `entoru-words-${new Date().toISOString().slice(0, 10)}.json`;
    link.click();
    setTimeout(() => URL.revokeObjectURL(url), 30000);
    backupStatus.textContent = 'Браузеру передан файл со словами. Проверьте загрузки Chrome; прогресс повторения в копию не входит.';
  } catch (error) {
    backupStatus.textContent = `Не удалось создать копию: ${error.message || 'неизвестная ошибка'}`;
  }
});

document.querySelector('#backup-choose').addEventListener('click', () => backupFile.click());
backupFile.addEventListener('change', async () => {
  const file = backupFile.files?.[0];
  if (!file) return;
  try {
    if (file.size > 5 * 1024 * 1024) throw new Error('Файл больше 5 МБ.');
    const data = JSON.parse(await file.text());
    const merged = await withWordStoreLock(async () => {
      const { words = [] } = await chrome.storage.local.get('words');
      const next = mergeBackup(words, data);
      if (next.added) await chrome.storage.local.set({ words: next.words });
      return next;
    });
    await renderSaved();
    backupStatus.textContent = `Добавлено: ${merged.added}; уже были: ${merged.duplicates}; с другим переводом пропущено: ${merged.conflicts}. На Диск изменения отправляются отдельно.`;
  } catch (error) {
    backupStatus.textContent = `Копия не загружена: ${error instanceof SyntaxError ? 'некорректный JSON.' : (error.message || 'неизвестная ошибка.')}`;
  } finally {
    backupFile.value = '';
  }
});
