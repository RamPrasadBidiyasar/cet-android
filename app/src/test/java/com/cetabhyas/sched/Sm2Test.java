package com.cetabhyas.sched;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.cetabhyas.sched.CardState;
import com.cetabhyas.sched.Rating;
import com.cetabhyas.sched.Sm2;
import org.junit.Test;

public class Sm2Test {
    private static final long NOW = 1_000_000_000_000L;

    @Test
    public void newCardIntervals() {
        assertEquals(10 * Sm2.MIN, Sm2.delayFor(null, Rating.AGAIN, NOW));
        assertEquals(1 * Sm2.DAY, Sm2.delayFor(null, Rating.HARD, NOW));
        assertEquals(2 * Sm2.DAY, Sm2.delayFor(null, Rating.GOOD, NOW));
        assertEquals(4 * Sm2.DAY, Sm2.delayFor(null, Rating.EASY, NOW));
    }

    @Test
    public void goodReviewsGrowByEase() {
        CardState s = Sm2.next(null, Rating.GOOD, NOW);       // 2 d
        s = Sm2.next(s, Rating.GOOD, NOW);                    // 2 * 2.5 = 5 d
        assertEquals(5, s.interval);
        s = Sm2.next(s, Rating.GOOD, NOW);                    // 12.5 -> 13 d
        assertEquals(13, s.interval);
        assertEquals(3, s.reps);
    }

    @Test
    public void intervalAlwaysGrowsAtLeastOneDay() {
        CardState s = Sm2.next(null, Rating.GOOD, NOW);       // 2 d, ease 2.5
        s.ease = 1.3;
        CardState g = Sm2.next(s, Rating.GOOD, NOW);          // round(2 * 1.3) = 3
        assertTrue(g.interval >= 3);
        CardState tiny = new CardState();
        tiny.reps = 1;
        tiny.interval = 1;
        tiny.ease = 1.3;
        assertEquals(2, Sm2.next(tiny, Rating.GOOD, NOW).interval);
    }

    @Test
    public void againResetsAndLowersEaseButNotBelowFloor() {
        CardState s = Sm2.next(Sm2.next(null, Rating.GOOD, NOW), Rating.GOOD, NOW);
        CardState a = Sm2.next(s, Rating.AGAIN, NOW);
        assertEquals(0, a.reps);
        assertEquals(0, a.interval);
        assertEquals(1, a.lapses);
        assertEquals(2.3, a.ease, 1e-9);
        assertEquals(NOW + 10 * Sm2.MIN, a.due);
        for (int i = 0; i < 20; i++) a = Sm2.next(a, Rating.AGAIN, NOW);
        assertEquals(1.3, a.ease, 1e-9);
    }

    @Test
    public void againOnNewCardIsNotALapse() {
        assertEquals(0, Sm2.next(null, Rating.AGAIN, NOW).lapses);
    }

    @Test
    public void hardSlowsEaseAndEasySpeedsIt() {
        CardState s = Sm2.next(Sm2.next(null, Rating.GOOD, NOW), Rating.GOOD, NOW);   // 5 d
        CardState h = Sm2.next(s, Rating.HARD, NOW);
        CardState e = Sm2.next(s, Rating.EASY, NOW);
        assertEquals(6, h.interval);
        assertEquals(2.35, h.ease, 1e-9);
        assertTrue(e.interval > Sm2.next(s, Rating.GOOD, NOW).interval);
        assertEquals(2.65, e.ease, 1e-9);
    }

    @Test
    public void inputStateIsNotMutated() {
        CardState s = Sm2.next(null, Rating.GOOD, NOW);
        String before = s.encode();
        Sm2.next(s, Rating.AGAIN, NOW);
        assertEquals(before, s.encode());
    }

    @Test
    public void kindFollowsInterval() {
        assertEquals(CardState.NEW, CardState.kind(null));
        CardState s = Sm2.next(null, Rating.AGAIN, NOW);
        assertEquals(CardState.LEARNING, CardState.kind(s));
        s = Sm2.next(null, Rating.GOOD, NOW);
        assertEquals(CardState.REVIEW, CardState.kind(s));
        s.interval = CardState.MASTERED_DAYS;
        assertEquals(CardState.MASTERED, CardState.kind(s));
    }

    @Test
    public void encodeDecodeRoundTrip() {
        CardState s = Sm2.next(Sm2.next(null, Rating.GOOD, NOW), Rating.HARD, NOW);
        CardState back = CardState.decode(s.encode());
        assertNotNull(back);
        assertEquals(s.encode(), back.encode());
        assertNull(CardState.decode("garbage"));
        assertNull(CardState.decode("1|x|3|4|5"));
        assertNull(CardState.decode(null));
    }
}
