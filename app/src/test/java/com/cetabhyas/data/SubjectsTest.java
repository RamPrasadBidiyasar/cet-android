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
}
