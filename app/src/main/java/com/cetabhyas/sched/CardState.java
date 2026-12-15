package com.cetabhyas.sched;

/** Scheduling state of one card. A card with no state has never been seen. */
public final class CardState {
    public static final int NEW = 0, LEARNING = 1, REVIEW = 2, MASTERED = 3;
    public static final int MASTERED_DAYS = 21;

    /** Successful reviews in a row; 0 while learning or after a lapse. */
    public int reps;
    public double ease = 2.5;
    /** Current gap between reviews in days; 0 while learning. */
    public int interval;
    /** Epoch milliseconds when the card is next due. */
    public long due;
    public int lapses;

    public CardState copy() {
        CardState c = new CardState();
        c.reps = reps;
        c.ease = ease;
        c.interval = interval;
        c.due = due;
        c.lapses = lapses;
        return c;
    }

    public static int kind(CardState s) {
        if (s == null) return NEW;
        if (s.reps == 0) return LEARNING;
        return s.interval >= MASTERED_DAYS ? MASTERED : REVIEW;
    }

    public String encode() {
        return reps + "|" + ease + "|" + interval + "|" + due + "|" + lapses;
    }

    /** Returns null when the text is not a valid encoding. */
    public static CardState decode(String s) {
        if (s == null) return null;
        String[] p = s.split("\\|");
        if (p.length != 5) return null;
        try {
            CardState c = new CardState();
            c.reps = Integer.parseInt(p[0]);
            c.ease = Double.parseDouble(p[1]);
            c.interval = Integer.parseInt(p[2]);
            c.due = Long.parseLong(p[3]);
            c.lapses = Integer.parseInt(p[4]);
            return c;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
