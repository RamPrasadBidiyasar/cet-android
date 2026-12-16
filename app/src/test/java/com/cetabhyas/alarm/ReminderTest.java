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
        int[] one = {19 * 60};
        assertEquals(at(19, 0), Reminder.nextTrigger(one, at(8, 30), IST));
        assertEquals(at(19, 0) + 86_400_000L, Reminder.nextTrigger(one, at(19, 0), IST));
    }

    @Test
    public void nextTriggerIsTheNextOfSeveralTimesInTheDay() {
        int[] four = {9 * 60, 13 * 60, 16 * 60, 19 * 60};
        assertEquals(at(9, 0), Reminder.nextTrigger(four, at(7, 0), IST));
        assertEquals(at(13, 0), Reminder.nextTrigger(four, at(9, 0), IST));
        assertEquals(at(16, 0), Reminder.nextTrigger(four, at(15, 59), IST));
        assertEquals(at(9, 0) + 86_400_000L, Reminder.nextTrigger(four, at(19, 0), IST));
    }

    @Test
    public void theLastReminderOfTheDaySaysSo() {
        int[] four = {9 * 60, 13 * 60, 16 * 60, 19 * 60};
        assertEquals("10 मिनट का अभ्यास स्ट्रीक बचाए रखेगा।", Reminder.subtext(four, at(13, 0), IST));
        assertEquals("आज की आख़िरी याद — स्ट्रीक बचाने के लिए अभी 10 मिनट दें।", Reminder.subtext(four, at(19, 0), IST));
        assertEquals("आज की आख़िरी याद — स्ट्रीक बचाने के लिए अभी 10 मिनट दें।", Reminder.subtext(four, at(19, 2), IST));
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

    @Test
    public void timeLabelsReadAsTheTimeOfDay() {
        assertEquals("सुबह 9:00", Reminder.label(9 * 60));
        assertEquals("दोपहर 1:30", Reminder.label(13 * 60 + 30));
        assertEquals("शाम 7:00", Reminder.label(19 * 60));
        assertEquals("रात 9:15", Reminder.label(21 * 60 + 15));
        assertEquals("रात 12:00", Reminder.label(0));
    }
}
