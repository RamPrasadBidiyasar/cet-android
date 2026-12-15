package com.cetabhyas.exam;

import com.cetabhyas.data.Format;
import com.cetabhyas.data.Question;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** "त्वरित नोट्स" for subjects without notes chapters: the explanations of a topic's MCQs as one-line facts. */
public final class QuickNotes {
    private QuickNotes() {}

    public static final int MAX = 40;

    public static List<String> forTopic(List<Question> topic) {
        Set<String> out = new LinkedHashSet<>();
        for (Question q : topic) {
            if (q.format == Format.SHORT_ANSWER || !q.hasOptions()) continue;
            String e = q.explanation.trim();
            if (e.isEmpty()) continue;
            out.add(e);
            if (out.size() == MAX) break;
        }
        return new ArrayList<>(out);
    }
}
