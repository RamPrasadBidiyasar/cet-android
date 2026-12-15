package com.cetabhyas.exam;

import static org.junit.Assert.assertEquals;

import com.cetabhyas.data.Format;
import com.cetabhyas.data.Question;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class QuickNotesTest {
    static Question q(String id, Format f, String exp) {
        boolean sa = f == Format.SHORT_ANSWER;
        return new Question(id, "notes_practice", 0, 0, "raj_his", "राजस्थान", "दुर्ग", f, "?",
                Collections.<String>emptyList(), Collections.<List<String>>emptyList(),
                sa ? Collections.<String>emptyList() : Arrays.asList("A", "B", "C", "D"), sa ? -1 : 0, "A", exp, "", false);
    }

    @Test
    public void dedupAndCap() {
        List<Question> qs = new ArrayList<>();
        qs.add(q("1", Format.SINGLE, "कुंभलगढ़ राजसमंद में है।"));
        qs.add(q("2", Format.SINGLE, "कुंभलगढ़ राजसमंद में है।"));
        qs.add(q("3", Format.SHORT_ANSWER, "लघु उत्तर"));
        qs.add(q("4", Format.SINGLE, "  "));
        for (int i = 0; i < 60; i++) qs.add(q("x" + i, Format.MATCH, "तथ्य " + i));
        List<String> notes = QuickNotes.forTopic(qs);
        assertEquals(40, notes.size());
        assertEquals("कुंभलगढ़ राजसमंद में है।", notes.get(0));
        assertEquals("तथ्य 0", notes.get(1));
    }
}
