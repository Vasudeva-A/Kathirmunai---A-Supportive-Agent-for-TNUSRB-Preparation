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
| **Phase 2B** | Official TNUSRB 2021–2025 SI PYQ ingestion pipeline (`tools/pyq-ingest/`), PDF download & review report, pack build & import into encrypted DB | Pending approval (PDF list next) |
| **Phase 3** | On-device AI chatbot, offline PDF RAG Q&A with citations, model manager (`modules/ai`) | Planned |
| **Phase 4** | Offline Tamil/English voice chat — STT & TTS (`modules/voice`) | Planned |
| **Phase 5** | Optional offline image generation (RAM/storage-gated), full hardening & release packaging | Planned |

---

## Project Structure

```text
kathirmunai/
├── .tools/                  # Portable JDK 17, Android SDK (cmdline-tools 19.0), Gradle 8.13 (gitignored)
├── .cache/                  # Gradle, Android, pip, npm, temp caches (gitignored)
├── data/raw/                # Downloaded official PDFs (gitignored — Phase 2B)
├── models/                  # Future offline AI models (gitignored; .gitkeep tracked)
├── assets/brand/            # Brand logo SVGs (Variant A & B), comparison & small-size safe-zone PNGs
├── scripts/
│   ├── report-space.ps1     # Regenerates disk space breakdown (Windows PowerShell)
│   └── report-space.sh      # Regenerates disk space breakdown (POSIX / Bash)
├── env.ps1 / env.sh         # Session-only environment setup scripts
├── app/                     # Android app entry point (MainActivity, adaptive + monochrome icons)
├── gradle/
│   ├── libs.versions.toml   # Pinned dependency version catalog
│   └── wrapper/             # Gradle 8.13 wrapper (SHA-256 pinned)
└── modules/
    ├── ui/                  # Active (:ui) — theme, fonts, intro, bilingual UI, nav shell
    ├── security/            # Active (:security) — Keystore AES-256-GCM key manager & SHA-256 verifier
    ├── data/                # Active (:data) — Room + SQLCipher DB, canonical JSON schema, pack importer
    ├── exam/                # Active (:exam) — verified-only mock engine, evaluator, weak-area & planner
    ├── ai/                  # Scaffolded — on-device LLM, PDF RAG, vector search, model manager
    └── voice/               # Scaffolded — offline STT/TTS and voice chat bridge
```

---

## Completed Work

### Phase 0 & Phase 1
- Portable isolated toolchain installed in `.tools/` (JDK 17, `cmdline-tools 19.0` with all 8 licenses accepted locally, Gradle 8.13, `platform-tools 37.0.4`, `platforms;android-36`, `build-tools;36.0.0`).
- Variant A ("Nib of Dawn") branding, simplified 4-ray bold launcher & Android 13 monochrome icons inside 66dp safe zone, 5.5s pure Compose Canvas intro (tap-to-skip after 1s, reduced-motion support), Noto variable fonts, bilingual Tamil/English switcher (`AppCompatDelegate.setApplicationLocales`), and bottom-nav home shell.

### Phase 2A — `:security`, `:data`, `:exam` & Pack Importer
- **`:security`:**
  - `KeystoreKeyManager`: hardware-backed (when available) Android Keystore AES-256-GCM master key.
  - `DatabasePassphraseProvider`: generates a random 32-byte DB passphrase via `SecureRandom`, encrypts it with Keystore AES-256-GCM, stores only IV + ciphertext in app-private storage (zero hardcoded keys).
  - `HashVerifier`: pure Kotlin SHA-256 hex digest + constant-time verification for packs and PDFs.
- **`:data`:**
  - Canonical `kotlinx.serialization` schema (`QuestionRecord`, `QuestionPackManifest`, `QuestionOptions`, `LocalizedText`) matching the exact Phase 2B contract: `id`, `exam`, `year`, `paper`, `subject`, `topic`, `booklet_series`, `question_no`, `question_ta`, `question_en`, `options (A-D, ta/en)`, `correct_option`, `explanation`, `explanation_source`, `source_url`, `source_pdf_sha256`, `review_status`.
  - `QuestionPackImporter`: enforces strict manifest SHA-256 verification before parsing, validates every field, flags duplicate IDs and invalid records, never modifies question text/answers, and imports verbatim into Room.
  - Encrypted `KathirmunaiDatabase` (Room `2.7.2` + SQLCipher `4.12.0`, `exportSchema = true`) — all practice & mock queries enforce **`WHERE review_status = 'verified'`**.
  - Tables: `questions`, `syllabus_topics`, `mock_attempts`, `mock_answers`, `bookmarks`, `imported_packs`.
- **`:exam`:**
  - `MockTestEngine` (verified-only pool filtering, pause/resume, countdown timer with auto-submit, mark-for-review, scoring & subject breakdown).
  - `WeakAreaAnalyzer` & deterministic offline `DailyStudyPlanner`.
- **`:ui` & `:app` wiring:**
  - Initializes encrypted SQLCipher DB off the main thread in `MainActivity`.
  - **Settings** shows live encrypted DB status (`imported packs`, `verified`, `held for review`).
  - **Practice** & **Mock Tests** show honest empty states until verified official packs are imported in Phase 2B (no fake questions!).
  - Bilingual source-attribution strings ready (`TNUSRB • Year • Paper • Series • Q#`, `Official answer key` / `AI-generated (unverified)`).
- **Verification:**
  - Unit tests: **15/15 passed** (`HashVerifierTest`: 2/2, `QuestionPackImporterTest`: 3/3, `ExamEnginesTest`: 4/4, `AppLanguageTest`: 6/6).
  - Debug APK: `app/build/outputs/apk/debug/app-debug.apk` (**36.74 MB** / `38,526,793` bytes, `versionName 0.3.0`; includes all 4 ABIs of `libsqlcipher.so` — ABI splits/release shrinking will reduce phone install size).
  - `aapt2` manifest verified: `minSdkVersion='26'`, `targetSdkVersion='36'`, `allowBackup=false`, `usesCleartextTraffic=false`, `localeConfig` + `AppLocalesMetadataHolderService`, **zero** runtime/network permissions (only AndroidX internal `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`).

---

## Pending Work

- **Phase 2B (awaiting PDF list approval):** Python ingestion pipeline (`tools/pyq-ingest/`) to fetch official TNUSRB SI 2021–2025 question papers & answer keys from `tnusrb.tn.gov.in`, parse/OCR (if scanned), validate series consistency, generate HTML/CSV review report for manual verification, and build `data/packs/tnusrb-si-2021-2025.json`.
- **Phase 2 UI follow-up:** Full interactive Practice drill screen, timed Mock Test palette UI, and syllabus checklist screen once verified questions are imported.
- **Phases 3–5:** On-device AI chatbot & PDF RAG (`modules/ai`), offline Tamil/English voice chat (`modules/voice`), optional offline image generation & release packaging.

---

## Sources

- Official exam authority: **Tamil Nadu Uniformed Services Recruitment Board (TNUSRB)** — `https://www.tnusrb.tn.gov.in/`
- *(Official 2021–2025 question paper and answer key PDF URLs and SHA-256 checksums will be added here after approval and download in Phase 2B.)*

---

## Installed Tools, Fonts & Packages

### Portable Toolchain (inside `.tools/`)

| Tool / Package | Version | Source & Checksums | Location |
|---|---|---|---|
| Eclipse Temurin JDK (Windows x64) | `17.0.21.1+2` | Adoptium / GitHub (`SHA-256: eafba0944f777abdc74d5aad16049c9b5a1275b6ce99e2939ba9f7f3e6f08c87`) | `.tools/jdk-17/` |
| Android Command-line Tools | `19.0` (`13114758`) | Google `dl.google.com` (`SHA-1: 54a582f3bf73e04253602f2d1c80bd5868aac115`, `SHA-256: 98b565cb657b012dae6794cefc0f66ae1efb4690c699b78a614b4a6a3505b003`) | `.tools/android-sdk/cmdline-tools/latest/` |
| Gradle | `8.13` (`bin`) | `services.gradle.org` (`SHA-256: 20f1b1176237254a6fc204d8434196fa11a4cfb387567519c61556e8710aed78`) | `.tools/gradle-8.13/` |
| Android SDK `platform-tools` (`adb`) | `37.0.4` (`17106620`) | Google `repository2-3.xml` (`SHA-1: 1f41bf0a29e264e62226a9800c7e5b7c0f2b39e8`) | `.tools/android-sdk/platform-tools/` |
| Android SDK `platforms;android-36` | API `36`, rev `2` | Google `repository2-3.xml` (`SHA-1: 2c1a80dd4d9f7d0e6dd336ec603d9b5c55a6f576`) | `.tools/android-sdk/platforms/android-36/` |
| Android SDK `build-tools;36.0.0` | `36.0.0` | Google `repository2-3.xml` (`SHA-1: f16ccffd34de8790dede813a6c7d8e2c11a27b50`) | `.tools/android-sdk/build-tools/36.0.0/` |

### Bundled Variable Fonts (`modules/ui/src/main/res/font/`)

| Font File | Size | SHA-256 |
|---|---:|---|
| `noto_sans_tamil.ttf` (`NotoSansTamil[wdth,wght].ttf`) | `332.7 KB` | `aa3a9b321f4b0bb2c40203ffbde9af89713227866e0e13f76e5b9eeea727cf88` |
| `noto_sans.ttf` (`NotoSans[wdth,wght].ttf`) | `2.00 MB` | `bfb7bb691513f12e734dc346c03a03f784912432d7e3fa8e56efcf906fe86b3d` |

### Pinned App Build Dependencies (`gradle/libs.versions.toml`)

| Dependency / Plugin | Version | Artifact Size | Checksum |
|---|---|---:|---|
| Android Gradle Plugin (`application` & `library`) | `8.11.0` | — | — |
| Kotlin & Compose / Serialization Plugins | `2.1.21` | `5.9 KB` (`kotlin-serialization`) | `SHA-1: 3a068b76e2f22aa983fe132d0adc44d3c5f29f7b` |
| `com.google.devtools.ksp` | `2.1.21-2.0.2` | `226.8 KB` | `SHA-256: 61b64ddc6e5bd35647b58c10fa442b093fc0d82d1102b9e90730e733ff06e735` |
| `androidx.core:core-ktx` | `1.16.0` | — | — |
| `androidx.appcompat:appcompat` | `1.7.1` | `1.10 MB` | — |
| `androidx.activity:activity-compose` | `1.10.1` | — | — |
| `androidx.compose:compose-bom` | `2025.12.00` | — | — |
| `androidx.navigation:navigation-compose` | `2.8.9` | `1.17 MB` | — |
| `androidx.room:room-runtime` (Android AAR) | `2.7.2` | `581.4 KB` | `SHA-256: 1382348cc0b63869b1019f35bfc75c7d86e8b3991d87be96e1a245e42314910c` |
| `androidx.room:room-ktx` | `2.7.2` | `5.9 KB` | `SHA-256: 721e00a36367d9e6e43f86de1ce5bfa43043ab7091170e44100a239d0ebda4ab` |
| `androidx.room:room-compiler` (KSP) | `2.7.2` | `1.59 MB` | `SHA-256: e8c78da146d5576f04ccf56ef21491bf8197f43905d5d25e0770649a1df36195` |
| `net.zetetic:sqlcipher-android` | `4.12.0` | `10.18 MB` | `SHA-256: ea42d3a4b0018da795e637b869d06d0b91f1a9151ba74a192903517c4f443dac` |
| `androidx.sqlite:sqlite-ktx` | `2.5.2` | `7.1 KB` | `SHA-256: e87c4c30fd8ad23d52e9719e44d77006d6f4f646a2f15431cb59a06f3fbc2c83` |
| `org.jetbrains.kotlinx:kotlinx-serialization-json-jvm` | `1.8.1` | `270.5 KB` | `SHA-256: 8769e5647557e3700919c32d508f5c5dad53c5d8234cd10846354fbcff14aa24` |
| `junit:junit` (`testImplementation` only) | `4.13.2` | `375.6 KB` | — |

*(Note: `sqlcipher-android 4.12.0` was selected instead of `4.22.0` because `4.22.0` depends on Kotlin `2.2.10` / `androidx.sqlite 2.7.0`, whereas `4.12.0` aligns cleanly with Kotlin `2.1.21` and Room `2.7.2`.)*

---

## Disk Space Used

| Folder | Size |
|---|---:|
| `.tools/` (portable JDK, Android SDK, Gradle) | 859.96 MB |
| `.cache/` (Gradle, Android, tool caches) | 1.57 GB |
| `models/` (offline AI models) | 63 B |
| `build/` (all project build outputs) | 165.47 MB |
| `.git/` (repository metadata) | 1.77 MB |
| Source, scripts & docs | 6.20 MB |
| **Total project folder** | **2.58 GB** |

_Generated on 2026-12-19 11:22:03 +05:30 by `scripts/report-space.ps1`._

To regenerate at any time:
- **Windows PowerShell:** `.\scripts\report-space.ps1 -Markdown`
- **POSIX / Git Bash:** `./scripts/report-space.sh --markdown`

---

## How to Set Up the Environment from Scratch

1. Clone the repo and load session-only env:
   - Windows PowerShell: `. .\env.ps1`
   - POSIX / Bash: `source ./env.sh`
2. Place portable JDK 17 (`.tools/jdk-17/`), `cmdline-tools 19.0` (`.tools/android-sdk/cmdline-tools/latest/`), Gradle 8.13 (`.tools/gradle-8.13/`), accept licenses inside `.tools/android-sdk/licenses/`, install `platform-tools`, `platforms;android-36`, `build-tools;36.0.0`.
3. Create gitignored `local.properties` with `sdk.dir=<ABS_PATH>\\.tools\\android-sdk`.
4. Run all tests and build APK:
   ```powershell
   gradle :security:testDebugUnitTest :data:testDebugUnitTest :exam:testDebugUnitTest :ui:testDebugUnitTest :app:assembleDebug --no-daemon
   ```

---

## Standing Engineering & Security Rules

1. Nothing is ever installed outside the project directory; every new download requires prior approval with name, version, size, and target folder.
2. Zero secrets, tokens, keystores, or credentials in Git, scripts, or remote URLs.
3. Minimal Android permissions, zero ads, zero telemetry, `usesCleartextTraffic="false"`, `allowBackup="false"`, and AES-256 SQLCipher encryption backed by Android Keystore.
4. All dependencies checked and explicitly pinned.
5. After every phase: update `README.md`, run `scripts/report-space`, commit, and push.
