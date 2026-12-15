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
    static final String TSV = "ind_pol\tpol.pdf\t1\tशुरुआत\t3\t\n"
            + "ind_pol\tpol.pdf\t2\tसंविधान निर्माण\t6\tसंविधान निर्माण एवं प्रस्तावना\n"
            + "ind_pol\tpol.pdf\t3\tपिछले वर्ष के प्रश्न\t12\t*PYQ\n"
            + "sci\tsci.pdf\t1\tभौतिक\t3\tभौतिक विज्ञान\n"
            + "sci\tpyq.pdf\t1\tPYQ: भौतिक\t4\tभौतिक विज्ञान;रसायन विज्ञान\n"
            + "bad line\n";

    static NotesIndex index() throws Exception {
        return NotesIndex.parse(new StringReader(TSV));
    }

    @Test
    public void parsesAndGroups() throws Exception {
        NotesIndex n = index();
        assertEquals(Arrays.asList("ind_pol", "sci"), n.subjects());
        List<NotesIndex.Chapter> pol = n.chapters("ind_pol");
        assertEquals(3, pol.size());
        assertEquals("संविधान निर्माण", pol.get(1).title);
        assertEquals(6, pol.get(1).page);
        assertEquals(2, pol.get(1).no);
        assertEquals("pol.pdf", pol.get(1).file);
        assertEquals(Arrays.asList("संविधान निर्माण एवं प्रस्तावना"), pol.get(1).topics);
        assertTrue(pol.get(0).topics.isEmpty());
        assertTrue(pol.get(2).pyq);
        assertFalse(pol.get(1).pyq);
        assertEquals(Arrays.asList("भौतिक विज्ञान", "रसायन विज्ञान"), n.chapters("sci").get(1).topics);
        assertEquals(Arrays.asList("sci.pdf", "pyq.pdf"), n.files("sci"));
        assertTrue(n.chapters("raj_his").isEmpty());
    }

    @Test
    public void chapterAtFindsTheChapterHoldingAPage() throws Exception {
        NotesIndex n = index();
        assertNull(n.chapterAt("pol.pdf", 2));
        assertEquals(1, n.chapterAt("pol.pdf", 3).no);
        assertEquals(2, n.chapterAt("pol.pdf", 11).no);
        assertEquals(3, n.chapterAt("pol.pdf", 40).no);
        assertNull(n.chapterAt("nope.pdf", 5));
    }

    @Test
    public void readingStateFromTheSavedPage() throws Exception {
        NotesIndex n = index();
        NotesIndex.Chapter c2 = n.chapters("ind_pol").get(1), last = n.chapters("ind_pol").get(2);
        assertEquals(NotesIndex.TODO, n.state(c2, null));
        assertEquals(NotesIndex.TODO, n.state(c2, 5));
        assertEquals(NotesIndex.MID, n.state(c2, 6));
        assertEquals(NotesIndex.MID, n.state(c2, 11));
        assertEquals(NotesIndex.DONE, n.state(c2, 12));
        assertEquals(NotesIndex.MID, n.state(last, 30));
        assertEquals(0.5f, n.fraction(c2, 9), 1e-6);
    }
}
