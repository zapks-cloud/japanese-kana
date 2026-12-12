package com.zaid.nihongo;

/** Simplified SM-2 scheduler. Grades: 1 again, 3 hard, 4 good, 5 easy. */
public final class Srs {

    public static final int AGAIN = 1, HARD = 3, GOOD = 4, EASY = 5;

    public static int[] next(int[] cur, int q, long today) {
        int reps = 0, efx100 = 250, interval = 0, lapses = 0;
        if (cur != null) {
            reps = cur[0];
            efx100 = cur[1];
            interval = cur[2];
            lapses = cur[4];
        }
        int due;
        if (q < 3) {
            reps = 0;
            interval = 1;
            lapses++;
            due = (int) today;
        } else {
            reps++;
            if (reps == 1) interval = 1;
            else if (reps == 2) interval = 6;
            else interval = Math.max(1, Math.round(interval * (efx100 / 100f)));
            double ef = efx100 / 100.0;
            ef = ef + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02));
            if (ef < 1.3) ef = 1.3;
            efx100 = (int) Math.round(ef * 100);
            due = (int) (today + interval);
        }
        return new int[]{reps, efx100, interval, due, lapses};
    }

    public static String humanInterval(int[] s) {
        if (s == null) return Lang.s("جديدة");
        int d = s[2];
        if (d <= 0) return Lang.s("اليوم");
        if (d == 1) return Lang.s("بعد يوم");
        if (d == 2) return Lang.s("بعد يومين");
        if (d <= 10) return Lang.s("بعد ") + d + Lang.s(" أيام");
        return Lang.s("بعد ") + d + Lang.s(" يوما");
    }
}
