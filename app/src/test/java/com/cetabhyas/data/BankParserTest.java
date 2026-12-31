package com.cetabhyas.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import org.junit.BeforeClass;
import org.junit.Test;

public class BankParserTest {
    private static final String US = "\u001f", RS = "\u001e";
    private static Bank real;

    @BeforeClass
    public static void loadReal() throws Exception {
        try (Reader r = new InputStreamReader(new FileInputStream("src/main/assets/bank.tsv"), StandardCharsets.UTF_8)) {
            real = new Bank(BankParser.parse(r));
        }
    }

    private static String line(String id, String format, String statements, String table, String options, int ans) {
        return String.join("\t", id, "notes_practice", "0", "0", "ph", "लोक स्वास्थ्य", "CPR एवं चोकिंग", format,
                "प्रश्न\\nदूसरी पंक्ति", statements, table, options, String.valueOf(ans), ans < 0 ? "उत्तर" : "B",
                "व्याख्या", "स्रोत", "1");
    }

    @Test
    public void parsesEveryFormat() throws Exception {
        String text = String.join("\n",
                line("a", "single_mcq", "", "", "A" + US + "B" + US + "C" + US + "D", 1),
                line("b", "multi_statement", "I" + US + "II", "", "A" + US + "B" + US + "C" + US + "D", 1),
                line("c", "assertion_reason", "A" + US + "R", "", "A" + US + "B" + US + "C" + US + "D", 1),
                line("d", "match_following", "", "x" + US + "y" + RS + "1" + US + "2", "A" + US + "B" + US + "C" + US + "D", 1),
                line("e", "exception_trap", "", "", "A" + US + "B" + US + "C" + US + "D", 1),
                line("f", "short_answer", "", "", "", -1),
                line("g", "syllogism", "", "", "A" + US + "B" + US + "C" + US + "D", 1));
        List<Question> qs = BankParser.parse(new StringReader(text));
        assertEquals(7, qs.size());
        assertEquals(Arrays.asList(Format.SINGLE, Format.STATEMENTS, Format.ASSERTION_REASON, Format.MATCH,
                Format.EXCEPTION, Format.SHORT_ANSWER, Format.SYLLOGISM),
                Arrays.asList(qs.get(0).format, qs.get(1).format, qs.get(2).format, qs.get(3).format,
                        qs.get(4).format, qs.get(5).format, qs.get(6).format));
        Question m = qs.get(3);
        assertEquals("प्रश्न\nदूसरी पंक्ति", m.question);
        assertEquals(Arrays.asList(Arrays.asList("x", "y"), Arrays.asList("1", "2")), m.table);
        assertEquals(Arrays.asList("I", "II"), qs.get(1).statements);
        assertEquals(4, m.options.size());
        assertEquals(1, m.answerIndex);
        assertEquals("ph", m.subjectCode);
        assertTrue(m.pyq);
        assertEquals(-1, qs.get(5).answerIndex);
        assertTrue(qs.get(5).options.isEmpty());
        assertTrue(qs.get(0).table.isEmpty());
    }

    @Test
    public void countsMatchSource() {
        assertEquals(6428 + 75, real.all().size());
        assertEquals(150, real.mock(1).size());
        assertEquals(20, real.mockPapers().size());
        for (int paper : real.mockPapers()) assertEquals("mock " + paper, 150, real.mock(paper).size());
        assertEquals(10, real.topics("raj_his").size());
        assertEquals(1, real.mock(1).get(0).qNo);
    }

    @Test
    public void answerTextMatchesOption() {
        for (Question q : real.all()) {
            if (!q.options.isEmpty()) assertEquals(q.id, q.answerText, q.options.get(q.answerIndex));
        }
    }

    @Test
    public void nuktaTopicsMatch() {
        String decomposed = Normalizer.normalize("फ़िटनेस एवं मानसिक स्वास्थ्य", Normalizer.Form.NFD);
        assertFalse(real.byTopic("ph", decomposed).isEmpty());
    }

    @Test
    public void everySubjectHasALabel() {
        assertEquals(17, Subjects.ORDER.size());
        for (String code : Subjects.ORDER) {
            assertFalse(code, real.bySubject(code).isEmpty());
            assertFalse(code, Subjects.label(code).isEmpty());
        }
    }
}
