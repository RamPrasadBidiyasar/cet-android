package com.cetabhyas.data;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SubjectsTest {
    @Test
    public void rajasthanIsTheLastGroupOnTheSubjectsBoard() {
        assertEquals("raj", Subjects.GROUPS[Subjects.GROUPS.length - 1][0]);
        assertEquals("ind", Subjects.GROUPS[0][0]);
    }

    @Test
    public void boardOrderListsEverySubjectOnceGroupByGroup() {
        java.util.List<String> order = Subjects.boardOrder();
        assertEquals(new java.util.HashSet<>(Subjects.ORDER), new java.util.HashSet<>(order));
        assertEquals(Subjects.ORDER.size(), order.size());
        assertEquals("ind_his", order.get(0));
        assertEquals("raj_eco", order.get(order.size() - 1));
    }

    /** Outside its group a name must say India or Rajasthan: both have history, geography, polity and economy. */
    @Test
    public void namesShownAloneSayIndiaOrRajasthan() {
        for (String s : new String[]{"his", "geo", "pol", "eco"}) {
            assertEquals("भारत ", Subjects.label("ind_" + s).substring(0, 5));
            assertEquals("राज. ", Subjects.label("raj_" + s).substring(0, 5));
            assertEquals(Subjects.label("ind_" + s), Subjects.fullName("ind_" + s));
            assertEquals(Subjects.label("raj_" + s), Subjects.fullName("raj_" + s));
        }
        assertEquals("सामान्य हिंदी", Subjects.fullName("hindi"));
        java.util.Set<String> names = new java.util.HashSet<>();
        for (String code : Subjects.ORDER) names.add(Subjects.fullName(code));
        assertEquals(Subjects.ORDER.size(), names.size());
    }

    @Test
    public void currentAffairsIsSeparateBeforeCivicDutiesAndNamedClearly() {
        java.util.List<String> order = Subjects.boardOrder();
        int caIdx = order.indexOf("ca");
        int civicIdx = order.indexOf("civic");
        org.junit.Assert.assertTrue(caIdx >= 0 && civicIdx == caIdx + 1);
        org.junit.Assert.assertTrue(Subjects.label("ca").contains("Current Affairs"));
        org.junit.Assert.assertTrue(Subjects.rowName("ca").contains("Current Affairs"));
        int shareSum = 0;
        for (String code : Subjects.ORDER) shareSum += Subjects.examShare(code);
        assertEquals(150, shareSum);
    }
}
