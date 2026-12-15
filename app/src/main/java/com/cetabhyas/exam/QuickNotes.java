package com.cetabhyas.exam;

import com.cetabhyas.data.Format;
import com.cetabhyas.data.Question;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * "त्वरित नोट्स" for subjects without notes chapters: the explanations of a topic's MCQs as one-line facts, and the
 * page that shows them in the notes style (the chapter-notes stylesheet's classes: chapter head, idea box, h2 per topic).
 */
public final class QuickNotes {
    private QuickNotes() {}

    public static final int MAX = 40;

    private static final String VERDICT = "(सही|ग़लत|गलत)";
    private static final String ITEM = "(कथन\\s+[IVX]+|[IVX]+|[AR])\\s*" + VERDICT;
    /** "दोनों कथन सही हैं; …" at the start. */
    private static final Pattern LEAD = Pattern.compile("^(दोनों|तीनों|चारों|सभी)\\s+(कथन\\s+)?" + VERDICT + "\\s*(हैं|है)?\\s*([;,।]\\s*|$)");
    /** "…; इसलिए (कथन) III ग़लत है।", "…, A ग़लत और R सही है।", "… दोनों सही हैं।", "इसलिए R, A की सही व्याख्या है।" at the end. */
    private static final Pattern TAIL = Pattern.compile("([;,।]?\\s*(इसलिए\\s+)?" + ITEM + "(\\s*(और|,)\\s*" + ITEM + ")*"
            + "|[।;,]?\\s*(दोनों|तीनों|चारों|सभी)\\s+(कथन\\s+)?सही"
            + "|[;,।]?\\s*(इसलिए\\s+|पर\\s+)?R\\s*,?\\s*A\\s+की[^।]*)\\s*(हैं|है)?\\s*।?\\s*$");
    /** Still talks about the question's statements: does not stand alone as a fact. */
    private static final Pattern ABOUT_QUESTION = Pattern.compile("कथन|(^|[\\s,;(])([AR]|[IVX]+)\\s*" + VERDICT + "|^पर\\s|R\\s*,?\\s*A\\s+की");

    /**
     * An explanation as a stand-alone fact: verdicts on the question's statements ("दोनों कथन सही हैं;", "कथन III
     * ग़लत है", "A ग़लत, R सही") are cut, and null when what is left still needs the question (assertion–reason
     * reasoning such as "दोनों सही हैं, पर …") or is empty.
     */
    public static String clean(String explanation) {
        String whole = explanation.trim();
        String e = TAIL.matcher(LEAD.matcher(whole).replaceFirst("")).replaceFirst("").trim();
        if (e.isEmpty() || ABOUT_QUESTION.matcher(e).find()) return null;
        char last = e.charAt(e.length() - 1);
        boolean cut = !e.equals(whole);
        if (cut && last != '।' && last != '.' && last != ')' && last != '?' && last != '!') e = e + "।";
        return e;
    }

    public static List<String> forTopic(List<Question> topic) {
        Set<String> out = new LinkedHashSet<>();
        for (Question q : topic) {
            if (q.format == Format.SHORT_ANSWER || !q.hasOptions()) continue;
            String e = clean(q.explanation);
            if (e == null) continue;
            out.add(e);
            if (out.size() == MAX) break;
        }
        return new ArrayList<>(out);
    }

    /** One topic of the page: its facts and how many questions it has to practise. */
    public static final class Section {
        public final String topic;
        public final List<String> facts;
        public final int questions;

        public Section(String topic, List<String> facts, int questions) {
            this.topic = topic;
            this.facts = facts;
            this.questions = questions;
        }
    }

    /**
     * The page body as one {@code <section class="chapter">}: chapter head (kicker, title), an idea box with
     * {@code intro}, then per topic with facts an h2, the facts as a list and a link {@code cet://practice/<index>}
     * (index into {@code sections}). All text is escaped.
     */
    public static String page(String kicker, String title, String intro, List<Section> sections) {
        StringBuilder b = new StringBuilder(4096);
        b.append("<section class=\"chapter\"><div class=\"chap-head\"><div><div class=\"chap-kicker\">")
                .append(esc(kicker)).append("</div><h1>").append(esc(title)).append("</h1></div></div>");
        b.append("<blockquote class=\"idea\"><p><strong>💡 ये नोट्स कैसे बने</strong> ").append(esc(intro))
                .append("</p></blockquote>");
        for (int i = 0; i < sections.size(); i++) {
            Section s = sections.get(i);
            if (s.facts.isEmpty()) continue;
            b.append("<h2>").append(esc(s.topic)).append("</h2><ul>");
            for (String f : s.facts) b.append("<li>").append(esc(f)).append("</li>");
            b.append("</ul><p class=\"practise\"><a href=\"cet://practice/").append(i).append("\">इस टॉपिक के ")
                    .append(s.questions).append(" प्रश्न हल करें →</a></p>");
        }
        return b.append("</section>").toString();
    }

    /** Escapes text for HTML. */
    public static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
