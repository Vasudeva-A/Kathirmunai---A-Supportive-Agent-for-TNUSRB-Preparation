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
| **Phase 2B** | Official TNUSRB 2021–2025 SI PYQ ingestion pipeline (`tools/pyq-ingest/`): 13 PDFs downloaded & hashed, offline `tesseract.js` WASM pilot completed on `JR_2023_TET_Qns.pdf` pp. 1–15 | **Pilot complete — awaiting review (recommend Option 3: external OCR)** |
| **Phase 3** | On-device AI chatbot, offline PDF RAG Q&A with citations, model manager (`modules/ai`) | Planned |
| **Phase 4** | Offline Tamil/English voice chat — STT & TTS (`modules/voice`) | Planned |
| **Phase 5** | Optional offline image generation (RAM/storage-gated), full hardening & release packaging | Planned |

---

## Completed Work

### Phase 0, Phase 1 & Phase 2A
- Isolated portable toolchain (`.tools/`), Variant A ("Nib of Dawn") branding + simplified 4-ray adaptive/monochrome icons inside 66dp safe zone, 5.5s pure Compose Canvas intro, `:ui`, `:security`, `:data` (Room `2.7.2` + SQLCipher `4.12.0`), `:exam`, verified pack importer, **15/15 unit tests passing**, debug APK `36.74 MB` (`versionName 0.3.0`), `aapt2` verified (zero runtime/network permissions, `usesCleartextTraffic=false`, `allowBackup=false`).

### Phase 2B — Offline WASM OCR Pilot (`JR_2023_TET_Qns.pdf` pp. 1–15)
- Downloaded all 13 approved official PDFs into `data/raw/` (gitignored, `77.47 MB` total).
- Installed pure-Python `pypdf==7.4.1` (zero native DLLs) and built [`extract_pages.py`](tools/pyq-ingest/extract_pages.py) (extracts all 31 embedded images including `/DCTDecode`, zlib-wrapped JPEG, and `/CCITTFaxDecode` with zero `Pillow`).
- Installed `tesseract.js@7.0.0` + `tesseract.js-core@7.0.0` locally in `tools/pyq-ingest/ocr/` with `--ignore-scripts` and `NPM_CONFIG_CACHE=.cache\npm` (13 packages; lockfile committed, `node_modules/` and `tessdata/` gitignored).
- Downloaded `tam.traineddata` and `eng.traineddata` from **`tesseract-ocr/tessdata_fast` pinned commit `87416418657359cb625c412a48b6e1d6d41c29bd`** (`2024-08-01`; `tessdata_best` failed with missing `DotProductSSE` inside `tesseract.js-core@7.0.0` WASM and was removed).
- Ran offline WASM OCR ([`run_ocr_pilot.js`](tools/pyq-ingest/ocr/run_ocr_pilot.js) + [`local_worker.js`](tools/pyq-ingest/ocr/local_worker.js)) with hard guards on `fetch`, `http`, `https`, and `net.Socket.connect` in both main and worker threads:
  - **Runtime:** `16.93s` total (`1.13s/page` across 15 pages)
  - **Overall avg word confidence:** `85.64%`
  - **Zero-network proof:** `network_attempts = 0` (`zero_network_verified = true`)
- Ran strict parser & validator ([`parse_tet_pilot.py`](tools/pyq-ingest/parse_tet_pilot.py), supports both `tesseract_js_wasm` and `external_ocr_google_drive` via `--ocr-source`) and built 100%-offline review report at `data/review/jr2023_tet.html` (uses bundled `noto_sans_tamil.ttf`, zero CDN):
  - **Series auto-detected:** `UNKNOWN` (cover page `A` misread as `as`/`BS`)
  - **Parsed blocks:** `96 / 100`
  - **Clean candidates:** **`0 / 100`** (`100 / 100` flagged `needs_review`; `options_count_0`: 30, `options_count_2`: 39, `options_count_3`: 24, `suspicious_chars`: 24, `broken_tamil_vowel_sign`: 2)
  - **Honest verdict:** Raw Tesseract confidence (`85.64%`) is misleading — `tessdata_fast` severely corrupts Tamil characters (`வென்றான்`→`வென்ரான்`, `சீர்திருத்தவாதி`→`சிதருத்தவாதி`, `ஆகும்`→`46.`), option labels `(B)/(C)/(D)`, `+`, `?`, and injects stray ZWNJ (`\u200C`) and QR-code noise. **Recommendation: switch to Option 3 (external Google Drive/Docs OCR → `data/raw/ocr/*.txt`).**

---

## Pending Work

- **Phase 2B decision (stopped for review):** Choose whether to switch to **Option 3 (external Google Drive OCR)** by placing `JR_2023_TET_Qns.txt` into `data/raw/ocr/` before continuing to `JR_2023_Open_Qns.pdf` and remaining 2022–2023 papers.
- **Phase 2B pack import:** Once verified questions are approved via review HTML decisions JSON, build `data/packs/tnusrb-si-2021-2025.json` + manifest (including `ocr_text_source` per paper) and import into the encrypted Room DB.
- **Phase 2 UI follow-up:** Interactive Practice & Mock Test palette UI and syllabus screen.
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

*(No SI written exams were held in 2021 or 2024. SI 2025 question paper PDFs are not yet published on `tnusrb.tn.gov.in`.)*

---

## Installed Tools, Fonts, OCR Data & Packages

### Portable Toolchain & Ingestion Tools

| Tool / Package | Version | Source & Checksums | Location |
|---|---|---|---|
| Eclipse Temurin JDK (Windows x64) | `17.0.21.1+2` | Adoptium (`SHA-256: eafba094…f08c87`) | `.tools/jdk-17/` |
| Android Command-line Tools | `19.0` (`13114758`) | Google (`SHA-1: 54a582f3…ac115`, `SHA-256: 98b565cb…5b003`) | `.tools/android-sdk/cmdline-tools/latest/` |
| Gradle | `8.13` (`bin`) | `services.gradle.org` (`SHA-256: 20f1b117…aed78`) | `.tools/gradle-8.13/` |
| `platform-tools` / `android-36` / `build-tools;36.0.0` | `37.0.4` / API `36` r2 / `36.0.0` | Google `repository2-3.xml` (SHA-1 verified) | `.tools/android-sdk/` |
| `pypdf` (pure Python, 0 native DLLs) | `7.4.1` | PyPI (`430.5 KB`, `SHA-256: 0704ea479dc0c794e559dfc90fa0855abf13b92dc3a8c67ceef09b77b822391a`) | `tools/pyq-ingest/.venv/` |
| `tesseract.js` (`--ignore-scripts`) | `7.0.0` | npm (`sha512-exPBkd+z…YE7mA==`) | `tools/pyq-ingest/ocr/node_modules/` |
| `tesseract.js-core` (`--ignore-scripts`) | `7.0.0` | npm (`sha512-WnNH518N…435Vw==`) | `tools/pyq-ingest/ocr/node_modules/` |
| `tam.traineddata` (`tessdata_fast` @ `87416418657359cb625c412a48b6e1d6d41c29bd`) | `2024-08-01` | GitHub (`3,237,963 B`, `SHA-256: d02fbec24be4b07e32e80d0ccfc3b6b67a3c5d61c9d0a7c8532677990912c6ec`) | `tools/pyq-ingest/ocr/tessdata/` |
| `eng.traineddata` (`tessdata_fast` @ `87416418657359cb625c412a48b6e1d6d41c29bd`) | `2024-08-01` | GitHub (`4,113,088 B`, `SHA-256: 7d4322bd2a7749724879683fc3912cb542f19906c83bcc1a52132556427170b2`) | `tools/pyq-ingest/ocr/tessdata/` |

### Bundled Variable Fonts (`modules/ui/src/main/res/font/`)

| Font File | Size | SHA-256 |
|---|---:|---|
| `noto_sans_tamil.ttf` | `332.7 KB` | `aa3a9b321f4b0bb2c40203ffbde9af89713227866e0e13f76e5b9eeea727cf88` |
| `noto_sans.ttf` | `2.00 MB` | `bfb7bb691513f12e734dc346c03a03f784912432d7e3fa8e56efcf906fe86b3d` |

### Pinned App Build Dependencies (`gradle/libs.versions.toml`)
AGP `8.11.0`, Kotlin `2.1.21`, KSP `2.1.21-2.0.2`, `core-ktx 1.16.0`, `appcompat 1.7.1`, `activity-compose 1.10.1`, `compose-bom 2025.12.00`, `navigation-compose 2.8.9`, `room 2.7.2`, `sqlcipher-android 4.12.0`, `sqlite-ktx 2.5.2`, `kotlinx-serialization-json 1.8.1`, `junit 4.13.2` (`testImplementation` only).

---

## Disk Space Used

| Folder | Size |
|---|---:|
| `.tools/` (portable JDK, Android SDK, Gradle) | 859.96 MB |
| `.cache/` (Gradle, Android, tool caches) | 1.59 GB |
| `models/` (offline AI models) | 63 B |
| `build/` (all project build outputs) | 165.51 MB |
| `.git/` (repository metadata) | 1.83 MB |
| Source, scripts & docs _(incl. gitignored `data/raw/`, `data/review/`, `.venv/`, `node_modules/`, `tessdata/`)_ | 158.43 MB |
| **Total project folder** | **2.75 GB** |

_Generated on 2026-12-19 11:38:50 +05:30 by `scripts/report-space.ps1`._

---

## Standing Engineering & Security Rules

1. Nothing is ever installed outside the project directory; every new download requires prior approval with name, version, size, and target folder.
2. Zero secrets, tokens, keystores, or credentials in Git, scripts, or remote URLs.
3. Minimal Android permissions, zero ads, zero telemetry, `usesCleartextTraffic="false"`, `allowBackup="false"`, and AES-256 SQLCipher encryption backed by Android Keystore.
4. All dependencies checked and explicitly pinned; never bypass Windows Application Control.
5. After every phase: update `README.md`, run `scripts/report-space`, commit, and push.
