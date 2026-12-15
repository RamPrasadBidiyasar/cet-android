package com.cetabhyas.exam;

import com.cetabhyas.store.Progress;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Map;

/** Numbers behind the Progress board: readiness, streak calendar, XP bars, milestones. */
public final class ProgressStats {
    private ProgressStats() {}

    public static final int NONE = 0, SOME = 1, MET = 2, FUTURE = 3;
    private static final int[] STEPS = {100, 250, 500, 1000, 2000, 3000};

    /** The longest run of consecutive days on which the goal was met. */
    public static int longestStreak(Progress p) {
        int g = Plan.todayGoal(p.goal), best = 0, run = 0;
        long prev = Long.MIN_VALUE;
        for (Map.Entry<Long, Progress.Day> e : p.days.entrySet()) {
            if (e.getValue().done < g) {
                run = 0;
                continue;
            }
            run = e.getKey() == prev + 1 ? run + 1 : 1;
            prev = e.getKey();
            best = Math.max(best, run);
        }
        return best;
    }

    /**
     * Exam readiness out of 100: 30% syllabus coverage, 40% accuracy, 30% average mock marks out of 300.
     * A missing part (NaN) counts as 0.
     */
    public static int readiness(double coverage, double accuracy, double mockAvg) {
        double c = Double.isNaN(coverage) ? 0 : coverage, a = Double.isNaN(accuracy) ? 0 : accuracy;
        double m = Double.isNaN(mockAvg) ? 0 : Math.max(0, mockAvg) / 300.0;
        return (int) Math.round(100 * Math.min(1, .3 * c + .4 * a + .3 * m));
    }

    /** The next round number of questions to reach, never past {@code total}. */
    public static int nextMilestone(int done, int total) {
        for (int s : STEPS) if (s > done && s < total) return s;
        return total;
    }

    /** XP of the last {@code n} days, oldest first, ending today. */
    public static int[] xpByDay(Progress p, long today, int n) {
        int[] out = new int[n];
        for (int k = 0; k < n; k++) {
            Progress.Day d = p.days.get(today - (n - 1 - k));
            out[k] = d == null ? 0 : d.xp;
        }
        return out;
    }

    /** XP of the last {@code n} rolling 7-day weeks, oldest first, the last one ending today. */
    public static int[] xpByWeek(Progress p, long today, int n) {
        int[] days = xpByDay(p, today, n * 7);
        int[] out = new int[n];
        for (int k = 0; k < days.length; k++) out[k / 7] += days[k];
        return out;
    }

    /** First day (a Monday) of the five-week calendar that ends with this week's Sunday. */
    public static long calendarStart(long today) {
        LocalDate d = LocalDate.ofEpochDay(today);
        return d.with(DayOfWeek.MONDAY).minusWeeks(4).toEpochDay();
    }

    /** 35 cells, Monday first: FUTURE after today, MET when the goal was met, SOME for any practice, else NONE. */
    public static int[] calendar(Progress p, long today) {
        int g = Plan.todayGoal(p.goal);
        long start = calendarStart(today);
        int[] out = new int[35];
        for (int k = 0; k < 35; k++) {
            long day = start + k;
            Progress.Day d = p.days.get(day);
            out[k] = day > today ? FUTURE : d == null || d.done == 0 ? NONE : d.done >= g ? MET : SOME;
        }
        return out;
    }
}
