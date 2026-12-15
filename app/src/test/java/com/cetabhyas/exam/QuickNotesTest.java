package com.cetabhyas.exam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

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

    @Test
    public void pageStylesEachTopicLikeTheChapterNotes() {
        List<QuickNotes.Section> sections = Arrays.asList(
                new QuickNotes.Section("दुर्ग", Arrays.asList("कुंभलगढ़ <राजसमंद> में है।", "A & B"), 12),
                new QuickNotes.Section("मेले", Arrays.asList("पुष्कर मेला अजमेर में।"), 7));
        String html = QuickNotes.page("राजस्थान", "इतिहास", "परिचय", sections);
        assertTrue(html, html.startsWith("<section class=\"chapter\"><div class=\"chap-head\">"));
        assertTrue(html.contains("<h1>इतिहास</h1>"));
        assertTrue(html.contains("<blockquote class=\"idea\">"));
        assertTrue(html.contains("<h2>दुर्ग</h2>"));
        assertTrue(html.contains("<li>कुंभलगढ़ &lt;राजसमंद&gt; में है।</li>"));
        assertTrue(html.contains("<li>A &amp; B</li>"));
        assertFalse(html.contains("<राजसमंद>"));
        assertTrue(html.contains("href=\"cet://practice/0\""));
        assertTrue(html.contains("href=\"cet://practice/1\""));
        assertTrue(html.contains("इस टॉपिक के 12 प्रश्न हल करें"));
        assertTrue(html.endsWith("</section>"));
    }

    @Test
    public void pageSkipsTopicsWithoutFacts() {
        String html = QuickNotes.page("k", "t", "i", Arrays.asList(
                new QuickNotes.Section("खाली", Collections.<String>emptyList(), 3),
                new QuickNotes.Section("भरा", Arrays.asList("तथ्य"), 3)));
        assertFalse(html.contains("खाली"));
        assertTrue(html.contains("href=\"cet://practice/1\""));
    }

    @Test
    public void verdictsOnStatementsAreTrimmedSoFactsStandAlone() {
        assertEquals("पथिक बिजौलिया किसान आंदोलन के प्रमुख नेता भी थे।", QuickNotes.clean("दोनों कथन सही हैं; पथिक बिजौलिया किसान आंदोलन के प्रमुख नेता भी थे।"));
        assertEquals("थार मरुस्थल अरावली के पश्चिम में है।", QuickNotes.clean("थार मरुस्थल अरावली के पश्चिम में है; कथन III ग़लत है।"));
        assertEquals("राजस्थान में केवल विधानसभा (200 सदस्य) है, विधान परिषद नहीं।",
                QuickNotes.clean("राजस्थान में केवल विधानसभा (200 सदस्य) है, विधान परिषद नहीं; इसलिए कथन II ग़लत है।"));
        assertEquals("लूणी का पानी बालोतरा के बाद खारा हो जाता है।", QuickNotes.clean("लूणी का पानी बालोतरा के बाद खारा हो जाता है, इसलिए A ग़लत और R सही है।"));
        assertEquals("प्रताप ने कभी अधीनता स्वीकार नहीं की।", QuickNotes.clean("प्रताप ने कभी अधीनता स्वीकार नहीं की; A ग़लत, R सही।"));
        assertEquals("खेतड़ी ताँबे की खानों के लिए प्रसिद्ध है।", QuickNotes.clean("खेतड़ी ताँबे की खानों के लिए प्रसिद्ध है। दोनों सही हैं।"));
        assertEquals("कालीबंगा घग्घर के किनारे है।", QuickNotes.clean("कालीबंगा घग्घर के किनारे है।"));
        assertEquals("सिरोही का विलय दो भागों में हुआ (1950 और आबू-देलवाड़ा 1956 में)",
                QuickNotes.clean("सिरोही का विलय दो भागों में हुआ (1950 और आबू-देलवाड़ा 1956 में), इसलिए III ग़लत है।"));
        assertEquals("ऊँचाई के कारण पर्वतीय वर्षा होती है।", QuickNotes.clean("ऊँचाई के कारण पर्वतीय वर्षा होती है, इसलिए R, A की सही व्याख्या है।"));
        assertEquals("बिजौलिया लगभग 44 वर्ष चला, इसलिए इसे सबसे लंबा अहिंसक किसान आंदोलन माना जाता है",
                QuickNotes.clean("बिजौलिया लगभग 44 वर्ष चला, इसलिए इसे सबसे लंबा अहिंसक किसान आंदोलन माना जाता है"));
    }

    @Test
    public void reasoningAboutAssertionAndReasonIsDropped() {
        assertEquals(null, QuickNotes.clean("दोनों कथन सही हैं, पर कम वर्षा ज़िले के बड़े क्षेत्रफल का कारण नहीं है।"));
        assertEquals(null, QuickNotes.clean("दोनों सही हैं"));
        List<Question> qs = Arrays.asList(q("1", Format.SINGLE, "दोनों सही हैं, पर नाम कारण नहीं है।"), q("2", Format.SINGLE, "तथ्य।"));
        assertEquals(Arrays.asList("तथ्य।"), QuickNotes.forTopic(qs));
    }
}
