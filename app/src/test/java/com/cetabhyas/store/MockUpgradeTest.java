package com.cetabhyas.store;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.cetabhyas.data.Bank;
import com.cetabhyas.data.Format;
import com.cetabhyas.data.Question;
import com.cetabhyas.exam.MockSession;
import com.cetabhyas.exam.PracticeSet;
import com.cetabhyas.exam.Scoring;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class MockUpgradeTest {
    private static MockSession session(int paper, boolean submitted, int... answers) {
        MockSession s = new MockSession(paper, answers.length, MockSession.MODE_OMR);
        System.arraycopy(answers, 0, s.answers, 0, answers.length);
        s.submitted = submitted;
        s.submittedAt = submitted ? 1000 : 0;
        return s;
    }

    /** A file as the previous app version wrote it: same lines, but no mocksRev setting. */
    private static String oldFile(Progress p) {
        StringBuilder b = new StringBuilder();
        for (String line : ProgressCodec.encode(p).split("\n")) if (!line.startsWith("s\tmocksRev\t")) b.append(line).append('\n');
        return b.toString();
    }

    @Test
    public void oldFileMovesSubmittedRewrittenPapersAndDropsUnfinishedOnes() {
        Progress p = new Progress();
        p.mocks.put(3, session(3, true, 0, 1));
        p.mocks.put(11, session(11, true, 2, Scoring.LEFT_E));
        p.mocks.put(12, session(12, false, 1, -1));
        p.mocks.put(16, session(16, true, 3, 3));
        Progress back = ProgressCodec.decode(oldFile(p));
        assertEquals(Progress.MOCKS_REV, back.mocksRev);
        assertTrue(back.mocks.containsKey(3));
        assertTrue(back.mocks.containsKey(16));
        assertNull(back.mocks.get(11));
        assertNull(back.mocks.get(12));
        MockSession old = back.mocks.get(111);
        assertEquals(111, old.paper);
        assertTrue(old.submitted);
        assertEquals(1000, old.submittedAt);
        assertEquals(2, old.answers[0]);
        assertEquals(Scoring.LEFT_E, old.answers[1]);
        assertEquals(2, back.mocksDone());
    }

    @Test
    public void currentFileIsLeftAlone() {
        Progress p = new Progress();
        p.mocks.put(11, session(11, true, 0, 0));
        Progress back = ProgressCodec.decode(ProgressCodec.encode(p));
        assertTrue(back.mocks.containsKey(11));
        assertFalse(back.mocks.containsKey(111));
        assertEquals(1, back.mocksDone());
    }

    private static Question q(String id, String set, int paper, int no) {
        return new Question(id, set, paper, no, "sci", "sci", "t", Format.SINGLE, "?", Collections.<String>emptyList(),
                Collections.<List<String>>emptyList(), Arrays.asList("A", "B", "C", "D"), 0, "A", "", "", false);
    }

    @Test
    public void oldPaperScoresFromItsOldQuestionsAndHiddenOnesStayOutOfPractice() {
        Bank bank = new Bank(Arrays.asList(q("N11-001", "mock_paper", 11, 1), q("M11-002", Question.OLD_MOCK_HIDDEN, 111, 2),
                q("M11-001", Question.OLD_MOCK, 111, 1), q("p1", "v2_practice", 0, 0)));
        assertEquals(Arrays.asList(11), bank.mockPapers());
        assertEquals("M11-001", bank.mock(111).get(0).id);
        assertEquals("M11-002", bank.mock(111).get(1).id);
        assertEquals("N11-001", bank.mock(11).get(0).id);
        assertEquals(3, bank.all().size());
        assertEquals(3, bank.bySubject("sci").size());
        assertEquals("M11-002", bank.byId("M11-002").id);
        List<Question> avail = PracticeSet.available(bank.bySubject("sci"), new Progress());
        assertEquals(2, avail.size()); // the old mock question and the practice one; new mock 11 is not taken yet
        assertEquals(2.0 * 2, Scoring.score(bank.mock(111), new int[]{0, 0}).marks, 1e-9);
    }
}
