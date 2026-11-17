package app.entoru.driveprototype;

import java.util.Set;
import static app.entoru.driveprototype.ProgressDecision.Action;

public class ProgressDecisionCheck {
    public static void main(String[] args) {
        Set<String> ids = Set.of("remote", "old");
        if (ProgressDecision.decide(false, false, null, "0:0", "remote", "10:1", ids) != Action.ADOPT) throw new AssertionError("new device");
        if (ProgressDecision.decide(true, false, null, "10:1", "base", "0:0", ids) != Action.PUSH) throw new AssertionError("migration");
        if (ProgressDecision.decide(true, false, null, "10:1", "remote", "20:2", ids) != Action.CONFLICT) throw new AssertionError("migration conflict");
        if (ProgressDecision.decide(true, true, "old", "30:1", "remote", "20:2", ids) != Action.CONFLICT) throw new AssertionError("concurrent changes");
        if (ProgressDecision.decide(true, true, "remote", "30:1", "remote", "20:2", ids) != Action.PUSH) throw new AssertionError("normal upload");
        if (ProgressDecision.decide(true, true, "old", "20:2", "remote", "20:2", ids) != Action.ADOPT) throw new AssertionError("retry after upload");
        if (ProgressDecision.decide(true, false, "missing", "10:1", "remote", "20:2", ids) != Action.MISSING_HISTORY) throw new AssertionError("missing history");
        System.out.println("Progress migration, conflicts and retry verified.");
    }
}
