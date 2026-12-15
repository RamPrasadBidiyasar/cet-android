package com.cetabhyas.exam;

import com.cetabhyas.data.Format;
import com.cetabhyas.data.Question;
import com.cetabhyas.sched.Ladder;
import com.cetabhyas.store.Progress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/** Picks the questions for one practice set. */
public final class PracticeSet {
    private PracticeSet() {}

    public static final int SIZE = 15;

    public enum Mode { NEW_FIRST, WRONG_ONLY, PYQ_ONLY, MIXED }

    /**
     * Questions that can be practised: those with options, minus the questions of mock papers not yet submitted,
     * so a mock stays unseen until it is taken.
     */
    public static List<Question> available(List<Question> pool, Progress p) {
        List<Question> out = new ArrayList<>(pool.size());
        for (Question q : pool) {
            if (q.format == Format.SHORT_ANSWER || !q.hasOptions()) continue;
            if (q.isMock()) {
                MockSession m = p.mocks.get(q.paper);
                if (m == null || !m.submitted) continue;
            }
            out.add(q);
        }
        return out;
    }

    public static List<Question> build(List<Question> pool, final Progress p, int size, Mode mode, long seed, long now) {
        List<Question> qs = available(pool, p);
        Random rnd = new Random(seed);
        Collections.shuffle(qs, rnd);
        switch (mode) {
            case WRONG_ONLY: {
                final long today = p.epochDay(now);
                List<Question> due = new ArrayList<>();
                for (Question q : qs) {
                    Ladder.Card c = p.revision.get(q.id);
                    if (c != null && c.isDue(today)) due.add(q);
                }
                Collections.sort(due, new Comparator<Question>() {
                    @Override
                    public int compare(Question a, Question b) {
                        return Long.compare(p.revision.get(a.id).dueDay, p.revision.get(b.id).dueDay);
                    }
                });
                qs = due;
                break;
            }
            case PYQ_ONLY: {
                List<Question> pyq = new ArrayList<>();
                for (Question q : qs) if (q.pyq) pyq.add(q);
                qs = newFirst(pyq, p);
                break;
            }
            case NEW_FIRST:
                qs = newFirst(qs, p);
                break;
            default:
                break;
        }
        return new ArrayList<>(qs.subList(0, Math.min(size, qs.size())));
    }

    /** Unattempted first (in the given order), then attempted ones from the lowest accuracy up. Stable. */
    private static List<Question> newFirst(List<Question> qs, final Progress p) {
        List<Question> out = new ArrayList<>(qs);
        Collections.sort(out, new Comparator<Question>() {
            @Override
            public int compare(Question a, Question b) {
                return Double.compare(rank(p.attempts.get(a.id)), rank(p.attempts.get(b.id)));
            }
        });
        return out;
    }

    private static double rank(Progress.Attempt a) {
        if (a == null || a.tries == 0) return -1;
        return a.right / (double) a.tries;
    }

    /** Share of a topic's MCQs answered right at least once, 0..1. */
    public static float mastery(List<Question> topic, Progress p) {
        int total = 0, known = 0;
        for (Question q : topic) {
            if (q.format == Format.SHORT_ANSWER || !q.hasOptions()) continue;
            total++;
            Progress.Attempt a = p.attempts.get(q.id);
            if (a != null && a.right > 0) known++;
        }
        return total == 0 ? 0 : known / (float) total;
    }

    /** Mastery level 1..5 shown as "स्तर N": 20% steps. */
    public static int level(float mastery) {
        return Math.min(5, 1 + (int) Math.floor(mastery * 5 + 1e-6));
    }
}
