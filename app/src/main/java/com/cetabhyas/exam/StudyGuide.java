package com.cetabhyas.exam;

import com.cetabhyas.data.Bank;
import com.cetabhyas.data.NotesIndex;
import com.cetabhyas.data.Question;
import com.cetabhyas.data.Subjects;
import com.cetabhyas.store.Progress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Where each subject stands and what to study next. A subject's priority is its share of the 150 exam questions times
 * what is left to do: the part of its practisable questions not yet answered, plus, once it has 10+ answers under 60%
 * right, how far it is below 60%. The step for a subject is its first notes chapter not yet read that teaches bank topics (intro chapters are skipped), else its topic with
 * the fewest questions answered (then the lowest accuracy).
 */
public final class StudyGuide {
    private StudyGuide() {}

    static final int WEAK_MIN_TRIES = 10;
    static final double WEAK_BELOW = .6;

    /** One subject's preparation. */
    public static final class SubjectState {
        public final String code;
        /** Practisable questions, answered at least once, right and total answers, notes chapters and those read. */
        public final int mcqs, seen, right, tries, chapters, chaptersRead;
        /** About how many of the 150 exam questions come from it. */
        public final int share;

        SubjectState(String code, int mcqs, int seen, int right, int tries, int chapters, int chaptersRead, int share) {
            this.code = code;
            this.mcqs = mcqs;
            this.seen = seen;
            this.right = right;
            this.tries = tries;
            this.chapters = chapters;
            this.chaptersRead = chaptersRead;
            this.share = share;
        }

        public int seenPercent() {
            return mcqs == 0 ? 0 : (int) Math.floor(seen * 100.0 / mcqs);
        }

        /** "78%" or "—". */
        public String accuracy() {
            return Stats.accuracy(right, tries);
        }

        double priority() {
            double left = mcqs == 0 ? 0 : 1 - seen / (double) mcqs;
            double acc = tries == 0 ? 1 : right / (double) tries;
            double weak = tries >= WEAK_MIN_TRIES && acc < WEAK_BELOW ? WEAK_BELOW - acc : 0;
            return Math.max(1, share) * (left + weak);
        }
    }

    /** A suggested next step: read {@code chapter} (then practise it), or practise {@code topic}. */
    public static final class Step {
        public final String subject;
        /** The notes chapter to read, or null to practise {@link #topic}. */
        public final NotesIndex.Chapter chapter;
        /** The topic to practise when {@link #chapter} is null. */
        public final String topic;
        /** Practisable questions of the chapter's topics, or of the topic. */
        public final int questions;
        public final SubjectState state;

        Step(String subject, NotesIndex.Chapter chapter, String topic, int questions, SubjectState state) {
            this.subject = subject;
            this.chapter = chapter;
            this.topic = topic;
            this.questions = questions;
            this.state = state;
        }
    }

    public static SubjectState state(Bank bank, Progress p, NotesIndex notes, String code) {
        List<Question> qs = PracticeSet.available(bank.bySubject(code), p);
        int seen = 0, right = 0, tries = 0;
        for (Question q : qs) {
            Progress.Attempt a = p.attempts.get(q.id);
            if (a == null) continue;
            seen++;
            right += a.right;
            tries += a.tries;
        }
        int chapters = 0, read = 0;
        for (NotesIndex.Chapter c : readingChapters(notes, code)) {
            chapters++;
            if (NotesIndex.state(p.noteRead.get(c.key)) == NotesIndex.DONE) read++;
        }
        return new SubjectState(code, qs.size(), seen, right, tries, chapters, read, Subjects.examShare(code));
    }

    /** Every subject with practisable questions, biggest exam share first (Subjects-board order on ties). */
    public static List<SubjectState> subjects(Bank bank, Progress p, NotesIndex notes) {
        final List<String> board = Subjects.boardOrder();
        List<SubjectState> out = new ArrayList<>();
        for (String code : board) {
            SubjectState s = state(bank, p, notes, code);
            if (s.mcqs > 0) out.add(s);
        }
        Collections.sort(out, new Comparator<SubjectState>() {
            @Override
            public int compare(SubjectState a, SubjectState b) {
                if (a.share != b.share) return b.share - a.share;
                return board.indexOf(a.code) - board.indexOf(b.code);
            }
        });
        return out;
    }

    /** Up to {@code n} steps, one per subject, highest priority first; subjects with nothing left to do are left out. */
    public static List<Step> next(Bank bank, Progress p, NotesIndex notes, int n) {
        List<SubjectState> all = subjects(bank, p, notes);
        final List<SubjectState> ranked = new ArrayList<>();
        for (SubjectState s : all) if (s.priority() > 0 || s.chaptersRead < s.chapters) ranked.add(s);
        Collections.sort(ranked, new Comparator<SubjectState>() {
            @Override
            public int compare(SubjectState a, SubjectState b) {
                return Double.compare(b.priority(), a.priority());
            }
        });
        List<Step> out = new ArrayList<>();
        for (SubjectState s : ranked) {
            if (out.size() == n) break;
            Step step = stepFor(bank, p, notes, s);
            if (step != null) out.add(step);
        }
        return out;
    }

    private static Step stepFor(Bank bank, Progress p, NotesIndex notes, SubjectState s) {
        for (NotesIndex.Chapter c : readingChapters(notes, s.code)) {
            if (c.topics.isEmpty() || NotesIndex.state(p.noteRead.get(c.key)) == NotesIndex.DONE) continue;
            int qs = PracticeSet.available(bank.byTopics(s.code, c.topics), p).size();
            return new Step(s.code, c, null, qs, s);
        }
        String best = null;
        double bestSeen = 2, bestAcc = 2;
        int bestCount = 0;
        for (String topic : bank.topics(s.code)) {
            List<Question> qs = PracticeSet.available(bank.byTopic(s.code, topic), p);
            if (qs.isEmpty()) continue;
            int seen = 0;
            for (Question q : qs) if (p.attempts.containsKey(q.id)) seen++;
            int[] at = Stats.attempts(qs, p);
            double f = seen / (double) qs.size();
            double acc = at[1] == 0 ? 1 : at[0] / (double) at[1];
            if (f < bestSeen || (f == bestSeen && acc < bestAcc)) {
                best = topic;
                bestSeen = f;
                bestAcc = acc;
                bestCount = qs.size();
            }
        }
        return best == null ? null : new Step(s.code, null, best, bestCount, s);
    }

    /** The subject's notes chapters (not the quick reference, not the question chapters). */
    private static List<NotesIndex.Chapter> readingChapters(NotesIndex notes, String code) {
        List<NotesIndex.Chapter> out = new ArrayList<>();
        for (NotesIndex.Chapter c : notes.chapters(code)) if (c.isReading() && !c.isQuick()) out.add(c);
        return out;
    }
}
