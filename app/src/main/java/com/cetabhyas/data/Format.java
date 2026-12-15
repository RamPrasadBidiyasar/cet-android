package com.cetabhyas.data;

/** Question formats in the bank; {@link #of} maps the JSON names. */
public enum Format {
    SINGLE, STATEMENTS, ASSERTION_REASON, MATCH, EXCEPTION, SHORT_ANSWER, SYLLOGISM;

    public static Format of(String name) {
        switch (name) {
            case "multi_statement": return STATEMENTS;
            case "assertion_reason": return ASSERTION_REASON;
            case "match_following": return MATCH;
            case "exception_trap": return EXCEPTION;
            case "short_answer": return SHORT_ANSWER;
            case "syllogism": return SYLLOGISM;
            default: return SINGLE;
        }
    }
}
