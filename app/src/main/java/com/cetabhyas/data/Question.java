package com.cetabhyas.data;

import java.util.List;

/** One question from the bank. Immutable. answerIndex is -1 for short-answer questions. */
public final class Question {
    public final String id, set;
    public final int paper, qNo;
    public final String subjectCode, subject, topic;
    public final Format format;
    public final String question;
    public final List<String> statements;
    public final List<List<String>> table;
    public final List<String> options;
    public final int answerIndex;
    public final String answerText, explanation, source;
    public final boolean pyq;

    public Question(String id, String set, int paper, int qNo, String subjectCode, String subject, String topic,
                    Format format, String question, List<String> statements, List<List<String>> table,
                    List<String> options, int answerIndex, String answerText, String explanation, String source,
                    boolean pyq) {
        this.id = id;
        this.set = set;
        this.paper = paper;
        this.qNo = qNo;
        this.subjectCode = subjectCode;
        this.subject = subject;
        this.topic = topic;
        this.format = format;
        this.question = question;
        this.statements = statements;
        this.table = table;
        this.options = options;
        this.answerIndex = answerIndex;
        this.answerText = answerText;
        this.explanation = explanation;
        this.source = source;
        this.pyq = pyq;
    }

    public boolean hasOptions() {
        return !options.isEmpty();
    }

    public boolean isMock() {
        return "mock_paper".equals(set);
    }

    /**
     * Set of the questions of the papers the board held in earlier years, as paper {@link #PAST_PAPER_OFFSET} + n.
     */
    public static final String PAST_PAPER = "past_paper";
    public static final int PAST_PAPER_OFFSET = 200;

    public boolean isPastPaper() {
        return PAST_PAPER.equals(set);
    }

    /**
     * Returns whether the board cancelled this question of a past paper, so that it has no correct answer and no marks.
     */
    public boolean isCancelled() {
        return isPastPaper() && answerIndex < 0;
    }

    /**
     * Sets of the questions that were mock papers 11-15 before those papers were rewritten (Dec 2026). They keep
     * paper 100 + n and their question numbers, so an attempt made at the old paper can still be scored.
     * OLD_MOCK questions are ordinary practice questions; OLD_MOCK_HIDDEN ones repeat a question elsewhere in the
     * bank and are kept only for that scoring.
     */
    public static final String OLD_MOCK = "mock_old", OLD_MOCK_HIDDEN = "mock_old_hidden";
    public static final int OLD_MOCK_OFFSET = 100;

    public boolean isOldMock() {
        return OLD_MOCK.equals(set) || OLD_MOCK_HIDDEN.equals(set);
    }

    /** Kept only so an old mock attempt can be scored; never shown for practice or counted in the bank. */
    public boolean isHidden() {
        return OLD_MOCK_HIDDEN.equals(set);
    }
}
