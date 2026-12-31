package com.cetabhyas.exam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.cetabhyas.data.Bank;
import com.cetabhyas.data.Format;
import com.cetabhyas.data.NotesIndex;
import com.cetabhyas.data.Question;
import com.cetabhyas.store.Progress;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class StudyGuideTest {
    private static final long NOW = 1_765_000_000_000L;

    static Question q(String id, String code, String topic) {
        return new Question(id, "notes_practice", 0, 0, code, code, topic, Format.SINGLE, "?",
                Collections.<String>emptyList(), Collections.<List<String>>emptyList(),
                Arrays.asList("A", "B", "C", "D"), 0, "A", "", "", false);
    }

    static Bank bank() {
        List<Question> qs = new ArrayList<>();
        for (int i = 0; i < 4; i++) qs.add(q("rh-a" + i, "raj_his", "दुर्ग"));
        for (int i = 0; i < 4; i++) qs.add(q("rh-b" + i, "raj_his", "मेले"));
        for (int i = 0; i < 4; i++) qs.add(q("ip-" + i, "ind_pol", "संसद"));
        for (int i = 0; i < 4; i++) qs.add(q("ip-f" + i, "ind_pol", "अधिकार"));
        for (int i = 0; i < 4; i++) qs.add(q("m-" + i, "math", "प्रतिशत"));
        return new Bank(qs);
    }

    static NotesIndex notes() throws Exception {
        return NotesIndex.parse(new StringReader(
                "ind_pol\tind_pol/01\t1\tशुरुआत\tnotes\tसंसद\t\n"
                        + "ind_pol\tind_pol/02\t2\tअधिकार\tnotes\tअधिकार\t\n"
                        + "ind_pol\tind_pol/03\t3\tPYQ\tpyq\t*PYQ\t\n"
                        + "ind_pol\tind_pol/quick\t0\tत्वरित पुनरावृत्ति\tquick\t\t\n"));
    }

    static void answer(Progress p, Bank b, String id, boolean right) {
        for (Question q : b.all()) if (q.id.equals(id)) p.record(q, right ? 0 : 1, NOW, 30_000);
    }

    @Test
    public void subjectStateCountsQuestionsAndChaptersRead() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        answer(p, b, "ip-0", true);
        answer(p, b, "ip-1", false);
        p.noteRead.put("ind_pol/01", 95);
        p.noteRead.put("ind_pol/02", 40);
        StudyGuide.SubjectState s = StudyGuide.state(b, p, notes(), "ind_pol");
        assertEquals(8, s.mcqs);
        assertEquals(2, s.seen);
        assertEquals(1, s.right);
        assertEquals(2, s.tries);
        assertEquals(2, s.chapters);
        assertEquals(1, s.chaptersRead);
        assertEquals(25, s.seenPercent());
        assertEquals(8, s.share);
    }

    @Test
    public void subjectsAreListedByExamShare() throws Exception {
        List<StudyGuide.SubjectState> all = StudyGuide.subjects(bank(), new Progress(), notes());
        assertEquals("raj_his", all.get(0).code);
        assertEquals("math", all.get(1).code);
        assertEquals("ind_pol", all.get(2).code);
        assertEquals(3, all.size());
    }

    @Test
    public void firstStepIsTheBiggestExamShareWithTheLeastDone() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        StudyGuide.Step s = StudyGuide.next(b, p, notes(), 3).get(0);
        assertEquals("raj_his", s.subject);
        assertNull(s.chapter);
        assertEquals(Arrays.asList("दुर्ग"), s.topics);
        assertEquals(4, s.questions);
        for (Question q : b.bySubject("raj_his")) answer(p, b, q.id, true);
        assertEquals("math", StudyGuide.next(b, p, notes(), 3).get(0).subject);
    }

    @Test
    public void unreadChapterComesBeforePractice() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        p.noteRead.put("ind_pol/01", 100);
        for (Question q : b.byTopic("ind_pol", "संसद")) answer(p, b, q.id, true);
        StudyGuide.Step s = step(StudyGuide.next(b, p, notes(), 3), "ind_pol");
        assertEquals("ind_pol/02", s.chapter.key);
        assertEquals(4, s.questions);
        p.noteRead.put("ind_pol/02", 92);
        s = step(StudyGuide.next(b, p, notes(), 3), "ind_pol");
        assertFalse(s.isReading());
        assertEquals(Arrays.asList("अधिकार"), s.topics);
    }

    @Test
    public void startedTopicStaysTheSuggestionUntilItsQuestionsAreDone() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        answer(p, b, "rh-b0", true);
        assertEquals(Arrays.asList("मेले"), StudyGuide.next(b, p, notes(), 1).get(0).topics);
        answer(p, b, "rh-b1", false);
        answer(p, b, "rh-b2", true);
        assertEquals(Arrays.asList("मेले"), StudyGuide.next(b, p, notes(), 1).get(0).topics);
        answer(p, b, "rh-b3", true);
        assertEquals(Arrays.asList("दुर्ग"), step(StudyGuide.next(b, p, notes(), 3), "raj_his").topics);
    }

    @Test
    public void theTopicBeingPractisedWinsOverOtherStartedTopics() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        answer(p, b, "rh-a0", true);
        answer(p, b, "rh-a1", true);
        answer(p, b, "rh-b0", true);
        assertEquals(Arrays.asList("दुर्ग"), StudyGuide.next(b, p, notes(), 1).get(0).topics);
        p.lastSubject = "raj_his";
        p.lastTopic = "मेले";
        assertEquals(Arrays.asList("मेले"), StudyGuide.next(b, p, notes(), 1).get(0).topics);
    }

    @Test
    public void resumeOffersTheLastThingOpened() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        assertNull(StudyGuide.resume(b, p, notes(), Collections.<StudyGuide.Step>emptyList()));
        p.lastSubject = "math";
        p.lastTopic = "प्रतिशत";
        p.lastNote = "ind_pol/02";
        p.noteRead.put("ind_pol/02", 40);
        StudyGuide.Resume r = StudyGuide.resume(b, p, notes(), Collections.<StudyGuide.Step>emptyList());
        assertNull(r.chapter);
        assertEquals("math", r.subject);
        assertEquals("प्रतिशत", r.topic);
        assertEquals(4, r.left);
        p.lastWasNote = true;
        r = StudyGuide.resume(b, p, notes(), Collections.<StudyGuide.Step>emptyList());
        assertEquals("ind_pol/02", r.chapter.key);
        assertEquals(40, r.left);
    }

    @Test
    public void resumeSkipsWhatIsAlreadySuggestedOrFinished() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        p.lastSubject = "raj_his";
        p.lastTopic = "दुर्ग";
        answer(p, b, "rh-a0", true);
        List<StudyGuide.Step> shown = StudyGuide.next(b, p, notes(), 3);
        assertEquals(Arrays.asList("दुर्ग"), shown.get(0).topics);
        assertNull(StudyGuide.resume(b, p, notes(), shown));
        p.lastNote = "ind_pol/01";
        p.noteRead.put("ind_pol/01", 95);
        assertNull(StudyGuide.resume(b, p, notes(), shown));
        p.lastSubject = "math";
        p.lastTopic = "प्रतिशत";
        for (Question q : b.bySubject("math")) answer(p, b, q.id, true);
        assertNull(StudyGuide.resume(b, p, notes(), Collections.<StudyGuide.Step>emptyList()));
    }

    @Test
    public void fullyDoneButWeakSubjectStaysOnTheListAndStrongOneLeavesIt() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        for (int k = 0; k < 3; k++) for (Question q : b.bySubject("math")) answer(p, b, q.id, false);
        for (Question q : b.bySubject("raj_his")) if (q.topic.equals("दुर्ग")) answer(p, b, q.id, true);
        // raj_his 18 × ½ unseen = 9, ind_pol 8 × 1 = 8, math: all seen but 0% right, 10 × .6 = 6
        List<StudyGuide.Step> steps = StudyGuide.next(b, p, notes(), 3);
        assertEquals("raj_his", steps.get(0).subject);
        assertEquals("ind_pol", steps.get(1).subject);
        assertEquals("math", steps.get(2).subject);
        for (Question q : b.bySubject("math")) for (int k = 0; k < 30; k++) answer(p, b, q.id, true);
        for (StudyGuide.Step s : StudyGuide.next(b, p, notes(), 3)) assertEquals(false, s.subject.equals("math"));
    }

    @Test
    public void onlyOneStepPerSubjectAndAtMostN() throws Exception {
        List<StudyGuide.Step> steps = StudyGuide.next(bank(), new Progress(), notes(), 2);
        assertEquals(2, steps.size());
        assertEquals("raj_his", steps.get(0).subject);
        assertEquals("math", steps.get(1).subject);
    }

    @Test
    public void introChapterWithoutQuestionsIsNotSuggested() throws Exception {
        NotesIndex n = NotesIndex.parse(new StringReader(
                "ind_pol\tind_pol/01\t1\tशुरुआत\tnotes\t\t\n"
                        + "ind_pol\tind_pol/02\t2\tअधिकार\tnotes\tअधिकार\t\n"));
        assertEquals("ind_pol/02", step(StudyGuide.next(bank(), new Progress(), n, 3), "ind_pol").chapter.key);
    }

    private static void open(Progress p, String key, int percentRead) {
        p.noteRead.put(key, percentRead);
        p.lastNote = key;
        p.lastWasNote = true;
    }

    private static void practise(Progress p, String subject, String topic) {
        p.lastSubject = subject;
        p.lastTopic = topic;
        p.lastWasNote = false;
    }

    @Test
    public void goesOnWithTheUnfinishedChapterEvenAfterOtherPractice() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        open(p, "ind_pol/02", 40);
        StudyGuide.Step s = StudyGuide.next(b, p, notes(), 3).get(0);
        assertEquals("ind_pol/02", s.chapter.key);
        assertTrue(s.isReading());
        assertTrue(s.isCurrent);
        assertEquals(40, s.percentRead);
        practise(p, "ind_pol", "संसद");
        assertEquals("ind_pol/02", StudyGuide.next(b, p, notes(), 3).get(0).chapter.key);
    }

    @Test
    public void aReadChapterIsPractisedThenTheNextOneFollows() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        open(p, "ind_pol/01", 90);
        answer(p, b, "ip-0", true);
        StudyGuide.Step s = StudyGuide.next(b, p, notes(), 3).get(0);
        assertEquals(Arrays.asList("संसद"), s.topics);
        assertEquals(1, s.answered);
        assertEquals(4, s.questions);
        for (int i = 1; i < 4; i++) answer(p, b, "ip-" + i, false);
        practise(p, "ind_pol", "संसद");
        s = StudyGuide.next(b, p, notes(), 3).get(0);
        assertEquals("ind_pol/02", s.chapter.key);
        assertTrue(s.isReading());
    }

    @Test
    public void afterTheLastChapterItGoesBackToTheOnesLeftOut() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        open(p, "ind_pol/02", 100);
        for (int i = 0; i < 4; i++) answer(p, b, "ip-f" + i, true);
        assertEquals("ind_pol/01", StudyGuide.next(b, p, notes(), 3).get(0).chapter.key);
        open(p, "ind_pol/quick", 20);
        assertEquals("ind_pol/01", StudyGuide.next(b, p, notes(), 3).get(0).chapter.key);
    }

    @Test
    public void aFinishedSubjectGivesWayToTheNextOne() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        p.noteRead.put("ind_pol/01", 100);
        open(p, "ind_pol/02", 100);
        for (Question q : b.bySubject("ind_pol")) answer(p, b, q.id, true);
        StudyGuide.Step s = StudyGuide.next(b, p, notes(), 3).get(0);
        assertEquals("raj_his", s.subject);
        assertFalse(s.isCurrent);
    }

    @Test
    public void aTopicOfTwoChaptersIsPractisedAfterTheSecond() throws Exception {
        NotesIndex n = NotesIndex.parse(new StringReader(
                "ind_pol\tind_pol/01\t1\tसंसद 1\tnotes\tसंसद\t\n"
                        + "ind_pol\tind_pol/02\t2\tसंसद 2\tnotes\tसंसद\t\n"));
        Progress p = new Progress();
        open(p, "ind_pol/01", 100);
        assertEquals("ind_pol/02", StudyGuide.next(bank(), p, n, 3).get(0).chapter.key);
        open(p, "ind_pol/02", 100);
        assertEquals(Arrays.asList("संसद"), StudyGuide.next(bank(), p, n, 3).get(0).topics);
    }

    @Test
    public void aSubjectWithoutChaptersGoesOnTopicByTopic() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        open(p, "ind_pol/02", 40);
        practise(p, "math", "प्रतिशत");
        List<StudyGuide.Step> steps = StudyGuide.next(b, p, notes(), 3);
        assertEquals(Arrays.asList("प्रतिशत"), steps.get(0).topics);
        assertTrue(steps.get(0).isCurrent);
        practise(p, "raj_his", "दुर्ग");
        for (int i = 0; i < 4; i++) answer(p, b, "rh-a" + i, true);
        assertEquals(Arrays.asList("मेले"), StudyGuide.next(b, p, notes(), 3).get(0).topics);
        for (int i = 0; i < 4; i++) answer(p, b, "rh-b" + i, true);
        assertEquals("ind_pol/02", StudyGuide.next(b, p, notes(), 3).get(0).chapter.key);
    }

    @Test
    public void theUnfinishedChapterStaysOnOfferWhileAnotherSubjectIsPractised() throws Exception {
        Bank b = bank();
        Progress p = new Progress();
        open(p, "ind_pol/02", 40);
        practise(p, "raj_his", "दुर्ग");
        List<StudyGuide.Step> first = StudyGuide.next(b, p, notes(), 1);
        assertEquals("ind_pol/02", StudyGuide.resume(b, p, notes(), first).chapter.key);
        practise(p, "raj_his", "");
        assertEquals("ind_pol/02", StudyGuide.resume(b, p, notes(), first).chapter.key);
    }

    private static StudyGuide.Step step(List<StudyGuide.Step> steps, String code) {
        for (StudyGuide.Step s : steps) if (s.subject.equals(code)) return s;
        throw new AssertionError("no step for " + code);
    }
}
