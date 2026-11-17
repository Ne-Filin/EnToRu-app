// This is a connectivity experiment, not dictionary synchronization.
const TEST_FILE = 'entoru-drive-prototype-v1.json';
const DRIVE_API = 'https://www.googleapis.com/drive/v3/files';
const UPLOAD_API = 'https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name';
const status = document.querySelector('#status');
const result = document.querySelector('#result');
const buttons = Array.from(document.querySelectorAll('button'));

async function authorizedRequest(url, token, options = {}) {
  const response = await fetch(url, {
    ...options,
    headers: { ...options.headers, Authorization: `Bearer ${token}` },
  });
  if (!response.ok) {
    throw new Error(`Google Диск вернул ошибку HTTP ${response.status}. Проверьте настройку API и разрешения.`);
  }
  return response.json();
}

async function findTestFile(token) {
  const params = new URLSearchParams({
    spaces: 'appDataFolder',
    q: `name = '${TEST_FILE}' and trashed = false`,
    fields: 'files(id,name)',
    pageSize: '10',
  });
  const data = await authorizedRequest(`${DRIVE_API}?${params}`, token);
  if (data.files.length > 1) throw new Error('Найдено несколько тестовых файлов. Нужна ручная проверка перед продолжением.');
  return data.files[0];
}

async function getToken() {
  if (!chrome.runtime.getManifest().oauth2?.client_id) {
    throw new Error('Сначала настройте OAuth-клиент Google в расширении. Подробности — в инструкции проекта.');
  }
  const response = await chrome.identity.getAuthToken({ interactive: true });
  if (!response.token) throw new Error('Google не выдал разрешение на доступ.');
  return response.token;
}

async function createTestFile(token) {
  const existing = await findTestFile(token);
  if (existing) return 'Тестовый файл уже существует. Нажмите «Прочитать запись».';
  const boundary = 'entoru_prototype_boundary_2026';
  const metadata = { name: TEST_FILE, parents: ['appDataFolder'], mimeType: 'application/json' };
  const data = { schemaVersion: 1, word: 'book', translation: 'книга', purpose: 'EnToRu Drive prototype' };
  const body = `--${boundary}\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n${JSON.stringify(metadata)}\r\n--${boundary}\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n${JSON.stringify(data)}\r\n--${boundary}--`;
  await authorizedRequest(UPLOAD_API, token, {
    method: 'POST',
    headers: { 'Content-Type': `multipart/related; boundary=${boundary}` },
    body,
  });
  return 'Тестовый файл создан. Теперь нажмите «Прочитать запись».';
}

async function readTestFile(token) {
  const file = await findTestFile(token);
  if (!file) throw new Error('Тестовый файл не найден. Сначала создайте тестовую запись.');
  const data = await authorizedRequest(`${DRIVE_API}/${encodeURIComponent(file.id)}?alt=media`, token);
  if (data.schemaVersion !== 1 || typeof data.word !== 'string' || typeof data.translation !== 'string') {
    throw new Error('Тестовый файл имеет неожиданный формат.');
  }
  result.textContent = `${data.word} — ${data.translation}`;
  result.hidden = false;
  return 'Запись прочитана из Google Диска.';
}

async function run(operation) {
  buttons.forEach(button => { button.disabled = true; });
  result.hidden = true;
  status.textContent = 'Подключаем Google Диск…';
  try {
    const token = await getToken();
    status.textContent = await operation(token);
  } catch (error) {
    // Do not print tokens, request URLs, or response bodies.
    status.textContent = error.message || 'Не удалось подключиться к Google Диску.';
  } finally {
    buttons.forEach(button => { button.disabled = false; });
  }
}

document.querySelector('#write').addEventListener('click', () => run(createTestFile));
document.querySelector('#read').addEventListener('click', () => run(readTestFile));
