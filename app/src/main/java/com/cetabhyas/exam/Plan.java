package com.cetabhyas.exam;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The exam date, the three preparation phases and the dated mock plan (Mocks board). */
public final class Plan {
    private Plan() {}

    public static final LocalDate EXAM = LocalDate.of(2027, 1, 16);
    public static final LocalDate PHASE2 = LocalDate.of(2027, 1, 1);
    public static final LocalDate PHASE3 = LocalDate.of(2027, 1, 12);
    public static final int GOAL_MIN = 30, GOAL_MAX = 300, GOAL_DEFAULT = 90;

    /** Labels of the phase strip on Home. */
    public static final String[][] PHASES = {
            {"1 · विषय-वार अभ्यास", "15–31 दिस"},
            {"2 · मॉक + कमज़ोर", "1–11 जन"},
            {"3 · रिवीजन", "12–15 जन"},
    };

    public static final class MockDay {
        public final LocalDate date;
        public final String dateLabel, label;
        /** Mock paper number, or 0 for the revision days and the exam row. */
        public final int paper;

        MockDay(LocalDate date, String dateLabel, String label, int paper) {
            this.date = date;
            this.dateLabel = dateLabel;
            this.label = label;
            this.paper = paper;
        }
    }

    private static MockDay m(int y, int mo, int d, String dateLabel, int paper) {
        return new MockDay(LocalDate.of(y, mo, d), dateLabel, String.format("मॉक %02d", paper), paper);
    }

    public static final List<MockDay> MOCKS = Collections.unmodifiableList(Arrays.asList(
            m(2026, 12, 17, "गुरु 17 दिस", 1),
            m(2026, 12, 20, "रवि 20 दिस", 2),
            m(2026, 12, 24, "गुरु 24 दिस", 3),
            m(2026, 12, 28, "सोम 28 दिस", 4),
            m(2027, 1, 1, "शुक्र 1 जन", 5),
            m(2027, 1, 4, "सोम 4 जन", 6),
            m(2027, 1, 7, "गुरु 7 जन", 7),
            m(2027, 1, 10, "रवि 10 जन", 8),
            m(2027, 1, 12, "मंगल 12 जन", 9),
            new MockDay(LocalDate.of(2027, 1, 13), "बुध 13 जन", "मॉक 10 — अंतिम मॉक, OMR पर", 10),
            new MockDay(LocalDate.of(2027, 1, 14), "14–15 जन", "केवल रिवीजन, कोई नया मॉक नहीं", 0),
            new MockDay(EXAM, "शनि 16 जन", "CET परीक्षा", 0)));

    public static int daysLeft(LocalDate today) {
        return (int) Math.max(0, ChronoUnit.DAYS.between(today, EXAM));
    }

    /** 1 = topic practice (to 31 Dec), 2 = mocks and weak topics (1–11 Jan), 3 = revision (12 Jan on). */
    public static int phase(LocalDate today) {
        if (today.isBefore(PHASE2)) return 1;
        if (today.isBefore(PHASE3)) return 2;
        return 3;
    }

    public static final LocalDate PHASE1 = LocalDate.of(2026, 12, 15);

    /** How far through the current phase today is, counting today as started (Home's phase strip). */
    public static float phaseFraction(LocalDate today) {
        if (today.isBefore(PHASE1)) return 0f;
        LocalDate start = today.isBefore(PHASE2) ? PHASE1 : today.isBefore(PHASE3) ? PHASE2 : PHASE3;
        LocalDate end = today.isBefore(PHASE2) ? PHASE2 : today.isBefore(PHASE3) ? PHASE3 : EXAM;
        long len = ChronoUnit.DAYS.between(start, end);
        long in = ChronoUnit.DAYS.between(start, today) + 1;
        return Math.min(1f, in / (float) len);
    }

    /** The first planned mock not yet submitted, or null when all ten are done. */
    public static MockDay nextMock(java.util.Set<Integer> submitted) {
        for (MockDay d : MOCKS) if (d.paper > 0 && !submitted.contains(d.paper)) return d;
        return null;
    }

    public static final LocalDate LAST_MOCK = LocalDate.of(2027, 1, 13);
    private static final String[] DAYS_SHORT = {"सोम", "मंगल", "बुध", "गुरु", "शुक्र", "शनि", "रवि"};
    private static final String[] MONTHS_SHORT = {"जन", "फ़र", "मार्च", "अप्रै", "मई", "जून", "जुल", "अग", "सित", "अक्टू", "नव", "दिस"};

    /** Short Hindi date label like "गुरु 17 दिस" or "शुक्र 1 जन". */
    public static String shortDate(LocalDate d) {
        return DAYS_SHORT[d.getDayOfWeek().getValue() - 1] + " " + d.getDayOfMonth() + " " + MONTHS_SHORT[d.getMonthValue() - 1];
    }

    /**
     * Dynamic mock schedule for any number of papers in the bank: already-submitted papers keep a completed row,
     * remaining unsubmitted papers are spaced evenly between {@code today} and {@link #LAST_MOCK} (13 Jan),
     * followed by the 14–15 Jan revision buffer and the 16 Jan exam row.
     */
    public static List<MockDay> schedule(List<Integer> papers, java.util.Set<Integer> submitted, LocalDate today) {
        List<Integer> doneList = new java.util.ArrayList<>();
        List<Integer> todoList = new java.util.ArrayList<>();
        for (int p : papers) {
            if (submitted.contains(p)) doneList.add(p);
            else todoList.add(p);
        }
        List<MockDay> out = new java.util.ArrayList<>(papers.size() + 2);
        for (int p : doneList) {
            LocalDate d = today;
            for (MockDay m : MOCKS) if (m.paper == p) { d = m.date; break; }
            out.add(new MockDay(d, shortDate(d), String.format("मॉक %02d", p), p));
        }
        LocalDate start = today.isAfter(LAST_MOCK) ? LAST_MOCK : today;
        long span = ChronoUnit.DAYS.between(start, LAST_MOCK);
        int m = todoList.size();
        int lastPaper = papers.isEmpty() ? 0 : papers.get(papers.size() - 1);
        for (int k = 0; k < m; k++) {
            int p = todoList.get(k);
            long offset = m <= 1 ? 0 : Math.round(k * span / (float) (m - 1));
            LocalDate d = start.plusDays(offset);
            if (d.isAfter(LAST_MOCK)) d = LAST_MOCK;
            String label = (p == lastPaper && papers.size() > 1)
                    ? String.format("मॉक %02d — अंतिम मॉक, OMR पर", p)
                    : String.format("मॉक %02d", p);
            out.add(new MockDay(d, shortDate(d), label, p));
        }
        out.add(new MockDay(LocalDate.of(2027, 1, 14), "14–15 जन", "केवल रिवीजन, कोई नया मॉक नहीं", 0));
        out.add(new MockDay(EXAM, shortDate(EXAM), "CET परीक्षा", 0));
        return out;
    }

    /** Chart label: "M07", or "पु.11" for paper 11 as it was before the rewrite (kept as 111). */
    public static String mockShort(int paper) {
        if (PastPapers.isPast(paper)) return PastPapers.shortTitle(paper);
        return paper > com.cetabhyas.data.Question.OLD_MOCK_OFFSET
                ? String.format(java.util.Locale.US, "पु.%02d", paper - com.cetabhyas.data.Question.OLD_MOCK_OFFSET)
                : String.format(java.util.Locale.US, "M%02d", paper);
    }

    /** First unsubmitted mock from the dynamic schedule, or null when all papers are done. */
    public static MockDay nextMock(List<Integer> papers, java.util.Set<Integer> submitted, LocalDate today) {
        for (MockDay d : schedule(papers, submitted, today)) if (d.paper > 0 && !submitted.contains(d.paper)) return d;
        return null;
    }

    public static int todayGoal(int setting) {
        return Math.max(GOAL_MIN, Math.min(GOAL_MAX, setting));
    }

    /** Auto daily goal: total questions divided by remaining active days (with 2-day revision buffer), rounded to 10. */
    public static int autoGoal(int totalQuestions, LocalDate today) {
        int activeDays = Math.max(1, daysLeft(today) - 2);
        int raw = Math.round((totalQuestions / (float) activeDays) / 10f) * 10;
        return todayGoal(raw);
    }

    /** Updates {@code p.goal} to {@link #autoGoal} unless the learner has set a custom goal in Settings. */
    public static void syncAutoGoal(com.cetabhyas.store.Progress p, int totalQuestions) {
        if (!p.goalCustom && totalQuestions > 0) {
            p.goal = autoGoal(totalQuestions, LocalDate.now(p.zone));
        }
    }
}
