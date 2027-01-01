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

    /** ALL takes every question of the topic or chapter; "क्विक 10" and the timed sets of 20 have a fixed size. */
    public static final int ALL = Integer.MAX_VALUE, QUICK_SIZE = 10, TIMED_SIZE = 20, TIMED_SECONDS_PER_QUESTION = 72;
    /** Set sizes offered besides all questions together. */
    private static final int[] BATCHES = {10, 20, 50};
    /** A topic counts as weak below this accuracy once it has this many attempts. */
    static final double WEAK_ACCURACY = .6;
    static final int WEAK_MIN_TRIES = 3;

    /**
     * NEW_FIRST: unseen first, then weakest. WRONG_ONLY: revision MCQs due today. PYQ_ONLY: previous-paper questions.
     * FORMATS: statements, assertion-reason and match. QUICK: mixed, at least half from weak topics. MIXED: random.
     * GIVEN: in the order of the pool.
     */
    public enum Mode { NEW_FIRST, WRONG_ONLY, PYQ_ONLY, FORMATS, QUICK, MIXED, GIVEN }

    /**
     * Returns the set sizes to choose from: the batches smaller than the number of questions, then all of them together.
     *
     * @param total Number of questions left to practise
     * @return Sizes in rising order, the last one always {@code total}
     */
    public static List<Integer> sizes(final int total) {
        List<Integer> sizes = new ArrayList<>();
        for (int batch : BATCHES) {
            if (batch < total) {
                sizes.add(batch);
            }
        }
        sizes.add(total);
        return sizes;
    }

    /**
     * Questions that can be practised: those with options, minus the questions of mock papers not yet submitted,
     * so a mock stays unseen until it is taken.
     */
    public static List<Question> available(List<Question> pool, Progress p) {
        List<Question> out = new ArrayList<>(pool.size());
        for (Question q : pool) {
            if (q.format == Format.SHORT_ANSWER || !q.hasOptions() || q.isCancelled()) continue;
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
            case FORMATS: {
                List<Question> f = new ArrayList<>();
                for (Question q : qs) {
                    if (q.format == Format.STATEMENTS || q.format == Format.ASSERTION_REASON || q.format == Format.MATCH) f.add(q);
                }
                qs = newFirst(f, p);
                break;
            }
            case QUICK:
                qs = quick(qs, p, size);
                break;
            case NEW_FIRST:
                qs = newFirst(qs, p);
                break;
            case GIVEN:
                qs = available(pool, p);
                break;
            default:
                break;
        }
        return new ArrayList<>(qs.subList(0, Math.min(size, qs.size())));
    }

    /** Weak-topic questions first (at least half the set when there are enough), the rest from everything else. */
    private static List<Question> quick(List<Question> shuffled, Progress p, int size) {
        java.util.Map<String, int[]> acc = new java.util.HashMap<>();
        for (Question q : shuffled) {
            Progress.Attempt a = p.attempts.get(q.id);
            if (a == null) continue;
            int[] t = acc.get(q.subjectCode + "|" + q.topic);
            if (t == null) acc.put(q.subjectCode + "|" + q.topic, t = new int[2]);
            t[0] += a.right;
            t[1] += a.tries;
        }
        List<Question> weak = new ArrayList<>(), rest = new ArrayList<>();
        for (Question q : shuffled) {
            int[] t = acc.get(q.subjectCode + "|" + q.topic);
            boolean isWeak = t != null && t[1] >= WEAK_MIN_TRIES && t[0] < WEAK_ACCURACY * t[1];
            (isWeak ? weak : rest).add(q);
        }
        weak = newFirst(weak, p);
        int fromWeak = Math.min(weak.size(), Math.max((size + 1) / 2, size - rest.size()));
        List<Question> out = new ArrayList<>(weak.subList(0, fromWeak));
        out.addAll(rest);
        out.addAll(weak.subList(fromWeak, weak.size()));
        return out;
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

    /** Mastery level 0..5 shown as dots on the Topic board and "स्तर N": one level per full 20%. */
    public static int level(float mastery) {
        return Math.max(0, Math.min(5, (int) Math.floor(mastery * 5 + 1e-6)));
    }
}
