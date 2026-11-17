package app.entoru.driveprototype;

/** Small, local-only spaced review schedule. Times are milliseconds since epoch. */
public final class ReviewSchedule {
    private static final long DAY = 24L * 60 * 60 * 1000;
    private static final long[] DAYS = {1, 3, 7, 14, 30, 60};
    private ReviewSchedule() {}

    public static int nextSuccesses(int previousSuccesses, boolean remembered) {
        if (!remembered) return 0;
        return Math.min(Math.max(previousSuccesses, 0), DAYS.length - 1) + 1;
    }

    public static long nextDue(long now, int previousSuccesses, boolean remembered) {
        if (!remembered) return now + 10L * 60 * 1000;
        int index = Math.min(Math.max(previousSuccesses, 0), DAYS.length - 1);
        return now + DAYS[index] * DAY;
    }
}
