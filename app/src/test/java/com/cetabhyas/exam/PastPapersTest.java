package com.cetabhyas.exam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.cetabhyas.data.Bank;
import com.cetabhyas.data.Format;
import com.cetabhyas.data.Question;
import com.cetabhyas.store.Progress;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import org.junit.Test;

/**
 * Past papers work like a mock but stay apart from the 20 mocks, their dates and the practice pools.
 */
public class PastPapersTest {
    private static final int CANCELLED = -1;

    private static Question question(final String id, final String set, final int paper, final int number, final int answerIndex) {
        return new Question(id, set, paper, number, "sci", "विज्ञान", "भौतिकी", Format.SINGLE, "?", Collections.<String>emptyList(),
                Collections.<List<String>>emptyList(), Arrays.asList("A", "B", "C", "D"), answerIndex, "A", "", "", false);
    }

    /**
     * One mock question, one practice question and past paper 201 with four questions, the last one cancelled.
     */
    private static Bank bank() {
        return new Bank(Arrays.asList(question("M01-001", "mock_paper", 1, 1, 0), question("N1", "notes_practice", 0, 0, 0),
                question("P2", Question.PAST_PAPER, 201, 2, 1), question("P1", Question.PAST_PAPER, 201, 1, 0),
                question("P3", Question.PAST_PAPER, 201, 3, 2), question("P4", Question.PAST_PAPER, 201, 4, CANCELLED)));
    }

    private static MockSession submitted(final int paper, final long at, final int... answers) {
        MockSession session = new MockSession(paper, answers.length, MockSession.MODE_APP);
        System.arraycopy(answers, 0, session.answers, 0, answers.length);
        session.submitted = true;
        session.submittedAt = at;
        return session;
    }

    @Test
    public void pastQuestionsStayOutOfMocksAndPracticePools() {
        Bank bank = bank();
        assertEquals(Collections.singletonList(1), bank.mockPapers());
        assertEquals(Collections.singletonList(201), bank.pastPapers());
        assertEquals(2, bank.all().size());
        assertEquals(2, bank.bySubject("sci").size());
        assertEquals(2, bank.byTopic("sci", "भौतिकी").size());
        assertEquals(6, bank.withPast().size());
        assertEquals("P1", bank.mock(201).get(0).id);
        assertEquals("P4", bank.mock(201).get(3).id);
        assertEquals("P2", bank.byId("P2").id);
    }

    @Test
    public void submittedSessionsAreCountedApartAndInOrderOfTime() {
        Progress progress = PracticeSetTest.fresh();
        progress.mocks.put(1, submitted(1, 30, 0));
        progress.mocks.put(2, submitted(2, 10, 0));
        progress.mocks.put(201, submitted(201, 20, 0));
        progress.mocks.put(202, new MockSession(202, 1, MockSession.MODE_APP));
        assertEquals(2, progress.mocksDone());
        List<Integer> mocks = new ArrayList<>();
        for (MockSession session : progress.submitted(false)) {
            mocks.add(session.paper);
        }
        assertEquals(Arrays.asList(2, 1), mocks);
        assertEquals(1, progress.submitted(true).size());
        assertEquals(201, progress.submitted(true).get(0).paper);
    }

    @Test
    public void submittedPastPaperDoesNotMoveTheMockPlan() {
        java.time.LocalDate today = java.time.LocalDate.of(2027, 1, 2);
        List<Integer> papers = Arrays.asList(1, 2, 3);
        assertEquals(Plan.nextMock(papers, new HashSet<Integer>(), today).paper,
                Plan.nextMock(papers, new HashSet<>(Collections.singletonList(201)), today).paper);
    }

    @Test
    public void cancelledQuestionsNeverCountForOrAgainst() {
        List<Question> paper = bank().mock(201);
        assertTrue(paper.get(3).isCancelled());
        for (int answer : new int[]{Scoring.NONE, Scoring.LEFT_E, 0, 3}) {
            Scoring.Result result = Scoring.score(paper, new int[]{0, 0, Scoring.LEFT_E, answer});
            assertEquals(1, result.right);
            assertEquals(1, result.wrong);
            assertEquals(1, result.leftE);
            assertEquals(0, result.unbubbled);
            assertEquals(1, result.cancelled);
            assertEquals(6, result.maxMarks, 0);
            assertEquals(2 - 2.0 / 3, result.marks, 1e-9);
        }
    }

    @Test
    public void cancelledQuestionsNeverReachPracticeOrRevision() {
        List<Question> paper = bank().mock(201);
        Progress progress = PracticeSetTest.fresh();
        MockSession session = submitted(201, PracticeSetTest.NOW, 0, 0, Scoring.LEFT_E, 1);
        progress.recordMock(paper, session, PracticeSetTest.NOW);
        assertTrue(progress.attempts.containsKey("P1"));
        assertTrue(progress.revision.containsKey("P2"));
        assertFalse(progress.attempts.containsKey("P4"));
        session.answers[3] = Scoring.LEFT_E;
        assertEquals(Collections.singletonList("P3"), MockInsights.leftToPractise(paper, session, progress));
        assertEquals(3, PracticeSet.available(paper, progress).size());
        assertEquals(2, MockInsights.byFormat(paper, new int[]{0, 0, Scoring.LEFT_E, 1}).get(Format.SINGLE)[1]);
        assertEquals(2, MockInsights.quickGuesses(paper, submitted(201, 1, 0, 0, Scoring.LEFT_E, 1), 30)[0]);
    }

    @Test
    public void wrongAnswersOfAPastPaperComeBackInRevision() {
        Bank bank = bank();
        Progress progress = PracticeSetTest.fresh();
        progress.recordMock(bank.mock(201), submitted(201, PracticeSetTest.NOW, 0, 0, Scoring.LEFT_E, 0), PracticeSetTest.NOW);
        long tomorrow = PracticeSetTest.NOW + PracticeSetTest.DAY;
        assertEquals(1, RevisionDeck.wrongMcqsDue(bank, progress, tomorrow));
        assertEquals("P2", PracticeSet.build(bank.withPast(), progress, 10, PracticeSet.Mode.WRONG_ONLY, 1, tomorrow).get(0).id);
    }

    @Test
    public void titlesNameTheSittingInsteadOfAMockNumber() {
        assertEquals("मॉक टेस्ट 07", PastPapers.title(7));
        assertEquals("27 सित 2024 · पारी 1", PastPapers.title(201));
        assertEquals("8 जन 2023 · पारी 2", PastPapers.title(208));
        assertEquals("CET 2024-1", Plan.mockShort(201));
        assertEquals("CET 2022-4", Plan.mockShort(208));
        assertEquals("2 दिस 2026 · पारी 2", PastPapers.title(209));
        assertEquals("12वीं 2026-1", Plan.mockShort(209));
        assertEquals("3 दिस 2026 · पारी 1", PastPapers.title(210));
        assertEquals("3 दिस 2026 · पारी 2", PastPapers.title(211));
        assertEquals("12वीं 2026-3", Plan.mockShort(211));
    }

    @Test
    public void examNameTellsTheLevelAndTheYear() {
        assertEquals("CET स्नातक 2024", PastPapers.examName(204));
        assertEquals("CET स्नातक 2022", PastPapers.examName(205));
        assertEquals("CET 12वीं स्तर 2026", PastPapers.examName(209));
    }

    @Test
    public void onlyTwelfthLevelPapersRunForTwoAndAHalfHours() {
        assertEquals(180, PastPapers.minutes(7));
        assertEquals(180, PastPapers.minutes(208));
        assertEquals(150, PastPapers.minutes(209));
        assertEquals(150, PastPapers.minutes(211));
    }
}
