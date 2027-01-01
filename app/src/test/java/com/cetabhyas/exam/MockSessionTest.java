package com.cetabhyas.exam;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MockSessionTest {
    private static final long MIN = 60_000L;

    @Test
    public void encodeDecodeRoundTrip() {
        MockSession s = new MockSession(3, 150, MockSession.MODE_OMR);
        s.resume(1000);
        s.answers[0] = 2;
        s.answers[149] = Scoring.LEFT_E;
        s.marked[5] = true;
        s.secs[0] = 45;
        s.secs[149] = 12;
        s.pause(1000 + 7 * MIN);
        MockSession d = MockSession.decode(s.encode());
        assertEquals(3, d.paper);
        assertEquals(MockSession.MODE_OMR, d.mode);
        assertArrayEquals(s.answers, d.answers);
        assertArrayEquals(s.marked, d.marked);
        assertArrayEquals(s.secs, d.secs);
        assertEquals(7 * MIN, d.elapsed(0));
        assertFalse(d.submitted);
    }

    @Test
    public void brokenTextDecodesToNull() {
        assertNull(MockSession.decode("nonsense"));
        assertNull(MockSession.decode(null));
    }

    @Test
    public void twelfthLevelPaperEndsAfterTwoAndAHalfHours() {
        MockSession s = new MockSession(209, 120, MockSession.MODE_APP);
        s.resume(0);
        assertEquals(160 * MIN, s.remainingMs(0));
        assertEquals(150, s.paperMinutesLeft(0));
        assertFalse(s.inEPhase(149 * MIN));
        assertTrue(s.inEPhase(150 * MIN));
        assertEquals(0, s.remainingMs(160 * MIN));
    }

    @Test
    public void pausedTimeDoesNotCount() {
        MockSession s = new MockSession(1, 150, MockSession.MODE_APP);
        s.resume(0);
        s.pause(10 * MIN);
        s.resume(100 * MIN);
        assertEquals(15 * MIN, s.elapsed(105 * MIN));
        assertEquals(190 * MIN - 15 * MIN, s.remainingMs(105 * MIN));
    }

    @Test
    public void ePhase() {
        MockSession s = new MockSession(1, 150, MockSession.MODE_APP);
        s.resume(0);
        assertFalse(s.inEPhase(179 * MIN));
        assertTrue(s.inEPhase(181 * MIN));
        assertTrue(s.remainingMs(181 * MIN) > 0);
        assertEquals(0, s.remainingMs(191 * MIN));
        assertFalse(s.inEPhase(191 * MIN));
    }

    @Test
    public void newSessionIsAllBlank() {
        MockSession s = new MockSession(1, 150, MockSession.MODE_APP);
        for (int a : s.answers) assertEquals(Scoring.NONE, a);
        assertEquals(150, s.unbubbledCount());
    }

    @Test
    public void olderSevenFieldTextStillDecodes() {
        MockSession d = MockSession.decode("2|app|0|60000|0|1,4,-1|010");
        assertEquals(3, d.answers.length);
        assertEquals(0, d.secs[1]);
        assertTrue(d.marked[1]);
    }

    @Test
    public void paperMinutesLeftLeaveOutTheTenMinutesForE() {
        MockSession s = new MockSession(1, 150, MockSession.MODE_APP);
        s.resume(0);
        assertEquals(96, s.paperMinutesLeft(84 * MIN));
        assertEquals(95, s.paperMinutesLeft(84 * MIN + 1));
        assertEquals(0, s.paperMinutesLeft(185 * MIN));
    }

    @Test
    public void leftWithEListsOnlyEInPaperOrder() {
        MockSession s = new MockSession(1, 5, MockSession.MODE_APP);
        s.answers[4] = Scoring.LEFT_E;
        s.answers[1] = Scoring.LEFT_E;
        s.answers[2] = 0;
        assertEquals(java.util.Arrays.asList(1, 4), s.leftWithE());
    }

    @Test
    public void untouchedUntilABubbleOrAMark() {
        MockSession s = new MockSession(1, 5, MockSession.MODE_OMR);
        assertTrue(s.untouched());
        s.answers[2] = Scoring.LEFT_E;
        assertFalse(s.untouched());
        MockSession m = new MockSession(1, 5, MockSession.MODE_APP);
        m.marked[0] = true;
        assertFalse(m.untouched());
    }
}
