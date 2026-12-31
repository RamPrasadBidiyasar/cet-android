package com.cetabhyas.exam;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import com.cetabhyas.data.Format;
import com.cetabhyas.data.Question;
import com.cetabhyas.store.Progress;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class MockInsightsTest {
    static final List<Question> PAPER = ScoringTest.paper(150);

    static MockSession session(int[] answers) {
        MockSession s = new MockSession(1, 150, MockSession.MODE_APP);
        System.arraycopy(answers, 0, s.answers, 0, 150);
        return s;
    }

    @Test
    public void negativeCountsWrongAndUnbubbled() {
        Scoring.Result r = Scoring.score(PAPER, ScoringTest.fill(PAPER, 100, 30, 17));
        assertEquals(22.0, MockInsights.negative(r), 1e-9);
    }

    @Test
    public void quickGuessesAreFastLetterAnswers() {
        MockSession s = session(ScoringTest.fill(PAPER, 100, 30, 20));
        for (int i = 0; i < 150; i++) s.secs[i] = 60;
        for (int i = 95; i < 110; i++) s.secs[i] = 10;
        s.secs[140] = 5;
        assertArrayEquals(new int[]{15, 10}, MockInsights.quickGuesses(PAPER, s, 30));
    }

    @Test
    public void leftToPractiseIsEAndBlankUntilPractisedAfterTheMock() {
        MockSession s = session(ScoringTest.fill(PAPER, 146, 1, 2));
        s.submittedAt = 1000;
        Progress p = new Progress();
        p.record(PAPER.get(147), 0, 500, 0);
        assertEquals(Arrays.asList("q147", "q148", "q149"), MockInsights.leftToPractise(PAPER, s, p));
        p.record(PAPER.get(148), 0, 2000, 0);
        assertEquals(Arrays.asList("q147", "q149"), MockInsights.leftToPractise(PAPER, s, p));
    }

    @Test
    public void aSubjectLeftOutOnPurposeIsPractisedLast() {
        int[] answers = ScoringTest.fill(PAPER, 150, 0, 0);
        for (int i = 0; i < 90; i++) answers[i] = Scoring.LEFT_E;
        answers[120] = Scoring.LEFT_E;
        List<String> ids = MockInsights.leftToPractise(PAPER, session(answers), new Progress());
        assertEquals("q120", ids.get(0));
        assertEquals(91, ids.size());
    }

    @Test
    public void minutesBySubject() {
        MockSession s = session(ScoringTest.fill(PAPER, 150, 0, 0));
        for (int i = 0; i < 150; i++) s.secs[i] = i < 100 ? 60 : 180;
        Map<String, Integer> m = MockInsights.minutesBySubject(PAPER, s);
        assertEquals(Integer.valueOf(100), m.get("sci"));
        assertEquals(Integer.valueOf(150), m.get("math"));
    }

    @Test
    public void slowestSubjectComparesMinutesPerQuestion() {
        MockSession s = session(ScoringTest.fill(PAPER, 150, 0, 0));
        for (int i = 0; i < 150; i++) s.secs[i] = i < 100 ? 60 : 180;
        assertEquals("math", MockInsights.slowestSubject(PAPER, s));
    }

    @Test
    public void weakestSubjectsByShareOfPossibleMarks() {
        Scoring.Result r = Scoring.score(PAPER, ScoringTest.fill(PAPER, 110, 30, 10));
        assertEquals(Arrays.asList("math", "sci"), MockInsights.weakestSubjects(r, 2));
    }

    @Test
    public void accuracyByFormatAmongLetterAnswers() {
        Map<Format, int[]> f = MockInsights.byFormat(PAPER, ScoringTest.fill(PAPER, 100, 25, 25));
        assertArrayEquals(new int[]{100, 125}, f.get(Format.SINGLE));
    }

    @Test
    public void deltaToPreviousSubmittedMock() {
        assertEquals("▲ 14.33", MockInsights.delta(185.333, 171.0));
        assertEquals("▼ 5.00", MockInsights.delta(166, 171));
        assertEquals(null, MockInsights.delta(166, Double.NaN));
    }
}
