package com.cetabhyas.data;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The 17 subjects in the order and groups of the Subjects board, with short Hindi labels. */
public final class Subjects {
    private Subjects() {}

    public static final List<String> ORDER = Collections.unmodifiableList(Arrays.asList(
            "raj_his", "raj_geo", "raj_pol", "raj_eco",
            "ind_his", "ind_geo", "ind_pol", "ind_eco",
            "sci", "ph", "comp", "ca", "civic",
            "math", "reason",
            "hindi", "eng"));

    /** Group key, group title, member codes, as on the Subjects board (Rajasthan last, at the user's request). */
    public static final String[][] GROUPS = {
            {"ind", "भारत", "ind_his,ind_geo,ind_pol,ind_eco"},
            {"ca", "Current Affairs एवं नागरिक कर्तव्य", "ca,civic"},
            {"sci", "विज्ञान, स्वास्थ्य और कंप्यूटर", "sci,ph,comp"},
            {"apt", "गणित और रीज़निंग", "math,reason"},
            {"lang", "भाषा", "hindi,eng"},
            {"raj", "राजस्थान", "raj_his,raj_geo,raj_pol,raj_eco"},
    };

    /** Subject codes in Subjects-board order (group by group). */
    public static List<String> boardOrder() {
        List<String> out = new java.util.ArrayList<>();
        for (String[] g : GROUPS) out.addAll(Arrays.asList(g[2].split(",")));
        return out;
    }

    private static final Map<String, String[]> NAMES = new HashMap<>();

    static {
        // code -> {short chip label, row name inside its group}
        NAMES.put("raj_his", new String[]{"राज. इतिहास", "इतिहास, कला, संस्कृति एवं विरासत"});
        NAMES.put("raj_geo", new String[]{"राज. भूगोल", "भूगोल"});
        NAMES.put("raj_pol", new String[]{"राज. राजव्यवस्था", "राजव्यवस्था"});
        NAMES.put("raj_eco", new String[]{"राज. अर्थव्यवस्था", "अर्थव्यवस्था"});
        NAMES.put("ind_his", new String[]{"भारत का इतिहास", "इतिहास (राष्ट्रीय आंदोलन)"});
        NAMES.put("ind_geo", new String[]{"भारत का भूगोल", "भूगोल"});
        NAMES.put("ind_pol", new String[]{"भारत की राजव्यवस्था", "राजव्यवस्था"});
        NAMES.put("ind_eco", new String[]{"भारत की अर्थव्यवस्था", "अर्थव्यवस्था"});
        NAMES.put("sci", new String[]{"विज्ञान", "विज्ञान एवं प्रौद्योगिकी"});
        NAMES.put("ph", new String[]{"लोक स्वास्थ्य", "लोक स्वास्थ्य"});
        NAMES.put("comp", new String[]{"कंप्यूटर", "कंप्यूटर"});
        NAMES.put("ca", new String[]{"Current Affairs (समसामयिकी)", "Current Affairs (समसामयिकी)"});
        NAMES.put("civic", new String[]{"नागरिक कर्तव्य", "नागरिक कर्तव्य एवं अनुचित साधन अधिनियम"});
        NAMES.put("math", new String[]{"गणित", "गणित"});
        NAMES.put("reason", new String[]{"रीज़निंग", "तार्किक विवेचन"});
        NAMES.put("hindi", new String[]{"हिंदी", "सामान्य हिंदी"});
        NAMES.put("eng", new String[]{"English", "General English"});
    }

    /** Questions per subject in the mock blueprint, which follows previous CET papers (exam_pattern.json). */
    private static final Map<String, Integer> EXAM_SHARE = new HashMap<>();

    static {
        String[] codes = {"raj_his", "raj_geo", "raj_pol", "raj_eco", "ind_his", "ind_geo", "ind_pol", "ind_eco",
                "sci", "ph", "comp", "ca", "civic", "math", "reason", "hindi", "eng"};
        int[] n = {18, 9, 4, 4, 8, 7, 8, 6, 12, 6, 8, 10, 2, 10, 13, 13, 12};
        for (int i = 0; i < codes.length; i++) EXAM_SHARE.put(codes[i], n[i]);
    }

    /** About how many of the 150 exam questions come from this subject. */
    public static int examShare(String code) {
        Integer n = EXAM_SHARE.get(code);
        return n == null ? 0 : n;
    }

    /** Subjects with no notes chapters; their notes are the in-app "त्वरित नोट्स". */
    public static boolean quickNotesOnly(String code) {
        return code != null && code.startsWith("raj_");
    }

    /** Short label for chips, e.g. "भारत का भूगोल", "राज. भूगोल". */
    public static String label(String code) {
        String[] n = NAMES.get(code);
        return n == null ? "" : n[0];
    }

    /** Name for lists that mix the groups: India's and Rajasthan's subjects say which they are. */
    public static String fullName(String code) {
        return code.startsWith("ind_") || code.startsWith("raj_") ? label(code) : rowName(code);
    }

    /** Name as listed inside its group on the Subjects board. */
    public static String rowName(String code) {
        String[] n = NAMES.get(code);
        return n == null ? "" : n[1];
    }
}
