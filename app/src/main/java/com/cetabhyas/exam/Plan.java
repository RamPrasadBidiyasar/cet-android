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
    public static final int GOAL_MIN = 30, GOAL_MAX = 120, GOAL_DEFAULT = 60;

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

    public static int todayGoal(int setting) {
        return Math.max(GOAL_MIN, Math.min(GOAL_MAX, setting));
    }
}
