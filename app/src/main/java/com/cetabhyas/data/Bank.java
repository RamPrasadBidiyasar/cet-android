package com.cetabhyas.data;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Indexed, read-only view of all questions. Lookup keys are NFC-normalised. */
public final class Bank {
    private final List<Question> all;
    private final Map<String, Question> byId = new HashMap<>();
    private final Map<String, List<Question>> bySubject = new HashMap<>();
    private final Map<String, LinkedHashMap<String, List<Question>>> byTopic = new HashMap<>();
    private final TreeMap<Integer, List<Question>> mocks = new TreeMap<>();
    /** The papers 11-15 as they were before the rewrite, under 100 + n, for scoring old attempts. */
    private final TreeMap<Integer, List<Question>> oldMocks = new TreeMap<>();

    /**
     * Papers of earlier years, under 200 + n. They are kept out of {@link #all()} and the subjects, so that adding them
     * changes neither the daily goal nor the syllabus coverage.
     */
    private final TreeMap<Integer, List<Question>> pastPapers = new TreeMap<>();
    private final List<Question> withPast;

    public Bank(List<Question> questions) {
        List<Question> shown = new ArrayList<>(questions.size());
        for (Question q : questions) {
            byId.put(q.id, q);
            if (q.isOldMock() || q.isPastPaper()) {
                TreeMap<Integer, List<Question>> papers = q.isPastPaper() ? pastPapers : oldMocks;
                List<Question> m = papers.get(q.paper);
                if (m == null) papers.put(q.paper, m = new ArrayList<>());
                m.add(q);
            }
            if (!q.isHidden() && !q.isPastPaper()) shown.add(q);
        }
        all = Collections.unmodifiableList(shown);
        for (Question q : all) {
            list(bySubject, q.subjectCode).add(q);
            LinkedHashMap<String, List<Question>> topics = byTopic.get(q.subjectCode);
            if (topics == null) byTopic.put(q.subjectCode, topics = new LinkedHashMap<>());
            List<Question> t = topics.get(nfc(q.topic));
            if (t == null) topics.put(nfc(q.topic), t = new ArrayList<>());
            t.add(q);
            if (q.isMock()) {
                List<Question> m = mocks.get(q.paper);
                if (m == null) mocks.put(q.paper, m = new ArrayList<>());
                m.add(q);
            }
        }
        List<List<Question>> papers = new ArrayList<>(mocks.values());
        papers.addAll(oldMocks.values());
        papers.addAll(pastPapers.values());
        for (List<Question> m : papers) {
            Collections.sort(m, new Comparator<Question>() {
                @Override
                public int compare(Question a, Question b) {
                    return Integer.compare(a.qNo, b.qNo);
                }
            });
        }
        List<Question> together = new ArrayList<>(all);
        for (List<Question> paper : pastPapers.values()) {
            together.addAll(paper);
        }
        withPast = Collections.unmodifiableList(together);
    }

    private static List<Question> list(Map<String, List<Question>> m, String key) {
        List<Question> l = m.get(key);
        if (l == null) m.put(key, l = new ArrayList<>());
        return l;
    }

    static String nfc(String s) {
        return s == null ? "" : Normalizer.normalize(s, Normalizer.Form.NFC);
    }

    public List<Question> all() {
        return all;
    }

    /**
     * Returns the questions of {@link #all()} and of the past papers, for what follows an answer: revision and the report.
     */
    public List<Question> withPast() {
        return withPast;
    }

    public Question byId(String id) {
        return byId.get(id);
    }

    public List<Question> bySubject(String code) {
        List<Question> l = bySubject.get(code);
        return l == null ? Collections.<Question>emptyList() : Collections.unmodifiableList(l);
    }

    /** Topics of a subject in syllabus order (first-seen order in the bank). */
    public List<String> topics(String code) {
        LinkedHashMap<String, List<Question>> t = byTopic.get(code);
        return t == null ? Collections.<String>emptyList() : new ArrayList<>(t.keySet());
    }

    public List<Question> byTopic(String code, String topic) {
        LinkedHashMap<String, List<Question>> t = byTopic.get(code);
        List<Question> l = t == null ? null : t.get(nfc(topic));
        return l == null ? Collections.<Question>emptyList() : Collections.unmodifiableList(l);
    }

    /** Questions of several topics of one subject, topic by topic, each question once. */
    public List<Question> byTopics(String code, List<String> topics) {
        java.util.LinkedHashSet<Question> out = new java.util.LinkedHashSet<>();
        for (String t : topics) out.addAll(byTopic(code, t));
        return Collections.unmodifiableList(new ArrayList<>(out));
    }

    /** The questions of one subject from one source set (e.g. "notes_new_format"), in bank order. */
    public List<Question> bySet(String code, String set) {
        List<Question> out = new ArrayList<>();
        for (Question q : bySubject(code)) if (q.set.equals(set)) out.add(q);
        return out;
    }

    /** The questions of one paper in question-number order (100 + n: mock n before its rewrite, 200 + n: past paper n). */
    public List<Question> mock(int paper) {
        List<Question> l = mocks.containsKey(paper) ? mocks.get(paper)
                : pastPapers.containsKey(paper) ? pastPapers.get(paper) : oldMocks.get(paper);
        return l == null ? Collections.<Question>emptyList() : Collections.unmodifiableList(l);
    }

    public List<Integer> mockPapers() {
        return new ArrayList<>(mocks.keySet());
    }

    /**
     * Returns the numbers of the past papers, the latest year first.
     */
    public List<Integer> pastPapers() {
        return new ArrayList<>(pastPapers.keySet());
    }
}
