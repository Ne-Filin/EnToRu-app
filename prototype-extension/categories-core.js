// Lists are stored as immutable revisions, separate from word and progress history.
const CATEGORY_EVENT_PREFIX = 'entoru-categories-v1-';
const CATEGORY_SNAPSHOT_LIMIT = 1024 * 1024;

function validateCategories(lists) {
  if (!Array.isArray(lists) || lists.length > 200) throw new Error('Повреждён список категорий.');
  const ids = new Set();
  for (const list of lists) {
    if (!list || !REVISION_UUID.test(list.id) || ids.has(list.id) || typeof list.name !== 'string' || !list.name.trim() || list.name !== list.name.trim() || list.name.length > 60 ||
        !Array.isArray(list.words) || list.words.length > 10000 || list.words.some(word => typeof word !== 'string' || !/^[a-z]{1,100}$/.test(word)) || new Set(list.words).size !== list.words.length) throw new Error('Повреждена категория или её состав.');
    ids.add(list.id);
  }
  if (JSON.stringify(lists).length > CATEGORY_SNAPSHOT_LIMIT) throw new Error('Списки слишком велики для этой версии приложения.');
  return lists;
}

function analyzeCategories(events) {
  const revisions = events.map(event => {
    if (!event || event.schemaVersion !== 1 || !REVISION_UUID.test(event.opId)) throw new Error('Повреждена история списков.');
    validateCategories(event.lists);
    const result = { schemaVersion: 1, word: 'categories', opId: event.opId, translation: JSON.stringify(event.lists) };
    if (Object.hasOwn(event, 'parent')) result.parent = event.parent;
    if (Object.hasOwn(event, 'parents')) result.parents = event.parents;
    return result;
  });
  const state = analyzeWordRevisions('categories', '[]', revisions, CATEGORY_SNAPSHOT_LIMIT);
  return { ...state, lists: state.conflict ? null : validateCategories(JSON.parse(state.translation)),
    candidates: state.candidates.map(candidate => ({ head: candidate.head, lists: validateCategories(JSON.parse(candidate.translation)) })) };
}

function exclusiveCategoryWords(lists, listId) {
  validateCategories(lists);
  const selected = lists.find(list => list.id === listId);
  if (!selected) throw new Error('Список не найден.');
  const elsewhere = new Set(lists.filter(list => list.id !== listId).flatMap(list => list.words));
  return selected.words.filter(word => !elsewhere.has(word));
}
