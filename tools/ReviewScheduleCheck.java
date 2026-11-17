package app.entoru.driveprototype;

public class ReviewScheduleCheck {
    public static void main(String[] args) {
        long day = 24L * 60 * 60 * 1000;
        long now = 123456;
        if (ReviewSchedule.nextDue(now, 0, true) != now + day) throw new AssertionError("first success");
        if (ReviewSchedule.nextDue(now, 1, true) != now + 3 * day) throw new AssertionError("second success");
        if (ReviewSchedule.nextDue(now, 99, true) != now + 60 * day) throw new AssertionError("maximum interval");
        if (ReviewSchedule.nextDue(now, 4, false) != now + 10 * 60 * 1000L) throw new AssertionError("retry");
        if (ReviewSchedule.nextSuccesses(4, false) != 0) throw new AssertionError("reset after failure");
        if (ReviewSchedule.nextSuccesses(0, true) != 1) throw new AssertionError("advance");
        System.out.println("Review intervals and reset verified.");
    }
}
