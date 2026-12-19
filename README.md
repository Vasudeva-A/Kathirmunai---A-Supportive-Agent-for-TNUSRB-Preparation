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
| **Phase 2B** | Official TNUSRB 2021–2025 SI PYQ ingestion pipeline (`tools/pyq-ingest/`): 13 PDFs downloaded & hashed, pilot inspected (`JR_2023_TET_Qns.pdf` is a scanned image PDF; answer key is clean text, 100 Qs, A–D) | **Paused — awaiting OCR choice** |
| **Phase 3** | On-device AI chatbot, offline PDF RAG Q&A with citations, model manager (`modules/ai`) | Planned |
| **Phase 4** | Offline Tamil/English voice chat — STT & TTS (`modules/voice`) | Planned |
| **Phase 5** | Optional offline image generation (RAM/storage-gated), full hardening & release packaging | Planned |

---

## Completed Work

### Phase 0, Phase 1 & Phase 2A
- Isolated portable toolchain (`.tools/`), Variant A ("Nib of Dawn") branding + simplified 4-ray adaptive/monochrome icons inside 66dp safe zone, 5.5s pure Compose Canvas intro, `:ui`, `:security`, `:data` (Room `2.7.2` + SQLCipher `4.12.0`), `:exam`, verified pack importer, **15/15 unit tests passing**, debug APK `36.74 MB` (`versionName 0.3.0`), `aapt2` verified (zero runtime/network permissions, `usesCleartextTraffic=false`, `allowBackup=false`).

### Phase 2B — Official PDF Download & Pilot Inspection
- Verified official meaning on `tnusrb.tn.gov.in`: **JR 2023** = *Joint Recruitment of SIs of Police and Station Officers (SOs), Fire & Rescue Services Department – 2023*. `JR_2023_TET_Qns.pdf` and `JR_2023_Open_Qns.pdf` are common Open SI/SO papers; `JR_2023_DEPT_Police_Qns.pdf` is SI-specific.
- Downloaded all **13 approved official PDFs** into `data/raw/` (gitignored, `77.47 MB` total) with SHA-256 recorded in **Sources** below.
- Uninstalled blocked `PyMuPDF 2.3` (Windows Application Control blocked `_extra.pyd`), cleared `.cache/pip/`, and installed pure-Python **`pypdf==7.4.1`** with `--require-hashes --no-deps` inside `tools/pyq-ingest/.venv/`.
- Ran pilot inspector ([`tools/pyq-ingest/inspect_pilot.py`](tools/pyq-ingest/inspect_pilot.py)):
  - **`JR_2023_TET_Qns.pdf`** (20 pages, unencrypted): **100% scanned image PDF** — `0` embedded text chars, `31` embedded images. Requires Tamil OCR.
  - **`JR-2023FinalAnswerKeyTET.pdf`** (5 pages, unencrypted): **clean text PDF** — `100` questions (`Q1–Q100`), series `A`, `B`, `C`, `D`, zero deleted/dropped/multiple answers.

---

## Pending Work

- **Phase 2B OCR decision (awaiting user choice):** Choose between `tesseract.js` WASM (`Node v26.13.0` + `tam.traineddata` `tessdata_best`), portable Tesseract Windows `.exe` (likely blocked by Windows App Control), or manual external OCR (`data/raw/ocr/`).
- **Phase 2B remaining:** Parse `JR_2023_TET_Qns.pdf` pilot first, confirm quality & counts, then ingest remaining approved 2022 & 2023 papers, generate review report, promote approved items to `"verified"`, build `data/packs/tnusrb-si-2021-2025.json` + manifest, and import into encrypted Room DB.
- **Phase 2 UI follow-up:** Interactive Practice & Mock Test palette UI and syllabus screen once verified questions are imported.
- **Phases 3–5:** On-device AI/PDF RAG, offline Tamil/English voice chat, optional image generation & release packaging.

---

## Sources

Official authority: **Tamil Nadu Uniformed Services Recruitment Board (TNUSRB)** — `https://www.tnusrb.tn.gov.in/`
All PDFs below are stored locally in `data/raw/` (gitignored; **never committed**).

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

*(No SI written exams were held in 2021 or 2024. SI 2025 question paper PDFs are not yet published on `tnusrb.tn.gov.in`; SI 2025 keys were skipped until papers are available.)*

---

## Installed Tools, Fonts & Packages

### Portable Toolchain (inside `.tools/`) & Local Ingestion Venv (`tools/pyq-ingest/.venv/`)

| Tool / Package | Version | Source & Checksums | Location |
|---|---|---|---|
| Eclipse Temurin JDK (Windows x64) | `17.0.21.1+2` | Adoptium (`SHA-256: eafba0944f777abdc74d5aad16049c9b5a1275b6ce99e2939ba9f7f3e6f08c87`) | `.tools/jdk-17/` |
| Android Command-line Tools | `19.0` (`13114758`) | Google (`SHA-1: 54a582f3bf73e04253602f2d1c80bd5868aac115`, `SHA-256: 98b565cb657b012dae6794cefc0f66ae1efb4690c699b78a614b4a6a3505b003`) | `.tools/android-sdk/cmdline-tools/latest/` |
| Gradle | `8.13` (`bin`) | `services.gradle.org` (`SHA-256: 20f1b1176237254a6fc204d8434196fa11a4cfb387567519c61556e8710aed78`) | `.tools/gradle-8.13/` |
| Android SDK `platform-tools` (`adb`) | `37.0.4` (`17106620`) | Google (`SHA-1: 1f41bf0a29e264e62226a9800c7e5b7c0f2b39e8`) | `.tools/android-sdk/platform-tools/` |
| Android SDK `platforms;android-36` | API `36`, rev `2` | Google (`SHA-1: 2c1a80dd4d9f7d0e6dd336ec603d9b5c55a6f576`) | `.tools/android-sdk/platforms/android-36/` |
| Android SDK `build-tools;36.0.0` | `36.0.0` | Google (`SHA-1: f16ccffd34de8790dede813a6c7d8e2c11a27b50`) | `.tools/android-sdk/build-tools/36.0.0/` |
| `pypdf` (pure Python, 0 native DLLs) | `7.4.1` | PyPI (`430.5 KB`, `SHA-256: 0704ea479dc0c794e559dfc90fa0855abf13b92dc3a8c67ceef09b77b822391a`) | `tools/pyq-ingest/.venv/` |

### Bundled Variable Fonts (`modules/ui/src/main/res/font/`)

| Font File | Size | SHA-256 |
|---|---:|---|
| `noto_sans_tamil.ttf` | `332.7 KB` | `aa3a9b321f4b0bb2c40203ffbde9af89713227866e0e13f76e5b9eeea727cf88` |
| `noto_sans.ttf` | `2.00 MB` | `bfb7bb691513f12e734dc346c03a03f784912432d7e3fa8e56efcf906fe86b3d` |

### Pinned App Build Dependencies (`gradle/libs.versions.toml`)

| Dependency / Plugin | Version | Artifact Size | Checksum |
|---|---|---:|---|
| AGP (`application` & `library`) | `8.11.0` | — | — |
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

---

## Disk Space Used

| Folder | Size |
|---|---:|
| `.tools/` (portable JDK, Android SDK, Gradle) | 859.96 MB |
| `.cache/` (Gradle, Android, tool caches) | 1.57 GB |
| `models/` (offline AI models) | 63 B |
| `build/` (all project build outputs) | 165.51 MB |
| `.git/` (repository metadata) | 1.82 MB |
| Source, scripts & docs _(incl. `77.47 MB` gitignored `data/raw/` PDFs & `.venv`)_ | 99.00 MB |
| **Total project folder** | **2.67 GB** |

_Generated on 2026-12-19 11:29:44 +05:30 by `scripts/report-space.ps1`._

---

## How to Set Up the Environment from Scratch

1. Clone the repo and load session-only env: `. .\env.ps1` (Windows) or `source ./env.sh` (POSIX).
2. Place portable JDK 17 (`.tools/jdk-17/`), `cmdline-tools 19.0` (`.tools/android-sdk/cmdline-tools/latest/`), Gradle 8.13 (`.tools/gradle-8.13/`), accept SDK licenses inside `.tools/android-sdk/licenses/`, install `platform-tools`, `platforms;android-36`, `build-tools;36.0.0`.
3. Create gitignored `local.properties` pointing to `.tools/android-sdk`.
4. Android build & tests: `gradle :security:testDebugUnitTest :data:testDebugUnitTest :exam:testDebugUnitTest :ui:testDebugUnitTest :app:assembleDebug --no-daemon`.
5. Ingestion venv (optional): `python -m venv tools/pyq-ingest/.venv && tools/pyq-ingest/.venv/Scripts/python -m pip install --require-hashes --no-deps -r tools/pyq-ingest/requirements.lock`.

---

## Standing Engineering & Security Rules

1. Nothing is ever installed outside the project directory; every new download requires prior approval with name, version, size, and target folder.
2. Zero secrets, tokens, keystores, or credentials in Git, scripts, or remote URLs.
3. Minimal Android permissions, zero ads, zero telemetry, `usesCleartextTraffic="false"`, `allowBackup="false"`, and AES-256 SQLCipher encryption backed by Android Keystore.
4. All dependencies checked and explicitly pinned; never bypass Windows Application Control.
5. After every phase: update `README.md`, run `scripts/report-space`, commit, and push.
