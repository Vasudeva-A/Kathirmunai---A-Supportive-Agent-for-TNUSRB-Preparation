# கதிர்முனை (Kathirmunai)

> **வெற்றிக்கான முதல் கதிர்.**

An **offline-first, privacy-first Tamil & English AI study assistant** for Tamil Nadu government exams, starting with the **TNUSRB Sub-Inspector (SI)** exam. Designed to run fully on an Android phone with **no internet and no laptop connection** — free, fast, secure, with **no ads and no telemetry**.

---

## Project Overview & Phase Roadmap

- **Stack:** Kotlin + Jetpack Compose (Material 3), `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`, offline-first modular architecture
- **Languages:** Bilingual Tamil (`தமிழ்`) and English everywhere
- **Target Device:** Standalone Android phones (API 26+)

| Phase | Scope | Status |
|---|---|---|
| **Phase 0** | Portable isolated toolchain (`cmdline-tools 19.0`, JDK 17, Gradle 8.13, SDK API 36), `.gitignore`, env scripts, `scripts/report-space`, README, scaffold, blank APK, initial Git push | **Complete** |
| **Phase 1** | Branding (Variant A "Nib of Dawn"), small-size & safe-zone icons, Android 13 monochrome icon, 5.5s pure Compose Canvas intro, `:ui` module, Noto variable fonts, bilingual Tamil/English switcher, bottom-nav shell, unit tests | **Complete** |
| **Phase 2A** | `:security` (Android Keystore AES-256-GCM + SHA-256 verifier), `:data` (Room + SQLCipher `4.12.0`, canonical JSON schema, verified pack importer), `:exam` (mock test engine, evaluation, weak-area analyzer, daily planner), UI status & attribution wiring | **Complete** |
| **Phase 2B** | Official TNUSRB 2021–2025 SI PYQ ingestion (`tools/pyq-ingest/`): config-driven parser, review HTML, `apply_decisions.py`, schema tests, neutral Vision vs Google OCR benchmark (`ocr_benchmark_tet.html`); `JR_2023_TET` (`100` Qs, `83` valid 4-option rows seeded as `needs_review`) & `SI_2025_Syllabus` (`20` topics) bundled; `JR_2023_Open` split into 10 chunks | **Bundled (TET + Syllabus); Open ready for OCR** |
| **Phase 3** | On-device AI tutor: pure-Kotlin offline BM25/TF-IDF RAG (`:ai`), SAF `.txt`/`.md` note chunking, optional `.gguf` local model slot with SHA-256 verification, offline exam guidance & notifications | **Complete** |
| **Phase 4** | Offline Tamil/English voice chat (`:voice`): built-in `TextToSpeech` + `SpeechRecognizer` (`EXTRA_PREFER_OFFLINE = true`), runtime `RECORD_AUDIO` requested only on mic tap | **Complete** |
| **Phase 5** | Offline Study Visual Generator (pure Compose/Canvas 1080×1350 PNG revision cards), Keystore-backed 4-digit PIN lock (`PBKDF2-HMAC-SHA256`), frosted sage-teal glassmorphic animated UI (`assets/design.jpg`), `arm64-v8a` release split (`9.40 MB`) | **Complete** |

---

## Review Workflow & OCR Decision

- **Retired local OCR (`tesseract.js 7.0.0` + `tessdata_fast`):** Tried on `JR_2023_TET_Qns.pdf` pp. 1–15 (`16.93s`, `85.64%` avg word confidence, `0` runtime network attempts). Rejected for Tamil exam quality: `0/100` clean candidates, `7/100` with 4 options, corrupted Tamil words (`சீர்திருத்தவாதி`→`சிதருத்தவாதி`, `ஆகும்`→`46.`), formulas (`சரி + ந் + த் + உ`), and `(B)/(C)/(D)` option labels. Removed `tools/pyq-ingest/ocr/` (`56.31 MB`) and cleared `.cache/npm/` (`19.90 MB`) → **`76.21 MB` reclaimed**.
- **Active external OCR path (Option 3 — Google Drive OCR):**
  - Structurally cleaner than `tesseract.js` on `JR_2023_TET` (`100/100` parsed blocks, `83/100` with 4 options, `59/100` unflagged by automated structural checks, `41/100` flagged for bleed/QR glyphs). **Letter-level Tamil accuracy must always be verified by human review against the page image.**
- **Strict verification gate:**
  - Every question starts as `review_status = "needs_review"`. "Unflagged" means only that automated structure checks passed — **never auto-promoted to `"verified"`**.
  - Review HTML includes source page image, zoomed character-check crops with exact Unicode code points, side-by-side neighbouring questions for bleed cases, read-only original OCR text beside correction fields, a **"Random sample of 20 unflagged"** button, and exports decisions JSON (`approve` / `fix` / `reject` / `pending`, `corrected_fields`, `original_ocr_text`, `timestamp`).
  - [`apply_decisions.py`](tools/pyq-ingest/apply_decisions.py) promotes to `"verified"` **only** when the reviewer explicitly chose `approve` or `fix`, keeps a companion `*.audit.json` with `original_ocr_text` and `changed: true/false`, and is validated against `:data`'s Kotlin schema (`ignoreUnknownKeys = false`) by [`test_pack_schema.py`](tools/pyq-ingest/test_pack_schema.py).

---

## Completed Work

### Phase 0, Phase 1 & Phase 2A
- Portable isolated toolchain (`.tools/`), Variant A branding + 4-ray adaptive/monochrome icons inside 66dp safe zone, 5.5s pure Compose Canvas intro, `:ui`, `:security`, `:data` (Room `2.7.2` + SQLCipher `4.12.0`), `:exam`, verified pack importer, **15/15 unit tests passing**, debug APK `36.74 MB` (`versionName 0.3.0`), `aapt2` verified (zero runtime/network permissions).

### Full Offline App (`v1.0.0`, `versionCode = 4`)
- **Modules:** `:app`, `:ui`, `:security`, `:data`, `:exam`, `:ai`, `:voice`.
- **UI & Design:** Frosted sage-teal glassmorphic animated UI modeled on `assets/design.jpg` (`GlassBackdrop`, `GlassCard`, `GlassCircularRing`, `GlassBarChart`, `GlassWaveSparkline`, and floating pill bottom nav: **Home**, **Study**, **Stats**, **AI**, **Profile**), System/Light/Dark theme toggle, bilingual Tamil/English switching everywhere, and 5.5s Variant A Canvas intro.
- **Data & Exam Engine (`AssetPackSeeder`):** Auto-seeds official `SI_2025_Syllabus` (`20` topics) and `JR_2023_TET` (`100` rows in pack; `83` valid 4-option rows imported verbatim as `needs_review` with SHA-256 verification; `17` blank-option rows safely skipped). Practice offers an explicit opt-in **"Include needs-review items"** toggle (OFF by default); Mock Tests strictly filter to `verified` with an explicit Preview Mock button.
- **AI Tutor (`:ai`) & Voice (`:voice`):** Pure-Kotlin BM25/TF-IDF RAG over live questions + syllabus + SAF-imported `.txt`/`.md` notes (zero network calls, 0 MB model), optional `.gguf` local model slot (SHA-256 verified), offline-preferring Android TTS & STT (runtime `RECORD_AUDIO` requested only on mic tap).
- **Study Visual Studio (Phase 5):** Pure Compose + Android Canvas `1080×1350` revision flashcard / formula poster generator with Variant A branding and 3 theme presets, saving PNGs to app-private storage (zero storage permissions).
- **Security Hardening:** Optional 4-digit PIN lock (`PBKDF2-HMAC-SHA256`, 120k iterations, random 16-byte salt, wrapped in Android Keystore AES-256-GCM), SQLCipher `4.12.0` encrypted Room DB, `allowBackup=false`, `usesCleartextTraffic=false`, **zero** `INTERNET`/storage/location/camera/telemetry permissions (only optional `RECORD_AUDIO` + AndroidX `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`).
- **Verification:** **21/21 unit tests passing** (`OfflineRagEngineTest`: 3, `QuestionPackImporterTest`: 3, `ExamEnginesTest`: 4, `HashVerifierTest`: 2, `PinHasherTest`: 2, `AppLanguageTest`: 7).
  - Universal Debug APK: **`37.05 MB`** (`38,844,972` bytes)
  - `arm64-v8a` Release APK (R8 minified + resource-shrunk, unsigned): **`9.40 MB`** (`9,860,843` bytes)

### Phase 2B — Current Status
- All 13 approved official TNUSRB PDFs downloaded into `data/raw/` (gitignored, `77.47 MB`) and hashed in **Sources**.
- Removed `tools/pyq-ingest/ocr/` & cleared `.cache/npm/` (**`76.21 MB` reclaimed**).
- Added config-driven [`parse_paper.py`](tools/pyq-ingest/parse_paper.py) + configs ([`jr2023_tet.json`](tools/pyq-ingest/configs/jr2023_tet.json), [`jr2023_open.json`](tools/pyq-ingest/configs/jr2023_open.json)), [`apply_decisions.py`](tools/pyq-ingest/apply_decisions.py), and [`test_pack_schema.py`](tools/pyq-ingest/test_pack_schema.py) (**passed**).
- Regenerated offline `data/review/jr2023_tet.html` with Q6(B) zoomed crop + Unicode code points (`வென்ரான்`: `U+0BB0 TAMIL LETTER RA` in both Google OCR and `tesseract.js` — human eye verification needed against `page_02_frag_01.jpg`), side-by-side neighbours for bleed cases, and random-20 unflagged sampler.
- Inspected **`JR_2023_Open_Qns.pdf`** (`46` pages scanned; pp. 1–40 questions, pp. 41–46 scanned key skipped) and **`JR-2023FinalAnswerKeyOPEN.pdf`** (`140` Qs, Series A–D, **`17` multi-answer/dropped rows across all series**, **`5` affecting Series A**: `Q43: A/B`, `Q81: A/B/C/D`, `Q113: A/B/C/D`, `Q118: C/D`, `Q126: B/D`).
- Split `JR_2023_Open_Qns.pdf` pp. 1–40 into **10 chunks** (4 pages each, `0.58–1.22 MB`) in `data/raw/split/jr2023_open/` (gitignored).
- Added [`benchmark_ocr.py`](tools/pyq-ingest/benchmark_ocr.py) and ran a **neutral** word-by-word Vision vs. Google Drive OCR benchmark on `JR_2023_TET` pp. 1–5 (`data/review/ocr_benchmark_tet.html`, gitignored; no verdict emitted): `1,052` vision words vs `1,047` Google OCR words, `87` diff hunks (`227` word-ops: `letter_substitution=6`, `missing=23`, `extra=12`, `punctuation=17`, `option_label=169`).

---

## Pending Work

- **Human verification (`JR_2023_TET`):** Review `data/review/jr2023_tet.html` (including Q6(B) zoomed crop) and export `jr2023_tet_decisions.json` to promote `needs_review` items to `verified`.
- **Optional additional question packs:** Review `data/review/ocr_benchmark_tet.html` and ingest `JR_2023_Open_Qns.pdf` (10 split chunks ready in `data/raw/split/jr2023_open/`, skipping key pp. 41–46 and flagging Series A key anomalies `Q43, Q81, Q113, Q118, Q126`), `JR_2023_DEPT_Police_Qns.pdf`, and 2022 papers (`SI2022TET`, `SI2022OPEN`, `SI2022DEPT`).
- **Device QA & release signing:** Sideload APK on a real Android phone (test SQLCipher AES-256 DB, offline Tamil TTS/STT language packs, PIN lock, and poster PNG export) and sign the release APK with a local user-owned keystore (never committed to Git).

---

## Sources

Official authority: **Tamil Nadu Uniformed Services Recruitment Board (TNUSRB)** — `https://www.tnusrb.tn.gov.in/`
All PDFs are stored locally in `data/raw/` (gitignored; **never committed**).

| Year | File | Official URL | Size | SHA-256 |
|---|---|---|---:|---|
| 2022 | `SI2022TETQPANSKEY.pdf` | `https://www.tnusrb.tn.gov.in/pdfs/SI2022TETQPANSKEY.pdf` | 9.06 MB | `c15035470f9dcb7353bc75808109a5069608e19ddc9ebe755dcabe3acf336934` |
| 2022 | `SI2022OPENQPANSKEY.pdf` | `https://www.tnusrb.tn.gov.in/pdfs/SI2022OPENQPANSKEY.pdf` | 18.07 MB | `4d12982620efe81fda385cc1907dc5920996f7feb42f9682a31794e62debaffb` |
| 2022 | `SI2022DEPTQPANSKEY.pdf` | `https://www.tnusrb.tn.gov.in/pdfs/SI2022DEPTQPANSKEY.pdf` | 28.88 MB | `03c49fb4672ddb9f6f230fe85a88f53d026bc9a2a4e30791c38b60e0623a5252` |
| 2022 | `si2022_tamil_eligibility_answer_key.pdf` | `https://www.tnusrb.tn.gov.in/pdfs/si2022_tamil_eligibility_answer_key.pdf` | 0.07 MB | `c0f3c57b9263f15c06a177c1974c061d6cda1d4f6bc036f0d9b33d1d8c065e3b` |
| 2022 | `si2022_open_candidate_answer_key_updated_16092022.pdf` | `https://www.tnusrb.tn.gov.in/pdfs/si2022_open_candidate_answer_key_updated_16092022.pdf` | 0.37 MB | `9b07b913cd1e8dcdf371e894f7754132c90aab10bd74d3c6938338aab4a1ca4d` |
| 2022 | `si2022_departmental_candidate_answer_key.pdf` | `https://www.tnusrb.tn.gov.in/pdfs/si2022_departmental_candidate_answer_key.pdf` | 0.07 MB | `e3242011fef2fceb69af98391253ac9193cb5c759c872b6832b82d1a12459f94` |
| 2023 | `JR_2023_TET_Qns.pdf` *(SI/SO common)* | `https://www.tnusrb.tn.gov.in/pdfs/JR_2023_TET_Qns.pdf` | 2.10 MB | `296f9e67f04aeabae7750a7aee0115d6deb8c6ef7ed22373719c3ff4b430f8cb` |
| 2023 | `JR_2023_Open_Qns.pdf` *(SI/SO common)* | `https://www.tnusrb.tn.gov.in/pdfs/JR_2023_Open_Qns.pdf` | 10.80 MB | `7e0c3b1bbab2c4be9c65d675b0075b28b7d7aebaf90bf54d6d58d00e9f141112` |
| 2023 | `JR_2023_DEPT_Police_Qns.pdf` *(SI-specific)* | `https://www.tnusrb.tn.gov.in/pdfs/JR_2023_DEPT_Police_Qns.pdf` | 6.72 MB | `994ced3ac86bc608ccc8b109ef41e95a2bd169957034d5b407665c4bb9692896` |
| 2023 | `JR-2023FinalAnswerKeyTET.pdf` | `https://www.tnusrb.tn.gov.in/pdfs/JR-2023FinalAnswerKeyTET.pdf` | 0.33 MB | `79e3044b714e96559ae87711ece0b78108efd1a6d7a4e1d7927d3a255f24590b` |
| 2023 | `JR-2023FinalAnswerKeyOPEN.pdf` | `https://www.tnusrb.tn.gov.in/pdfs/JR-2023FinalAnswerKeyOPEN.pdf` | 0.40 MB | `d1b0536315c2f5bafd5a6db606d6f2a5fcc974aa50c63c4d7b5a4686afd571bd` |
| 2023 | `JR-2023FinalAnswerKeyDEPT_POLICE.pdf` | `https://www.tnusrb.tn.gov.in/pdfs/JR-2023FinalAnswerKeyDEPT_POLICE.pdf` | 0.44 MB | `0979195324ccc8096d0203934f9cff7dab57650fdb1f22a7dc6755fd3816eb0c` |
| 2025 | `SI_2025_Syllabus.pdf` | `https://www.tnusrb.tn.gov.in/pdfs/SI_2025_Syllabus.pdf` | 0.16 MB | `673921791caef88ea046ebb0332658a2d542b2ee24ff10c591d2ae68bfec08eb` |

---

## Installed Tools, Fonts & Packages

- **Android portable toolchain (`.tools/`):** Temurin JDK `17.0.21.1+2`, Android `cmdline-tools 19.0`, Gradle `8.13`, `platform-tools 37.0.4`, `platforms;android-36` rev `2`, `build-tools;36.0.0`.
- **Ingestion tools (`tools/pyq-ingest/`):** `pypdf==7.4.1` (`430.5 KB`, `SHA-256: 0704ea479dc0c794e559dfc90fa0855abf13b92dc3a8c67ceef09b77b822391a`), `extract_pages.py`, `split_pdf.py`, `parse_paper.py`, `apply_decisions.py`, `test_pack_schema.py`, `configs/`.
- **Bundled variable fonts (`modules/ui/src/main/res/font/`):** `noto_sans_tamil.ttf` (`332.7 KB`, `SHA-256: aa3a9b321f4b0bb2c40203ffbde9af89713227866e0e13f76e5b9eeea727cf88`), `noto_sans.ttf` (`2.00 MB`, `SHA-256: bfb7bb691513f12e734dc346c03a03f784912432d7e3fa8e56efcf906fe86b3d`).
- **App dependencies (`gradle/libs.versions.toml`):** AGP `8.11.0`, Kotlin `2.1.21`, KSP `2.1.21-2.0.2`, `core-ktx 1.16.0`, `appcompat 1.7.1`, `activity-compose 1.10.1`, `compose-bom 2025.12.00`, `navigation-compose 2.8.9`, `room 2.7.2`, `sqlcipher-android 4.12.0`, `sqlite-ktx 2.5.2`, `kotlinx-serialization-json 1.8.1`, `junit 4.13.2` (`testImplementation`).

---

## Disk Space Used

| Folder | Size |
|---|---:|
| `.tools/` (portable JDK, Android SDK, Gradle) | 859.96 MB |
| `.cache/` (Gradle, Android, tool caches) | 1.71 GB |
| `models/` (offline AI models) | 63 B |
| `build/` (all project build outputs) | 341.59 MB |
| `.git/` (repository metadata) | 1.93 MB |
| Source, scripts & docs _(incl. gitignored `data/raw/`, `data/review/`, `.venv/`)_ | 120.88 MB |
| **Total project folder** | **3.00 GB** |

_Generated on 2026-12-19 21:06:45 +05:30 by `scripts/report-space.ps1`._

---

## Standing Engineering & Security Rules

1. Nothing is ever installed outside the project directory; every new download requires prior approval with name, version, size, and target folder.
2. Zero secrets, tokens, keystores, or credentials in Git, scripts, or remote URLs.
3. Minimal Android permissions, zero ads, zero telemetry, `usesCleartextTraffic="false"`, `allowBackup="false"`, and AES-256 SQLCipher encryption backed by Android Keystore.
4. All dependencies checked and explicitly pinned; never bypass Windows Application Control.
5. After every phase: update `README.md`, run `scripts/report-space`, commit, and push.
