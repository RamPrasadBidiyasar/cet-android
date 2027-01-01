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
            "27 सित 2024 · पाली 1", "27 सित 2024 · पाली 2", "28 सित 2024 · पाली 1", "28 सित 2024 · पाली 2",
            "7 जन 2023 · पाली 1", "7 जन 2023 · पाली 2", "8 जन 2023 · पाली 1", "8 जन 2023 · पाली 2"};
    private static final int PAPERS_PER_YEAR = 4;

    private PastPapers() {}

    public static boolean isPast(final int paper) {
        return paper > Question.PAST_PAPER_OFFSET;
    }

    /**
     * Returns the exam a past paper belongs to. The 2022 exam was held in January 2023.
     */
    public static int examYear(final int paper) {
        return paper - Question.PAST_PAPER_OFFSET <= PAPERS_PER_YEAR ? 2024 : 2022;
    }

    /**
     * Returns the heading of any paper: the sitting of a past paper, or "मॉक टेस्ट 07" for a mock.
     */
    public static String title(final int paper) {
        return isPast(paper) ? SITTINGS[paper - Question.PAST_PAPER_OFFSET - 1] : String.format(Locale.US, "मॉक टेस्ट %02d", paper);
    }

    /**
     * Returns the chart label of a past paper, such as "CET 2024-1".
     */
    static String shortTitle(final int paper) {
        int number = (paper - Question.PAST_PAPER_OFFSET - 1) % PAPERS_PER_YEAR + 1;
        return String.format(Locale.US, "CET %d-%d", examYear(paper), number);
    }
}
