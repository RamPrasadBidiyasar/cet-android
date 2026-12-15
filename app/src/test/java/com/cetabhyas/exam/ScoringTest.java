package com.cetabhyas.exam;

import static org.junit.Assert.assertArrayEquals;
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

public class ScoringTest {
    static List<Question> paper(int n) {
        List<Question> qs = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            String subject = i < 100 ? "sci" : "math";
            qs.add(new Question("q" + i, "mock_paper", 1, i + 1, subject, subject, "t", Format.SINGLE, "?",
                    Collections.<String>emptyList(), Collections.<List<String>>emptyList(),
                    Arrays.asList("A", "B", "C", "D"), i % 4, "ABCD".substring(i % 4, i % 4 + 1), "", "", false));
        }
        return qs;
    }

    static int[] fill(List<Question> qs, int right, int wrong, int e) {
        int[] a = new int[qs.size()];
        Arrays.fill(a, Scoring.NONE);
        int i = 0;
        for (int k = 0; k < right; k++, i++) a[i] = qs.get(i).answerIndex;
        for (int k = 0; k < wrong; k++, i++) a[i] = (qs.get(i).answerIndex + 1) % 4;
        for (int k = 0; k < e; k++, i++) a[i] = Scoring.LEFT_E;
        return a;
    }

    @Test
    public void allRight() {
        List<Question> qs = paper(150);
        Scoring.Result r = Scoring.score(qs, fill(qs, 150, 0, 0));
        assertEquals(300.0, r.marks, 1e-9);
        assertEquals(150, r.right);
    }

    @Test
    public void mixed() {
        List<Question> qs = paper(150);
        Scoring.Result r = Scoring.score(qs, fill(qs, 100, 30, 20));
        assertEquals(180.0, r.marks, 1e-9);
        assertEquals(30, r.wrong);
        assertEquals(20, r.leftE);
        assertEquals(0, r.unbubbled);
        assertFalse(r.disqualified);
    }

    @Test
    public void unbubbledCostsLikeWrong() {
        List<Question> qs = paper(150);
        Scoring.Result r = Scoring.score(qs, fill(qs, 0, 0, 149));
        assertEquals(1, r.unbubbled);
        assertEquals(-2.0 / 3, r.marks, 1e-9);
    }

    @Test
    public void tenPercentRule() {
        List<Question> qs = paper(150);
        assertFalse(Scoring.score(qs, fill(qs, 135, 0, 0)).disqualified);
        assertTrue(Scoring.score(qs, fill(qs, 134, 0, 0)).disqualified);
    }

    @Test
    public void allBlank() {
        List<Question> qs = paper(150);
        Scoring.Result r = Scoring.score(qs, fill(qs, 0, 0, 0));
        assertEquals(-100.0, r.marks, 1e-9);
        assertEquals(150, r.unbubbled);
        assertTrue(r.disqualified);
    }

    @Test
    public void perSubjectCounts() {
        List<Question> qs = paper(150);
        Scoring.Result r = Scoring.score(qs, fill(qs, 120, 10, 20));
        assertArrayEquals(new int[]{100, 0, 0, 0}, r.perSubject.get("sci"));
        assertArrayEquals(new int[]{20, 10, 20, 0}, r.perSubject.get("math"));
        assertEquals(20 * 2 - 10 * 2.0 / 3, Scoring.subjectMarks(r.perSubject.get("math")), 1e-9);
        assertEquals(Arrays.asList("sci", "math"), new ArrayList<>(r.perSubject.keySet()));
    }

    @Test
    public void penaltyCopyMatchesTheDeduction() {
        assertEquals("⅔", Scoring.PENALTY);
        assertEquals(-2.0 / 3, Scoring.WRONG_MARKS, 1e-9);
    }
}
