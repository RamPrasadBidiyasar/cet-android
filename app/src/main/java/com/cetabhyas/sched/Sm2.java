package com.cetabhyas.sched;

/**
 * A small SM-2 style scheduler with four ratings.
 *
 * New or relearning cards: Again 10 min, Hard 1 d, Good 2 d, Easy 4 d.
 * Review cards: Hard x1.2, Good x ease, Easy x ease x1.3, always growing at least a day.
 * Again sends a card back to learning and lowers its ease.
 */
public final class Sm2 {
    private Sm2() {}

    public static final long MIN = 60_000L;
    public static final long DAY = 86_400_000L;
    public static final long AGAIN_DELAY = 10 * MIN;
    private static final double MIN_EASE = 1.3;

    /** @param prev the card's state, or null for a card never seen before */
    public static CardState next(CardState prev, Rating r, long now) {
        CardState s = prev == null ? new CardState() : prev.copy();
        if (r == Rating.AGAIN) {
            if (prev != null && s.reps > 0) s.lapses++;
            s.reps = 0;
            s.interval = 0;
            s.ease = Math.max(MIN_EASE, s.ease - 0.2);
            s.due = now + AGAIN_DELAY;
            return s;
        }
        int days;
        if (s.reps == 0) {
            days = r == Rating.HARD ? 1 : r == Rating.GOOD ? 2 : 4;
        } else if (r == Rating.HARD) {
            days = Math.max(1, (int) Math.round(s.interval * 1.2));
            s.ease = Math.max(MIN_EASE, s.ease - 0.15);
        } else if (r == Rating.GOOD) {
            days = Math.max(s.interval + 1, (int) Math.round(s.interval * s.ease));
        } else {
            days = Math.max(s.interval + 2, (int) Math.round(s.interval * s.ease * 1.3));
            s.ease += 0.15;
        }
        s.reps++;
        s.interval = days;
        s.due = now + days * DAY;
        return s;
    }

    /** How long from now until the card is next due if it gets this rating. */
    public static long delayFor(CardState prev, Rating r, long now) {
        return next(prev, r, now).due - now;
    }
}
