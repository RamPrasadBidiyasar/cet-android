package com.cetabhyas.store;

import com.cetabhyas.data.Question;
import com.cetabhyas.exam.MockSession;
import com.cetabhyas.exam.Plan;
import com.cetabhyas.sched.CardState;
import com.cetabhyas.sched.Rating;
import com.cetabhyas.sched.Sm2;
import com.cetabhyas.sched.Streak;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Everything the app remembers about the learner. Pure Java; saved by {@link ProgressCodec}. */
public final class Progress {
    public static final int XP_RIGHT = 10, XP_WRONG = 2;
    /** Time on one question is capped, so a phone left open does not inflate the minutes. */
    public static final long MAX_SPENT_MS = 120_000L;

    public static final class Attempt {
        public int tries, right, last = -1;
        public long at;
        /** Whether the most recent answer was right. */
        public boolean lastRight;
    }

    public static final class Day {
        public int done, right, xp, secs;

        public int minutes() {
            return secs / 60;
        }
    }

    public ZoneId zone = ZoneId.systemDefault();
    public final Map<String, Attempt> attempts = new HashMap<>();
    public final Map<String, CardState> revision = new HashMap<>();
    public final TreeMap<Long, Day> days = new TreeMap<>();
    public final TreeMap<Integer, MockSession> mocks = new TreeMap<>();
    public final Map<String, Integer> pdfPage = new HashMap<>();
    public int goal = Plan.GOAL_DEFAULT;
    public boolean remind = true;
    public int remindHour = 19, remindMin = 0;
    public String lastSubject = "", lastTopic = "";
    /** The notes PDF last opened, for "पढ़ना जारी रखें". */
    public String lastPdf = "";

    public long epochDay(long now) {
        return Instant.ofEpochMilli(now).atZone(zone).toLocalDate().toEpochDay();
    }

    public Day dayAt(long epochDay) {
        Day d = days.get(epochDay);
        if (d == null) days.put(epochDay, d = new Day());
        return d;
    }

    public Day today(long now) {
        return dayAt(epochDay(now));
    }

    /** Records a practice answer: attempt, today's totals and XP; a wrong answer goes into revision. */
    public void record(Question q, int chosen, long now, long spentMs) {
        boolean right = chosen == q.answerIndex;
        Attempt a = attempts.get(q.id);
        if (a == null) attempts.put(q.id, a = new Attempt());
        a.tries++;
        if (right) a.right++;
        a.last = chosen;
        a.lastRight = right;
        a.at = now;
        Day d = today(now);
        d.done++;
        if (right) d.right++;
        d.xp += right ? XP_RIGHT : XP_WRONG;
        d.secs += (int) (Math.max(0, Math.min(MAX_SPENT_MS, spentMs)) / 1000);
        if (!right) addToRevision(q.id, now);
    }

    /** Puts a question into spaced revision (or back to the start if it is already there). */
    public void addToRevision(String id, long now) {
        revision.put(id, Sm2.next(revision.get(id), Rating.AGAIN, now));
    }

    /** A revision card was rated; it counts toward today's goal. */
    public void rate(String id, Rating r, long now) {
        revision.put(id, Sm2.next(revision.get(id), r, now));
        today(now).done++;
    }

    /** Ids of revision cards due at {@code now}, most overdue first. */
    public List<String> dueRevision(long now) {
        List<Map.Entry<String, CardState>> due = new ArrayList<>();
        for (Map.Entry<String, CardState> e : revision.entrySet()) if (e.getValue().due <= now) due.add(e);
        Collections.sort(due, new Comparator<Map.Entry<String, CardState>>() {
            @Override
            public int compare(Map.Entry<String, CardState> a, Map.Entry<String, CardState> b) {
                int c = Long.compare(a.getValue().due, b.getValue().due);
                return c != 0 ? c : a.getKey().compareTo(b.getKey());
            }
        });
        List<String> out = new ArrayList<>(due.size());
        for (Map.Entry<String, CardState> e : due) out.add(e.getKey());
        return out;
    }

    /** Days in a row on which the daily goal was met, as {@link Streak#count} counts them. */
    public int streak(long todayEpochDay) {
        int g = Plan.todayGoal(goal);
        Set<Long> met = new HashSet<>();
        for (Map.Entry<Long, Day> e : days.entrySet()) if (e.getValue().done >= g) met.add(e.getKey());
        return Streak.count(met, todayEpochDay);
    }

    public int totalXp() {
        int n = 0;
        for (Day d : days.values()) n += d.xp;
        return n;
    }

    /** Mocks submitted so far. */
    public int mocksDone() {
        int n = 0;
        for (MockSession m : mocks.values()) if (m.submitted) n++;
        return n;
    }
}
