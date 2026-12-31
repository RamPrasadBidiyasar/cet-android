package com.cetabhyas.store;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.cetabhyas.data.Format;
import com.cetabhyas.data.Question;
import com.cetabhyas.exam.MockSession;
import com.cetabhyas.sched.Rating;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class ProgressCodecTest {
    static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    static final long NOW = LocalDate.of(2026, 12, 15).atTime(10, 0).atZone(IST).toInstant().toEpochMilli();
    static final long TODAY = LocalDate.of(2026, 12, 15).toEpochDay();
    static final long DAY = 86_400_000L;

    static Question q(String id, int answer) {
        return new Question(id, "notes_practice", 0, 0, "sci", "विज्ञान", "भौतिकी", Format.SINGLE, "?",
                Collections.<String>emptyList(), Collections.<List<String>>emptyList(),
                Arrays.asList("A", "B", "C", "D"), answer, "A", "", "", false);
    }

    static Progress fresh() {
        Progress p = new Progress();
        p.zone = IST;
        return p;
    }

    @Test
    public void roundTrip() {
        Progress p = fresh();
        p.record(q("x1", 0), 0, NOW, 30_000);
        p.record(q("x2", 0), 2, NOW, 30_000);
        MockSession m = new MockSession(4, 150, MockSession.MODE_OMR);
        m.answers[3] = 1;
        m.submitted = true;
        p.mocks.put(4, m);
        p.noteRead.put("ind_pol/06", 42);
        p.lastNote = "ind_pol/06";
        p.lastNoteAt = 0.37f;
        p.lastWasNote = true;
        p.theme = "dark";
        p.colours = "teal";
        p.themeAsked = true;
        p.noteSize = 2;
        p.goal = 80;
        p.remind = false;
        p.remindAt = new int[] {8 * 60, 20 * 60 + 30};
        p.lastSubject = "sci";
        p.lastTopic = "भौतिकी";
        p.rate("f1", Rating.GOOD, NOW);
        p.mockMode = "app";

        Progress d = ProgressCodec.decode(ProgressCodec.encode(p));
        assertEquals(2, d.attempts.size());
        assertEquals(1, d.attempts.get("x1").right);
        assertEquals(2, d.attempts.get("x2").last);
        assertEquals(p.revision.get("x2").dueDay, d.revision.get("x2").dueDay);
        assertEquals(3, d.days.get(TODAY).done);
        assertEquals(1, d.days.get(TODAY).newCards);
        assertEquals("app", d.mockMode);
        assertEquals(12, d.days.get(TODAY).xp);
        assertEquals(60, d.days.get(TODAY).secs);
        assertTrue(d.mocks.get(4).submitted);
        assertArrayEquals(m.answers, d.mocks.get(4).answers);
        assertEquals(Integer.valueOf(42), d.noteRead.get("ind_pol/06"));
        assertEquals("ind_pol/06", d.lastNote);
        assertEquals(0.37f, d.lastNoteAt, 0.0001f);
        assertEquals(true, d.lastWasNote);
        assertEquals("dark", d.theme);
        assertEquals("teal", d.colours);
        assertTrue(d.themeAsked);
        assertEquals(2, d.noteSize);
        assertEquals(80, d.goal);
        assertFalse(d.remind);
        assertArrayEquals(new int[] {8 * 60, 20 * 60 + 30}, d.remindAt);
        assertEquals("sci", d.lastSubject);
        assertEquals("भौतिकी", d.lastTopic);
    }

    @Test
    public void brokenLineSkipped() {
        Progress p = fresh();
        p.record(q("x1", 0), 0, NOW, 1000);
        String text = "garbage line\na\tbad\tnot,numbers\n" + ProgressCodec.encode(p) + "\nd\t5\t1,2\n";
        Progress d = ProgressCodec.decode(text);
        assertEquals(1, d.attempts.size());
        assertNotNull(d.days.get(TODAY));
        assertEquals(1, d.days.size());
    }

    @Test
    public void emptyTextGivesDefaults() {
        Progress d = ProgressCodec.decode("");
        assertEquals(90, d.goal);
        assertTrue(d.remind);
        assertArrayEquals(new int[] {10 * 60 + 30, 13 * 60, 16 * 60, 19 * 60 + 30}, d.remindAt);
        assertEquals("system", d.theme);
        assertFalse(d.themeAsked);
        assertTrue(d.attempts.isEmpty());
        assertEquals("indigo", d.colours);
    }

    @Test
    public void recordWrongAddsRevision() {
        Progress p = fresh();
        p.record(q("x1", 0), 3, NOW, 1000);
        assertTrue(p.revision.containsKey("x1"));
        assertEquals(TODAY + 1, p.revision.get("x1").dueDay);
        p.record(q("x2", 0), 0, NOW, 1000);
        assertFalse(p.revision.containsKey("x2"));
    }

    @Test
    public void rightAnswerClimbsTheLadder() {
        Progress p = fresh();
        p.record(q("x1", 0), 3, NOW, 1000);
        p.record(q("x1", 0), 0, NOW + DAY, 1000);
        assertEquals(TODAY + 1 + 3, p.revision.get("x1").dueDay);
    }

    @Test
    public void xp() {
        Progress p = fresh();
        p.record(q("x1", 0), 0, NOW, 1000);
        p.record(q("x2", 0), 1, NOW, 1000);
        assertEquals(12, p.today(NOW).xp);
        assertEquals(12, p.totalXp());
    }

    @Test
    public void dueRevisionAndRate() {
        Progress p = fresh();
        p.record(q("x1", 0), 3, NOW, 1000);
        assertTrue(p.dueRevision(NOW).isEmpty());
        assertEquals(Collections.singletonList("x1"), p.dueRevision(NOW + DAY));
        p.rate("x1", Rating.GOOD, NOW + DAY);
        assertTrue(p.dueRevision(NOW + 2 * DAY).isEmpty());
        assertEquals(1, p.dayAt(TODAY + 1).done);
    }

    @Test
    public void streakCountsOnlyGoalDays() {
        Progress p = fresh();
        p.goal = 30;
        p.dayAt(TODAY - 2).done = 30;
        p.dayAt(TODAY - 1).done = 45;
        p.dayAt(TODAY).done = 10;
        assertEquals(2, p.streak(TODAY));
        p.dayAt(TODAY - 2).done = 29;
        assertEquals(1, p.streak(TODAY));
    }

    /** The automatic goal rises as the exam nears or when questions are added; days already done stay done. */
    @Test
    public void aHigherGoalTodayKeepsEarlierStreakDays() {
        Progress p = fresh();
        p.goal = 30;
        for (int k = 0; k < 30; k++) p.rate("a" + k, Rating.GOOD, NOW - 2 * DAY);
        for (int k = 0; k < 30; k++) p.rate("b" + k, Rating.GOOD, NOW - DAY);
        assertEquals(2, p.streak(TODAY));
        p = ProgressCodec.decode(ProgressCodec.encode(p));
        p.zone = fresh().zone;
        p.goal = 50;
        assertEquals(2, p.streak(TODAY));
        assertEquals(3, p.streakIfTodayMet(TODAY));
        assertEquals(2, com.cetabhyas.exam.ProgressStats.longestStreak(p));
        p.dayAt(TODAY).done = 49;
        assertEquals(2, p.streak(TODAY));
        p.dayAt(TODAY).done = 50;
        assertEquals(3, p.streak(TODAY));
    }

    /** Days saved before each day kept its goal are judged by that day's automatic goal if it was lower. */
    @Test
    public void daysFromOlderVersionsUseThatDaysGoal() {
        long d = java.time.LocalDate.of(2026, 12, 19).toEpochDay();
        Progress p = ProgressCodec.decode("d\t" + d + "\t210,100,1000,600,0\ns\tgoal\t300\n");
        assertEquals(1, p.streak(d + 1));
        p = ProgressCodec.decode("d\t" + d + "\t120,100,1000,600,0\ns\tgoal\t300\n");
        assertEquals(0, p.streak(d + 1));
        p.goal = 120;
        assertEquals(1, p.streak(d + 1));
    }

    @Test
    public void tabsInTextDoNotBreakTheFile() {
        Progress p = fresh();
        p.lastTopic = "a\tb\nc";
        assertEquals("a b c", ProgressCodec.decode(ProgressCodec.encode(p)).lastTopic);
    }

    @Test
    public void answeredExcludesRevisionRatings() {
        Progress p = fresh();
        p.record(q("x1", 0), 0, NOW, 1000);
        p.record(q("x2", 0), 1, NOW, 1000);
        p.rate("f1", Rating.GOOD, NOW);
        assertEquals(3, p.today(NOW).done);
        assertEquals(2, p.today(NOW).answered());
    }

    @Test
    public void streakIfTodayMet() {
        Progress p = fresh();
        p.goal = 30;
        assertEquals(1, p.streakIfTodayMet(TODAY));
        p.dayAt(TODAY - 1).done = 30;
        p.dayAt(TODAY - 2).done = 30;
        assertEquals(3, p.streakIfTodayMet(TODAY));
        p.dayAt(TODAY - 1).done = 0;
        assertEquals(1, p.streakIfTodayMet(TODAY));
    }

    @Test
    public void recordMockCountsOnlyBubbledLetters() {
        Progress p = fresh();
        List<Question> qs = Arrays.asList(q("m1", 0), q("m2", 0), q("m3", 0), q("m4", 0));
        MockSession s = new MockSession(1, 4, MockSession.MODE_APP);
        s.answers[0] = 0;
        s.answers[1] = 2;
        s.answers[2] = com.cetabhyas.exam.Scoring.LEFT_E;
        s.secs[0] = 40;
        p.recordMock(qs, s, NOW);
        assertEquals(2, p.attempts.size());
        assertTrue(p.revision.containsKey("m2"));
        assertFalse(p.attempts.containsKey("m3"));
        assertEquals(2, p.today(NOW).answered());
        assertEquals(40, p.today(NOW).secs);
    }

    @Test
    public void reminderTimesAreSortedDeduplicatedClampedAndAtMostFour() {
        Progress d = ProgressCodec.decode("s\tremindAt\t1200,540,540,-5,2000,780,960\n");
        assertArrayEquals(new int[] {0, 540, 780, 960}, d.remindAt);
        Progress e = ProgressCodec.decode("s\tremindAt\t\n");
        assertArrayEquals(new int[] {10 * 60 + 30, 13 * 60, 16 * 60, 19 * 60 + 30}, e.remindAt);
    }

    @Test
    public void anOldSingleReminderTimeIsKeptAlongsideTheNewDaytimeOnes() {
        Progress d = ProgressCodec.decode("s\tremindHour\t20\ns\tremindMin\t30\n");
        assertArrayEquals(new int[] {10 * 60 + 30, 13 * 60, 16 * 60, 20 * 60 + 30}, d.remindAt);
        Progress e = ProgressCodec.decode("s\tremindHour\t25\ns\tremindMin\t-3\n");
        assertArrayEquals(new int[] {10 * 60 + 30, 13 * 60, 16 * 60, 23 * 60}, e.remindAt);
    }

    @Test
    public void finishedGuidesSurviveSaveAndLoad() {
        Progress p = fresh();
        p.guidesSeen.add("revision");
        p.guidesSeen.add("mocks");
        Progress d = ProgressCodec.decode(ProgressCodec.encode(p));
        assertEquals(Arrays.asList("revision", "mocks"), new java.util.ArrayList<>(d.guidesSeen));
    }

    @Test
    public void fileFromBeforeGuidesShowsEveryGuide() {
        Progress p = fresh();
        p.record(q("x1", 0), 3, NOW, 1000);
        StringBuilder older = new StringBuilder();
        for (String line : ProgressCodec.encode(p).split("\n")) if (!line.startsWith("s\tguidesSeen\t")) older.append(line).append('\n');
        Progress d = ProgressCodec.decode(older.toString());
        assertTrue(d.guidesSeen.isEmpty());
        assertTrue(d.revision.containsKey("x1"));
    }

    @Test
    public void migratesCaCivicPointersWithoutBreakingSavedMocksOrAttempts() throws Exception {
        String old = "v\t1\t1\n"
                + "a\tM01-091\t1,1,3,1000,1\n"
                + "a\tM01-097\t1,0,0,1000,0\n"
                + "p\tca/11\t95\n"
                + "s\tlastNote\tca/11\n"
                + "s\tlastSubject\tca\n"
                + "s\tlastTopic\tनागरिक कर्तव्य एवं नैतिक मूल्य\n"
                + "s\tmocksRev\t2\n";
        Progress d = ProgressCodec.decode(old);
        assertTrue(d.attempts.containsKey("M01-091"));
        assertTrue(d.attempts.containsKey("M01-097"));
        assertEquals(Integer.valueOf(95), d.noteRead.get("civic/01"));
        assertFalse(d.noteRead.containsKey("ca/11"));
        assertEquals("civic/01", d.lastNote);
        assertEquals("civic", d.lastSubject);

        Progress keepCa = ProgressCodec.decode("s\tlastSubject\tca\ns\tlastTopic\tराजस्थान समसामयिकी 2026\n");
        assertEquals("ca", keepCa.lastSubject);

        try (java.io.Reader r = new java.io.InputStreamReader(
                new java.io.FileInputStream("src/main/assets/bank.tsv"), java.nio.charset.StandardCharsets.UTF_8)) {
            com.cetabhyas.data.Bank bank = new com.cetabhyas.data.Bank(com.cetabhyas.data.BankParser.parse(r));
            List<Question> m1 = bank.mock(1);
            int[] ans = new int[m1.size()];
            for (int i = 0; i < m1.size(); i++) ans[i] = m1.get(i).answerIndex;
            com.cetabhyas.exam.Scoring.Result res = com.cetabhyas.exam.Scoring.score(m1, ans);
            assertEquals(150, res.right);
            assertEquals(8, res.perSubject.get("ca")[0]);
            assertEquals(4, res.perSubject.get("civic")[0]);
        }
    }
}
