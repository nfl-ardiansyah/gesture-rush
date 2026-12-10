# Tebak Gaya — Offline Classroom Charades App

*   **Author:** paijo
*   **Status:** Proposed
*   **Date:** 2026-12-10

--------------------------------------------------------------------------------

## Overview

Tebak Gaya is a 100% offline, full-English native Android application built with Kotlin, Jetpack Compose, and Material 3. It is designed for English teachers and tutors running two-team classroom charades for students aged 6 to 18. The app manages match setup (team names, timer in seconds, round count, difficulty tier, and Single or 2-category Mix Mode across 18 categories), turn rotation, skip limits, privacy handoffs, and team scoring while displaying bundled offline English word cards with illustrations.

## The Problem

English teachers running charades in classrooms currently rely on paper slips, whiteboards, or consumer party-game apps. Paper slips require manual preparation and lack visual cues for younger learners (ages 6–9). Consumer charades apps require internet access, show ads, lack age-graded English vocabulary tiers, use forehead-tilt ("Heads Up") controls ill-suited for young children, and do not enforce a structured two-team, one-word-per-turn classroom rotation.

This design solves the problem with a zero-network, single-Activity Android app that bundles a 791-card illustrated English catalog across 18 categories and 3 difficulty tiers (`Easy`, `Medium`, `Hard`), driven by a deterministic, unit-testable match engine and classroom-safe Material 3 UI.

## Goals

*   Deliver a 100% offline, full-English native Android Material 3 app with zero `INTERNET` permission.
*   Support 18 vocabulary categories with 791 total cards (`17 regular categories × 3 tiers × 15 words + 26 split Alphabet letters`), each paired with a bundled 512×512 WebP illustration (or CC0 real-photo build-time failover).
*   Enable fast teacher setup for exactly 2 custom-named teams, typed turn duration in seconds (`10`–`300s`), typed round count (`1`–`20`), difficulty tier (`Easy`, `Medium`, `Hard`), and `Single Category` or 2-category `Mix Mode`.
*   Enforce deterministic cross-team turn rules: `N` turns per half (Half 1: Team 1 guesses & scores while Team 2 acts for `N` consecutive turns → Role Swap screen → Half 2: Team 2 guesses & scores while Team 1 acts for `N` consecutive turns); Pass-the-Phone privacy gate naming Actor vs. Guesser team before every turn; **Correct** awards `+1` point to the Guessing Team and immediately ends the turn; **Time Up** awards `0` points and ends the turn; **Skip** replaces the word up to 5 times per turn without resetting remaining time.
*   Prevent classroom failure modes: skipped-card recycling before repeating guessed cards, Portrait lock, `FLAG_KEEP_SCREEN_ON`, 500ms Skip debounce, Back-press confirmation, drift-free timer via `SystemClock.elapsedRealtime()`, and auto-pause privacy curtain on backgrounding.
*   Enforce catalog and asset integrity at build time via an automated Gradle verification task and JVM unit tests covering the match engine and deck manager.

## Non-Goals

*   Online multiplayer, accounts, cloud sync, analytics, or runtime image downloading.
*   `Super Heroes` category (excluded to avoid copyright and Play Store takedown risk).
*   Support for 3 or more teams in a single match.
*   Accelerometer/tilt ("Heads Up") gesture controls.
*   In-app custom word/image creation or editing by users (deferred from v1).
*   Non-English UI localization.

## Open Questions

None at this stage—all product, content, and gameplay boundaries were resolved during brainstorming.

## Critical User Journeys (CUJs)

### CUJ 1: Teacher Configures and Starts a Mix-Mode Match

*   **Given**: The app is launched offline on a teacher's Android device on the Setup screen.
*   **When**: The teacher enters team names (`Eagles` and `Tigers`), selects `Easy` difficulty, types `45` seconds for the timer and `5` rounds per team, switches to `Mix Mode`, selects `Animal` and `Foods` (seeing `30 cards available`), and taps **Start Match**.
*   **Then**: The app shuffles all 30 Easy cards from `Animal` and `Foods` into a single deck, initializes both teams at 0 points, and transitions to the Pass-the-Phone privacy gate for `Half 1 of 2 • Turn 1 of 5` displaying **Actor (Hold Phone): Tigers** and **Guesser (+1 pt): Eagles**.

### CUJ 2: Active Cross-Team Pair Plays a Turn with Skips and a Correct Guess

*   **Given**: The app is on the Pass-the-Phone privacy gate for `Half 1 of 2 • Turn 1 of 5` (`Actor: Tigers`, `Guesser: Eagles`).
*   **When**: The actor from `Tigers` takes the phone, taps **I'm Ready**, sees the word and illustration, taps **Skip** twice (skip counter decrements `5 → 3`, word changes each time, timer keeps counting down), acts out the third word, and the guesser from `Eagles` answers correctly so the actor taps **Correct (+1 Eagles)**.
*   **Then**: `Eagles` (the Guessing Team) receives `+1` point, the turn ends immediately without waiting for the timer to reach 0, the two skipped cards are queued in `skippedRecycleQueue`, brief turn feedback is shown, and the app advances to the Pass-the-Phone gate for `Half 1 of 2 • Turn 2 of 5` (same team roles until all 5 turns of Half 1 finish).

### CUJ 3: Role Swap, Auto-Pause Recovery, Timeout, and Match Completion

*   **Given**: `Eagles` has finished Turn 5 of 5 in Half 1; the app displays the **Swap Roles!** interstitial (`Actor: Eagles • Guesser: Tigers`), and the class progresses to `Half 2 of 2 • Turn 5 of 5`.
*   **When**: An incoming notification backgrounds the app (triggering auto-pause and the privacy curtain), the teacher resumes the app and taps **Resume**, and the timer subsequently reaches `0`.
*   **Then**: No time is lost while backgrounded, the word stays hidden until resumed, timeout triggers a buzzer + haptic feedback, awards `0` points to `Tigers`, ends the final turn, and transitions to the Match Summary screen displaying final scores, the winner (or tie), and **Play Again** / **New Setup** buttons.

## Technical Plan (Architecture)

### 1. Platform Stack & Layering

The app is a single-module, single-Activity native Android application built with **Kotlin**, **Jetpack Compose**, and **Material 3** (`minSdk = 26`, `targetSdk = 35`). It declares **zero `INTERNET` permission** in `AndroidManifest.xml`, guaranteeing offline operation and privacy by construction.

```text
+-------------------------------------------------------------------+
|                        UI Layer (Compose M3)                      |
|  SetupScreen | TurnHandoffScreen | RoleSwapScreen                 |
|  ActiveTurnScreen (+ PauseCurtain) | TurnResultScreen | Summary   |
+-------------------------------------------------------------------+
                                  |
                                  v  (StateFlow<MatchUiState>, Events)
+-------------------------------------------------------------------+
|                   Presentation Layer (Android)                    |
|  MatchViewModel (SavedStateHandle, elapsedRealtime Timer,         |
|  Lifecycle Auto-Pause, SoundEffectPlayer, Haptics)                |
+-------------------------------------------------------------------+
                   |                              |
                   v                              v
+-----------------------------------+  +----------------------------+
|   Domain Layer (Pure Kotlin JVM)  |  |        Data Layer          |
|  MatchEngine (pure state reducer) |  |  CatalogRepository (JSON)  |
|  DeckManager (2-queue recycle)    |  |  SettingsStore (DataStore) |
|  Models (MatchConfig, WordCard)   |  |  assets/catalog.json       |
+-----------------------------------+  |  assets/cards/**/*.webp    |
                                       +----------------------------+
```

*   **Domain Layer (`domain/`):** Pure Kotlin with zero Android framework imports so all match rules, role swaps, skip limits, and deck recycling run under fast JVM unit tests.
*   **Data Layer (`data/`):** `CatalogRepository` parses `assets/catalog.json` once using `kotlinx.serialization` and caches the 791 `WordCard` entries in memory. `SettingsStore` uses Jetpack DataStore Preferences to remember the teacher's last-used timer, rounds, difficulty, and mute state.
*   **Presentation & UI Layers (`ui/`):** A single `MainActivity` hosts Compose Navigation and `MatchViewModel`. Bundled WebP card images are decoded locally from `file:///android_asset/` via Coil with memory caching disabled for stale cards and preloading of the next card in the deck.

### 2. Match State Machine & Two-Half Role Swap

Every match follows a strict deterministic state machine driven by `MatchEngine.reduce(state, event)`:

```mermaid
stateDiagram-v2
    [*] --> Setup
    Setup --> TurnHandoff: StartMatch (Half 1, Turn 1)
    TurnHandoff --> TurnActive: ActorReady
    TurnActive --> TurnActive: Skip (skipsLeft > 0) / Pause / Resume
    TurnActive --> TurnResult: Correct (+1 Guesser) / TimeUp (0 pt)
    TurnResult --> TurnHandoff: NextTurn (turn < N)
    TurnResult --> RoleSwap: EndOfHalf1 (half == 1 && turn == N)
    RoleSwap --> TurnHandoff: StartHalf2 (Half 2, Turn 1)
    TurnResult --> MatchSummary: EndOfMatch (half == 2 && turn == N)
    MatchSummary --> TurnHandoff: PlayAgain (same config)
    MatchSummary --> Setup: NewSetup
```

*   **Role Assignment Invariant:**
    *   In `Half 1` (`half = 1`, `turnInHalf = 1..N`): `guesserTeam = Team 1`, `actorTeam = Team 2`.
    *   In `Half 2` (`half = 2`, `turnInHalf = 1..N`): `guesserTeam = Team 2`, `actorTeam = Team 1`.
    *   `Correct` always increments `scores[guesserTeam]` by `1` and immediately transitions `TurnActive → TurnResult`.
*   **Race Condition Guard:** Each `TurnActive` state carries a monotonically increasing `turnId: Int`. Terminal events (`Correct(turnId)` and `TimeUp(turnId)`) are ignored if `event.turnId != state.turnId` or if the state is not `TurnActive`. Whichever event arrives first wins atomically.

### 3. DeckManager Two-Queue Recycle Algorithm

To support up to `5` skips per turn without deadlocking or repeating guessed cards prematurely in long Single-Category matches, `DeckManager` maintains three collections:

1.  `freshDeck: ArrayDeque<WordCard>` — initialized with all matching cards (Single Category = 15 cards, or 8–9 for Alphabet; Mix Mode = 23–30 cards) shuffled via injectable `Random`.
2.  `skippedRecycleQueue: ArrayDeque<WordCard>` — cards skipped during turns (never guessed).
3.  `resolvedCards: MutableList<WordCard>` — cards finished via `Correct` or `TimeUp`.

**Draw Policy:**
*   Pop from `freshDeck`.
*   If `freshDeck` is empty and `skippedRecycleQueue` is non-empty: move and shuffle `skippedRecycleQueue` into `freshDeck`, then pop.
*   If both are empty: move and shuffle `resolvedCards` into `freshDeck`, emit a one-shot `DeckReshuffled` snackbar event, and pop.
*   On `Skip`: push the current card to `skippedRecycleQueue` and draw the next card (avoiding drawing the exact same card back-to-back when deck size > 1).

### 4. Offline Catalog Schema & Asset Verification Pipeline

All 791 cards are declared in `app/src/main/assets/catalog.json`:

```json
{
  "schemaVersion": 1,
  "cards": [
    {
      "id": "animal_easy_01",
      "word": "Elephant",
      "category": "ANIMAL",
      "difficulty": "EASY",
      "assetPath": "cards/animal/animal_easy_01.webp",
      "assetType": "ILLUSTRATION",
      "license": "CC0-1.0",
      "attribution": "Generated / Open-Source Asset"
    }
  ]
}
```

*   **Asset Spec:** 512×512 lossy WebP (`q = 80`), target 15–35 KB per file (hard cap `< 60 KB` per file, `< 50 MB` total across all 791 files).
*   **Build-Time Failover:** Where an illustration does not clearly depict a word, a bundled CC0 real photo is stored in the same WebP format with `"assetType": "PHOTO_FAILOVER"` and rendered inside the same Material 3 rounded card frame.
*   **Gradle Verification Task (`verifyCatalogAssets`):** Runs before `preBuild` and fails the build if:
    *   Category count ≠ 18 or card counts deviate from `15/tier` for the 17 regular categories and `9/9/8 = 26` for `ALPHABET`.
    *   Any `id` is duplicated or any `assetPath` is missing from `assets/`.
    *   Any orphan `.webp` file exists in `assets/cards/` not referenced by `catalog.json`.
    *   Any file exceeds `60 KB` or total asset size exceeds `50 MB`.
    *   Any card is missing non-blank `license` or `attribution` fields (surfaced in the in-app Credits dialog).

### 5. Classroom Ergonomics, Timer & Lifecycle Handling

*   **Drift-Free Timer:** When a turn starts or resumes, `MatchViewModel` records `deadlineElapsedMs = SystemClock.elapsedRealtime() + remainingMs`. A coroutine ticks every `100ms` to compute `remainingMs = (deadlineElapsedMs - elapsedRealtime()).coerceAtLeast(0)`.
*   **Auto-Pause Privacy Curtain:** Observing `Lifecycle.Event.ON_PAUSE` while in `TurnActive` immediately freezes `remainingMs` and sets `isPaused = true`, covering the word and illustration with a full-screen Material 3 privacy scrim until the actor taps **Resume**.
*   **Orientation & WakeLock:** `MainActivity` locks orientation to `portrait` during gameplay. `WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON` is enabled strictly while in `TurnActive` (not paused) and cleared on pause or turn end.
*   **Input Safety:** `Skip` and `I'm Ready` enforce a `500ms` tap debounce; system Back press during an active match opens an "End Match?" confirmation dialog.
*   **Audio & Haptics:** `SoundEffectPlayer` preloads four lightweight OGG clips in `res/raw/` (`sfx_tick.ogg` for the final 5 seconds, `sfx_correct.ogg`, `sfx_timeup.ogg`, `sfx_skip.ogg`) using `SoundPool`, paired with Android haptic feedback and gated by a top-bar mute toggle.

## Alternatives Considered

### Alternative A: Include `Super Heroes` Category (Trademarked Characters or IP-Free Archetypes)

*   **Pros**: Familiar pop-culture theme that excites students aged 6–18.
*   **Cons**: Trademarked characters (Spider-Man, Batman, etc.) create high copyright and Google Play takedown risk; IP-free archetypes add extra curation scope.
*   **Reason for Rejection**: Rejected by author: excluded entirely from the 18-category list to eliminate copyright and Play Store takedown risk.

### Alternative B: A–Z Phonics Anchor Words for `Alphabet` (e.g., *A — Astronaut*)

*   **Pros**: Easier to mime concrete objects than abstract letter shapes.
*   **Cons**: Duplicates vocabulary already covered by other noun categories (Animal, Job, Foods, Objects in School).
*   **Reason for Rejection**: Rejected by author: `Alphabet` will use the 26 pure A–Z letters split across Easy (`9`), Medium (`9`), and Hard (`8`) with body-pose visual cues.

### Alternative C: Smaller v1 Catalog (5 Words/Tier = 281 Cards or 10 Words/Tier = 536 Cards)

*   **Pros**: Smaller APK footprint (~8–18 MB) and faster initial asset curation.
*   **Cons**: Exhausts Single-Category decks rapidly when teachers run 5–10+ turns per half with up to 5 skips per turn.
*   **Reason for Rejection**: Rejected by author: selected 15 words/tier across 17 regular categories plus 26 Alphabet letters (`791` total cards) to maximize replayability and minimize repeats.

### Alternative D: Runtime Online Image Fetching (Wikimedia / Unsplash APIs)

*   **Pros**: Minimizes APK install size and avoids bundling image files.
*   **Cons**: Fails in offline classrooms, introduces network latency between skips, risks broken URLs, and exposes 6-year-olds to unvetted external content.
*   **Reason for Rejection**: Rejected by author: the app must operate 100% offline in classrooms with zero `INTERNET` permission.

### Alternative E: Room / SQLite Database for the Word Catalog

*   **Pros**: Familiar Android persistence pattern with SQL query support.
*   **Cons**: Adds schema migration boilerplate, KSP codegen overhead, and instrumented test complexity for a static, read-only 791-row dataset.
*   **Reason for Rejection**: Rejected: a bundled `assets/catalog.json` parsed once via `kotlinx.serialization` into an in-memory map is simpler, faster, and testable on the plain JVM.

### Alternative F: Alternating Team Roles Every Turn & Multi-Word Turns (Heads Up Style)

*   **Pros**: Matches consumer party-game conventions.
*   **Cons**: Breaks classroom pair rotation where all `N` students on Team 1 finish guessing before swapping roles with Team 2; multi-word turns let one fast pair dominate the clock.
*   **Reason for Rejection**: Rejected by author: each turn is 1 word (Correct immediately ends the turn), and Team 1 completes all `N` guessing turns before teams swap roles for Team 2's `N` turns.

### Alternative G: Support for 3 or More Teams

*   **Pros**: Accommodates larger classrooms split into 3–4 groups.
*   **Cons**: Complicates cross-team Actor/Guesser pairing and doubles setup friction for teachers.
*   **Reason for Rejection**: Rejected by author: matches are fixed to exactly 2 teams to keep setup fast and cross-team pairing symmetric.

--------------------------------------------------------------------------------

## Non-Functional Requirements

*   **Privacy & Safety:** Zero `INTERNET` permission, zero analytics/telemetry SDKs, zero ads, and strictly kid-safe vocabulary/imagery across all 791 cards (safe for minors aged 6–18 and school-managed devices).
*   **Storage & APK Budget:** Bundled 512×512 lossy WebP assets must stay under `60 KB` per file and `< 50 MB` total (target ~20–30 MB for all 791 cards), enforced automatically by the `verifyCatalogAssets` Gradle task.
*   **Performance & Responsiveness:** Cold launch to Setup screen `< 1.5s`; card transition on `Skip` or `I'm Ready` `< 100ms` (aided by preloading the next card's WebP bitmap in Coil); timer tick jitter `< 100ms` via `SystemClock.elapsedRealtime()`.
*   **Accessibility & Classroom Readability:** Minimum `48dp × 48dp` touch targets on all action buttons, Material 3 high-contrast light/dark color roles, large display typography for the English word, and full-screen privacy curtains on handoff/pause.

--------------------------------------------------------------------------------

### Additional Resources

*   [PRD.md](../PRD.md) — Product Requirements Document covering user roles, 18-category breakdown, gameplay rules, and v1 acceptance criteria.

### Future Improvements

*   **Custom Teacher Word Decks:** Allow teachers to add or import custom English vocabulary packs (CSV/JSON + local images) for specific lesson units.
*   **Pronunciation Audio (Offline TTS):** Optional Android Text-to-Speech pronunciation button on the Turn Result screen so students hear correct English pronunciation after each turn.
*   **Match History Log:** Save past classroom match results locally in DataStore/JSON so teachers can review vocabulary words that were frequently skipped.

--------------------------------------------------------------------------------

## Detailed Implementation Plan

All paths below are relative to the project root (`tebak-gaya/`), using Android package `com.tebakgaya.app`.

### Target Files to Create

#### 1. Gradle & Project Configuration (Create)

*   `settings.gradle.kts` — Configures plugin repositories (`google()`, `mavenCentral()`), root project name (`TebakGaya`), and includes `:app`.
*   `build.gradle.kts` — Declares root plugins (`android.application`, `kotlin.android`, `kotlin.compose`, `kotlin.serialization`) via version catalog aliases with `apply false`.
*   `gradle/libs.versions.toml` — Centralizes dependency versions: AGP 8.7+, Kotlin 2.1+, Compose BOM (Material 3), Navigation Compose, Lifecycle ViewModel Compose, `kotlinx-serialization-json`, Coil 3 (`coil-compose`), DataStore Preferences, JUnit 5 / JUnit 4, Truth/AssertJ, and Kotlin Coroutines Test.
*   `gradle.properties` — Enables AndroidX, non-transitive R classes, Kotlin incremental builds, and adequate JVM heap for asset verification.
*   `app/build.gradle.kts` — Configures `com.tebakgaya.app`, `minSdk = 26`, `targetSdk = 35`, `compileSdk = 35`, Compose build feature, dependencies, and registers the custom `verifyCatalogAssets` Gradle task hooked into `preBuild`.
*   `buildSrc/src/main/kotlin/VerifyCatalogAssetsTask.kt` (or Gradle Kotlin script plugin `gradle/verify-catalog.gradle.kts`) — Build-time verification task that parses `app/src/main/assets/catalog.json` and enforces: 18 categories, exact counts (`15/tier` for 17 regular categories + `9/9/8 = 26` for `ALPHABET` = 791 total), unique card IDs, zero missing `.webp` files, zero orphan `.webp` files in `assets/cards/`, `< 60 KB` per asset, `< 50 MB` total asset size, and non-blank `license` + `attribution` fields.

#### 2. Android Manifest & App Entry (Create)

*   `app/src/main/AndroidManifest.xml` — Declares **zero `INTERNET` permission**, registers `MainActivity` with `android:screenOrientation="portrait"`, and configures launcher icon and English app label (`Tebak Gaya`).
*   `app/src/main/java/com/tebakgaya/app/MainActivity.kt` — Single `ComponentActivity` hosting `TebakGayaTheme`, edge-to-edge display, `FLAG_KEEP_SCREEN_ON` toggling bound to active unpaused turns, and `TebakGayaNavHost`.
*   `app/src/main/res/values/strings.xml` — Full-English UI strings (setup labels, role badges, buttons, confirmation dialogs, error/validation messages, credits title).
*   `app/src/main/res/raw/sfx_tick.ogg`, `sfx_correct.ogg`, `sfx_timeup.ogg`, `sfx_skip.ogg` — Four lightweight bundled offline classroom sound effects.

#### 3. Domain Layer — Pure Kotlin, Zero Android Imports (Create)

*   `app/src/main/java/com/tebakgaya/app/domain/model/Category.kt` — Enum of all 18 categories (`HEALTH_AND_MEDICINE`, `JOB`, `TRANSPORTATION`, `ANIMAL`, `SPORT_AND_EQUIPMENT`, `CRIME_AND_CRIMINALS`, `NUMBERS`, `COLORS`, `ALPHABET`, `SEASON_AND_WEATHER`, `BODY_PARTS`, `TOYS`, `OBJECTS_IN_SCHOOL`, `PLACES`, `FOODS`, `CLOTHES`, `FAMILY_MEMBERS`, `VERB`) with English display names and asset folder slugs.
*   `app/src/main/java/com/tebakgaya/app/domain/model/Difficulty.kt` — Enum (`EASY`, `MEDIUM`, `HARD`) with English display labels and age-range guidance strings.
*   `app/src/main/java/com/tebakgaya/app/domain/model/WordCard.kt` — Immutable data class (`id`, `word`, `category`, `difficulty`, `assetPath`, `assetType`, `license`, `attribution`) and `AssetType` enum (`ILLUSTRATION`, `PHOTO_FAILOVER`).
*   `app/src/main/java/com/tebakgaya/app/domain/model/MatchConfig.kt` — Immutable setup configuration (`team1Name`, `team2Name`, `turnDurationSeconds`, `roundsPerTeam`, `difficulty`, `deckMode: DeckMode` sealed as `Single(Category)` or `Mix(Category, Category)`), plus `validate(): List<SetupValidationError>` enforcing non-blank trimmed names (≤ 24 chars), timer `10..300`, rounds `1..20`, and 2 distinct categories in Mix Mode.
*   `app/src/main/java/com/tebakgaya/app/domain/model/MatchState.kt` — Sealed hierarchy representing all phases (`Setup`, `TurnHandoff`, `TurnActive`, `TurnResult`, `RoleSwap`, `MatchSummary`), `TeamId` (`TEAM_1`, `TEAM_2`), `TurnOutcome` (`CORRECT`, `TIME_UP`), and `MatchEvent` sealed inputs (`StartMatch`, `ActorReady`, `Skip(turnId)`, `Pause(turnId)`, `Resume(turnId)`, `MarkCorrect(turnId)`, `TimeUp(turnId)`, `ProceedNext`, `PlayAgain`, `ReturnToSetup`).
*   `app/src/main/java/com/tebakgaya/app/domain/engine/DeckManager.kt` — Manages `freshDeck`, `skippedRecycleQueue`, and `resolvedCards` with injectable `Random`. Implements `drawNext()`, `skipCurrent(card)`, `resolveCurrent(card)`, and `wasReshuffled` signaling so skipped cards always recycle before guessed cards repeat.
*   `app/src/main/java/com/tebakgaya/app/domain/engine/MatchEngine.kt` — Pure deterministic reducer implementing the two-half cross-team state machine (`Half 1: Team 1 guesses, Team 2 acts` → `RoleSwap` → `Half 2: Team 2 guesses, Team 1 acts`), awarding `+1` exclusively to `guesserTeam`, enforcing max `5` skips/turn, and guarding terminal events by `turnId`.

#### 4. Data Layer & Bundled Offline Catalog (Create)

*   `app/src/main/java/com/tebakgaya/app/data/CatalogRepository.kt` — Reads and decodes `assets/catalog.json` via `kotlinx.serialization`, caches cards by `(Category, Difficulty)` in memory, exposes `cardsFor(deckMode, difficulty): List<WordCard>`, `cardCountFor(deckMode, difficulty): Int`, and `attributions(): List<AssetAttribution>` for the Credits dialog.
*   `app/src/main/java/com/tebakgaya/app/data/SettingsStore.kt` — Jetpack DataStore Preferences wrapper persisting last-used `turnDurationSeconds`, `roundsPerTeam`, `difficulty`, and `isMuted` across app restarts.
*   `app/src/main/assets/catalog.json` — Complete 791-card English vocabulary manifest across all 18 categories and 3 tiers following the content policy (kid-safe Crime tiers, iconic-object Colors, concept-tiered Numbers, 26 split Alphabet letters with body-pose cues).
*   `app/src/main/assets/cards/<category_slug>/<card_id>.webp` — 791 bundled 512×512 lossy WebP visual assets (`q=80`, `< 60 KB` each) generated/curated with build-time CC0 real-photo failover where needed.
*   `tools/asset_pipeline/prepare_assets.py` — One-time developer helper script (outside APK) to resize, center-crop, convert source illustrations/CC0 photos to 512×512 WebP (`q=80`), and validate manifest alignment during asset curation.

#### 5. Presentation & Material 3 UI Layer (Create)

*   `app/src/main/java/com/tebakgaya/app/ui/theme/Theme.kt`, `Color.kt`, `Type.kt` — Expressive Material 3 color scheme (high-contrast light & dark modes) and large classroom-readable typography scale.
*   `app/src/main/java/com/tebakgaya/app/ui/audio/SoundEffectPlayer.kt` — `SoundPool` wrapper preloading the 4 `res/raw/` OGG clips with mute support and clean `release()` lifecycle hook.
*   `app/src/main/java/com/tebakgaya/app/ui/MatchViewModel.kt` — Holds `StateFlow<MatchUiState>`, delegates state transitions to `MatchEngine`, runs the `SystemClock.elapsedRealtime()` countdown loop (`100ms` tick interval, triggering last-5-second ticks and `TimeUp(turnId)`), handles `onAppPaused()` auto-pause, enforces `500ms` debounce on `Skip` and `I'm Ready`, triggers `SoundEffectPlayer` + haptics, and saves critical match fields in `SavedStateHandle`.
*   `app/src/main/java/com/tebakgaya/app/ui/screens/SetupScreen.kt` — Material 3 teacher setup screen: 2 editable team name `OutlinedTextField`s, `Single` / `Mix Mode` segmented toggle, 18-category selectable `FilterChip` grid (enforcing 1 or 2 selections), `Easy` / `Medium` / `Hard` segmented selector, typed seconds input with quick presets (`30s`, `60s`, `90s`), typed rounds-per-team input with `N × 2` turn helper text, live card count badge, Credits icon button, and validated **Start Match** CTA.
*   `app/src/main/java/com/tebakgaya/app/ui/screens/TurnHandoffScreen.kt` — Pass-the-Phone privacy gate showing `Half X of 2 • Turn Y of N`, prominent role cards (`Actor — Hold Phone: [Team]` and `Guesser — +1 Point: [Team]`), live scoreboard pill, and debounced **I'm Ready** button.
*   `app/src/main/java/com/tebakgaya/app/ui/screens/ActiveTurnScreen.kt` — Displays active role badges, large countdown timer (visual urgency color in final 5 seconds), `ElevatedCard` with 512×512 WebP illustration and large English word, **Correct (+1 `[Guesser Team]`)** primary button, **Skip (`X/5 left`)** secondary tonal button, top-bar **Pause** & **Mute** buttons, `PauseCurtainOverlay` (full-screen privacy scrim hiding word/image when paused), and `BackHandler` "End Match?" confirmation dialog.
*   `app/src/main/java/com/tebakgaya/app/ui/screens/TurnResultScreen.kt` — Displays turn outcome (`+1 Point for [Guesser Team]!` or `Time's Up!`), reveals the played word + thumbnail, shows updated team scores, and provides **Next Turn** / **Swap Roles** / **See Results** CTA.
*   `app/src/main/java/com/tebakgaya/app/ui/screens/RoleSwapScreen.kt` — Half-time interstitial announcing Half 1 completion, current score, and the new role assignment (`Actor: [Team 1]`, `Guesser: [Team 2]`) with **Start Half 2** CTA.
*   `app/src/main/java/com/tebakgaya/app/ui/screens/MatchSummaryScreen.kt` — Final scoreboard, winner or tie banner, and **Play Again (Same Settings)** / **New Setup** buttons.
*   `app/src/main/java/com/tebakgaya/app/ui/components/CreditsDialog.kt` — Material 3 `AlertDialog` displaying grouped open-source asset licenses and attributions read from `CatalogRepository`.

#### 6. Automated Tests (Create)

*   `app/src/test/java/com/tebakgaya/app/domain/DeckManagerTest.kt` — Verifies Single/Mix deck initialization, no back-to-back duplicates on Skip, skipped cards recycling before resolved cards, and full-deck reshuffle event emission.
*   `app/src/test/java/com/tebakgaya/app/domain/MatchEngineTest.kt` — Verifies full 2-half cross-team flow (`N` turns Half 1 → `RoleSwap` → `N` turns Half 2 → `MatchSummary`), `+1` awarded strictly to `guesserTeam`, immediate turn end on `Correct`, 5-skip cap enforcement, atomic `turnId` race guard (`Correct` vs. `TimeUp`), and `PlayAgain` reset.
*   `app/src/test/java/com/tebakgaya/app/domain/MatchConfigValidationTest.kt` — Verifies team name trimming/max length, timer bounds (`10..300`), round bounds (`1..20`), and Mix Mode requiring 2 distinct categories.
*   `app/src/test/java/com/tebakgaya/app/ui/MatchViewModelTest.kt` — Verifies drift-free timer countdown with virtual clock/coroutine dispatcher, `ON_PAUSE` auto-pause freezing remaining time, and 500ms Skip debounce.
*   `app/src/androidTest/java/com/tebakgaya/app/ui/MatchFlowUiTest.kt` — Compose UI test verifying Setup → Pass-the-Phone → Active Turn (Skip + Correct) → Role Swap → Match Summary end-to-end navigation and Back-press confirmation dialog.

### Verification Plan

*   **Asset & Catalog Integrity Check:** `./gradlew :app:verifyCatalogAssets` — Must pass with 0 missing assets, 0 orphans, 791 valid cards across 18 categories, every asset `< 60 KB`, total `< 50 MB`.
*   **Compilation & Debug APK Build:** `./gradlew :app:assembleDebug` — Clean build with zero errors and verified zero `INTERNET` permission in merged manifest.
*   **JVM Unit Tests:** `./gradlew :app:testDebugUnitTest` — 100% pass across `DeckManagerTest`, `MatchEngineTest`, `MatchConfigValidationTest`, and `MatchViewModelTest` (target ≥ 85% branch coverage on `domain/`).
*   **Static Analysis & Android Lint:** `./gradlew :app:lintDebug` — Zero error-level lint issues, zero missing accessibility labels or invalid Material 3 usages.
*   **Instrumented Compose UI Test (on emulator/device):** `./gradlew :app:connectedDebugAndroidTest` — End-to-end flow test passes in airplane mode.
*   **Manual Classroom Dry-Run:** Enable Airplane Mode on an Android device, configure a 2-round Mix Mode match, verify privacy gate hides word before **I'm Ready**, verify Skip up to 5× and disabled on 6th, verify backgrounding hides word and preserves timer, verify Role Swap screen between Half 1 and Half 2, and verify final winner/tie summary.

--------------------------------------------------------------------------------

*Drafted with EGM*
