# Product Requirements Document (PRD): Tebak Gaya

* **Author:** paijo
* **Status:** Proposed
* **Date:** 2026-12-10
* **Platform:** Android Native (Kotlin, Jetpack Compose, Material 3)
* **Language:** 100% English (UI and word catalog)
* **Connectivity:** 100% Offline (zero `INTERNET` permission)

---

## 1. Product Vision & Problem Statement

English teachers and tutors teaching students aged 6 to 18 need an interactive, screen-light classroom activity that gets students moving, speaking, and practicing English vocabulary. Existing charades apps suffer from four classroom failures:
1. They require internet connections or show ads/inappropriate content.
2. They mix adult slang with children's vocabulary without difficulty controls.
3. They use "Heads Up" forehead-tilt controls that are awkward for young children and do not support a teacher-managed two-team turn structure.
4. They lack visual illustrations on word cards, blocking early readers (ages 6–9) who cannot read unfamiliar English words quickly.

**Tebak Gaya** solves this by acting as a 100% offline classroom companion. The teacher configures two teams, timer, rounds per team, difficulty, and categories once; students play in cross-team pairs (1 actor from the Acting Team holding the phone, 1 guesser from the Guessing Team) for `N` turns, then swap team roles for the second half while the app manages turns, skips, timer, and scoring automatically.

---

## 2. Target Users & Roles

| Role | Who | Primary Responsibility |
| --- | --- | --- |
| **Game Facilitator** | English teacher / tutor | Configures teams, timer (seconds), rounds, difficulty, and categories; mediates classroom flow. |
| **Actor ("Peraga")** | Student from the Acting Team (age 6–18) | Holds the phone facing themselves, views the English word + illustration, acts it out silently for the opposing team's guesser, and taps **Skip** if stuck. |
| **Guesser ("Penebak")** | Student from the Guessing Team (age 6–18) | Watches the opposing team's actor and guesses the English word aloud to earn `+1` point for the Guessing Team before time runs out. |

---

## 3. Functional Requirements

### 3.1 Match Setup
* **Teams:** Fixed to exactly **2 teams**. Teacher can edit both team names (default: `Team 1` and `Team 2`; trimmed, non-blank, max 24 characters).
* **Difficulty Selector:** Single-select segmented control: `Easy`, `Medium`, `Hard`.
* **Turn Timer:** Teacher types duration in seconds (integer input, bounds `10`–`300` seconds, default `60`, with quick-fill chips e.g. `30s`, `60s`, `90s`).
* **Rounds per Team:** Teacher types the number of rounds per team (integer input, bounds `1`–`20`, default `5`). Helper text clarifies: `Team 1 guesses for N rounds, then teams swap roles so Team 2 guesses for N rounds (Total turns = N × 2)`.
* **Deck Mode:**
  * **Single Category:** Pick 1 of the 18 categories.
  * **Mix Mode:** Pick exactly 2 distinct categories; cards from both selected categories (at the chosen difficulty) are shuffled into one shared deck.
* **Deck Size Indicator:** Setup screen displays the exact number of available cards for the current selection (e.g., `15 cards` for Single Category, `30 cards` for Mix Mode).
* **Start Validation:** Start button is enabled only when both team names are non-blank, timer and rounds are within bounds, and the required number of categories (1 or 2) is selected.

### 3.2 Gameplay Loop & Turn Rules
* **Cross-Team Two-Half Structure:**
  * **Half 1 (Turns `1..N`):** `Team 1` is the **Guessing Team** (scores points) and `Team 2` is the **Acting Team** (holds the phone). Pairs rotate after each turn until all `N` turns are completed.
  * **Role Swap Interstitial:** After Half 1 ends, the app displays a clear **Swap Roles!** screen announcing that `Team 1` is now the **Acting Team** and `Team 2` is now the **Guessing Team**.
  * **Half 2 (Turns `1..N`):** `Team 2` is the **Guessing Team** (scores points) and `Team 1` is the **Acting Team** (holds the phone) for `N` consecutive turns.
  * A match of `N` rounds per team has `2N` total turns.
* **Pass-the-Phone Privacy Gate:** Before every turn begins, the app displays a privacy screen showing `Half X of 2 • Turn Y of N`, explicit role badges (**Actor (Hold Phone):** `[Acting Team]`, **Guesser (+1 pt):** `[Guessing Team]`), current scores, and a large **I'm Ready** button. The word is hidden and the timer does not start until tapped.
* **Active Turn Screen:**
  * Displays active role badges (`Actor` vs. `Guesser`), turn indicator, large countdown timer, English word, bundled offline illustration, **Correct (+1 `[Guessing Team]`)** button, **Skip (remaining/5)** button, **Pause** button, and **Mute** toggle.
  * **Correct:** Awards `+1` point to the **Guessing Team** and **immediately ends the turn** (does not wait for the timer to expire).
  * **Time Up:** Awards `0` points and ends the turn.
  * **Skip:** Replaces the current word with the next card from the deck for the **same pair** using the **remaining time**. Maximum **5 skips per turn**; button disables once 0 skips remain. Includes a 500ms tap debounce to prevent accidental double-skips.
  * **Pause & Auto-Pause:** Tapping Pause (or backgrounding the app via home button/phone call) freezes the timer and covers the word/illustration behind a privacy curtain until resumed.
* **Turn Result Transition:** Brief clear feedback (`+1 Point for [Guessing Team]!` or `Time's Up!`) showing the word that was played, then advancing to the next turn's Pass-the-Phone gate, the Role Swap screen (after Half 1 Turn `N`), or Match Summary (after Half 2 Turn `N`).
* **Deck Exhaustion Recovery:** Cards skipped during a turn are placed in a `skippedRecycleQueue`. If the fresh deck empties, skipped (unguessed) cards are shuffled back in first before any previously guessed card is repeated. If all cards have been guessed, the deck reshuffles with a non-blocking snackbar notice.
* **Match Summary:** Displays final scores, winner banner (or `It's a Tie!`), and two actions: **Play Again (Same Settings)** and **New Setup**.

### 3.3 Content Catalog (18 Categories, 791 Cards)
All words are in English and paired with a bundled 512×512 WebP illustration (with bundled open-source/CC0 real-photo build-time failover where an illustration is less clear).

| # | Category | Easy | Medium | Hard | Total | Content Policy Notes |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Health and Medicine | 15 | 15 | 15 | 45 | Basic symptoms/tools → clinic/treatment → anatomy/medical concepts |
| 2 | Job | 15 | 15 | 15 | 45 | Common jobs → skilled trades → specialized professions |
| 3 | Transportation | 15 | 15 | 15 | 45 | Everyday vehicles → transit/water/air → specialized/niche transport |
| 4 | Animal | 15 | 15 | 15 | 45 | Pets/farm → wild/marine → exotic/distinct behavior animals |
| 5 | Sport and Equipment | 15 | 15 | 15 | 45 | Popular sports/balls → gear/events → technical sports/moves |
| 6 | Crime and Criminals | 15 | 15 | 15 | 45 | Kid-safe cartoon cops & robbers → detective/mystery → courtroom/legal vocab |
| 7 | Numbers | 15 | 15 | 15 | 45 | Basic 1–15 → teens/tens/ordinals/quantities (Zero, Half, Dozen) → math/scale concepts (Countdown, Century, Infinity) |
| 8 | Colors | 15 | 15 | 15 | 45 | Swatch + iconic objects (Yellow + sun/banana) → secondary/shades → patterns/nuances (Striped, Camouflage, Transparent) |
| 9 | Alphabet | 9 | 9 | 8 | 26 | Pure A–Z letters split by actability with body-pose visual cues |
| 10 | Season and Weather | 15 | 15 | 15 | 45 | Sun/rain/snow → storms/seasons → climate/meteorology phenomena |
| 11 | Body Parts | 15 | 15 | 15 | 45 | Visible basic parts → joints/features → internal/specific parts |
| 12 | Toys | 15 | 15 | 15 | 45 | Classic kids' toys → puzzles/games → hobby/mechanical toys |
| 13 | Objects in School | 15 | 15 | 15 | 45 | Desk/pencil/book → classroom tools → lab/academic equipment |
| 14 | Places | 15 | 15 | 15 | 45 | Home/park/school → city buildings → landmarks/public institutions |
| 15 | Foods | 15 | 15 | 15 | 45 | Fruits/snacks → meals/cooking → international/complex dishes |
| 16 | Clothes | 15 | 15 | 15 | 45 | Shirt/shoes/hat → seasonal wear → formal/traditional/accessories |
| 17 | Family Members | 15 | 15 | 15 | 45 | Mom/dad/baby → extended family → generational/in-law roles |
| 18 | Verb | 15 | 15 | 15 | 45 | Everyday actions (Jump, Eat) → multi-step actions → expressive/abstract actions |
| | **Total** | **264** | **264** | **263** | **791** | **Super Heroes explicitly excluded** |

---

## 4. UI/UX & Non-Functional Requirements

* **Material 3 Design System:** Dynamic/expressive Material 3 components (`Scaffold`, `TopAppBar`, `FilledTonalButton`, `FilterChip`, `ElevatedCard`, `SegmentedButton`, `OutlinedTextField`), high-contrast typography readable at arm's length, 48dp+ minimum touch targets.
* **Classroom Ergonomics:**
  * Portrait-locked orientation during gameplay.
  * Screen stays awake (`FLAG_KEEP_SCREEN_ON`) during active turns.
  * Confirmation dialog on system Back press during an active match.
  * Offline SFX (last-5-second ticks, Correct chime, Time Up buzzer, Skip swoosh) + haptic feedback, with top-bar mute toggle.
* **Offline & Privacy:** Zero network calls, no `INTERNET` permission in `AndroidManifest.xml`, no analytics or tracking (safe for minors / classroom devices).
* **App Size & Performance:** Bundled assets compressed as 512×512 lossy WebP (< 60 KB per asset, total asset budget < 50 MB). Cold start to Setup screen < 1.5 seconds; card transition < 100ms.
* **Attribution:** In-app Credits/Licenses dialog accessible from the Setup screen listing open-source asset attributions.

---

## 5. Acceptance Criteria (v1)

1. Teacher can set up a 2-team match with custom names, typed timer, typed rounds, difficulty, and Single or 2-category Mix Mode without internet access.
2. Every turn starts behind the Pass-the-Phone privacy gate showing explicit Actor vs. Guesser team badges; timer starts only after tapping **I'm Ready**.
3. Pressing **Correct** adds 1 point to the Guessing Team and immediately ends the turn; pressing **Skip** swaps the word up to 5 times per turn without resetting the timer; timer expiration ends the turn with 0 points.
4. After Half 1 (`N` turns) completes, the app displays the **Swap Roles!** interstitial before starting Half 2 (`N` turns with swapped team roles).
5. Backgrounding or pausing hides the word/illustration and freezes the timer with zero drift on resume.
6. All 18 categories and all 791 cards load locally with valid bundled WebP images verified by an automated Gradle asset-integrity check.
7. Match ends cleanly after `roundsPerTeam × 2` turns with accurate final scores, winner/tie display, and rematch/new-setup options.
