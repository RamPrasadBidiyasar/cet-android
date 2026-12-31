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
        assertEquals(13, n.subjects().size());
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
        java.util.regex.Pattern img = java.util.regex.Pattern.compile("<img src=\"([^\"]+)\"");
        for (String code : n.subjects()) {
            assertTrue(code + " theme", new java.io.File("src/main/assets/notes/" + code + "/theme.css").isFile());
            for (NotesIndex.Chapter c : n.chapters(code)) {
                if (!c.isReading()) continue;
                reading++;
                assertTrue(c.asset(), c.asset().endsWith(".html"));
                java.io.File f = new java.io.File("src/main/assets/" + c.asset());
                assertTrue(f.getPath(), f.isFile());
                String html = new String(java.nio.file.Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
                assertTrue(c.key + " has its section", html.contains("<h1>"));
                java.util.regex.Matcher m = img.matcher(html);
                while (m.find()) {
                    assertTrue(c.key + " " + m.group(1), new java.io.File("src/main/assets/notes/" + code + "/" + m.group(1)).isFile());
                }
            }
        }
        assertEquals(113 + 12 + 2, reading);
    }

    @Test
    public void notesStylesheetFindsItsFonts() throws Exception {
        String css = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("src/main/assets/notes/book.css")), StandardCharsets.UTF_8);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("url\\('([^']+)'\\)").matcher(css);
        int fonts = 0;
        while (m.find()) {
            fonts++;
            assertTrue(m.group(1), new java.io.File("src/main/assets/notes/" + m.group(1)).isFile());
        }
        assertEquals(8, fonts);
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
        assertEquals(42, bank.bySet("ca", "notes_new_format").size());
        assertEquals(33, bank.bySet("civic", "notes_new_format").size());
        // The old ca/11 reading progress moves to civic/01 on every load, so no chapter may use that key again.
        assertTrue(n.byKey("ca/11") == null);
        assertEquals("notes/ca/11.html", n.byKey("ca/dec26").asset());
        assertTrue(bank.bySet("ind_pol", "nope").isEmpty());
        assertTrue(bank.bySet("raj_his", "notes_pyq").isEmpty());
    }
}
