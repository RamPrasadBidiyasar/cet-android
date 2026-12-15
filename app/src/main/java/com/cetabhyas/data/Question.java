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
}
