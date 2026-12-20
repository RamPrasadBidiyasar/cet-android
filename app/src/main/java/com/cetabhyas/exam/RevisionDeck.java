package com.cetabhyas.exam;

import com.cetabhyas.data.Bank;
import com.cetabhyas.data.Format;
import com.cetabhyas.data.Question;
import com.cetabhyas.sched.Ladder;
import com.cetabhyas.store.Progress;
import java.util.ArrayList;
import java.util.List;

/**
 * Today's Revision board deck: the PYQ short-answer flashcards that are due, then new ones up to
 * {@link #DAILY_NEW} a day (366 cards at 15 a day are all seen before the exam).
 */
public final class RevisionDeck {
    private RevisionDeck() {}

    public static final int DAILY_NEW = 15;

    public static List<Question> today(Bank bank, Progress p, long now) {
        List<Question> out = new ArrayList<>();
        for (String id : p.dueRevision(now)) {
            Question q = bank.byId(id);
            if (q != null && q.format == Format.SHORT_ANSWER) out.add(q);
        }
        int allowance = Math.max(0, DAILY_NEW - p.today(now).newCards);
        for (Question q : bank.all()) {
            if (allowance == 0) break;
            if (q.format != Format.SHORT_ANSWER || p.revision.containsKey(q.id)) continue;
            out.add(q);
            allowance--;
        }
        return out;
    }

    /** Up to {@code count} unseen PYQ flashcards for learners who want extra cards after today's deck. */
    public static List<Question> extraNew(Bank bank, Progress p, int count) {
        List<Question> out = new ArrayList<>();
        for (Question q : bank.all()) {
            if (out.size() >= count) break;
            if (q.format == Format.SHORT_ANSWER && !p.revision.containsKey(q.id)) out.add(q);
        }
        return out;
    }

    /** Wrong-answered MCQs whose ladder step is due today; they are practised in Practice's WRONG_ONLY mode. */
    public static int wrongMcqsDue(Bank bank, Progress p, long now) {
        long today = p.epochDay(now);
        int n = 0;
        for (java.util.Map.Entry<String, Ladder.Card> e : p.revision.entrySet()) {
            Question q = bank.byId(e.getKey());
            if (q != null && q.hasOptions() && e.getValue().isDue(today)) n++;
        }
        return n;
    }
}
