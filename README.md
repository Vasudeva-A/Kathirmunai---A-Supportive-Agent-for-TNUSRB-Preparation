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
| **Phase 0** | Portable isolated toolchain, `.gitignore`, env scripts, `scripts/report-space`, README, module scaffold, blank "Hello கதிர்முனை" debug APK, initial Git push | **Complete (note: `sdkmanager` replacement pending approval)** |
| **Phase 1** | Branding, final logo, 5–6 second intro animation, Material 3 design system, bilingual Tamil/English toggle & app shell (`modules/ui`, `modules/security` foundation) | Pending approval |
| **Phase 2** | Encrypted offline storage (`modules/data`), TNUSRB SI syllabus, exam notifications, how-to-crack guide, PYQ practice, timed mock tests, analytics & daily study agent (`modules/exam`) | Planned |
| **Phase 3** | On-device AI chatbot, offline PDF RAG Q&A with citations, model manager (`modules/ai`) | Planned |
| **Phase 4** | Offline Tamil/English voice chat — STT & TTS (`modules/voice`) | Planned |
| **Phase 5** | Optional offline image generation (RAM/storage-gated), full hardening & release packaging | Planned |

---

## Project Structure

```text
kathirmunai/
├── .tools/                  # Portable JDK 17, Android SDK, Gradle 8.13 (gitignored)
├── .cache/                  # Gradle, Android, pip, npm, temp caches (gitignored)
├── models/                  # Future offline AI models (gitignored; .gitkeep tracked)
├── scripts/
│   ├── report-space.ps1     # Regenerates disk space breakdown (Windows PowerShell)
│   └── report-space.sh      # Regenerates disk space breakdown (POSIX / Bash)
├── env.ps1                  # Session-only environment variables (Windows PowerShell)
├── env.sh                   # Session-only environment variables (POSIX / Bash)
├── app/                     # Android app entry point ("Hello கதிர்முனை" Compose screen)
├── gradle/
│   ├── libs.versions.toml   # Pinned dependency version catalog
│   └── wrapper/             # Gradle 8.13 wrapper (SHA-256 pinned)
└── modules/                 # Scaffolded architecture folders (not yet in Gradle build)
    ├── ui/                  # Design system, bilingual UI, shared Compose components
    ├── data/                # Encrypted offline DB, content packs, repositories
    ├── exam/                # PYQ practice, mock tests, evaluation, study agent
    ├── ai/                  # On-device LLM, PDF RAG, vector search, model manager
    ├── voice/               # Offline STT/TTS and voice chat bridge
    └── security/            # Keystore, encryption, SHA-256 integrity checks, app lock
```

---

## Completed Work

### Phase 0 — Environment Setup
- Created strict `.gitignore` excluding `.tools/`, `.cache/`, `.tmp/`, `models/*` (keeping `.gitkeep`), build outputs, APKs/AABs, local IDE files, `local.properties`, and all secret/keystore patterns.
- Created session-only environment scripts [`env.ps1`](env.ps1) and [`env.sh`](env.sh) that pin `JAVA_HOME`, `ANDROID_HOME`, `ANDROID_SDK_ROOT`, `GRADLE_HOME`, `GRADLE_USER_HOME`, `ANDROID_USER_HOME`, `PIP_CACHE_DIR`, `NPM_CONFIG_CACHE`, `XDG_*`, `TEMP`/`TMP`, and `JAVA_TOOL_OPTIONS` (`user.home`, `java.io.tmpdir`) strictly inside the project folder. No system `PATH`, registry, or `%USERPROFILE%` folders were modified.
- Downloaded, verified checksums (SHA-256 / official Google XML SHA-1), extracted into `.tools/`, and deleted all temporary download archives:
  - Eclipse Temurin JDK 17 (`17.0.21.1+2`) — SHA-256 verified
  - Android SDK Command-line Tools (`24.0`, build `17093898`) — SHA-256 + Google XML SHA-1 verified
  - Gradle (`8.13-bin`) — SHA-256 verified
  - Android SDK `platform-tools` (`37.0.4`), `platforms;android-36` (rev `2`), `build-tools;36.0.0` — installed directly from Google's official HTTPS `repository2-3.xml` with SHA-1 verified
- Removed the unwanted 258 MB Android CLI bundle auto-downloaded into `.cache/android/cli/` when `cmdline-tools 24.0`'s `sdkmanager.bat` delegated to `android.exe` (Windows Application Control blocked its embedded JRE DLLs).
- Scaffolded the 6 module folders (`modules/ui`, `data`, `exam`, `ai`, `voice`, `security`) with role `README.md` files.
- Created the blank Kotlin + Jetpack Compose app (`com.kathirmunai`) displaying **"Hello கதிர்முனை"** and **"வெற்றிக்கான முதல் கதிர்."**, with:
  - Zero declared runtime/network permissions (only AndroidX internal `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` in merged manifest)
  - `android:usesCleartextTraffic="false"` and strict `network_security_config.xml`
  - `android:allowBackup="false"`
  - Pinned dependencies in `gradle/libs.versions.toml` and Gradle wrapper SHA-256 pinned in `gradle/wrapper/gradle-wrapper.properties`
- Built debug APK successfully: `app/build/outputs/apk/debug/app-debug.apk` (**11.13 MB**).
- Verified host isolation: `%USERPROFILE%\.gradle`, `.kotlin`, and `.m2` do not exist; `%USERPROFILE%\.android` was not touched.
- Created [`scripts/report-space.ps1`](scripts/report-space.ps1) and [`scripts/report-space.sh`](scripts/report-space.sh).
- Initialized Git with repo-local configuration only (no `--global` changes, no tokens in files or remote URL).

---

## Pending Work

- **Phase 0 follow-up (needs approval):** `cmdline-tools 24.0` deprecated classic Java `sdkmanager` and delegates to `android.exe`, whose auto-downloaded embedded JRE DLLs are blocked by Windows Application Control on this PC. Awaiting approval to replace `cmdline-tools 24.0` with classic pure-Java `cmdline-tools 19.0` (`commandlinetools-win-13114758_latest.zip`, **136.4 MB**, runs on our verified Temurin JDK 17) so `sdkmanager --version` and `sdkmanager --licenses` work natively without triggering Android CLI.
- **Phase 0 optional note:** If `git push` requires interactive Git Credential Manager sign-in on this machine, complete sign-in locally when pushing.
- **Phase 1 (awaiting approval):** Branding, logo assets, 5–6 second intro animation, Material 3 theme/typography for Tamil & English, bilingual language switcher, and base navigation shell.
- **Phases 2–5:** Offline storage, TNUSRB SI content/mock tests/analytics, on-device AI/PDF RAG, offline voice chat, optional image generation.

---

## Installed Tools & Packages

### Portable Toolchain (inside `.tools/`)

| Tool / Package | Version | Source & Verification | Location |
|---|---|---|---|
| Eclipse Temurin JDK (Windows x64) | `17.0.21.1+2` | Adoptium / GitHub Releases (`SHA-256: eafba094…f08c87`) | `.tools/jdk-17/` |
| Android Command-line Tools | `24.0` (`17093898`) | Google `dl.google.com` (`SHA-256: 38b020bc…2fdf4a`, `SHA-1: 967ec3b3…767a1ce`) | `.tools/android-sdk/cmdline-tools/latest/` |
| Gradle | `8.13` (`bin`) | `services.gradle.org` (`SHA-256: 20f1b117…aed78`) | `.tools/gradle-8.13/` |
| Android SDK `platform-tools` (`adb`) | `37.0.4` (`17106620`) | Google `repository2-3.xml` (`SHA-1: 1f41bf0a…b39e8`) | `.tools/android-sdk/platform-tools/` |
| Android SDK `platforms;android-36` | API `36`, rev `2` | Google `repository2-3.xml` (`SHA-1: 2c1a80dd…f576`) | `.tools/android-sdk/platforms/android-36/` |
| Android SDK `build-tools;36.0.0` | `36.0.0` | Google `repository2-3.xml` (`SHA-1: f16ccffd…7b50`) | `.tools/android-sdk/build-tools/36.0.0/` |

### Pinned App Build Dependencies (`gradle/libs.versions.toml`)

| Dependency / Plugin | Pinned Version |
|---|---|
| Android Gradle Plugin (`com.android.application`) | `8.11.0` |
| Kotlin & Compose Compiler Plugin | `2.1.21` |
| `androidx.core:core-ktx` | `1.16.0` |
| `androidx.activity:activity-compose` | `1.10.1` |
| `androidx.compose:compose-bom` | `2025.12.00` |
| `androidx.compose.ui:ui`, `ui-tooling-preview`, `ui-tooling` (debug) | Managed by Compose BOM `2025.12.00` |
| `androidx.compose.material3:material3` | Managed by Compose BOM `2025.12.00` |

---

## Disk Space Used

| Folder | Size |
|---|---:|
| `.tools/` (portable JDK, Android SDK, Gradle) | 865.19 MB |
| `.cache/` (Gradle, Android, tool caches) | 979.44 MB |
| `models/` (offline AI models) | 63 B |
| `build/` (all project build outputs) | 69.07 MB |
| `.git/` (repository metadata) | 0 B _(pre-init; regenerate after commit)_ |
| Source, scripts & docs | 978.38 KB |
| **Total project folder** | **1.87 GB** |

_Generated on 2026-12-19 11:00:05 +05:30 by `scripts/report-space.ps1`._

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
3. **Download & verify portable tools** (official HTTPS sources, verify SHA-256 before extracting, delete temp zips):
   - **JDK 17** (Eclipse Temurin zip) → extract to `.tools/jdk-17/`
   - **Android SDK Command-line Tools** (classic pure-Java `cmdline-tools;19.0` recommended on Windows machines with Application Control) → extract to `.tools/android-sdk/cmdline-tools/latest/`
   - **Gradle 8.13 bin zip** (`SHA-256: 20f1b1176237254a6fc204d8434196fa11a4cfb387567519c61556e8710aed78`) → extract to `.tools/gradle-8.13/`
   - **Android SDK packages** (`platform-tools`, `platforms;android-36`, `build-tools;36.0.0`) → extract or install into `.tools/android-sdk/` (with SDK licenses inside `.tools/android-sdk/licenses/`)
4. **Create gitignored `local.properties`** pointing to the portable SDK:
   ```properties
   sdk.dir=<ABSOLUTE_PATH_TO_PROJECT>\\.tools\\android-sdk
   ```
5. **Verify tools & build the debug APK:**
   ```powershell
   java -version
   adb version
   gradle :app:assembleDebug --no-daemon
   ```
   Output APK: `app\build\outputs\apk\debug\app-debug.apk`.
   *(Tip: using `gradle` uses `.tools\gradle-8.13` directly without downloading a second copy into `.cache\gradle\wrapper\dists`.)*

---

## Standing Engineering & Security Rules

1. Nothing is ever installed outside the project directory; every new download (library, model, tool) requires prior approval with name, version, size, and target folder.
2. Zero secrets, tokens, keystores, or credentials in Git, scripts, or remote URLs.
3. Minimal Android permissions, zero ads, zero analytics/telemetry, `usesCleartextTraffic="false"`, `allowBackup="false"`, and encrypted local storage for user data.
4. All dependencies checked and explicitly pinned.
5. After every phase: update this `README.md` (completed, pending, installed packages, disk usage via `scripts/report-space`), commit, and push.
