package com.cetabhyas.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.StringReader;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class NotesIndexTest {
    static final String TSV = "ind_pol\tind_pol/01\t1\tशुरुआत\tnotes\t\tपाठ्यक्रम\n"
            + "ind_pol\tind_pol/02\t2\tसंविधान निर्माण\tnotes\tसंविधान निर्माण एवं प्रस्तावना\tसभा, स्रोत\n"
            + "ind_pol\tind_pol/11\t11\tपिछले वर्ष के प्रश्न\tpyq\t*PYQ\t\n"
            + "ind_pol\tind_pol/12\t12\tनए प्रारूप के मॉक प्रश्न\tnew_format\t\t\n"
            + "ind_pol\tind_pol/quick\t0\tत्वरित पुनरावृत्ति\tquick\t\tतथ्य\n"
            + "sci\tsci/04\t4\tभौतिक\tnotes\tभौतिक विज्ञान;रसायन विज्ञान\t\n"
            + "bad line\n";

    static NotesIndex index() throws Exception {
        return NotesIndex.parse(new StringReader(TSV));
    }

    @Test
    public void parsesAndGroups() throws Exception {
        NotesIndex n = index();
        assertEquals(Arrays.asList("ind_pol", "sci"), n.subjects());
        List<NotesIndex.Chapter> pol = n.chapters("ind_pol");
        assertEquals(5, pol.size());
        NotesIndex.Chapter c = pol.get(1);
        assertEquals("ind_pol/02", c.key);
        assertEquals(2, c.no);
        assertEquals("संविधान निर्माण", c.title);
        assertEquals("सभा, स्रोत", c.description);
        assertEquals(Arrays.asList("संविधान निर्माण एवं प्रस्तावना"), c.topics);
        assertTrue(c.isReading());
        assertTrue(pol.get(2).pyq);
        assertFalse(pol.get(2).isReading());
        assertEquals("new_format", pol.get(3).type);
        assertTrue(pol.get(4).isQuick());
        assertTrue(pol.get(4).isReading());
        assertEquals("notes/ind_pol/02.html", c.asset());
        assertEquals("notes/ind_pol/quick.html", pol.get(4).asset());
        assertEquals("notes_pyq", pol.get(2).bankSet());
        assertEquals("notes_new_format", pol.get(3).bankSet());
        assertNull(c.bankSet());
        assertEquals("ind_pol/quick", n.next(c).key);
        assertNull(n.next(pol.get(4)));
        assertEquals(Arrays.asList("भौतिक विज्ञान", "रसायन विज्ञान"), n.chapters("sci").get(0).topics);
        assertTrue(n.chapters("raj_his").isEmpty());
        assertEquals("ind_pol/02", n.byKey("ind_pol/02").key);
        assertNull(n.byKey("nope/01"));
    }

    @Test
    public void chapterForTopicMatchesEitherNormalForm() throws Exception {
        NotesIndex n = index();
        assertEquals("sci/04", n.chapterFor("sci", "रसायन विज्ञान").key);
        String nfd = java.text.Normalizer.normalize("संविधान निर्माण एवं प्रस्तावना", java.text.Normalizer.Form.NFD);
        assertEquals("ind_pol/02", n.chapterFor("ind_pol", nfd).key);
        assertNull(n.chapterFor("ind_pol", "संसद"));
    }

    @Test
    public void readingStateFromPercentRead() {
        assertEquals(NotesIndex.TODO, NotesIndex.state(null));
        assertEquals(NotesIndex.TODO, NotesIndex.state(0));
        assertEquals(NotesIndex.MID, NotesIndex.state(1));
        assertEquals(NotesIndex.MID, NotesIndex.state(89));
        assertEquals(NotesIndex.DONE, NotesIndex.state(90));
    }
}
