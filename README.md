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
| **Phase 0** | Portable isolated toolchain (`cmdline-tools 19.0`, JDK 17, Gradle 8.13, SDK API 36), `.gitignore`, env scripts, `scripts/report-space`, README, module scaffold, blank APK, initial Git push | **Complete** |
| **Phase 1** | Branding (Variant A "Nib of Dawn"), small-size & safe-zone icons, Android 13 monochrome icon, 5.5s pure Compose Canvas intro, `:ui` module, Noto variable fonts, bilingual Tamil/English switcher (`AppCompatDelegate.setApplicationLocales`), bottom-nav shell, unit tests | **Complete** |
| **Phase 2** | Encrypted offline storage (`modules/data`), TNUSRB SI syllabus, exam notifications, how-to-crack guidance, previous-year question bank (PYQs), practice & timed mock test engine, analytics & daily study agent (`modules/exam`) | Pending approval |
| **Phase 3** | On-device AI chatbot, offline PDF RAG Q&A with citations, model manager (`modules/ai`) | Planned |
| **Phase 4** | Offline Tamil/English voice chat — STT & TTS (`modules/voice`) | Planned |
| **Phase 5** | Optional offline image generation (RAM/storage-gated), full hardening & release packaging | Planned |

---

## Project Structure

```text
kathirmunai/
├── .tools/                  # Portable JDK 17, Android SDK (cmdline-tools 19.0), Gradle 8.13 (gitignored)
├── .cache/                  # Gradle, Android, pip, npm, temp caches (gitignored)
├── models/                  # Future offline AI models (gitignored; .gitkeep tracked)
├── assets/brand/            # Brand logo SVGs (Variant A & B), comparison & small-size safe-zone PNGs
├── scripts/
│   ├── report-space.ps1     # Regenerates disk space breakdown (Windows PowerShell)
│   └── report-space.sh      # Regenerates disk space breakdown (POSIX / Bash)
├── env.ps1                  # Session-only environment variables (Windows PowerShell)
├── env.sh                   # Session-only environment variables (POSIX / Bash)
├── app/                     # Android app entry point (MainActivity, adaptive + monochrome icons)
├── gradle/
│   ├── libs.versions.toml   # Pinned dependency version catalog
│   └── wrapper/             # Gradle 8.13 wrapper (SHA-256 pinned)
└── modules/
    ├── ui/                  # Active Gradle module (:ui) — theme, fonts, intro, bilingual UI, nav shell
    ├── data/                # Scaffolded — encrypted offline DB, content packs, repositories
    ├── exam/                # Scaffolded — PYQ practice, mock tests, evaluation, study agent
    ├── ai/                  # Scaffolded — on-device LLM, PDF RAG, vector search, model manager
    ├── voice/               # Scaffolded — offline STT/TTS and voice chat bridge
    └── security/            # Scaffolded — Keystore, encryption, SHA-256 integrity checks, app lock
```

---

## Completed Work

### Phase 0 — Environment Setup & Tooling Fix
- Created strict `.gitignore`, session-only [`env.ps1`](env.ps1) / [`env.sh`](env.sh), [`scripts/report-space.ps1`](scripts/report-space.ps1) / [`scripts/report-space.sh`](scripts/report-space.sh), and scaffolded all 6 module folders.
- Downloaded, verified checksums, extracted into `.tools/`, and deleted all temporary download archives (zero system `PATH`, registry, or `%USERPROFILE%` modifications).
- Replaced `cmdline-tools 24.0` (whose delegated Android CLI bundle was blocked by Windows Application Control) completely with classic pure-Java **`cmdline-tools 19.0`** (`commandlinetools-win-13114758_latest.zip`).
- Verified `sdkmanager --version` → `19.0`, accepted all 8 SDK licenses **inside** `.tools/android-sdk/licenses/`, and confirmed installed packages via `sdkmanager --list_installed`.
- Initialized Git with repo-local config only (no `--global`, no secrets/tokens in files or remote URL) and pushed to GitHub.

### Phase 1 — Branding, Logo, Intro Animation & Bilingual UI
- **Brand Identity & Logo (Variant A — "Nib of Dawn"):**
  - Palette: Deep Navy `#0D2B45`, Dawn Gold `#F4B942`, Off-White `#F7F9FC`, Slate `#334155` with Light & Dark Material 3 color schemes.
  - Created SVG previews for Variant A & Variant B in `assets/brand/`, plus small-size legibility check at `48dp`, `32dp`, and `24dp` (light + dark + Android 13 monochrome) and adaptive icon safe-zone mask verification (`circle`, `squircle`, `teardrop`).
  - Built a **simplified 4-ray bold** launcher & Android 13 monochrome adaptive icon strictly inside the 66dp safe circle (max corner radius ~28.7dp ≤ 33dp), keeping the **full-detail 6-ray** emblem for the intro animation and lockups.
- **`:ui` Gradle Module (`modules/ui`):**
  - Material 3 theme (`KathirmunaiTheme`), spacing/shape tokens, and bundled Google Fonts variable typography (`NotoSansTamil` + `NotoSans` with `FontVariation.weight` 400–700).
  - Reusable pure Compose Canvas logo (`KathirmunaiLogo`) and lightweight inline vector icons (`KathirmunaiIcons` — zero icon libraries).
  - **5.5-second intro animation** (`KathirmunaiIntroScreen`): dark navy dawn glow → rising sun & sweeping 6 rays → nib + open book form Variant A → `"கதிர்முனை"` wordmark reveal → `"வெற்றிக்கான முதல் கதிர்."` tagline fade-in → smooth fade into shell. Tap-to-skip enabled after 1.0s; respects system "Remove animations" (`ANIMATOR_DURATION_SCALE == 0f`) with a short static display.
  - **Bilingual Tamil/English switcher** using `AppCompatDelegate.setApplicationLocales(...)` + `android:localeConfig`, complete `res/values/strings.xml` and `res/values-ta/strings.xml` (no hardcoded UI text).
  - **Bottom-nav home shell** (`Home`, `Practice`, `Mock Tests`, `AI Tutor`, `Settings`) with clear "Coming in Phase X" placeholders (no fake data), quick language pill, **Replay Intro** button, and privacy guarantee card.
  - App-private `SharedPreferences` (`kathirmunai_prefs`, `MODE_PRIVATE`) stores only `selected_language` and `intro_seen`.
- **Verification:**
  - Unit tests (`:ui:testDebugUnitTest`): **6/6 passed** (`AppLanguageTest`).
  - Debug APK built: `app/build/outputs/apk/debug/app-debug.apk` (**13.73 MB** / `14,392,264` bytes, `versionName 0.2.0`).
  - `aapt2` manifest verified: `minSdkVersion='26'`, `targetSdkVersion='36'`, `allowBackup=false`, `usesCleartextTraffic=false`, `localeConfig` + `AppLocalesMetadataHolderService` (`autoStoreLocales=true`), **zero** runtime/network permissions (only AndroidX internal `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`).

---

## Pending Work

- **Phase 2 (awaiting approval):** Encrypted local storage (`modules/data` — Room + SQLCipher + Keystore passphrase management in `modules/security`), TNUSRB SI syllabus, exam notifications, how-to-crack guide, previous-year question bank (PYQs), practice drills, timed mock test engine, evaluation analytics, and daily offline study planner (`modules/exam`).
- **Phases 3–5:** On-device AI chatbot & offline PDF RAG (`modules/ai`), offline Tamil/English voice chat (`modules/voice`), optional offline image generation & final release hardening.
- **Physical device check (optional):** Install `app-debug.apk` on an Android phone (API 26+) via `adb` to visually verify Tamil variable-font rendering, launcher icon masks, and 5.5s intro smoothness at 60fps.

---

## Installed Tools, Fonts & Packages

### Portable Toolchain (inside `.tools/`)

| Tool / Package | Version | Source & Checksums | Location |
|---|---|---|---|
| Eclipse Temurin JDK (Windows x64) | `17.0.21.1+2` | Adoptium / GitHub (`SHA-256: eafba0944f777abdc74d5aad16049c9b5a1275b6ce99e2939ba9f7f3e6f08c87`) | `.tools/jdk-17/` |
| Android Command-line Tools | `19.0` (`13114758`) | Google `dl.google.com` (`SHA-1: 54a582f3bf73e04253602f2d1c80bd5868aac115`, computed `SHA-256: 98b565cb657b012dae6794cefc0f66ae1efb4690c699b78a614b4a6a3505b003`) | `.tools/android-sdk/cmdline-tools/latest/` |
| Gradle | `8.13` (`bin`) | `services.gradle.org` (`SHA-256: 20f1b1176237254a6fc204d8434196fa11a4cfb387567519c61556e8710aed78`) | `.tools/gradle-8.13/` |
| Android SDK `platform-tools` (`adb`) | `37.0.4` (`17106620`) | Google `repository2-3.xml` (`SHA-1: 1f41bf0a29e264e62226a9800c7e5b7c0f2b39e8`) | `.tools/android-sdk/platform-tools/` |
| Android SDK `platforms;android-36` | API `36`, rev `2` | Google `repository2-3.xml` (`SHA-1: 2c1a80dd4d9f7d0e6dd336ec603d9b5c55a6f576`) | `.tools/android-sdk/platforms/android-36/` |
| Android SDK `build-tools;36.0.0` | `36.0.0` | Google `repository2-3.xml` (`SHA-1: f16ccffd34de8790dede813a6c7d8e2c11a27b50`) | `.tools/android-sdk/build-tools/36.0.0/` |

### Bundled Variable Fonts (`modules/ui/src/main/res/font/`)

| Font File | Source | Size | SHA-256 |
|---|---|---:|---|
| `noto_sans_tamil.ttf` (`NotoSansTamil[wdth,wght].ttf`) | Official Google Fonts GitHub (`ofl/notosanstamil`) | `332.7 KB` (`340,668 B`) | `aa3a9b321f4b0bb2c40203ffbde9af89713227866e0e13f76e5b9eeea727cf88` |
| `noto_sans.ttf` (`NotoSans[wdth,wght].ttf`) | Official Google Fonts GitHub (`ofl/notosans`) | `2.00 MB` (`2,049,096 B`) | `bfb7bb691513f12e734dc346c03a03f784912432d7e3fa8e56efcf906fe86b3d` |

### Pinned App Build Dependencies (`gradle/libs.versions.toml`)

| Dependency / Plugin | Pinned Version | Scope |
|---|---|---|
| Android Gradle Plugin (`application` & `library`) | `8.11.0` | Build plugin |
| Kotlin & Compose Compiler Plugin | `2.1.21` | Build plugin |
| `androidx.core:core-ktx` | `1.16.0` | `:app`, `:ui` |
| `androidx.appcompat:appcompat` | `1.7.1` | `:app`, `:ui` (per-app locale API 26–32) |
| `androidx.activity:activity-compose` | `1.10.1` | `:app` |
| `androidx.compose:compose-bom` | `2025.12.00` | `:app`, `:ui` (`ui`, `ui-graphics`, `material3`, `ui-tooling`) |
| `androidx.navigation:navigation-compose` | `2.8.9` | `:ui` |
| `junit:junit` | `4.13.2` | `testImplementation` only (not in APK) |

---

## Disk Space Used

| Folder | Size |
|---|---:|
| `.tools/` (portable JDK, Android SDK, Gradle) | 859.96 MB |
| `.cache/` (Gradle, Android, tool caches) | 1.19 GB |
| `models/` (offline AI models) | 63 B |
| `build/` (all project build outputs) | 87.15 MB |
| `.git/` (repository metadata) | 92.58 KB |
| Source, scripts & docs | 4.69 MB |
| **Total project folder** | **2.12 GB** |

_Generated on 2026-12-19 11:12:19 +05:30 by `scripts/report-space.ps1`._

To regenerate this report at any time:
- **Windows PowerShell:** `.\scripts\report-space.ps1 -Markdown`
- **POSIX / Git Bash:** `./scripts/report-space.sh --markdown`

---

## How to Set Up the Environment from Scratch

Everything stays inside the cloned project folder — nothing is installed system-wide.

1. **Clone the repository:**
   ```powershell
   git clone https://github.com/Vasudeva-A/Kathirmunai---A-Supportive-Agent-for-TNUSRB-Preparation.git kathirmunai
   cd kathirmunai
   ```
2. **Load the session-only environment** (run in every new terminal):
   - Windows PowerShell: `. .\env.ps1`
   - Git Bash / Linux / macOS: `source ./env.sh`
3. **Download & verify portable tools** (official HTTPS sources, verify checksums before extracting, delete temp zips):
   - **JDK 17** (Eclipse Temurin zip) → `.tools/jdk-17/`
   - **Android SDK Command-line Tools `19.0`** (`commandlinetools-win-13114758_latest.zip`) → `.tools/android-sdk/cmdline-tools/latest/`
   - **Gradle 8.13 bin zip** → `.tools/gradle-8.13/`
   - Run `sdkmanager --licenses` (stores licenses in `.tools/android-sdk/licenses/`) and install `platform-tools`, `platforms;android-36`, `build-tools;36.0.0`.
4. **Create gitignored `local.properties`** pointing to the portable SDK:
   ```properties
   sdk.dir=<ABSOLUTE_PATH_TO_PROJECT>\\.tools\\android-sdk
   ```
5. **Run unit tests & build the debug APK:**
   ```powershell
   gradle :ui:testDebugUnitTest :app:assembleDebug --no-daemon
   ```
   Output APK: `app\build\outputs\apk\debug\app-debug.apk`.

---

## Standing Engineering & Security Rules

1. Nothing is ever installed outside the project directory; every new download (library, model, tool) requires prior approval with name, version, size, and target folder.
2. Zero secrets, tokens, keystores, or credentials in Git, scripts, or remote URLs.
3. Minimal Android permissions, zero ads, zero analytics/telemetry, `usesCleartextTraffic="false"`, `allowBackup="false"`, and encrypted local storage for user data.
4. All dependencies checked and explicitly pinned.
5. After every phase: update this `README.md` (completed, pending, installed packages, disk usage via `scripts/report-space`), commit, and push.
