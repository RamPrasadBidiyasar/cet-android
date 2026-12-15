package com.cetabhyas.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import org.junit.Test;

/** The shipped notes index against the shipped bank: every linked topic exists, every notes subject has chapters, every chapter file exists. */
public class NotesBankLinkTest {
    static Reader asset(String name) throws Exception {
        return new InputStreamReader(new FileInputStream("src/main/assets/" + name), StandardCharsets.UTF_8);
    }

    @Test
    public void everyLinkedTopicIsInTheBank() throws Exception {
        Bank bank;
        NotesIndex n;
        try (Reader r = asset("bank.tsv")) {
            bank = new Bank(BankParser.parse(r));
        }
        try (Reader r = asset("notes/index.tsv")) {
            n = NotesIndex.parse(r);
        }
        assertEquals(12, n.subjects().size());
        for (String code : n.subjects()) {
            for (NotesIndex.Chapter c : n.chapters(code)) {
                for (String t : c.topics) assertFalse(code + " / " + t, bank.byTopic(code, t).isEmpty());
            }
        }
    }

    @Test
    public void quickNotesOnlyForSubjectsWithoutNotes() throws Exception {
        NotesIndex n;
        try (Reader r = asset("notes/index.tsv")) {
            n = NotesIndex.parse(r);
        }
        for (String code : Subjects.ORDER) {
            assertEquals(code, n.chapters(code).isEmpty(), Subjects.quickNotesOnly(code));
        }
    }

    @Test
    public void byTopicsJoinsTopicsWithoutRepeats() throws Exception {
        Bank bank;
        try (Reader r = asset("bank.tsv")) {
            bank = new Bank(BankParser.parse(r));
        }
        List<String> topics = Arrays.asList("साइबर सुरक्षा", "कृत्रिम बुद्धिमत्ता (AI)", "साइबर सुरक्षा");
        List<Question> both = bank.byTopics("comp", topics);
        assertEquals(bank.byTopic("comp", "साइबर सुरक्षा").size() + bank.byTopic("comp", "कृत्रिम बुद्धिमत्ता (AI)").size(), both.size());
        assertEquals(both.size(), new HashSet<>(both).size());
        assertTrue(bank.byTopics("comp", Arrays.<String>asList()).isEmpty());
    }

    @Test
    public void everyReadingChapterAndDiagramIsShipped() throws Exception {
        NotesIndex n;
        try (Reader r = asset("notes/index.tsv")) {
            n = NotesIndex.parse(r);
        }
        int reading = 0;
        for (String code : n.subjects()) {
            for (NotesIndex.Chapter c : n.chapters(code)) {
                if (!c.isReading()) continue;
                reading++;
                java.io.File f = new java.io.File("src/main/assets/" + c.asset());
                assertTrue(f.getPath(), f.isFile());
                String md = new String(java.nio.file.Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
                for (NoteParser.Block b : NoteParser.parse(md)) {
                    if (b.kind == NoteParser.IMAGE) {
                        assertTrue(c.key + " " + b.src, new java.io.File("src/main/assets/notes/" + code + "/" + b.src).isFile());
                    }
                }
            }
        }
        assertEquals(113 + 12, reading);
    }

    @Test
    public void questionChaptersHaveTheirSet() throws Exception {
        Bank bank;
        NotesIndex n;
        try (Reader r = asset("bank.tsv")) {
            bank = new Bank(BankParser.parse(r));
        }
        try (Reader r = asset("notes/index.tsv")) {
            n = NotesIndex.parse(r);
        }
        for (String code : n.subjects()) {
            for (NotesIndex.Chapter c : n.chapters(code)) {
                if (!c.isReading()) assertFalse(c.key, bank.bySet(code, c.bankSet()).isEmpty());
            }
        }
        assertEquals(40, bank.bySet("ind_pol", "notes_new_format").size());
        assertTrue(bank.bySet("ind_pol", "nope").isEmpty());
        assertTrue(bank.bySet("raj_his", "notes_pyq").isEmpty());
    }
}
