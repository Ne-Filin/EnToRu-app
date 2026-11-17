const chromeTranslateButton = document.querySelector('#chrome-translate');
const chromeTranslationStatus = document.querySelector('#chrome-translation-status');
const useChromeTranslation = document.querySelector('#use-chrome-translation');
const openChromeTranslation = document.querySelector('#chrome-translate-open');
let machineTranslation = '';
let translatedWord = '';
let translationGeneration = 0;
let translator;
let userRequestedTranslator = false;

function translatorOptions() {
  return {
    sourceLanguage: 'en', targetLanguage: 'ru',
    monitor(monitor) { monitor.addEventListener('downloadprogress', event => {
      chromeTranslationStatus.textContent = `Загружаем модель: ${Math.round(event.loaded * 100)}%.`;
    }); },
  };
}

function showTranslatorError(error) {
  const policy = document.permissionsPolicy || document.featurePolicy;
  const blocked = policy?.allowsFeature?.('translator') === false;
  const embedded = new URLSearchParams(location.search).get('embedded') === '1';
  if (embedded && (blocked || error?.name === 'NotAllowedError')) {
    chromeTranslationStatus.textContent = 'Chrome или этот сайт не разрешает запустить переводчик в этом окне. Откройте его в отдельной вкладке.';
    const url = new URL(chrome.runtime.getURL('result.html'));
    url.searchParams.set('word', wordInput.value.trim().toLowerCase());
    openChromeTranslation.href = url.toString();
    openChromeTranslation.hidden = false;
  } else {
    chromeTranslationStatus.textContent = globalThis.Translator ? 'Не удалось запустить переводчик. Проверьте подключение к интернету и нажмите кнопку ещё раз.' : 'Встроенный переводчик Chrome недоступен. Используйте варианты словаря.';
  }
}

async function translateWithChrome() {
  const word = wordInput.value.trim().toLowerCase();
  if (!/^[a-z]{1,100}$/.test(word)) { chromeTranslationStatus.textContent = 'Введите одно английское слово.'; return; }
  const generation = ++translationGeneration;
  userRequestedTranslator = true;
  chromeTranslateButton.disabled = true;
  openChromeTranslation.hidden = true;
  useChromeTranslation.hidden = true;
  chromeTranslationStatus.textContent = 'Подготавливаем встроенный переводчик…';
  try {
    if (!globalThis.Translator) throw new Error('unavailable');
    // Invoke create directly from the click/submit handler: Chrome may require
    // user activation when the model needs to be downloaded.
    const instance = translator || await globalThis.Translator.create(translatorOptions());
    translator = instance;
    const translated = (await instance.translate(word)).trim();
    if (generation !== translationGeneration || wordInput.value.trim().toLowerCase() !== word) return;
    if (!translated) throw new Error('empty');
    machineTranslation = translated.slice(0, 200);
    translatedWord = word;
    chromeTranslateButton.textContent = 'Перевести с помощью Chrome';
    chromeTranslationStatus.textContent = `Вариант Chrome: ${machineTranslation}`;
    useChromeTranslation.hidden = false;
  } catch (error) {
    if (generation === translationGeneration) showTranslatorError(error);
  } finally { chromeTranslateButton.disabled = false; }
}

wordInput.addEventListener('input', () => {
  translationGeneration++;
  machineTranslation = '';
  useChromeTranslation.hidden = true;
  openChromeTranslation.hidden = true;
  chromeTranslationStatus.textContent = '';
});
chromeTranslateButton.addEventListener('click', translateWithChrome);
form.addEventListener('submit', () => { translateWithChrome(); });
useChromeTranslation.addEventListener('click', () => {
  if (machineTranslation && wordInput.value.trim().toLowerCase() === translatedWord) translationInput.value = machineTranslation;
});

// Only initialize without a gesture when Chrome reports that the model is ready.
if (globalThis.Translator?.availability) {
  globalThis.Translator.availability({ sourceLanguage: 'en', targetLanguage: 'ru' }).then(async availability => {
    if (userRequestedTranslator || availability !== 'available') return;
    const instance = await globalThis.Translator.create(translatorOptions());
    if (userRequestedTranslator) { instance.destroy(); return; }
    translator = instance;
    chromeTranslateButton.textContent = 'Перевести с помощью Chrome';
    if (/^[a-z]{1,100}$/i.test(wordInput.value.trim())) await translateWithChrome();
  }).catch(() => { /* The button offers a retry with user activation. */ });
}
