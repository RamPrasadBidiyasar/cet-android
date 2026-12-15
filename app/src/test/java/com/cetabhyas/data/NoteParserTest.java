package com.cetabhyas.data;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class NoteParserTest {
    static final String MD = "# 6. संसद\n"
            + "\n"
            + "> **💡 मूल बात**\n"
            + "> अनुच्छेद 79: संसद = **राष्ट्रपति + दोनों सदन**।\n"
            + "> दूसरी पंक्ति\n"
            + "\n"
            + "![संसद की संरचना](img/sansad.png)\n"
            + "\n"
            + "## लोकसभा और राज्यसभा\n"
            + "\n"
            + "| | लोकसभा | राज्यसभा |\n"
            + "|---|---|---|\n"
            + "| सदस्य | **550** | 250 \\| 12 मनोनीत |\n"
            + "\n"
            + "- पहला बिंदु\n"
            + "  जारी पंक्ति\n"
            + "- दूसरा बिंदु\n"
            + "\n"
            + "1. एक\n"
            + "2. दो\n"
            + "\n"
            + "यह एक अनुच्छेद है\n"
            + "जो दो पंक्तियों में है।\n"
            + "\n"
            + "> **⚠️ CET दिसम्बर 2026** सीधा पाठ\n"
            + "\n"
            + "> **➕ अतिरिक्त**\n"
            + "> पाठ\n"
            + "\n"
            + "> साधारण टिप्पणी\n"
            + "\n"
            + "### उप-शीर्षक\n"
            + "\n"
            + "---\n"
            + "\n"
            + "### Key takeaways\n"
            + "- याद 1\n"
            + "- याद 2\n";

    @Test
    public void parsesEveryBlockKind() {
        List<NoteParser.Block> b = NoteParser.parse(MD);
        int i = 0;
        assertEquals(NoteParser.HEADING, b.get(i).kind);
        assertEquals(1, b.get(i).level);
        assertEquals("6. संसद", b.get(i++).text);

        assertEquals(NoteParser.CALLOUT, b.get(i).kind);
        assertEquals(NoteParser.IDEA, b.get(i).callout);
        assertEquals("मूल बात", b.get(i).title);
        assertEquals("अनुच्छेद 79: संसद = **राष्ट्रपति + दोनों सदन**।\nदूसरी पंक्ति", b.get(i++).text);

        assertEquals(NoteParser.IMAGE, b.get(i).kind);
        assertEquals("संसद की संरचना", b.get(i).text);
        assertEquals("img/sansad.png", b.get(i++).src);

        assertEquals(NoteParser.HEADING, b.get(i).kind);
        assertEquals(2, b.get(i++).level);

        assertEquals(NoteParser.TABLE, b.get(i).kind);
        assertEquals(2, b.get(i).rows.size());
        assertEquals(Arrays.asList("", "लोकसभा", "राज्यसभा"), b.get(i).rows.get(0));
        assertEquals(Arrays.asList("सदस्य", "**550**", "250 | 12 मनोनीत"), b.get(i++).rows.get(1));

        assertEquals(NoteParser.BULLETS, b.get(i).kind);
        assertEquals(Arrays.asList("पहला बिंदु जारी पंक्ति", "दूसरा बिंदु"), b.get(i++).items);

        assertEquals(NoteParser.NUMBERED, b.get(i).kind);
        assertEquals(Arrays.asList("एक", "दो"), b.get(i++).items);

        assertEquals(NoteParser.PARA, b.get(i).kind);
        assertEquals("यह एक अनुच्छेद है जो दो पंक्तियों में है।", b.get(i++).text);

        assertEquals(NoteParser.WARN, b.get(i).callout);
        assertEquals("CET दिसम्बर 2026", b.get(i).title);
        assertEquals("सीधा पाठ", b.get(i++).text);

        assertEquals(NoteParser.BEYOND, b.get(i).callout);
        assertEquals("अतिरिक्त", b.get(i++).title);

        assertEquals(NoteParser.NOTE, b.get(i).callout);
        assertEquals("", b.get(i).title);
        assertEquals("साधारण टिप्पणी", b.get(i++).text);

        assertEquals(NoteParser.HEADING, b.get(i).kind);
        assertEquals(3, b.get(i++).level);

        assertEquals(NoteParser.TAKEAWAYS, b.get(i).kind);
        assertEquals("Key takeaways", b.get(i).title);
        assertEquals(Arrays.asList("याद 1", "याद 2"), b.get(i++).items);
        assertEquals(i, b.size());
    }

    @Test
    public void listInsideCalloutBecomesBullets() {
        List<NoteParser.Block> b = NoteParser.parse("> **⚠️ दंड**\n> - पहला\n> * दूसरा\n");
        assertEquals("• पहला\n• दूसरा", b.get(0).text);
    }

    @Test
    public void inlineBoldAndCode() {
        NoteParser.Inline s = NoteParser.inline("संसद = **राष्ट्रपति** और `$A$1` **दो**");
        assertEquals("संसद = राष्ट्रपति और $A$1 दो", s.text);
        assertArrayEquals(new int[]{7, 17, 26, 28}, s.bold);
        assertArrayEquals(new int[]{21, 25}, s.code);
        NoteParser.Inline open = NoteParser.inline("खुला **बोल्ड");
        assertEquals("खुला **बोल्ड", open.text);
        assertEquals(0, open.bold.length);
    }

}
