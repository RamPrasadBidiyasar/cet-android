package com.cetabhyas.exam;

import com.cetabhyas.data.Bank;
import com.cetabhyas.data.Format;
import com.cetabhyas.data.Question;
import com.cetabhyas.data.Subjects;
import com.cetabhyas.store.Progress;
import java.util.List;

/** Home's "कमज़ोर टॉपिक" and "सिलेबस कवर". */
public final class Weakest {
    private Weakest() {}

    /**
     * The topic with the lowest accuracy among those with at least {@code minAttempts} answers:
     * {subjectCode, topic, accuracy text, practicable question count}, or null when no topic has enough answers.
     */
    public static String[] topic(Bank bank, Progress p, int minAttempts) {
        String[] best = null;
        double bestAcc = 2;
        for (String code : Subjects.ORDER) {
            for (String topic : bank.topics(code)) {
                List<Question> qs = bank.byTopic(code, topic);
                int[] at = Stats.attempts(qs, p);
                if (at[1] < minAttempts) continue;
                double acc = at[0] / (double) at[1];
                if (acc < bestAcc) {
                    bestAcc = acc;
                    best = new String[]{code, topic, Stats.accuracy(at[0], at[1]),
                            String.valueOf(PracticeSet.available(qs, p).size())};
                }
            }
        }
        return best;
    }

    /** Percent of all MCQs in the bank answered at least once. */
    public static int coverage(Bank bank, Progress p) {
        int total = 0, seen = 0;
        for (Question q : bank.all()) {
            if (q.format == Format.SHORT_ANSWER || !q.hasOptions()) continue;
            total++;
            if (p.attempts.containsKey(q.id)) seen++;
        }
        return total == 0 ? 0 : (int) Math.floor(seen * 100.0 / total);
    }
}
