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
import com.cetabhyas.sched.Sm2;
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
        p.pdfPage.put("05-Science.pdf", 42);
        p.goal = 80;
        p.remind = false;
        p.remindHour = 20;
        p.remindMin = 30;
        p.lastSubject = "sci";
        p.lastTopic = "भौतिकी";

        Progress d = ProgressCodec.decode(ProgressCodec.encode(p));
        assertEquals(2, d.attempts.size());
        assertEquals(1, d.attempts.get("x1").right);
        assertEquals(2, d.attempts.get("x2").last);
        assertEquals(p.revision.get("x2").due, d.revision.get("x2").due);
        assertEquals(2, d.days.get(TODAY).done);
        assertEquals(12, d.days.get(TODAY).xp);
        assertEquals(60, d.days.get(TODAY).secs);
        assertTrue(d.mocks.get(4).submitted);
        assertArrayEquals(m.answers, d.mocks.get(4).answers);
        assertEquals(Integer.valueOf(42), d.pdfPage.get("05-Science.pdf"));
        assertEquals(80, d.goal);
        assertFalse(d.remind);
        assertEquals(20, d.remindHour);
        assertEquals(30, d.remindMin);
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
        assertEquals(60, d.goal);
        assertTrue(d.remind);
        assertEquals(19, d.remindHour);
        assertTrue(d.attempts.isEmpty());
    }

    @Test
    public void recordWrongAddsRevision() {
        Progress p = fresh();
        p.record(q("x1", 0), 3, NOW, 1000);
        assertTrue(p.revision.containsKey("x1"));
        assertEquals(NOW + Sm2.AGAIN_DELAY, p.revision.get("x1").due);
        p.record(q("x2", 0), 0, NOW, 1000);
        assertFalse(p.revision.containsKey("x2"));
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
        assertEquals(Collections.singletonList("x1"), p.dueRevision(NOW + Sm2.AGAIN_DELAY));
        p.rate("x1", Rating.GOOD, NOW + Sm2.AGAIN_DELAY);
        assertTrue(p.dueRevision(NOW + Sm2.AGAIN_DELAY + 60_000).isEmpty());
        assertEquals(2, p.today(NOW).done);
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

    @Test
    public void tabsInTextDoNotBreakTheFile() {
        Progress p = fresh();
        p.lastTopic = "a\tb\nc";
        assertEquals("a b c", ProgressCodec.decode(ProgressCodec.encode(p)).lastTopic);
    }
}
