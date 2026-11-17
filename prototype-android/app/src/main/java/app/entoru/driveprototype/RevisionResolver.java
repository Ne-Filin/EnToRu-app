package app.entoru.driveprototype;

import java.util.*;

public final class RevisionResolver {
    private static final String UUID = "[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}";
    private RevisionResolver() {}
    public static final class Revision {
        public final String id, translation;
        public final List<String> parents;
        public final long changedAt;
        public Revision(String id, String parent, String translation) { this(id, Collections.singletonList(parent), translation); }
        public Revision(String id, List<String> parents, String translation) { this(id, parents, translation, 0); }
        public Revision(String id, List<String> parents, String translation, long changedAt) { this.id = id; this.parents = parents; this.translation = translation; this.changedAt = changedAt; }
    }
    public static final class State {
        public final String head, translation;
        public final List<State> candidates;
        public final long changedAt;
        public State(String head, String translation) { this(head, translation, 0); }
        public State(String head, String translation, long changedAt) { this.head = head; this.translation = translation; this.changedAt = changedAt; this.candidates = Collections.emptyList(); }
        private State(List<State> candidates) { this.head = null; this.translation = null; this.changedAt = 0; this.candidates = candidates; }
        public boolean isConflict() { return !candidates.isEmpty(); }
    }
    public static State resolve(String word, String base, List<Revision> revisions) {
        State result = analyze(word, base, revisions);
        if (result.isConflict()) throw new IllegalStateException("Конфликт изменений слова «" + word + "». Разрешите его в расширении Chrome.");
        return result;
    }
    public static State latest(State state) {
        return state.isConflict() ? Collections.max(state.candidates, Comparator.comparingLong((State s) -> s.changedAt).thenComparing(s -> s.head)) : state;
    }
    public static State analyze(String word, String base, List<Revision> revisions) {
        return analyze(word, base, revisions, 200);
    }
    public static State analyze(String word, String base, List<Revision> revisions, int maxLength) {
        if (word == null || !word.matches("[a-z]{1,100}") || base == null || base.trim().isEmpty() || base.length() > maxLength) throw new IllegalStateException("Повреждена исходная запись слова «" + word + "».");
        Map<String, Revision> byId = new HashMap<>();
        for (Revision r : revisions) {
            if (r == null || r.id == null || !r.id.matches(UUID) || r.parents == null || r.parents.isEmpty() || r.parents.size() > 100 || new HashSet<>(r.parents).size() != r.parents.size() || (r.translation != null && (r.translation.trim().isEmpty() || r.translation.length() > maxLength))) throw new IllegalStateException("Повреждена история слова «" + word + "».");
            for (String p : r.parents) if (p == null || !(p.equals("base") || p.matches(UUID)) || p.equals(r.id)) throw new IllegalStateException("Повреждена история слова «" + word + "».");
            Revision old = byId.put(r.id, r);
            if (r.changedAt < 0 || (old != null && (!new HashSet<>(old.parents).equals(new HashSet<>(r.parents)) || !Objects.equals(old.translation, r.translation) || old.changedAt != r.changedAt))) throw new IllegalStateException("Разные версии изменения слова «" + word + "».");
        }
        Map<String, List<String>> children = new HashMap<>();
        Map<String, Integer> indegree = new HashMap<>();
        for (Revision r : byId.values()) {
            int n = 0;
            for (String p : r.parents) {
                if (!p.equals("base") && !byId.containsKey(p)) throw new IllegalStateException("История слова «" + word + "» неполная.");
                if (!p.equals("base")) n++;
                children.computeIfAbsent(p, ignored -> new ArrayList<>()).add(r.id);
            }
            indegree.put(r.id, n);
        }
        Deque<String> ready = new ArrayDeque<>();
        for (Map.Entry<String, Integer> entry : indegree.entrySet()) if (entry.getValue() == 0) ready.add(entry.getKey());
        int processed = 0;
        while (!ready.isEmpty()) {
            String id = ready.remove(); processed++;
            for (String child : children.getOrDefault(id, Collections.emptyList())) {
                int remaining = indegree.get(child) - 1;
                indegree.put(child, remaining);
                if (remaining == 0) ready.add(child);
            }
        }
        if (processed != byId.size()) throw new IllegalStateException("История слова «" + word + "» неполная или повреждена.");
        List<State> tips = new ArrayList<>();
        for (Revision r : byId.values()) if (!children.containsKey(r.id)) tips.add(new State(r.id, r.translation, r.changedAt));
        if (tips.isEmpty()) tips.add(new State("base", base));
        tips.sort(Comparator.comparing(s -> s.head));
        return tips.size() == 1 ? tips.get(0) : new State(tips);
    }
}
