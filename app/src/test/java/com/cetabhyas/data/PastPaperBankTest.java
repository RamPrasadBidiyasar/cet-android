package com.cetabhyas.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * Checks the eleven past papers in the packed question file: they are complete, and the answers are the board's.
 */
public class PastPaperBankTest {
    /**
     * The board's answers from question 1 on; X is a cancelled question. Copied from the official answer keys, not from
     * the question file. The first eight are final keys, the last three (12th level, 120 questions) are primary keys.
     */
    private static final String[] KEYS = {
            "BADCAAACBBCDBBABDBCBBBABCABCACBBCBACAABADCBCDCACACABDAAABBBCBACCCBBACBCADCD"
                    + "CABAACDCDDDBBABCACDCCCDBCABBADCBDCBDBADBCBCAACDDCBCDAABBBBDCCCBDDABADCBBCCB",
            "CCCDCCABCDCDCCAAACBDDCBBADADDCBADDDCDADBCDACDDCDCABAACABAADABCBBCABCDAACDBB"
                    + "ACAACCBDCCDBCCBBCCCDBBCABCBCABCBDDBDABCDABBCDCBBCDDBAAAAABDBBABBADAAAACADAA",
            "BDBDCCBAACDCBDDDCAABCBCACACABDADBDCBCCDCAACCBADACDBACBDACACCDDDBBAACBBACBCB"
                    + "CCADBBBADBBAABCDCDCCBCABABABCBDAACBBCBDDACABDAADCDDCBAAADBDBADDABDABBCBCBAA",
            "CDDADBCACDDDABCCBABDCBCDACCABCDAAADDBAADDBCAADDBADACDCDACBADCBDBDABBDABDDBC"
                    + "BCDCCADCACCCBBBCACACAACBDACDABBBAAACCBCACBBBADACACCADDCDABDCBBDDBBBCABACACA",
            "BBCCDBDDADABABBBACBADCBCCDBDADBDADCBBABDDDCCAAACACBCBBDBBADAAADCAACDCAADACD"
                    + "ABADADCBCCBACAAADBACAADCADACBCDACBCDBCBBDACBBCBBACACADABACBCBBBCBABBCCADBBC",
            "DDDABCAABACBCCACBDBCBBDDACCCBADCCBBCDDBCDBBBCDBABADBBCABBCACCCDDCCDBDBDADBC"
                    + "CDABABCACDBCCBCACDCBBCCBCBCCCBDDCAXDBADCACABAACCDCCDACDDCAXDDADADADBCABDCDA",
            "BDACBCDXACCCDACCBCBBBBCAXBACBCCDABBBBCBCCBCAAABDACADACDCDBADCACBCBDADDCACBA"
                    + "BADADBDDBBBBCDABCDCDDBXBCCABBBABADAAACCDCAAACCBBDACCBBBCDCBACCBCDABDBCCABCD",
            "DBBCDABCDDBDCCBAADABCCCDBBCBABCDDDABACCBBBDAACACADCDCDCDDDDCDBCBCCDADBBCCBA"
                    + "DDAABDCADCDABDBBCACCDBBCADCCADCDDCAABCCACACDDDBBDACBDCCABCDAACBAACBCDBBDAAC",
            "ACDBCBAACDCACBCBBBAAADBDCACDBBCBCBABABBBBBDCCAABCCBBDDCBDCAC"
                    + "BDBBCCCDBADCAAAABADCDBDBCAADAACBBCCCABBABCCAABDAACBCBABCAADD",
            "CDAACBDBDCCDDAADCBABDCAABDCAADCDBABACBDADCBACCDBBAACCABCCBBC"
                    + "DBABBCBBDDBBDCBCABCBABBCCBDCABDBBDBDBADCCACBABADADCBBBCBCABB",
            "CCBBADBBBACDDBCCABDBADDACCCBADABCABABADBBCDBAACDACDBACCACBCA"
                    + "ACBBABCBACBBABABBCCABDDCCBCBBBBABABAABAADBBDCDBBDCBCDABCBAAC"};
    private static final File FIGURES = new File("src/main/assets/figures");
    private static Bank bank;

    @BeforeClass
    public static void load() throws Exception {
        try (Reader reader = new InputStreamReader(new FileInputStream("src/main/assets/bank.tsv"), StandardCharsets.UTF_8)) {
            bank = new Bank(BankParser.parse(reader));
        }
    }

    @Test
    public void everyAnswerIsTheOneInTheOfficialKey() {
        assertEquals(KEYS.length, bank.pastPapers().size());
        for (int paper = 1; paper <= KEYS.length; paper++) {
            List<Question> questions = bank.mock(Question.PAST_PAPER_OFFSET + paper);
            assertEquals(KEYS[paper - 1].length(), questions.size());
            StringBuilder answers = new StringBuilder();
            for (Question question : questions) {
                answers.append(question.isCancelled() ? 'X' : "ABCD".charAt(question.answerIndex));
            }
            assertEquals("Paper " + paper, KEYS[paper - 1], answers.toString());
        }
    }

    @Test
    public void everyQuestionIsCompleteAndExplained() {
        for (int paper : bank.pastPapers()) {
            for (Question question : bank.mock(paper)) {
                assertEquals(question.id, 4, question.options.size());
                assertEquals(question.id, 4, new HashSet<>(question.options).size());
                assertFalse(question.id, question.question.trim().isEmpty());
                assertFalse(question.id, question.explanation.trim().isEmpty());
                assertFalse(question.id, question.source.trim().isEmpty());
            }
        }
    }

    @Test
    public void everyFigureBelongsToAQuestion() {
        Set<String> figures = new HashSet<>(Arrays.asList(FIGURES.list()));
        assertEquals(16, figures.size());
        List<String> withoutQuestion = new ArrayList<>();
        for (String figure : figures) {
            if (bank.byId(figure.replace(".png", "")) == null) {
                withoutQuestion.add(figure);
            }
        }
        assertTrue(withoutQuestion.toString(), withoutQuestion.isEmpty());
    }

    @Test
    public void theOldQuestionsAreAllStillThere() {
        assertEquals(20, bank.mockPapers().size());
        assertEquals(6503, bank.all().size());
    }
}
