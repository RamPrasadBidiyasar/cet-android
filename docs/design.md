# CET Abhyas: Android app build design

Status: draft for approval, 15 December 2026.

## What it is and why

This is a phone app for Rajasthan CET Graduation practice (exam 16–18 January 2027). It turns the question bank into a short daily habit:

- topic practice with instant right/wrong feedback and an explanation
- full OMR-style mocks with analysis
- spaced revision of past mistakes
- the notes PDFs

It has to be usable by about 25 December, which leaves three weeks of real use before the exam.

It must look and behave like the 11-artboard design canvas (`design-canvas/`, also at https://claude.ai/artifact/3TbFiSJ66ygfeK9CUZUkoo). That means the same screens, flows, copy, colours and animations.

## Goals

- All 11 canvas screens, Hindi-first, working offline from the bundled `App-Data/question_bank_v2.json` (3,750 questions).
- Exam-true mocks:
  - 150 questions, 3 h plus 10 min to fill option E
  - +2 for a right answer, −2/3 for a wrong one
  - Option E marks a question as left; a question with no bubble at all costs −2/3
  - A warning when more than 10% of the paper has no bubble
- A daily goal (60 MCQs a day by default), plus a streak, XP and the three-phase plan shown on Home.
- The feedback animations from the canvas. They stay quiet and short, with no confetti or glow, per the plain-UI preference.

## Non-goals

- No account, cloud sync, ads, analytics or network permission.
- No iOS or web build.
- No question editing inside the app.
- No AI features.

## Anti-goals (failure even if it works)

- Looks generic or Material-default instead of like the canvas.
- Any lag or jank on the answer tap, the moment that builds the habit.
- Losing progress on an app update or reinstall-over.

## Approach

We'll use **plain Android framework Java, built with Maven and `build-apk.sh`, the same stack as blueprint-android**: no AndroidX and no Gradle, JDK 11+, SDK platform 30, build-tools 30.0.3, with the signing key in `~/.config`.

Why this stack:

- You asked for an app like blueprint and wakeup.
- The SDK is already installed and the build is proven.
- The APK stays small and fast.
- Blueprint's SM-2 scheduler, streak logic, reminder alarms and store code can be reused.

Alternatives considered:

- **Kotlin + Jetpack Compose.** Rejected. It needs Gradle and AndroidX, which this machine's setup doesn't have, and it breaks from your existing apps.
- **A WebView wrapper around the canvas HTML.** This would give the closest copy of the canvas soonest. Rejected because you asked for a native app. The canvas stays the visual reference instead.

## Where it goes

The project goes in `/Users/B0296099/Documents/BE_REPOS/expirements/cet-android/`, next to blueprint-android:

- package `com.cetabhyas`
- app name "CET अभ्यास"
- output `app/dist/CET-Abhyas.apk`

## Screens (canvas board → Activity)

| Board | Activity | Key behaviour |
|---|---|---|
| 1 · आज (Home) | `HomeActivity` | Countdown to 16 Jan, today's goal ring (x/60), streak, the 3-phase plan, "अब क्या पढ़ें" (goes on like "continue watching": the chapter opened last, then its questions, then the next chapter; for a Rajasthan subject its topics one by one), and today's plan: due revisions, weakest topic, next dated mock. |
| 2 · विषय | `SubjectsActivity` | 17 subjects with progress bars (accuracy and coverage), grouped the way the canvas groups them. |
| 3 · टॉपिक | `TopicActivity` | Topics of one subject from v2 `topic`, each with its count and accuracy, plus a "only PYQ" filter and a link to the matching notes chapter. |
| 4 · अभ्यास | `PracticeActivity` | One question at a time, covering all formats (single, statements, A-R, match table, which-is-NOT). Tap shows: correct option pops and the tick draws in, a wrong option shakes, the correct one is revealed, and the explanation slides up. XP rises. Each time it asks for 10, 20, 50 or all questions, offering only sizes that fit; unseen questions come first. Timed sets (20) and Quick 10 have a fixed size. |
| 5 · नोट्स | `NotesActivity` | Subject chips, then a chapter list with "continue reading". It opens the bundled PDF at the chapter page with the platform `PdfRenderer` (no library). |
| 6 · मॉक प्लान | `MocksActivity` | The 10 mocks with their dated schedule from the canvas, plus status and score. |
| 7 · मॉक टेस्ट | `MockLiveActivity` | Timer, question palette sheet (slides up), A–E bubbles, mark-for-review, submit confirmation with the paper time left and a second look at the questions marked E. Rules as in Goals. |
| 8 · मॉक विश्लेषण | `MockAnalysisActivity` | Score out of 300, right/wrong/left/unbubbled counts, subject bars (grow in), time per section, a trend line over mocks (draws in), "practise these mistakes", and practice of all the questions left. |
| 9 · रिवीजन | `RevisionActivity` | Due wrong-answer cards in SM-2 order. Cards slide in, and the "याद था / भूल गया" ratings feed SM-2. |
| 10 · प्रगति | `ProgressActivity` | Weekly bars (grow up), accuracy ring, subject heat list, streak calendar. |
| Tab bar | `TabBar` view | Bottom bar on Home, Subjects, Mocks and Progress, as in the component board. |

## Look

These tokens are copied from the canvas into `res/values`:

| Token | Value |
|---|---|
| paper | `#F7F4EE` |
| card | `#FFFFFF` |
| line | `#E0D9CC` |
| ink | `#1C1B19` |
| indigo | `#3B3FB6` |
| correct | `#1F7A4D` on `#E3F3EA` |
| wrong | `#B83A1E` on `#FBE8E2` |
| saffron | `#E8860C` |

The rest follows the canvas: Mukta font, 14–28 px radii, and 44 dp minimum touch targets.

Each CSS keyframe maps to a framework animator or a small custom `View`:

| Canvas | Android |
|---|---|
| shake (wrong) | `ObjectAnimator` on translationX, ±7 dp |
| pop (right) | scale to 1.035 and back |
| draw (tick, lines) | custom `View` animating a `Path` with `PathMeasure` |
| ring (progress) | custom `RingView` with a `ValueAnimator` sweep |
| rise / up (cards, XP) | translationY plus alpha |
| grow (bars) | scaleX / scaleY from 0 |
| sheet (palette) | translationY from 100% |
| inA / inB (revision cards) | translationX 40 dp plus 2° rotation |

All animations stay within the canvas's durations (0.3–1.1 s). They are switched off when the system "remove animations" setting is on.

## Data

- **Bundled assets:**
  - `question_bank_v2.json` (about 3.7 MB, parsed once on a background thread)
  - `exam_pattern.json`
  - the 14 notes PDFs (about 48 MB)

  The APK will be about 55 MB. A mock is simply the `mock_paper` questions with the same `paper` value, so no mock PDFs are needed.
- **Progress:** stored in one app-private JSON file via a `Store` like blueprint's:
  - per question: attempts, last answer, SM-2 state
  - per day: count, XP, minutes
  - mock results
  - reading position per PDF

  It is written atomically, so it survives updates.
- **Option order** stays as in v2, which is already balanced. Mocks keep the paper order.
- **Rajasthan subjects have no notes PDFs.** Their Topic screen shows "त्वरित नोट्स": the v2 explanations for that topic, listed as one-line facts. This is generated in the app, with no new files.

## Habit pieces

- **Daily goal:** 60 questions a day, as on the canvas, changeable in settings (30–120). Home shows how many are left today.
- **Streak** counts days with the goal met.
- **XP:** +10 right, +2 wrong.
- **Revision:** wrong answers enter SM-2 automatically.
- **Reminder:** one daily notification at a time you choose (blueprint's alarm and boot receiver code).

## Testing

- JUnit tests run in the Maven build, covering:
  - mock scoring (all bubble cases and the 10% rule)
  - daily-goal maths
  - SM-2 and streak
  - JSON parsing of every question format
- No emulator is installed here, so on-device checks need your phone over USB (`build-apk.sh --install`). The alternative is installing the emulator system image, which is about a 1 GB download, only with your OK.

## Plan and timing

1. Skeleton: build script, theme, fonts, store, data loading, tab bar. (16–17 Dec)
2. Practice, Subjects and Topic, the core loop. (18–19 Dec)
3. Home with goal, streak and plan, then Revision. (20–21 Dec)
4. Mock Live, Analysis and the Mock plan. (22–23 Dec)
5. Notes, Progress and reminders, then a polish pass against the canvas. (24–25 Dec)

## Left to the builder

- Exact layout numbers come from the canvas files.
- The internal class split beyond the Activities above.
- Copy that the canvas does not show (error states, empty states) follows the canvas tone.

## Needs your OK before building

- **This design.**
- **Downloading the Mukta font.** That means Mukta Regular, SemiBold and Bold TTF, about 0.4 MB each, SIL Open Font License, from the official Google Fonts repository (github.com/google/fonts, `ofl/mukta`). The design uses Mukta and it is not on this Mac. Without it the app falls back to Android's built-in Noto Sans Devanagari, which looks close but not identical.
