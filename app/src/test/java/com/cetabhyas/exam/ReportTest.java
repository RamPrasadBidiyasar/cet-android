package com.cetabhyas.exam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.cetabhyas.data.Bank;
import com.cetabhyas.data.Format;
import com.cetabhyas.data.Question;
import com.cetabhyas.store.Progress;
import com.cetabhyas.store.ProgressCodec;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class ReportTest {
    private static final long NOW = 1_797_000_000_000L; // 2026-12-11 in UTC

    static Question q(String id, String set, int paper, int no, String subject, String topic, Format f) {
        return new Question(id, set, paper, no, subject, subject, topic, f, "प्रश्न " + id,
                Collections.<String>emptyList(), Collections.<List<String>>emptyList(),
                Arrays.asList("A", "B", "C", "D"), 0, "A", "", "", false);
    }

    private static Progress progress() {
        Progress p = new Progress();
        p.zone = ZoneId.of("UTC");
        return p;
    }

    @Test
    public void countsAnswersRightAndLastRight() {
        List<Question> qs = Arrays.asList(q("a", "x", 0, 0, "sci", "t", Format.SINGLE), q("b", "x", 0, 0, "sci", "t", Format.SINGLE),
                q("c", "x", 0, 0, "sci", "t", Format.SINGLE));
        Progress p = progress();
        p.record(qs.get(0), 1, NOW, 0);
        p.record(qs.get(0), 0, NOW, 0);
        p.record(qs.get(1), 2, NOW, 0);
        assertEquals("[2, 3, 1, 1]", Arrays.toString(Report.totals(qs, p)));
    }

    @Test
    public void reportHasEverySectionAndEndsWithTheRawProgress() {
        List<Question> all = new ArrayList<>();
        all.add(q("s1", "notes_practice", 0, 0, "raj_his", "दुर्ग", Format.STATEMENTS));
        all.add(q("s2", "notes_practice", 0, 0, "raj_his", "दुर्ग", Format.SINGLE));
        all.add(q("m1", "mock_paper", 3, 1, "sci", "भौतिकी", Format.ASSERTION_REASON));
        all.add(q("m2", "mock_paper", 3, 2, "sci", "भौतिकी", Format.SINGLE));
        Bank bank = new Bank(all);
        Progress p = progress();
        p.record(all.get(0), 1, NOW, 30_000);
        MockSession s = new MockSession(3, 2, MockSession.MODE_OMR);
        s.answers[0] = 0;
        s.answers[1] = Scoring.LEFT_E;
        s.submitted = true;
        s.submittedAt = NOW;
        p.mocks.put(3, s);

        String r = Report.build(bank, p, null, NOW);
        for (String section : new String[]{"== SUMMARY ==", "== DAY BY DAY ==", "== SUBJECTS ==", "== TOPICS ==",
                "== QUESTION FORMATS ==", "== MOCKS ==", "== WEAKEST TOPICS", "== QUESTIONS STILL WRONG", "== NOTES READ =="}) {
            assertTrue(section, r.contains(section));
        }
        assertTrue(r.contains("Mock 3 — submitted"));
        assertTrue(r.contains("marks 2.00 / 300 · right 1 · wrong 0 · E 1 · no bubble 0"));
        assertTrue(r.contains("s1 | raj_his | दुर्ग | 1/0 | B → A"));
        assertTrue(r.contains("statements | 1 | 1 | 1 | 0%"));
        String raw = r.substring(r.indexOf(Report.RAW_MARK) + Report.RAW_MARK.length() + 1);
        assertEquals(ProgressCodec.encode(p), raw);
    }

    @Test
    public void fileNameUsesTheLearnersDate() {
        assertEquals("CET-report-2026-12-11.txt", Report.fileName(progress(), NOW));
    }

    @Test
    public void lettersAndShortening() {
        assertEquals("C", Report.letter(2));
        assertEquals("E", Report.letter(Scoring.LEFT_E));
        assertEquals("-", Report.letter(-1));
        assertEquals("ab…", Report.shorten("ab|cd", 2));
        assertEquals("a b/c", Report.shorten("a\nb|c", 10));
    }
}
