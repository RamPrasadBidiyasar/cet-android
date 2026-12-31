package com.cetabhyas.exam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.cetabhyas.data.Format;
import com.cetabhyas.data.Question;
import com.cetabhyas.store.Progress;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;

public class PracticeSetTest {
    static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    static final long NOW = LocalDate.of(2026, 12, 15).atTime(10, 0).atZone(IST).toInstant().toEpochMilli();
    static final long DAY = 86_400_000L;

    static Question q(String id, Format f, boolean pyq, String set, int paper) {
        boolean shortAns = f == Format.SHORT_ANSWER;
        return new Question(id, set, paper, 1, "sci", "विज्ञान", "भौतिकी", f, "?", Collections.<String>emptyList(),
                Collections.<List<String>>emptyList(),
                shortAns ? Collections.<String>emptyList() : Arrays.asList("A", "B", "C", "D"),
                shortAns ? -1 : 0, "A", "", "", pyq);
    }

    static Question q(String id) {
        return q(id, Format.SINGLE, false, "notes_practice", 0);
    }

    static Progress fresh() {
        Progress p = new Progress();
        p.zone = IST;
        return p;
    }

    static List<String> ids(List<Question> qs) {
        List<String> out = new ArrayList<>();
        for (Question x : qs) out.add(x.id);
        return out;
    }

    @Test
    public void newFirst() {
        List<Question> pool = new ArrayList<>();
        for (int i = 0; i < 20; i++) pool.add(q("n" + i));
        Progress p = fresh();
        for (int i = 0; i < 10; i++) p.record(pool.get(i), 0, NOW, 1000);
        p.record(pool.get(3), 1, NOW, 1000);
        List<Question> set = PracticeSet.build(pool, p, 15, PracticeSet.Mode.NEW_FIRST, 7, NOW);
        assertEquals(15, set.size());
        Set<String> firstTen = new HashSet<>(ids(set.subList(0, 10)));
        for (int i = 10; i < 20; i++) assertTrue(firstTen.contains("n" + i));
        assertEquals("n3", set.get(10).id);
    }

    @Test
    public void excludesShortAnswer() {
        List<Question> pool = Arrays.asList(q("a"), q("s", Format.SHORT_ANSWER, true, "notes_pyq", 0), q("b"));
        List<Question> set = PracticeSet.build(pool, fresh(), 15, PracticeSet.Mode.MIXED, 1, NOW);
        assertEquals(new HashSet<>(Arrays.asList("a", "b")), new HashSet<>(ids(set)));
    }

    @Test
    public void wrongOnly() {
        List<Question> pool = Arrays.asList(q("a"), q("b"), q("c"));
        Progress p = fresh();
        p.record(pool.get(1), 2, NOW, 1000);
        p.record(pool.get(2), 0, NOW, 1000);
        assertTrue(PracticeSet.build(pool, p, 15, PracticeSet.Mode.WRONG_ONLY, 1, NOW).isEmpty());
        assertEquals(Collections.singletonList("b"), ids(PracticeSet.build(pool, p, 15, PracticeSet.Mode.WRONG_ONLY, 1, NOW + DAY)));
    }

    @Test
    public void pyqOnly() {
        List<Question> pool = Arrays.asList(q("a"), q("p", Format.SINGLE, true, "notes_pyq", 0), q("b"));
        assertEquals(Collections.singletonList("p"), ids(PracticeSet.build(pool, fresh(), 15, PracticeSet.Mode.PYQ_ONLY, 1, NOW)));
    }

    @Test
    public void smallPoolReturnsAll() {
        List<Question> pool = Arrays.asList(q("a"), q("b"), q("c"));
        assertEquals(3, PracticeSet.build(pool, fresh(), 15, PracticeSet.Mode.NEW_FIRST, 1, NOW).size());
    }

    @Test
    public void hidesMocksNotYetTaken() {
        List<Question> pool = Arrays.asList(q("a"), q("m1", Format.SINGLE, false, "mock_paper", 1), q("m2", Format.SINGLE, false, "mock_paper", 2));
        Progress p = fresh();
        com.cetabhyas.exam.MockSession s = new com.cetabhyas.exam.MockSession(2, 150, MockSession.MODE_APP);
        s.submitted = true;
        p.mocks.put(2, s);
        Set<String> got = new HashSet<>(ids(PracticeSet.build(pool, p, 15, PracticeSet.Mode.MIXED, 1, NOW)));
        assertEquals(new HashSet<>(Arrays.asList("a", "m2")), got);
        assertFalse(PracticeSet.available(pool, p).contains(pool.get(1)));
    }

    @Test
    public void sameSeedSameOrder() {
        List<Question> pool = new ArrayList<>();
        for (int i = 0; i < 30; i++) pool.add(q("n" + i));
        assertEquals(ids(PracticeSet.build(pool, fresh(), 15, PracticeSet.Mode.MIXED, 42, NOW)),
                ids(PracticeSet.build(pool, fresh(), 15, PracticeSet.Mode.MIXED, 42, NOW)));
    }

    @Test
    public void masteryIsShareAnsweredRightAtLeastOnce() {
        List<Question> pool = Arrays.asList(q("a"), q("b"), q("c"), q("d"), q("s", Format.SHORT_ANSWER, true, "notes_pyq", 0));
        Progress p = fresh();
        p.record(pool.get(0), 0, NOW, 1000);
        p.record(pool.get(1), 1, NOW, 1000);
        assertEquals(.25f, PracticeSet.mastery(pool, p), 1e-6);
        assertEquals(1, PracticeSet.level(.25f));
        assertEquals(1, PracticeSet.level(.2f));
        assertEquals(0, PracticeSet.level(0f));
        assertEquals(4, PracticeSet.level(.99f));
        assertEquals(5, PracticeSet.level(1f));
    }

    @Test
    public void newFormatsOnly() {
        List<Question> pool = Arrays.asList(q("a"), q("ar", Format.ASSERTION_REASON, false, "x", 0),
                q("m", Format.MATCH, false, "x", 0), q("st", Format.STATEMENTS, false, "x", 0), q("e", Format.EXCEPTION, false, "x", 0));
        assertEquals(new HashSet<>(Arrays.asList("ar", "m", "st")),
                new HashSet<>(ids(PracticeSet.build(pool, fresh(), 10, PracticeSet.Mode.FORMATS, 1, NOW))));
    }

    @Test
    public void quickTakesHalfFromWeakTopics() {
        List<Question> pool = new ArrayList<>();
        for (int i = 0; i < 30; i++) pool.add(topicQ("w" + i, "कमज़ोर"));
        for (int i = 0; i < 30; i++) pool.add(topicQ("s" + i, "मज़बूत"));
        Progress p = fresh();
        for (int i = 0; i < 5; i++) p.record(pool.get(i), 3, NOW, 1000);
        for (int i = 30; i < 35; i++) p.record(pool.get(i), 0, NOW, 1000);
        List<Question> set = PracticeSet.build(pool, p, 10, PracticeSet.Mode.QUICK, 3, NOW);
        assertEquals(10, set.size());
        int weak = 0;
        for (Question x : set) if (x.topic.equals("कमज़ोर")) weak++;
        assertTrue(weak >= 5);
    }

    @Test
    public void aSetOfAllTakesEveryQuestionOnceAndStartsWithTheUnseen() {
        List<Question> pool = new ArrayList<>();
        for (int i = 0; i < 116; i++) pool.add(q("n" + i));
        Progress p = fresh();
        for (int i = 0; i < 40; i++) p.record(pool.get(i), 0, NOW, 1000);
        List<String> set = ids(PracticeSet.build(pool, p, PracticeSet.ALL, PracticeSet.Mode.NEW_FIRST, 1, NOW));
        assertEquals(116, set.size());
        assertEquals(new HashSet<>(ids(pool)), new HashSet<>(set));
        assertEquals(new HashSet<>(ids(pool.subList(40, 116))), new HashSet<>(set.subList(0, 76)));
    }

    @Test
    public void sizesFitTheNumberOfQuestionsAndAlwaysEndWithAll() {
        assertEquals(Arrays.asList(10, 20, 50, 116), PracticeSet.sizes(116));
        assertEquals(Arrays.asList(10, 20, 50), PracticeSet.sizes(50));
        assertEquals(Arrays.asList(10, 20, 30), PracticeSet.sizes(30));
        assertEquals(Arrays.asList(10, 11), PracticeSet.sizes(11));
        assertEquals(Collections.singletonList(10), PracticeSet.sizes(10));
        assertEquals(Collections.singletonList(0), PracticeSet.sizes(0));
    }

    @Test
    public void givenKeepsTheOrderOfThePool() {
        List<Question> pool = Arrays.asList(q("c"), q("a"), q("d"), q("b"));
        Progress p = fresh();
        p.record(pool.get(0), 0, NOW, 1000);
        assertEquals(ids(pool), ids(PracticeSet.build(pool, p, PracticeSet.ALL, PracticeSet.Mode.GIVEN, 1, NOW)));
    }

    @Test
    public void sizesFollowTheTopicBoard() {
        assertEquals(10, PracticeSet.QUICK_SIZE);
        assertEquals(20, PracticeSet.TIMED_SIZE);
        assertEquals(72, PracticeSet.TIMED_SECONDS_PER_QUESTION);
    }

    static Question topicQ(String id, String topic) {
        return new Question(id, "notes_practice", 0, 1, "sci", "विज्ञान", topic, Format.SINGLE, "?",
                Collections.<String>emptyList(), Collections.<List<String>>emptyList(),
                Arrays.asList("A", "B", "C", "D"), 0, "A", "", "", false);
    }
}
