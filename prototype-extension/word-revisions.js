// Append-only word history. A resolution joins all selected branches.
const REVISION_UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/;
function withWordStoreLock(work) { return globalThis.navigator?.locks ? navigator.locks.request('entoru-word-store', work) : work(); }

function analyzeWordRevisions(word, baseTranslation, revisions, maxTranslationLength = 200) {
  if (!/^[a-z]{1,100}$/.test(word) || typeof baseTranslation !== 'string' || !baseTranslation.trim() || baseTranslation.length > maxTranslationLength) throw new Error(`Повреждена исходная запись слова «${word}».`);
  const byId = new Map();
  for (const r of revisions) {
    const parents = Array.isArray(r?.parents) && r.parent === undefined ? r.parents : (typeof r?.parent === 'string' && r.parents === undefined ? [r.parent] : []);
    if (!r || r.schemaVersion !== 1 || r.word !== word || !REVISION_UUID.test(r.opId) || parents.length < 1 || parents.length > 100 || new Set(parents).size !== parents.length ||
        parents.some(p => (p !== 'base' && !REVISION_UUID.test(p)) || p === r.opId) ||
        !(r.translation === null || (typeof r.translation === 'string' && r.translation.trim() && r.translation.length <= maxTranslationLength))) throw new Error(`Повреждена история слова «${word}».`);
    if (r.changedAt !== undefined && (!Number.isSafeInteger(r.changedAt) || r.changedAt < 0)) throw new Error(`Повреждено время изменения слова «${word}».`);
    const normalized = { opId: r.opId, parents: [...parents].sort(), translation: r.translation, changedAt: r.changedAt || 0 };
    const prior = byId.get(r.opId);
    if (prior && JSON.stringify(prior) !== JSON.stringify(normalized)) throw new Error(`Обнаружены разные версии изменения слова «${word}».`);
    byId.set(r.opId, normalized);
  }
  const children = new Map();
  for (const r of byId.values()) for (const parent of r.parents) {
    if (parent !== 'base' && !byId.has(parent)) throw new Error(`История слова «${word}» неполная.`);
    if (!children.has(parent)) children.set(parent, []);
    children.get(parent).push(r.opId);
  }
  const reached = new Set(['base']);
  const stack = ['base'];
  while (stack.length) for (const child of children.get(stack.pop()) || []) if (!reached.has(child)) { reached.add(child); stack.push(child); }
  if (reached.size !== byId.size + 1) throw new Error(`История слова «${word}» неполная или повреждена.`);
  // Every revision must eventually lead back to base; a reachable cycle is also invalid.
  const indegree = new Map([...byId].map(([id, r]) => [id, r.parents.filter(p => p !== 'base').length]));
  const ready = [...indegree].filter(([, count]) => count === 0).map(([id]) => id);
  let processed = 0;
  while (ready.length) { const id = ready.pop(); processed++; for (const child of children.get(id) || []) { indegree.set(child, indegree.get(child) - 1); if (!indegree.get(child)) ready.push(child); } }
  if (processed !== byId.size) throw new Error(`Цикл в истории слова «${word}».`);
  const tips = [...byId.values()].filter(r => !children.has(r.opId)).map(r => ({ head: r.opId, translation: r.translation, changedAt: r.changedAt }));
  if (!tips.length) tips.push({ head: 'base', translation: baseTranslation });
  tips.sort((a, b) => a.head.localeCompare(b.head));
  return { word, baseTranslation, conflict: tips.length > 1, candidates: tips, head: tips.length === 1 ? tips[0].head : null, translation: tips.length === 1 ? tips[0].translation : null };
}
function latestWordRevision(state) {
  if (!state.conflict) return state;
  const winner = [...state.candidates].sort((a, b) => (b.changedAt || 0) - (a.changedAt || 0) || (a.head < b.head ? 1 : -1))[0];
  return { ...state, conflict: false, head: winner.head, translation: winner.translation };
}
function resolveWordRevisions(word, baseTranslation, revisions) {
  const state = analyzeWordRevisions(word, baseTranslation, revisions);
  if (state.conflict) throw new Error(`Конфликт изменений слова «${word}». Данные сохранены; выберите вариант в разделе разрешения конфликтов.`);
  return state;
}
