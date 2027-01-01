package com.cetabhyas.exam;

import com.cetabhyas.data.Format;
import com.cetabhyas.data.Question;
import com.cetabhyas.store.Progress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Numbers behind the MockAnalysis board: negative marks, quick guesses, time per subject, weak spots. */
public final class MockInsights {
    private MockInsights() {}

    /** Marks lost to wrong answers and empty bubbles. */
    public static double negative(Scoring.Result r) {
        return (r.wrong + r.unbubbled) * -Scoring.WRONG_MARKS;
    }

    /** {lettered answers given in under {@code underSecs}, how many of them were wrong}. */
    public static int[] quickGuesses(List<Question> qs, MockSession s, int underSecs) {
        int n = 0, wrong = 0;
        for (int i = 0; i < qs.size(); i++) {
            int a = s.answers[i];
            if (a < 0 || a > 3 || s.secs[i] >= underSecs || qs.get(i).isCancelled()) continue;
            n++;
            if (a != qs.get(i).answerIndex) wrong++;
        }
        return new int[]{n, wrong};
    }

    /**
     * Returns the questions of a submitted mock left with E or without a bubble and not practised since. Subjects come in
     * the order of how much of them was left, least first, so that a subject skipped on purpose comes last.
     *
     * @param paper    Questions of the mock
     * @param session  Submitted mock
     * @param progress Learner's progress
     * @return Question ids, empty when nothing is left to practise
     */
    public static List<String> leftToPractise(final List<Question> paper, final MockSession session, final Progress progress) {
        final Map<String, int[]> subjects = Scoring.score(paper, session.answers).perSubject;
        List<Question> left = new ArrayList<>();
        for (int position = 0; position < paper.size(); position++) {
            if (paper.get(position).isCancelled()) {
                continue;
            }
            int answer = session.answers[position];
            Progress.Attempt attempt = progress.attempts.get(paper.get(position).id);
            boolean isPractised = attempt != null && attempt.at > session.submittedAt;
            if ((answer == Scoring.LEFT_E || answer == Scoring.NONE) && !isPractised) {
                left.add(paper.get(position));
            }
        }
        Collections.sort(left, new Comparator<Question>() {
            @Override
            public int compare(final Question first, final Question second) {
                return Double.compare(shareLeft(subjects.get(first.subjectCode)), shareLeft(subjects.get(second.subjectCode)));
            }
        });
        List<String> ids = new ArrayList<>();
        for (Question question : left) {
            ids.add(question.id);
        }
        return ids;
    }

    private static double shareLeft(final int[] counts) {
        int left = counts[2] + counts[3];
        return left / (double) (counts[0] + counts[1] + left);
    }

    /** Whole minutes spent per subject, in paper order. */
    public static LinkedHashMap<String, Integer> minutesBySubject(List<Question> qs, MockSession s) {
        LinkedHashMap<String, Integer> secs = new LinkedHashMap<>();
        for (int i = 0; i < qs.size(); i++) {
            String c = qs.get(i).subjectCode;
            Integer v = secs.get(c);
            secs.put(c, (v == null ? 0 : v) + s.secs[i]);
        }
        LinkedHashMap<String, Integer> out = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> e : secs.entrySet()) out.put(e.getKey(), Math.round(e.getValue() / 60f));
        return out;
    }

    /** The subject with the most seconds per question, or null when no time was recorded. */
    public static String slowestSubject(List<Question> qs, MockSession s) {
        Map<String, int[]> t = new LinkedHashMap<>();
        for (int i = 0; i < qs.size(); i++) {
            int[] v = t.get(qs.get(i).subjectCode);
            if (v == null) t.put(qs.get(i).subjectCode, v = new int[2]);
            v[0] += s.secs[i];
            v[1]++;
        }
        String best = null;
        double most = 0;
        for (Map.Entry<String, int[]> e : t.entrySet()) {
            double per = e.getValue()[0] / (double) e.getValue()[1];
            if (per > most) {
                most = per;
                best = e.getKey();
            }
        }
        return best;
    }

    /** Subjects ordered by the share of their possible marks earned, weakest first; at most {@code n}. */
    public static List<String> weakestSubjects(final Scoring.Result r, int n) {
        List<String> codes = new ArrayList<>(r.perSubject.keySet());
        Collections.sort(codes, new Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                return Double.compare(share(r.perSubject.get(a)), share(r.perSubject.get(b)));
            }
        });
        return codes.subList(0, Math.min(n, codes.size()));
    }

    static double share(int[] c) {
        int total = c[0] + c[1] + c[2] + c[3];
        return total == 0 ? 1 : Scoring.subjectMarks(c) / (total * Scoring.RIGHT_MARKS);
    }

    /** Per format: {right, lettered answers}. */
    public static LinkedHashMap<Format, int[]> byFormat(List<Question> qs, int[] answers) {
        LinkedHashMap<Format, int[]> out = new LinkedHashMap<>();
        for (int i = 0; i < qs.size(); i++) {
            int a = answers[i];
            Question q = qs.get(i);
            if (a < 0 || a > 3 || q.isCancelled()) continue;
            int[] v = out.get(q.format);
            if (v == null) out.put(q.format, v = new int[2]);
            if (a == q.answerIndex) v[0]++;
            v[1]++;
        }
        return out;
    }

    /** "▲ 14.33" / "▼ 5.00" against the previous mock, or null when there is none. */
    public static String delta(double now, double before) {
        if (Double.isNaN(before)) return null;
        double d = now - before;
        return (d >= 0 ? "▲ " : "▼ ") + String.format(Locale.US, "%.2f", Math.abs(d));
    }
}
