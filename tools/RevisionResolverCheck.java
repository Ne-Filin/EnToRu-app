package app.entoru.driveprototype;

import java.util.Arrays;
import java.util.Collections;

public class RevisionResolverCheck {
    private static final String A = "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa";
    private static final String B = "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb";
    private static RevisionResolver.Revision rev(String id, String parent, String translation) { return new RevisionResolver.Revision(id, parent, translation); }
    public static void main(String[] args) {
        if (!RevisionResolver.resolve("book", "книга", Collections.emptyList()).head.equals("base")) throw new AssertionError("base");
        if (RevisionResolver.resolve("book", "книга", Arrays.asList(rev(B, A, null), rev(A, "base", "том"))).translation != null) throw new AssertionError("delete");
        try { RevisionResolver.resolve("book", "книга", Arrays.asList(rev(A, "base", "том"), rev(B, "base", "книга"))); throw new AssertionError("conflict missed"); } catch (IllegalStateException expected) { }
        try { RevisionResolver.resolve("book", "книга", Arrays.asList(rev(A, B, "том"))); throw new AssertionError("missing parent missed"); } catch (IllegalStateException expected) { }
        String c = "cccccccc-cccc-4ccc-8ccc-cccccccccccc";
        java.util.List<RevisionResolver.Revision> branches = Arrays.asList(rev(A, "base", "том"), rev(B, "base", null));
        if (RevisionResolver.analyze("book", "книга", branches).candidates.size() != 2) throw new AssertionError("branch choices");
        java.util.List<RevisionResolver.Revision> timed = Arrays.asList(new RevisionResolver.Revision(A, Collections.singletonList("base"), "том", 100), new RevisionResolver.Revision(B, Collections.singletonList("base"), null, 200));
        if (RevisionResolver.latest(RevisionResolver.analyze("book", "книга", timed)).translation != null) throw new AssertionError("latest deletion");
        java.util.List<RevisionResolver.Revision> tied = Arrays.asList(new RevisionResolver.Revision(A, Collections.singletonList("base"), "том", 200), new RevisionResolver.Revision(B, Collections.singletonList("base"), null, 200));
        if (!RevisionResolver.latest(RevisionResolver.analyze("book", "книга", tied)).head.equals(B)) throw new AssertionError("tie break");
        if (!RevisionResolver.resolve("book", "книга", Arrays.asList(rev(A, "base", "том"), rev(B, "base", null), new RevisionResolver.Revision(c, Arrays.asList(A, B), "том"))).translation.equals("том")) throw new AssertionError("merge");
        System.out.println("Android revision resolver verified.");
    }
}
