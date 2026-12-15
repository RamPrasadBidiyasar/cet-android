package com.cetabhyas.exam;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class StatsTest {
    @Test
    public void noAttemptsIsDash() {
        assertEquals("—", Stats.accuracy(0, 0));
    }

    @Test
    public void roundsToWholePercent() {
        assertEquals("78%", Stats.accuracy(78, 100));
        assertEquals("67%", Stats.accuracy(2, 3));
        assertEquals("100%", Stats.accuracy(5, 5));
    }

    @Test
    public void attemptsAddUpOverQuestions() {
        com.cetabhyas.store.Progress p = new com.cetabhyas.store.Progress();
        java.util.List<com.cetabhyas.data.Question> qs = java.util.Arrays.asList(QuickNotesTest.q("1", com.cetabhyas.data.Format.SINGLE, ""),
                QuickNotesTest.q("2", com.cetabhyas.data.Format.SINGLE, ""), QuickNotesTest.q("3", com.cetabhyas.data.Format.SINGLE, ""));
        p.record(qs.get(0), 0, 0, 0);
        p.record(qs.get(0), 1, 0, 0);
        p.record(qs.get(1), 0, 0, 0);
        org.junit.Assert.assertArrayEquals(new int[]{2, 3}, Stats.attempts(qs, p));
        org.junit.Assert.assertArrayEquals(new int[]{0, 0}, Stats.attempts(java.util.Collections.<com.cetabhyas.data.Question>emptyList(), p));
    }

    @Test
    public void marksFormat() {
        assertEquals("185.33", Stats.marks(185.333333));
        assertEquals("-100.00", Stats.marks(-100));
    }

    @Test
    public void percentShowsDashBeforeAnyAttempt() {
        assertEquals("—", Stats.percentOrDash(0, 0));
        assertEquals("0%", Stats.percentOrDash(0, 4));
        assertEquals("45%", Stats.percentOrDash(45, 3));
    }
}
