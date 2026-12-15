# CET Abhyas Android App Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A native Android practice app for Rajasthan CET Graduation that reproduces the 11-artboard design canvas, offline, from `question_bank_v2.json`.

**Architecture:** Plain Android framework Java (no AndroidX), built with Maven and `build-apk.sh` exactly like `../blueprint-android`. Pure-Java logic (`data`, `exam`, `sched`) is unit-tested on the JVM. Android-only code (`ui`, `store`, `alarm`) stays thin. The question bank is pre-packed by a Python script into a tab-separated asset, because `org.json` is a stub in JVM tests.

**Tech Stack:** Java 8 source, Maven `android-maven-plugin` 4.6.0, Android SDK platform 30, build-tools 30.0.3, JUnit 4.13.2, minSdk 26, `android.graphics.pdf.PdfRenderer`, Mukta TTF.

**Spec:** `docs/design.md` (copy of `CET-college/android-app-design.md`). The visual reference is `/Users/B0296099/Documents/Learning/CET-college/design-canvas/*.dc.html`.

## Global Constraints

- Package `com.cetabhyas`, app label `CET अभ्यास`, output `app/dist/CET-Abhyas.apk`, signing key dir `~/.config/cet-abhyas`.
- No network permission, no AndroidX, no Gradle, no third-party runtime libraries.
- Colours:

  | Token | Value |
  |---|---|
  | paper | `#F7F4EE` |
  | card | `#FFFFFF` |
  | line | `#E0D9CC` |
  | ink | `#1C1B19` |
  | ink2 | `#5C574F` |
  | indigo | `#3B3FB6` |
  | indigoBg | `#F3F2FD` |
  | correct | `#1F7A4D` on `#E3F3EA` |
  | wrong | `#B83A1E` on `#FBE8E2` |
  | saffron | `#E8860C` on `#FFF8EE` |
  | navy | `#1F2156` |

- Font Mukta (Regular, SemiBold, Bold). Minimum touch target 44 dp. Card radius 14 dp, sheet radius 28 dp.
- Hindi-first copy, taken verbatim from the canvas board for that screen.
- Animations use canvas durations (0.3–1.1 s) and are skipped when `Settings.Global.ANIMATOR_DURATION_SCALE == 0`. No confetti, no glow.
- Exam: 150 Q, 300 marks, +2 right, −2/3 wrong, option E = left (0), no bubble = −2/3, more than 10% unbubbled = disqualification warning, 180 min + 10 min.
- Exam date 16 January 2027. Daily goal default 60 (settings range 30–120). XP: +10 right, +2 wrong.
- Mock plan dates (all mocks can be taken any time; the dates are the plan):

  | Mock | Date |
  |---|---|
  | 01 | गुरु 17 दिस |
  | 02 | रवि 20 दिस |
  | 03 | गुरु 24 दिस |
  | 04 | सोम 28 दिस |
  | 05 | शुक्र 1 जन |
  | 06 | सोम 4 जन |
  | 07 | गुरु 7 जन |
  | 08 | रवि 10 जन |
  | 09 | मंगल 12 जन |
  | 10 | बुध 13 जन "अंतिम मॉक, OMR पर" |
  | — | 14–15 जन "केवल रिवीजन" |
  | — | शनि 16 जन "CET परीक्षा" |

## Review Focus

- **Hindi text with nukta letters in search and topic matching:** must match whichever way it was typed. The pack script writes NFC, and `Bank` lookups compare NFC strings. Test: `BankParserTest.nuktaTopicsMatch`.
- **Killing the app mid-mock:** must resume with the answers and remaining time intact. `MockSession` is saved on every answer and on `onPause`. Test: `MockSessionTest.encodeDecodeRoundTrip`.
- **Submitting a mock with everything left blank:** must show 0 bubbled, the disqualification warning, and a score of −100 (150 × −2/3), not crash or divide by zero. Test: `ScoringTest.allBlank`.
- **Opening on a day after the exam, or with the clock before 15 Dec:** the countdown never goes negative ("परीक्षा हो चुकी") and the goal stays sane. Test: `PlanTest.daysLeftClamps`.
- **A topic or subject with zero attempts:** accuracy shows "—", never NaN% or 0%. Test: `StatsTest.noAttemptsIsDash`.

---

### Task 1: Project skeleton that builds an APK

**Files:**
- Create: `app/pom.xml`, `app/build-apk.sh`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/{colors,strings,styles}.xml`, `app/src/main/res/font/{mukta_regular,mukta_semibold,mukta_bold}.ttf`, `app/licenses/Mukta-OFL.txt`, `app/src/main/res/drawable/ic_launcher_foreground.xml`, `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`, `app/src/main/java/com/cetabhyas/ui/screen/HomeActivity.java`, `.gitignore`, `README.md`

**Interfaces:**
- Produces: `./build-apk.sh [--install] [--skip-tests] [--yes]` builds `app/dist/CET-Abhyas.apk`.

- [ ] **Step 1:** Download the Mukta Regular, SemiBold and Bold TTFs and the OFL text from `https://github.com/google/fonts/tree/main/ofl/mukta` (raw URLs). Save them under `res/font` with lowercase names.
- [ ] **Step 2:** Copy `pom.xml` and `build-apk.sh` from `../blueprint-android/app`, then change `groupId`/`artifactId` to `com.cetabhyas`/`cet-abhyas`, the key dir to `~/.config/cet-abhyas`, the alias to `cetabhyas`, and the output to `dist/CET-Abhyas.apk`.
- [ ] **Step 3:** Write the manifest:
  - package `com.cetabhyas`, minSdk 26, target 30
  - permissions VIBRATE, RECEIVE_BOOT_COMPLETED, POST_NOTIFICATIONS
  - a `HomeActivity` launcher that shows a paper-coloured screen with "CET अभ्यास" in Mukta Bold
- [ ] **Step 4:** Run `cd app && ./build-apk.sh --skip-tests`. Expected: `dist/CET-Abhyas.apk` exists and `apksigner verify` passes.
- [ ] **Step 5:** Commit: `feat: project skeleton that builds a signed APK`.

### Task 2: Question bank packing and parsing

**Files:**
- Create: `tools/pack_bank.py`, `app/src/main/assets/bank.tsv`, `app/src/main/java/com/cetabhyas/data/{Question,Format,BankParser,Bank,Subjects}.java`
- Test: `app/src/test/java/com/cetabhyas/data/BankParserTest.java`

**Interfaces:**
- Produces:
  - `Question` with public final fields `id, set, paper, qNo (int), subjectCode, subject, topic, format (Format), question, statements (List<String>), table (List<List<String>>), options (List<String>), answerIndex (int, -1 for short answer), answerText, explanation, source, pyq (boolean)`
  - `enum Format { SINGLE, STATEMENTS, ASSERTION_REASON, MATCH, EXCEPTION, SHORT_ANSWER, SYLLOGISM }`, which maps from the JSON strings
  - `BankParser.parse(Reader) -> List<Question>`
  - `Bank`, built from a question list, with:
    - `all()`
    - `byId(String)`
    - `bySubject(code)`
    - `topics(code) -> List<String>`, in syllabus order = first-seen order in the pack
    - `byTopic(code, topic)`
    - `mock(int paper) -> List<Question>`, in `qNo` order
    - `mockPapers() -> List<Integer>`
  - `Subjects.ORDER`: the 16 codes in the canvas order, with `Subjects.label(code)` for the short Hindi chip name. The labels come from `Notes.dc.html` `subs`, extended with raj_* labels "राजस्थान इतिहास / भूगोल / राजव्यवस्था / अर्थव्यवस्था".

- [ ] **Step 1:** Write `tools/pack_bank.py`. It reads `/Users/B0296099/Documents/Learning/CET-college/App-Data/question_bank_v2.json` and writes one line per question with 16 tab-separated fields, in the field order above.
  - List fields are joined with `\u001f`, table rows with `\u001e`.
  - Tabs and newlines inside text become `\u001d` and `\n` as the two characters `\` `n`.
  - Text is NFC-normalised.
- [ ] **Step 2:** Write the failing test `BankParserTest`:
  - `parsesEveryFormat`: one fixture line per Format, and the fields round-trip.
  - `countsMatchSource`: reads `src/main/assets/bank.tsv`. `size()==3750`, `mock(1).size()==150`, `mockPapers().size()==10`, `topics("raj_his").size()==10`.
  - `answerTextMatchesOption`: for every question with options, `options.get(answerIndex).equals(answerText)`.
  - `nuktaTopicsMatch`: `byTopic("ph", "फ़िटनेस एवं मानसिक स्वास्थ्य")` is non-empty when the argument is given in decomposed form.
- [ ] **Step 3:** Run `cd app && mvn -q test -Dtest=BankParserTest`. Expected: compilation failure.
- [ ] **Step 4:** Implement the classes. `Bank` NFC-normalises any lookup key with `java.text.Normalizer`.
- [ ] **Step 5:** Run the test again. Expected: PASS.
- [ ] **Step 6:** Commit: `feat: pack and parse the v2 question bank`.

### Task 3: Exam rules, plan and stats (pure Java)

**Files:**
- Create: `app/src/main/java/com/cetabhyas/exam/{Scoring,MockSession,Plan,Stats}.java`, `app/src/main/java/com/cetabhyas/sched/{Sm2,CardState,Rating,Streak}.java`
- Test: `app/src/test/java/com/cetabhyas/exam/{ScoringTest,MockSessionTest,PlanTest,StatsTest}.java`, `app/src/test/java/com/cetabhyas/sched/Sm2Test.java`

**Interfaces:**
- Consumes: `Question`.
- Produces:
  - `Scoring.Result score(List<Question> qs, int[] answers)`, where `answers[i]` is 0–3 for A–D, 4 for E, and -1 for no bubble. `Result` has `right, wrong, leftE, unbubbled, marks (double), disqualified (boolean), perSubject (LinkedHashMap<String,int[]{right,wrong,left}>)`.
  - `MockSession` with:
    - fields `paper, answers int[150], marked boolean[150], startedAt, elapsedMs, submitted, mode ("omr"|"app")`
    - `encode()` / `static decode(String)`
    - `remainingMs(now)` against 180 min, plus an `inEPhase(now)` 10-minute extension in which only E may be filled
  - `Plan` with:
    - `daysLeft(LocalDate today)`, clamped to ≥ 0
    - `phase(LocalDate) -> 1|2|3`: 1 = 15–31 Dec, 2 = 1–11 Jan, 3 = 12–15 Jan; days after the 15th return 3
    - `MOCKS`: the date table from Global Constraints, as `List<Plan.MockDay{LocalDate date; String label; int paper /*0 for rest or exam*/}>`
    - `todayGoal(int setting)`
  - `Stats.accuracy(int right, int total) -> String`, giving "—" when total is 0, otherwise "78%".
  - `sched/*`: copied from blueprint unchanged, apart from the package name.

- [ ] **Step 1:** Write the failing tests:
  - `ScoringTest.allRight`: 150 right gives marks 300.0.
  - `ScoringTest.mixed`: 100 right, 30 wrong, 20 E gives 200 − 20 = 180.0 and `disqualified==false`.
  - `ScoringTest.unbubbledCostsLikeWrong`: 1 unbubbled gives −2/3.
  - `ScoringTest.tenPercentRule`: 15 unbubbled is not disqualified; 16 is.
  - `ScoringTest.allBlank`: marks ≈ −100.0, `unbubbled==150`, `disqualified==true`.
  - `MockSessionTest.encodeDecodeRoundTrip`.
  - `MockSessionTest.ePhase`: at 181 min `inEPhase` is true and `remainingMs > 0`; at 191 min `remainingMs == 0`.
  - `PlanTest.daysLeft`: 15 Dec 2026 gives 32.
  - `PlanTest.daysLeftClamps`: 20 Jan 2027 gives 0.
  - `PlanTest.phases`: 20 Dec → 1, 5 Jan → 2, 13 Jan → 3.
  - `PlanTest.mockDates`: `MOCKS.get(0)` is 17 Dec 2026, paper 1.
  - `StatsTest.noAttemptsIsDash`.
  - Blueprint's `Sm2Test` (copied).
- [ ] **Step 2:** Run `mvn -q test`. Expected: FAIL (classes missing).
- [ ] **Step 3:** Implement. Marks are `right*2 - (wrong+unbubbled)*2.0/3`.
- [ ] **Step 4:** Run `mvn -q test`. Expected: all PASS.
- [ ] **Step 5:** Commit: `feat: exam scoring, mock session, plan and stats`.

### Task 4: Progress store

**Files:**
- Create: `app/src/main/java/com/cetabhyas/store/{Progress,ProgressCodec,Store}.java`
- Test: `app/src/test/java/com/cetabhyas/store/ProgressCodecTest.java`

**Interfaces:**
- Consumes: `CardState`, `MockSession`.
- Produces:
  - `Progress` (pure Java) with:
    - `Map<String,Attempt{int tries, int right, int last /*option*/, long at}> attempts`
    - `Map<String,CardState> revision`, holding wrong-answered ids
    - `Map<Long,Day{int done, int right, int xp, int minutes}> days`, keyed by epoch day
    - `Map<Integer,MockSession> mocks`
    - `Map<String,Integer> pdfPage`
    - `int goal = 60`, `int remindHour = 19`, `int remindMin = 0`, `boolean remind = true`
    - `String lastSubject, lastTopic`
    - methods:
      - `record(Question q, int chosen, long now)`: updates the attempt, the day, and XP (+10 right, +2 wrong); a wrong answer adds `revision` with `Sm2.next(null, Rating.AGAIN, now)`
      - `rate(String id, Rating r, long now)`
      - `dueRevision(long now) -> List<String>`
      - `streak(long today)`: days with `done >= goal`, via `Streak.count`
  - `ProgressCodec.encode(Progress) -> String` and `decode(String) -> Progress`. The format is line-based (`kind\tkey\tvalue`), and `decode` ignores unknown or broken lines.
  - `Store.get(Context) -> Progress`, a singleton loaded from `filesDir/progress.txt`. `Store.save(Context)` writes `progress.tmp` and then renames it, so the write is atomic.

- [ ] **Step 1:** Write the failing tests:
  - `ProgressCodecTest.roundTrip`, covering every map populated.
  - `ProgressCodecTest.brokenLineSkipped`.
  - `ProgressCodecTest.recordWrongAddsRevision`.
  - `ProgressCodecTest.xp`: 1 right + 1 wrong gives 12.
- [ ] **Step 2:** Run `mvn -q test -Dtest=ProgressCodecTest`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run `mvn -q test`. Expected: PASS.
- [ ] **Step 5:** Commit: `feat: progress store with atomic save`.

### Task 5: UI kit matching the canvas

**Files:**
- Create: `app/src/main/java/com/cetabhyas/ui/{UI,Anim,BaseActivity,TabBar}.java`, `app/src/main/java/com/cetabhyas/ui/widget/{RingView,TickView,BarView,LineChartView}.java`

**Interfaces:**
- Produces:
  - `UI`:
    - colour constants from Global Constraints
    - `UI.load(Context)` loads the Mukta typefaces `REG`, `SEMI`, `BOLD`
    - `dp(Context, float)`, `text(Context, CharSequence, float sp, int color, Typeface)`
    - `card(Context)`: white, 14 dp radius, 1 dp `line` stroke
    - `chip(Context, String, boolean on)`, matching `.chip` / `.chip.on` in `Notes.dc.html`
    - `primaryButton(Context, String)`: indigo, white, 14 dp radius, 52 dp tall
  - `Anim`:
    - `on(Context)`
    - `shake(View)`: translationX 0, −7, 7, −5, 5, 0 dp over 400 ms
    - `pop(View)`: scale 1 → 1.035 → 1 over 350 ms
    - `rise(View, long delay)`: alpha 0 → 1 with translationY 12 dp → 0 over 500 ms
    - `floatUp(TextView)`: the XP label, translationY 6 dp → −18 dp and alpha 0 → 1 → 0 over 900 ms
    - `grow(View, boolean vertical, long delay)`
    - `sheetIn(View)` / `sheetOut(View)`
    - `cardIn(View)`: translationX 40 dp with rotation 2° → 0 over 350 ms
  - `RingView`: `setProgress(float 0..1, boolean animate)`, a 1.1 s `cubic-bezier(.2,.8,.2,1)` approximated by `PathInterpolator(.2f,.8f,.2f,1f)`, plus centre text.
  - `TickView`: `play()` draws the tick path over 300 ms.
  - `BarView`.
  - `LineChartView`: `setPoints(float[])`, drawn in over 900 ms.
  - `TabBar.attach(Activity, int selected)`: the four tabs आज / विषय / मॉक / प्रगति, with icons and layout as in `TabBar.dc.html`.
  - `BaseActivity`: paper background, light status bar, a `ScrollView` root via `setBody(View)`, and `UI.load`.

- [ ] **Step 1:** Implement the kit. Read `TabBar.dc.html` and `Practice.dc.html` `<style>` for exact sizes.
- [ ] **Step 2:** Temporarily make HomeActivity a kit demo: a ring at 0.6, chips, a card, a button that shakes, a tick button, and the tab bar.
- [ ] **Step 3:** Run `./build-apk.sh --skip-tests --install`. Expected: the demo screen renders in Mukta, and each animation plays on tap. Without a phone, this check moves to Task 12.
- [ ] **Step 4:** Commit: `feat: UI kit and animations from the canvas`.

### Task 6: Practice screen (board 4)

**Files:**
- Create: `app/src/main/java/com/cetabhyas/ui/screen/PracticeActivity.java`, `app/src/main/java/com/cetabhyas/ui/QuestionView.java`, `app/src/main/java/com/cetabhyas/exam/PracticeSet.java`
- Test: `app/src/test/java/com/cetabhyas/exam/PracticeSetTest.java`

**Interfaces:**
- Consumes: `Bank`, `Progress.record`, `Anim`, `TickView`.
- Produces:
  - `PracticeSet.build(List<Question> pool, Progress p, int size=15, Mode mode, long seed)`, with `Mode { NEW_FIRST, WRONG_ONLY, PYQ_ONLY, MIXED }`. NEW_FIRST takes unattempted questions first, then the lowest accuracy. Short-answer questions are excluded.
  - Intent extras `subject`, `topic` (nullable), `mode`.
  - `QuestionView.bind(Question, Listener)`. It renders by format:
    - statements as a numbered list
    - A/R as labelled blocks
    - match as a 2-column table
    - "सही नहीं" emphasis for EXCEPTION
  - `Listener.onAnswer(int chosen)`.

- [ ] **Step 1:** Write the failing tests:
  - `PracticeSetTest.newFirst`
  - `PracticeSetTest.excludesShortAnswer`
  - `PracticeSetTest.wrongOnly`
  - `PracticeSetTest.pyqOnly`
  - `PracticeSetTest.smallPoolReturnsAll`
- [ ] **Step 2:** Run `mvn -q test -Dtest=PracticeSetTest`. Expected: FAIL. Then implement until it passes.
- [ ] **Step 3:** Build the screen from `Practice.dc.html`:
  - top: progress bar and the "x / 15" counter
  - question card and option rows
  - **on tap:**
    - lock the options
    - a right answer gets the correct colours, `pop`, the `TickView` plays, and the "+10 XP" `floatUp`
    - a wrong answer gets the wrong colours and `shake`, and the right option turns correct and pops 150 ms later
    - the explanation card `rise`s
    - the "अगला प्रश्न" button appears
  - **end of set:** the summary with the accuracy `RingView`, XP, and the "फिर से / ग़लतियाँ दोहराएँ" buttons
  - `Progress.record` and `Store.save` run on each answer
- [ ] **Step 4:** Build and check that a 15-question set plays end to end.
- [ ] **Step 5:** Commit: `feat: practice screen with answer feedback`.

### Task 7: Subjects and Topic screens (boards 2, 3)

**Files:**
- Create: `app/src/main/java/com/cetabhyas/ui/screen/{SubjectsActivity,TopicActivity}.java`, `app/src/main/java/com/cetabhyas/exam/QuickNotes.java`
- Test: `app/src/test/java/com/cetabhyas/exam/QuickNotesTest.java`

**Interfaces:**
- Consumes: `Bank.topics`, `Bank.byTopic`, `Stats.accuracy`, `Progress.attempts`, `PracticeActivity` extras.
- Produces: `QuickNotes.forTopic(List<Question>) -> List<String>`. These are the explanations of non-short-answer questions, deduplicated, at most 40, sorted by question order.

- [ ] **Step 1:** Write the failing test `QuickNotesTest.dedupAndCap`, then implement it until it passes.
- [ ] **Step 2:** Build `SubjectsActivity` from `Subjects.dc.html`:
  - subject groups and rows
  - each row shows its coverage bar (attempted ÷ MCQs), which `grow`s
  - each row shows accuracy, with "—" for no attempts
  - a tap opens Topic
- [ ] **Step 3:** Build `TopicActivity` from `Topic.dc.html`:
  - topic rows with counts and accuracy
  - the PYQ-only toggle
  - "अभ्यास शुरू करें"
  - for `raj_*` and `ca`, a "त्वरित नोट्स" section listing `QuickNotes`
  - for other subjects, a "नोट्स पढ़ें" link to Notes (Task 10)
- [ ] **Step 4:** Build and check: Subjects → Topic → Practice → back shows updated accuracy.
- [ ] **Step 5:** Commit: `feat: subjects and topic screens`.

### Task 8: Home and Revision (boards 1, 9)

**Files:**
- Modify: `app/src/main/java/com/cetabhyas/ui/screen/HomeActivity.java`
- Create: `app/src/main/java/com/cetabhyas/ui/screen/RevisionActivity.java`, `app/src/main/java/com/cetabhyas/exam/Weakest.java`
- Test: `app/src/test/java/com/cetabhyas/exam/WeakestTest.java`

**Interfaces:**
- Consumes: `Plan`, `Progress`, `Bank`, `RingView`, `TabBar`.
- Produces: `Weakest.topic(Bank, Progress, int minAttempts=5) -> String[]{subjectCode, topic, accuracyText, questionsLeft}` or null.

- [ ] **Step 1:** Write the failing tests:
  - `WeakestTest.picksLowestAccuracyWithEnoughAttempts`
  - `WeakestTest.nullWhenNoData`

  Then implement until they pass.
- [ ] **Step 2:** Build Home from `Main.dc.html`:
  - date line and greeting
  - streak badge
  - exam card: countdown, syllabus coverage %, mocks done x / 10
  - the 3-phase strip with the current phase highlighted
  - goal `RingView` (done / goal) with the "N प्रश्न और…" line, today's XP, accuracy and minutes
  - "जारी रखें" (last subject and topic)
  - **today's plan:**
    - due revisions (count, ~minutes), which opens Revision
    - weakest topic, which opens Practice
    - next mock from `Plan.MOCKS`, which opens Mocks
  - Elements `rise` in a stagger of 60 ms.
- [ ] **Step 3:** Build Revision from `Revision.dc.html`:
  - the card shows the question, then "उत्तर देखें" reveals the answer and explanation
  - the two buttons "भूल गया" → `Rating.AGAIN` and "याद था" → `Rating.GOOD`
  - the next card comes in with `cardIn`
  - the end screen uses the `pop` badge
- [ ] **Step 4:** Build and check the countdown reads 32 on 15 Dec, and that a wrong practice answer appears in Revision.
- [ ] **Step 5:** Commit: `feat: home and spaced revision`.

### Task 9: Mock plan, live mock and analysis (boards 6, 7, 8)

**Files:**
- Create: `app/src/main/java/com/cetabhyas/ui/screen/{MocksActivity,MockLiveActivity,MockAnalysisActivity}.java`

**Interfaces:**
- Consumes: `Plan.MOCKS`, `Bank.mock`, `MockSession`, `Scoring`, `Progress.mocks`, `LineChartView`, `BarView`.

- [ ] **Step 1:** Build `MocksActivity` from `Mocks.dc.html`:
  - the OMR / ऐप segmented switch, with its explanatory note copied verbatim
  - the dated rows with the done, next, later, rest and exam styles
  - done rows show marks to 2 decimals
  - a tap starts or resumes a mock
- [ ] **Step 2:** Build `MockLiveActivity` from `MockLive.dc.html`:
  - header with the timer (mm:ss, turning saffron under 10 min)
  - question view without feedback
  - A–E bubbles, with E labelled "अनुत्तरित"
  - mark for review
  - the palette sheet (`sheetIn`) colour-coded answered / E / marked / blank
  - during the E phase, only E can be set on blank questions
  - auto-submit when the time ends
  - the submit dialog shows the unbubbled count and the 10% warning
  - the session is saved on each change and in `onPause`
  - OMR mode shows the bubble grid of all 150 instead of one question at a time
- [ ] **Step 3:** Build `MockAnalysisActivity` from `MockAnalysis.dc.html`:
  - marks / 300
  - right, wrong, E and unbubbled tiles
  - subject bars that `grow`
  - a trend `LineChartView` over submitted mocks
  - a mistakes list with explanations
  - "ग़लतियाँ अभ्यास करें", which sends the wrong ids to Revision
- [ ] **Step 4:** Build and check a full mock with a few answers. The analysis marks must equal `Scoring`, and killing the app mid-mock must resume it.
- [ ] **Step 5:** Commit: `feat: OMR-style mocks with analysis`.

### Task 10: Notes (board 5)

**Files:**
- Create: `tools/notes_index.swift`, which uses PDFKit outline, else a text search for "अध्याय N" per page.
- Create: `app/src/main/assets/notes/*.pdf` (the 14 PDFs, copied by `tools/copy_notes.sh`), `app/src/main/assets/notes_index.tsv` (`subjectCode\tfile\tchapterNo\ttitle\tpage`), `app/src/main/java/com/cetabhyas/ui/screen/{NotesActivity,PdfActivity}.java`, `app/src/main/java/com/cetabhyas/data/NotesIndex.java`
- Test: `app/src/test/java/com/cetabhyas/data/NotesIndexTest.java`

**Interfaces:**
- Produces: `NotesIndex.parse(Reader)` and `chapters(String subjectCode) -> List<Chapter{file,no,title,page}>`. Intent extras for `PdfActivity`: `file`, `page`.

- [ ] **Step 1:** Generate `notes_index.tsv` with the swift tool. Then check each subject has ≥ 1 chapter and that the page numbers increase.
- [ ] **Step 2:** Write the failing test `NotesIndexTest.parsesAndGroups`, then implement until it passes.
- [ ] **Step 3:** Build `NotesActivity` from `Notes.dc.html`:
  - subject chips
  - the "पढ़ना जारी रखें" card from `Progress.pdfPage`
  - the chapter list with done / mid / todo dots, from topic attempts
- [ ] **Step 4:** Build `PdfActivity`:
  - copy the asset to `cacheDir` once
  - `PdfRenderer`, rendering pages lazily in a `ListView` at screen width
  - save the page on scroll
- [ ] **Step 5:** Build and check that opening a chapter lands on its page, and that reopening resumes.
- [ ] **Step 6:** Commit: `feat: offline notes reader`.

### Task 11: Progress, settings and reminders (board 10)

**Files:**
- Create: `app/src/main/java/com/cetabhyas/ui/screen/{ProgressActivity,SettingsActivity}.java`, `app/src/main/java/com/cetabhyas/alarm/{Reminder,ReminderReceiver,BootReceiver}.java`, which are blueprint's alarm classes adapted.

**Interfaces:**
- Consumes: `Progress.days`, `Stats`, `WeekBars` (use `BarView`), `RingView`.

- [ ] **Step 1:** Build `ProgressActivity` from `Progress.dc.html`:
  - the 7-day bars `grow` up
  - the overall accuracy ring
  - a per-subject accuracy list, weakest first
  - the streak calendar of the last 5 weeks
  - mocks taken and best score
- [ ] **Step 2:** Build `SettingsActivity`, reached from the Progress header:
  - daily goal (30–120, step 10)
  - reminder on/off and time
  - "प्रगति रीसेट", behind a confirmation dialog
- [ ] **Step 3:** Port the reminder classes. The notification text is "आज के N प्रश्न बाकी हैं", and it is skipped when the goal is already met.
- [ ] **Step 4:** Build and check: the reminder fires at a set time (set it 2 minutes ahead).
- [ ] **Step 5:** Commit: `feat: progress, settings and daily reminder`.

### Task 12: Release build and canvas check

**Files:**
- Modify: `README.md` (build, install and data refresh: `python3 tools/pack_bank.py`, `tools/copy_notes.sh`)

- [ ] **Step 1:** Run `cd app && ./build-apk.sh`. Expected: all tests pass and the APK is about 55 MB.
- [ ] **Step 2:** Install on the user's phone (`--install`) or an emulator if they approved one. Screenshot each of the 11 screens next to its canvas board, then fix differences in spacing, copy and colour.
- [ ] **Step 3:** Run through the Review Focus list by hand on the device.
- [ ] **Step 4:** Commit: `chore: release build`.
