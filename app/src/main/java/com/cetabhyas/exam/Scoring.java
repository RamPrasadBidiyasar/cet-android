package com.cetabhyas.exam;

import com.cetabhyas.data.Question;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * CET marking: +2 right, -2/3 wrong, 0 for option E (left on purpose), -2/3 for a question with no bubble at all.
 * More than 10% of questions with no bubble disqualifies the paper.
 */
public final class Scoring {
    private Scoring() {}

    /** Answer value for "no bubble filled". */
    public static final int NONE = -1;
    /** Answer value for option E, "अनुत्तरित". */
    public static final int LEFT_E = 4;

    public static final double RIGHT_MARKS = 2.0;
    public static final double WRONG_MARKS = -2.0 / 3;
    /** The deduction for a wrong answer or an empty bubble, as shown in copy. */
    public static final String PENALTY = "⅔";

    public static final class Result {
        public int right, wrong, leftE, unbubbled, cancelled;
        /** Marks of a paper answered fully right; questions cancelled by the board carry none. */
        public double maxMarks;
        public double marks;
        public boolean disqualified;
        /** subject code -> {right, wrong, E, no bubble}, in paper order. */
        public final LinkedHashMap<String, int[]> perSubject = new LinkedHashMap<>();
    }

    /** Marks for one subject's {right, wrong, E, no bubble} counts. */
    public static double subjectMarks(int[] c) {
        return c[0] * RIGHT_MARKS + (c[1] + c[3]) * WRONG_MARKS;
    }

    public static Result score(List<Question> qs, int[] answers) {
        Result r = new Result();
        for (int i = 0; i < qs.size(); i++) {
            Question q = qs.get(i);
            if (q.isCancelled()) {
                r.cancelled++;
                continue;
            }
            int a = i < answers.length ? answers[i] : NONE;
            int[] s = r.perSubject.get(q.subjectCode);
            if (s == null) r.perSubject.put(q.subjectCode, s = new int[4]);
            if (a == NONE) {
                r.unbubbled++;
                s[3]++;
            } else if (a == LEFT_E) {
                r.leftE++;
                s[2]++;
            } else if (a == q.answerIndex) {
                r.right++;
                s[0]++;
            } else {
                r.wrong++;
                s[1]++;
            }
        }
        r.marks = r.right * RIGHT_MARKS + (r.wrong + r.unbubbled) * WRONG_MARKS;
        r.maxMarks = (qs.size() - r.cancelled) * RIGHT_MARKS;
        r.disqualified = r.unbubbled * 10 > qs.size();
        return r;
    }
}
