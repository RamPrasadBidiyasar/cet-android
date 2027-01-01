package com.cetabhyas.exam;

import com.cetabhyas.data.Question;
import java.util.Locale;

/**
 * Names of the CET papers the board held in earlier years. They are taken like a mock, but have no date in the plan and
 * are counted apart from the mocks.
 */
public final class PastPapers {
    /** When each paper was held, for papers 201, 202 and so on. */
    private static final String[] SITTINGS = {
            "27 सित 2024 · पारी 1", "27 सित 2024 · पारी 2", "28 सित 2024 · पारी 1", "28 सित 2024 · पारी 2",
            "7 जन 2023 · पारी 1", "7 जन 2023 · पारी 2", "8 जन 2023 · पारी 1", "8 जन 2023 · पारी 2",
            "2 दिस 2026 · पारी 2", "3 दिस 2026 · पारी 1", "3 दिस 2026 · पारी 2"};
    private static final int PAPERS_PER_YEAR = 4;
    /** The last Graduation level paper; the ones after it are 12th (Senior Secondary) level papers of December 2026. */
    private static final int LAST_GRADUATION = Question.PAST_PAPER_OFFSET + 2 * PAPERS_PER_YEAR;
    private static final int GRADUATION_MINUTES = 180;
    private static final int TWELFTH_MINUTES = 150;

    private PastPapers() {}

    public static boolean isPast(final int paper) {
        return paper > Question.PAST_PAPER_OFFSET;
    }

    /**
     * Returns whether a paper is from the easier 12th level CET, which has 120 questions instead of 150.
     */
    public static boolean isTwelfth(final int paper) {
        return paper > LAST_GRADUATION;
    }

    /**
     * Returns the minutes a paper runs for, without the 10 extra minutes for option E.
     */
    static int minutes(final int paper) {
        return isTwelfth(paper) ? TWELFTH_MINUTES : GRADUATION_MINUTES;
    }

    /**
     * Returns the exam a past paper belongs to, such as "CET स्नातक 2024".
     */
    public static String examName(final int paper) {
        return (isTwelfth(paper) ? "CET 12वीं स्तर " : "CET स्नातक ") + examYear(paper);
    }

    /**
     * Returns the year of the exam a past paper belongs to. The 2022 exam was held in January 2023.
     */
    public static int examYear(final int paper) {
        if (isTwelfth(paper)) {
            return 2026;
        }
        return paper - Question.PAST_PAPER_OFFSET <= PAPERS_PER_YEAR ? 2024 : 2022;
    }

    /**
     * Returns the heading of any paper: the sitting of a past paper, or "मॉक टेस्ट 07" for a mock.
     */
    public static String title(final int paper) {
        return isPast(paper) ? SITTINGS[paper - Question.PAST_PAPER_OFFSET - 1] : String.format(Locale.US, "मॉक टेस्ट %02d", paper);
    }

    /**
     * Returns the chart label of a past paper, such as "CET 2024-1" or "12वीं 2026-1".
     */
    static String shortTitle(final int paper) {
        int number = (paper - Question.PAST_PAPER_OFFSET - 1) % PAPERS_PER_YEAR + 1;
        return String.format(Locale.US, "%s %d-%d", isTwelfth(paper) ? "12वीं" : "CET", examYear(paper), number);
    }
}
