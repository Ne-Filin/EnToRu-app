const form = document.querySelector("#search-form");
const wordInput = document.querySelector("#word");
const status = document.querySelector("#status");
const result = document.querySelector("#result");
const translations = document.querySelector("#translations");
const translationInput = document.querySelector("#translation");
const saved = document.querySelector("#saved");
const forms = document.querySelector("#forms");
const formsGroup = document.querySelector("#forms-group");
let dictionaryPromise;
let lookupVersion = 0;
let currentDictionary = null;

const irregularForms = {
  am: "be", is: "be", are: "be", was: "be", were: "be", been: "be", being: "be",
  went: "go", gone: "go", did: "do", done: "do", had: "have", has: "have",
  said: "say", saw: "see", seen: "see", made: "make", took: "take", taken: "take",
  came: "come", got: "get", given: "give", gave: "give", knew: "know", known: "know",
  thought: "think", found: "find", told: "tell", became: "become", began: "begin",
  begun: "begin", brought: "bring", bought: "buy", wrote: "write", written: "write",
  ran: "run", ate: "eat", eaten: "eat", drank: "drink", drunk: "drink",
  children: "child", men: "man", women: "woman", people: "person", mice: "mouse", feet: "foot", teeth: "tooth"
};

function possibleForms(word, data) {
  const candidates = [word, irregularForms[word]];
  if (word.endsWith("ies") && word.length > 3) candidates.push(word.slice(0, -3) + "y");
  if (word.endsWith("ing") && word.length > 4) {
    const stem = word.slice(0, -3);
    candidates.push(stem, stem + "e");
    if (/(.)\1$/.test(stem)) candidates.push(stem.slice(0, -1));
  }
  if (word.endsWith("ed") && word.length > 3) {
    const stem = word.slice(0, -2);
    candidates.push(stem, stem + "e");
    if (/(.)\1$/.test(stem)) candidates.push(stem.slice(0, -1));
  }
  if (word.endsWith("es") && word.length > 3) candidates.push(word.slice(0, -2));
  if (word.endsWith("s") && word.length > 2) candidates.push(word.slice(0, -1));
  return [...new Set(candidates.filter(candidate => candidate && Object.hasOwn(data, candidate)))];
}

function showForm(form) {
  const options = form && currentDictionary ? currentDictionary[form] : [];
  translations.replaceChildren();
  for (const item of options) translations.add(new Option(item, item));
  translations.hidden = options.length === 0;
  translationInput.value = options[0] || "";
}

function dictionary() {
  if (!dictionaryPromise) dictionaryPromise = fetch("dictionary.json").then((response) => {
    if (!response.ok) throw new Error("Словарь не найден");
    return response.json();
  });
  return dictionaryPromise;
}

async function lookup() {
  const version = ++lookupVersion;
  const word = wordInput.value.trim().toLowerCase();
  result.hidden = true;
  if (!/^[a-z]+$/.test(word)) { status.textContent = "Введите одно английское слово без пробелов и знаков."; return; }
  wordInput.value = word;
  status.textContent = "Ищем в словаре…";
  try {
    const data = await dictionary();
    if (version !== lookupVersion) return;
    currentDictionary = data;
    const foundForms = possibleForms(word, data);
    forms.replaceChildren();
    for (const form of foundForms) forms.add(new Option(form === word ? `${form} (точное совпадение)` : `${form} (предполагаемая форма)`, form));
    formsGroup.hidden = foundForms.length === 0;
    if (foundForms.length) forms.value = foundForms[0];
    showForm(foundForms[0]);
    status.textContent = foundForms.length ? (foundForms[0] === word ? "Найдено точное совпадение." : `Точного совпадения нет. Возможная форма: ${foundForms[0]}.`) : "Слово не найдено. Можно ввести перевод вручную.";
    result.hidden = false;
  } catch {
    if (version !== lookupVersion) return;
    status.textContent = "Не удалось загрузить словарь. Проверьте, что файл dictionary.json находится в папке расширения.";
  }
}

async function renderSaved() {
  const { words = [] } = await chrome.storage.local.get("words");
  saved.replaceChildren();
  for (const item of words.slice().reverse()) {
    const li = document.createElement("li");
    const text = document.createElement("span");
    text.textContent = `${item.word} — ${item.translation} `;
    const edit = document.createElement("button");
    edit.type = "button";
    edit.textContent = "Изменить";
    edit.addEventListener("click", () => editSyncedWord(item));
    const remove = document.createElement("button");
    remove.type = "button";
    remove.textContent = "Удалить";
    remove.addEventListener("click", () => deleteSyncedWord(item));
    li.append(text, edit, remove);
    saved.append(li);
  }
}

form.addEventListener("submit", (event) => { event.preventDefault(); lookup(); });
wordInput.addEventListener("input", () => { lookupVersion++; result.hidden = true; status.textContent = ""; });
translations.addEventListener("change", () => { translationInput.value = translations.value; });
forms.addEventListener("change", () => { showForm(forms.value); });
document.querySelector("#save").addEventListener("click", async () => {
  const word = wordInput.value.trim().toLowerCase();
  const translation = translationInput.value.trim();
  if (!translation) { status.textContent = "Введите перевод перед сохранением."; return; }
  const added = await withWordStoreLock(async () => {
    const { words = [] } = await chrome.storage.local.get("words");
    if (words.some((item) => item.word === word)) return false;
    words.push({ word, translation });
    await chrome.storage.local.set({ words });
    return true;
  });
  if (!added) { status.textContent = "Это слово уже сохранено в браузере."; return; }
  status.textContent = "Сохранено в браузере. Чтобы увидеть слово на телефоне, отправьте слова на Google Диск.";
  await renderSaved();
  const mode = new URLSearchParams(location.search);
  if (mode.get('embedded') === '1') window.parent.postMessage({ type: 'entoru-close' }, '*');
  else if (mode.get('standalone') === '1') window.close();
});
wordInput.value = new URLSearchParams(location.search).get("word") || "";
renderSaved();
if (wordInput.value) lookup();
