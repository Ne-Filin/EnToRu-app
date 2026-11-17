package app.entoru.driveprototype;

import java.util.Set;

/** Decides what to do without altering either local or remote progress. */
public final class ProgressDecision {
    public enum Action { ADOPT, PUSH, CONFLICT, MISSING_HISTORY }
    private ProgressDecision() {}
    public static Action decide(boolean hasLocal, boolean dirty, String knownHead, String localValue, String remoteHead, String remoteValue, Set<String> remoteIds) {
        if (knownHead != null && !knownHead.equals("base") && !remoteIds.contains(knownHead)) return Action.MISSING_HISTORY;
        if (!hasLocal) return Action.ADOPT;
        if (knownHead == null) {
            if (localValue.equals(remoteValue)) return Action.ADOPT;
            return remoteHead.equals("base") ? Action.PUSH : Action.CONFLICT;
        }
        if (!dirty) return Action.ADOPT;
        if (localValue.equals(remoteValue)) return Action.ADOPT;
        return knownHead.equals(remoteHead) ? Action.PUSH : Action.CONFLICT;
    }
}
