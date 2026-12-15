package com.cetabhyas.exam;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.cetabhyas.data.Bank;
import com.cetabhyas.data.Format;
import com.cetabhyas.data.Question;
import com.cetabhyas.store.Progress;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class WeakestTest {
    static Question q(String id, String subject, String topic, Format f) {
        boolean sa = f == Format.SHORT_ANSWER;
        return new Question(id, "notes_practice", 0, 0, subject, subject, topic, f, "?",
                Collections.<String>emptyList(), Collections.<List<String>>emptyList(),
                sa ? Collections.<String>emptyList() : Arrays.asList("A", "B", "C", "D"), sa ? -1 : 0, "A", "", "", false);
    }

    static Question q(String id, String subject, String topic) {
        return q(id, subject, topic, Format.SINGLE);
    }

    @Test
    public void picksLowestAccuracyWithEnoughAttempts() {
        List<Question> all = new ArrayList<>();
        for (int i = 0; i < 10; i++) all.add(q("a" + i, "ind_geo", "नदियाँ"));
        for (int i = 0; i < 10; i++) all.add(q("b" + i, "sci", "भौतिकी"));
        for (int i = 0; i < 10; i++) all.add(q("c" + i, "math", "प्रतिशत"));
        Bank bank = new Bank(all);
        Progress p = new Progress();
        for (int i = 0; i < 6; i++) p.record(all.get(i), i < 2 ? 0 : 1, 0, 0);
        for (int i = 10; i < 16; i++) p.record(all.get(i), i < 15 ? 0 : 1, 0, 0);
        p.record(all.get(20), 1, 0, 0);
        assertArrayEquals(new String[]{"ind_geo", "नदियाँ", "33%", "10"}, Weakest.topic(bank, p, 5));
    }

    @Test
    public void nullWhenNoData() {
        Bank bank = new Bank(Arrays.asList(q("a", "sci", "x")));
        assertNull(Weakest.topic(bank, new Progress(), 5));
    }

    @Test
    public void coverageCountsAttemptedMcqs() {
        Bank bank = new Bank(Arrays.asList(q("a", "sci", "x"), q("b", "sci", "x"), q("c", "sci", "x"), q("d", "sci", "x"),
                q("s", "sci", "x", Format.SHORT_ANSWER)));
        Progress p = new Progress();
        assertEquals(0, Weakest.coverage(bank, p));
        p.record(bank.byId("a"), 1, 0, 0);
        assertEquals(25, Weakest.coverage(bank, p));
    }
}
