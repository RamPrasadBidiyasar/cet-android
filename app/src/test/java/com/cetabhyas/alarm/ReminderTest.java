package com.cetabhyas.alarm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.cetabhyas.store.Progress;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.Test;

public class ReminderTest {
    static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    static long at(int h, int m) {
        return LocalDateTime.of(2026, 12, 15, h, m).atZone(IST).toInstant().toEpochMilli();
    }

    @Test
    public void nextTriggerIsTodayWhenAheadElseTomorrow() {
        assertEquals(at(19, 0), Reminder.nextTrigger(19, 0, at(8, 30), IST));
        assertEquals(at(19, 0) + 86_400_000L, Reminder.nextTrigger(19, 0, at(19, 0), IST));
    }

    @Test
    public void messageCountsWhatIsLeftAndStaysQuietOnceMet() {
        Progress p = new Progress();
        p.zone = IST;
        p.goal = 60;
        p.today(at(19, 0)).done = 25;
        assertEquals("आज के 35 प्रश्न बाकी हैं", Reminder.message(p, at(19, 0)));
        p.today(at(19, 0)).done = 60;
        assertNull(Reminder.message(p, at(19, 0)));
    }

    @Test
    public void warnsOnlyWhenOnButBlockedByThePhone() {
        assertEquals("फ़ोन की सेटिंग में इस ऐप की सूचनाएँ बंद हैं। चालू करने के लिए यहाँ टैप करें।", Reminder.blockedNote(true, false));
        assertNull(Reminder.blockedNote(true, true));
        assertNull(Reminder.blockedNote(false, false));
    }
}
