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
    public void marksFormat() {
        assertEquals("185.33", Stats.marks(185.333333));
        assertEquals("-100.00", Stats.marks(-100));
    }
}
