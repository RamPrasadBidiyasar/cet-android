package com.cetabhyas.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Chapters of the offline notes PDFs, from assets/notes_index.tsv (built by tools/notes_index.swift). */
public final class NotesIndex {
    public static final int TODO = 0, MID = 1, DONE = 2;

    public static final class Chapter {
        public final String subject, file, title;
        public final int no, page;
        /** Bank topics this chapter practises; empty when none. */
        public final List<String> topics;
        /** True for a chapter of past-year questions: it practises the subject's PYQ set. */
        public final boolean pyq;

        Chapter(String subject, String file, int no, String title, int page, List<String> topics, boolean pyq) {
            this.subject = subject;
            this.file = file;
            this.no = no;
            this.title = title;
            this.page = page;
            this.topics = topics;
            this.pyq = pyq;
        }
    }

    private final Map<String, List<Chapter>> bySubject = new LinkedHashMap<>();
    private final Map<String, List<Chapter>> byFile = new LinkedHashMap<>();

    private static NotesIndex shared;

    /** The shipped index (assets/notes_index.tsv), read once; an empty index if the asset cannot be read. */
    public static synchronized NotesIndex get(android.content.Context c) {
        if (shared == null) {
            try (Reader r = new java.io.InputStreamReader(c.getAssets().open("notes_index.tsv"), java.nio.charset.StandardCharsets.UTF_8)) {
                shared = parse(r);
            } catch (IOException e) {
                shared = new NotesIndex();
            }
        }
        return shared;
    }

    /** "भारतीय राजव्यवस्था नोट्स" / "… PYQ प्रश्न बैंक" for a file of {@code code}. */
    public static String fileLabel(String code, String file) {
        boolean bank = file.contains("PYQ") || file.contains("Question_Bank");
        return Subjects.label(code) + (bank ? " PYQ प्रश्न बैंक" : " नोट्स");
    }

    /** The subject a file belongs to, or null. */
    public String subjectOf(String file) {
        List<Chapter> l = byFile.get(file);
        return l == null ? null : l.get(0).subject;
    }

    public static NotesIndex parse(Reader in) throws IOException {
        NotesIndex n = new NotesIndex();
        BufferedReader r = new BufferedReader(in);
        String line;
        while ((line = r.readLine()) != null) {
            String[] f = line.split("\t", -1);
            if (f.length < 5) continue;
            try {
                List<String> topics = new ArrayList<>();
                boolean pyq = false;
                if (f.length > 5 && !f[5].isEmpty()) {
                    if (f[5].equals("*PYQ")) pyq = true;
                    else topics.addAll(Arrays.asList(f[5].split(";")));
                }
                Chapter c = new Chapter(f[0], f[1], Integer.parseInt(f[2]), f[3], Integer.parseInt(f[4]),
                        Collections.unmodifiableList(topics), pyq);
                put(n.bySubject, c.subject, c);
                put(n.byFile, c.file, c);
            } catch (NumberFormatException e) {
                // skip a bad line
            }
        }
        return n;
    }

    private static void put(Map<String, List<Chapter>> m, String k, Chapter c) {
        List<Chapter> l = m.get(k);
        if (l == null) m.put(k, l = new ArrayList<>());
        l.add(c);
    }

    public List<String> subjects() {
        return new ArrayList<>(bySubject.keySet());
    }

    public List<Chapter> chapters(String code) {
        List<Chapter> l = bySubject.get(code);
        return l == null ? Collections.<Chapter>emptyList() : Collections.unmodifiableList(l);
    }

    /** The subject's PDF files, in index order. */
    public List<String> files(String code) {
        List<String> out = new ArrayList<>();
        for (Chapter c : chapters(code)) if (!out.contains(c.file)) out.add(c.file);
        return out;
    }

    /** The chapter whose pages hold {@code page} (1-based), or null before the first chapter. */
    public Chapter chapterAt(String file, int page) {
        List<Chapter> l = byFile.get(file);
        if (l == null) return null;
        Chapter found = null;
        for (Chapter c : l) if (c.page <= page) found = c;
        return found;
    }

    private Chapter next(Chapter c) {
        List<Chapter> l = byFile.get(c.file);
        int i = l.indexOf(c);
        return i + 1 < l.size() ? l.get(i + 1) : null;
    }

    /** TODO before the chapter, MID inside it, DONE once the saved page reaches the next chapter. */
    public int state(Chapter c, Integer savedPage) {
        if (savedPage == null || savedPage < c.page) return TODO;
        Chapter n = next(c);
        return n != null && savedPage >= n.page ? DONE : MID;
    }

    /** Share of the chapter's pages before {@code savedPage}; 0 for the last chapter (its end is unknown). */
    public float fraction(Chapter c, int savedPage) {
        Chapter n = next(c);
        if (n == null) return 0;
        return Math.max(0, Math.min(1, (savedPage - c.page) / (float) (n.page - c.page)));
    }
}
