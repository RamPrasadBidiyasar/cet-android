package com.cetabhyas.exam;

import static org.junit.Assert.assertEquals;

import java.time.LocalDate;
import org.junit.Test;

public class PlanTest {
    @Test
    public void daysLeft() {
        assertEquals(32, Plan.daysLeft(LocalDate.of(2026, 12, 15)));
        assertEquals(1, Plan.daysLeft(LocalDate.of(2027, 1, 15)));
    }

    @Test
    public void daysLeftClamps() {
        assertEquals(0, Plan.daysLeft(LocalDate.of(2027, 1, 20)));
        assertEquals(0, Plan.daysLeft(LocalDate.of(2027, 1, 16)));
    }

    @Test
    public void phases() {
        assertEquals(1, Plan.phase(LocalDate.of(2026, 12, 10)));
        assertEquals(1, Plan.phase(LocalDate.of(2026, 12, 20)));
        assertEquals(2, Plan.phase(LocalDate.of(2027, 1, 5)));
        assertEquals(3, Plan.phase(LocalDate.of(2027, 1, 13)));
        assertEquals(3, Plan.phase(LocalDate.of(2027, 1, 20)));
    }

    @Test
    public void mockDates() {
        assertEquals(12, Plan.MOCKS.size());
        assertEquals(LocalDate.of(2026, 12, 17), Plan.MOCKS.get(0).date);
        assertEquals(1, Plan.MOCKS.get(0).paper);
        assertEquals(10, Plan.MOCKS.get(9).paper);
        assertEquals(LocalDate.of(2027, 1, 13), Plan.MOCKS.get(9).date);
        assertEquals(0, Plan.MOCKS.get(11).paper);
        assertEquals(Plan.EXAM, Plan.MOCKS.get(11).date);
    }

    @Test
    public void goalClamps() {
        assertEquals(60, Plan.todayGoal(60));
        assertEquals(30, Plan.todayGoal(5));
        assertEquals(300, Plan.todayGoal(500));
    }

    @Test
    public void autoGoalDividesByRemainingDaysWithBuffer() {
        // On 2026-12-17, daysLeft=30, activeDays=28; 3945/28 = 140.9 -> 140
        assertEquals(140, Plan.autoGoal(3945, LocalDate.of(2026, 12, 17)));
        com.cetabhyas.store.Progress p = new com.cetabhyas.store.Progress();
        Plan.syncAutoGoal(p, 3945);
        assertEquals(Plan.autoGoal(3945, LocalDate.now(p.zone)), p.goal);
        p.goalCustom = true;
        p.goal = 70;
        Plan.syncAutoGoal(p, 3945);
        assertEquals(70, p.goal);
    }

    @Test
    public void phaseFractionCountsTodayAsStarted() {
        assertEquals(1 / 17f, Plan.phaseFraction(LocalDate.of(2026, 12, 15)), 1e-6);
        assertEquals(1f, Plan.phaseFraction(LocalDate.of(2026, 12, 31)), 1e-6);
        assertEquals(1 / 11f, Plan.phaseFraction(LocalDate.of(2027, 1, 1)), 1e-6);
        assertEquals(1f, Plan.phaseFraction(LocalDate.of(2027, 1, 30)), 1e-6);
        assertEquals(0f, Plan.phaseFraction(LocalDate.of(2026, 12, 1)), 1e-6);
    }

    @Test
    public void nextMockSkipsDone() {
        java.util.Set<Integer> done = new java.util.HashSet<>(java.util.Arrays.asList(1, 2));
        assertEquals(3, Plan.nextMock(done).paper);
        for (int i = 3; i <= 10; i++) done.add(i);
        org.junit.Assert.assertNull(Plan.nextMock(done));
    }

    @Test
    public void dynamicScheduleAdjustsForExtraPapersAndDoneOnes() {
        java.util.List<Integer> papers = java.util.Arrays.asList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15);
        java.util.Set<Integer> done = new java.util.HashSet<>(java.util.Arrays.asList(1, 2, 3));
        LocalDate today = LocalDate.of(2026, 12, 20);
        java.util.List<Plan.MockDay> s = Plan.schedule(papers, done, today);
        assertEquals(17, s.size()); // 15 papers + revision + exam
        Plan.MockDay next = Plan.nextMock(papers, done, today);
        assertEquals(4, next.paper);
        assertEquals(today, next.date);
        assertEquals(15, s.get(14).paper);
        assertEquals(Plan.LAST_MOCK, s.get(14).date);
    }
}
