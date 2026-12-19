# Kathirmunai v1.0.1 — Bug Triage & Root Cause Analysis

Date: 2026-12-19  
Scope: Real-device feedback on v1.0.0 (`f3345dd`). Written **before** making any code fixes.

---

## 1. Question bank appears empty / cannot practice anything

### Exact code path
1. `app/src/main/assets/packs/tnusrb-si-2023-tet.manifest.json`:
   - `total_questions = 100`, **`verified_count = 0`**, **`needs_review_count = 100`**.
2. `app/src/main/java/com/kathirmunai/AssetPackSeeder.kt` → `QuestionPackImporter.importIntoDatabase(...)`:
   - Lines 100–103 & 117–119 of `modules/data/src/main/java/com/kathirmunai/data/importer/QuestionPackImporter.kt` skip 17 rows that have blank options, importing **83** rows verbatim — **all 83 with `review_status = "needs_review"`**.
3. `modules/data/src/main/java/com/kathirmunai/data/db/Daos.kt`:
   - `getVerifiedQuestions(...)` (line 16), `getVerifiedYears(...)` (line 67), `getVerifiedSubjects(...)` (line 70), `countVerified(...)` (line 79) all enforce `review_status = 'verified'`.
   - `KathirmunaiRepository.getStats()` returns `verifiedCount = 0`, `years = []`, `subjects = []`.
4. `modules/ui/src/main/java/com/kathirmunai/ui/screens/StudyScreen.kt`:
   - `var includeNeedsReview by remember { mutableStateOf(false) }` (line 166) — **defaults to `false`** and is **not persisted**.
   - `visibleBase` filters to `reviewStatus == "verified"` → `0` items → `currentQuestion == null` → user sees the empty notice every time they open Practice.
5. `AssetPackSeeder.kt` line 51:
   - `if (repo.countImportedPacks() == 0)` — once the pack is seeded once, shipping a newer version (e.g. `1.1.0` with human-verified rows) is **silently ignored forever**.

### Root cause
- All bundled questions are unverified OCR (`needs_review = 83`, `verified = 0`), while Practice defaults to `verified`-only with an ephemeral (non-persisted) toggle that resets to OFF on every tab/app visit.
- Home/Study cards did not surface the breakdown (`verified X / unverified Y / total Z`), making the bank look empty when `verified == 0`.
- `AssetPackSeeder` had no pack-version upgrade path.

### Fix plan
- Add persisted `includeUnverified` preference (default `BuildConfig.DEBUG` in debug, `false` in release), exposed in Profile **and** Study with a clear explanation.
- Label every unverified question with `"Unverified (OCR): check the source"` plus TNUSRB year/paper/series/Q# attribution.
- Display `verified X / unverified Y / total Z` on Practice/Study and show helpful filter-specific empty states with a one-tap button to enable unverified questions.
- Add semver/version-aware pack upgrade logic in `QuestionPackImporter` / `AssetPackSeeder` (same `pack_id`, higher `version`) that updates question rows via `OnConflictStrategy.REPLACE` **without deleting or modifying** `mock_attempts`, `mock_answers`, `bookmarks`, or `syllabus_topics` (verified by unit test).

---

## 2. Mock test is unusable / not available

### Exact code path
1. `modules/ui/src/main/java/com/kathirmunai/ui/screens/StudyScreen.kt` → `MockTestTab`:
   - Lines 433 & 450: `enabled = verifiedCount > 0` disables both **Start 10-Question Drill** and **Start 20-Question Drill** buttons because `verifiedCount == 0`.
   - Line 462: the **Preview Mock** button hardcoded `allQuestions.take(15)` and bypassed `MockTestEngine.createSession(...)`, ignoring the user's `includeNeedsReview` toggle and ignoring the requested count if fewer questions matched.
   - Line 490: `MockTestEngine.evaluate(...)` was called inside `remember(active)` with a **side effect** (`onSaveMockAttempt`) inside composition — risky if recomposition triggers or state resets.
   - No notice is shown when `available < requested`.
2. `modules/exam/src/main/java/com/kathirmunai/exam/ExamEngines.kt`:
   - Line 78: `MockTestEngine.createSession(...)` unconditionally filtered to `REVIEW_VERIFIED`, even when the caller explicitly allowed unverified questions.
   - `currentIndex` navigation (Prev/Next buttons) was missing in `MockTestTab` (only horizontal palette dots existed).

### Root cause
- Both primary mock buttons are permanently disabled whenever `verifiedCount == 0`.
- `MockTestEngine.createSession` lacked an explicit `includeNeedsReview` parameter and didn't report when the pool was smaller than requested (`min(requested, available)`).
- Saving the attempt happened as a side effect inside `remember {}` rather than a `LaunchedEffect`, and Next/Prev navigation controls were missing inside an active mock.

### Fix plan
- Respect the shared `includeUnverified` preference in `MockTestEngine.createSession(..., includeNeedsReview = ...)`.
- Always run with `min(requested, available)` and show a clear notice banner when fewer questions than requested are available. Never crash or render an empty screen.
- Add clean Prev/Next + Mark for Review + Pause/Resume + Submit controls, persist completed attempts safely via `LaunchedEffect`, and show attempt history in Stats/Mock.
- Add JVM unit tests covering the full lifecycle (`start -> answer -> mark for review -> pause/resume -> timer end/auto-submit -> result -> history`).

---

## 3. Dark theme buttons and chips are not visible

### Exact code path
1. `modules/ui/src/main/java/com/kathirmunai/ui/components/GlassComponents.kt`:
   - `GlassBackdrop` dark gradient uses `#071A2B`–`#173E47`.
   - `FloatingPillBottomNav` (line 337): `pillBg = Color(0xEB0E2736)`, inactive circle background `Color(0x18FFFFFF)` over `#0E2736` (very low contrast).
   - `GlassCard` (line 115–118): translucent `BrandColors.GlassDark` (`0xBF122E3D`) / `GlassBorderDark` (`0x40FFFFFF`).
2. `modules/ui/src/main/java/com/kathirmunai/ui/screens/StudyScreen.kt`, `HomeAndStatsScreens.kt`, `AiTutorScreen.kt`, `ProfileSettingsScreen.kt`:
   - **Critical bug in `StudyScreen.kt` (line 598 & 670):** `FilterChipPill`, `SmallIconAction`, `OutlinedButton` (line 394, 461, 567), and `MockTestTab` options (line 598) use `Color(0x18103438)` or `Color(0x33FFFFFF)` with default M3 `contentColor` — **dark pine/navy text or near-invisible alpha fills on a dark `#0F2D3A` background!**
   - **Critical bug in `ProfileSettingsScreen.kt` (line 322):** `SegmentedChoice` unselected fill is `Color(0x1F103438)` — dark pine tint at 12% alpha on dark background with low visual separation.
   - **Critical bug in `Button` (`containerColor = BrandColors.DeepPine` `#103438`):** Used across `StudyScreen.kt` (line 260, 405, 430, 447, 505), `AiTutorScreen.kt` (line 277), `HomeAndStatsScreens.kt` (line 340), and `StudyVisualStudio.kt` (line 299). In dark mode, `#103438` **blends directly into the `#0F2D3A` / `#122E3D` dark glass backdrop** (~1.05:1 contrast!).
   - **`ButtonDefaults.buttonColors(...)`** did not specify distinct, high-contrast `disabledContainerColor` / `disabledContentColor` in dark mode.
   - **`PinLockScreen.kt` (line 119 & 143):** Keypad button uses `Color(0x33FFFFFF)` with **hardcoded `color = BrandColors.DeepPine`** — dark text on a dark translucent button in dark mode!

### Root cause
- Hardcoded light-theme colors (`BrandColors.DeepPine`, `BrandColors.DeepNavy`, `Color(0x18103438)`, `Color(0x33FFFFFF)`) were placed directly on dark surfaces without dark-theme-aware opaque button tokens or outlines.

### Fix plan
- Define explicit Light & Dark **opaque** surface/button/outline/disabled color tokens in `BrandColors.kt` and `KathirmunaiTheme.kt` (`SurfaceElevated`, `ButtonPrimaryContainer`/`Content`, `ButtonSecondaryContainer`/`Content`, `ButtonDisabledContainer`/`Content`, `ChipSelected`, `ChipUnselected`, `NavBarBg`, `NavInactiveBg`, `OutlineStrong`).
- Replace every translucent button, chip, option row, segmented control, keypad key, and bottom-nav pill with these theme-aware opaque tinted surfaces + `1dp` outline.
- Add a pure-JVM unit test (`ContrastAuditTest.kt`) computing WCAG 2.1 contrast ratios for **every** foreground/background token pair in both Light and Dark (`text >= 4.5:1`, `button container vs surrounding surface or outline >= 3.0:1`), failing the build if any pair drops below threshold.

---

## 4. Chatbot does not work properly

### Exact code path
1. `modules/ai/src/main/java/com/kathirmunai/ai/OfflineRagEngine.kt`:
   - Line 86: `if (score > 0.0)` accepts **any** single-token incidental hit (even a weak match on a common Tamil/English particle or 2-letter substring) with **no minimum relevance threshold**.
   - Line 113–153: `answerQuery(...)` is purely extractive BM25 retrieval — it pastes raw question text snippets, not synthesized generative answers. Yet UI labels in `strings.xml` said `"Offline AI Tutor"` / `"Ask AI"` / `"AI ஆசிரியர்"`, implying a conversational AI model.
   - `MainActivity.kt` line 365: `buildRagCorpus` only runs once when `allQuestions`/`syllabus`/`importedNoteDocs` change, and **raw OCR `needs_review` items were mixed with `syllabus` without clearly explaining their citation `(year, paper, Q#)` inside the answer body**.
   - Tamil morphology issue: `TOKEN_REGEX` splits strictly on whitespace/punctuation; agglutinative Tamil suffixes (e.g. `பொருள்` vs `பொருளாலும்`, `வள்ளுவர்` vs `வள்ளுவரின்`) miss exact token matches, making short natural questions return either nothing or unrelated noise.

### Root cause
- Over-promising UI copy made a simple BM25 keyword retriever look like a broken generative chatbot.
- Missing minimum relevance threshold (`MIN_SCORE`) allowed weak accidental hits to appear as "answers".
- Natural Tamil/English queries failed exact-match tokenization without clear `"I could not find this in my sources"` honesty.

### Fix plan
- Rename/re-word the tab and `README.md` honestly as **Offline Search / Q&A Retrieval** (`"Answers are found from your question bank, syllabus and notes"`), removing claims implying a generative conversational AI.
- Add an explicit BM25 relevance threshold (and basic stopword filtering) so low-relevance queries return `"I could not find this in my sources"` (in Tamil/English).
- Always render structured source citations (`year`, `paper`, `Q#` or syllabus/note title) directly inside the answer card.
- Add unit tests in `OfflineRagEngineTest.kt` running **at least 10 Tamil queries and 10 English queries** against the real bundled `tnusrb-si-2023-tet.json` + `si2025_syllabus.json` data (covering real matches and out-of-scope queries that must return "not found").
- Provide a verified options table (from current official docs) comparing on-device generative LLM runtimes for a future decision.
