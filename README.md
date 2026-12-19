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
| **Phase 2B** | Official TNUSRB 2021–2025 SI PYQ ingestion (`tools/pyq-ingest/`): **Option 3 (External Google Drive OCR) proven on `JR_2023_TET_Qns.pdf`** — 100/100 parsed, 59 clean candidates, 41 flagged `needs_review` (strict bleed & QR checks) | **Pilot complete — awaiting review of `jr2023_tet.html`** |
| **Phase 3** | On-device AI chatbot, offline PDF RAG Q&A with citations, model manager (`modules/ai`) | Planned |
| **Phase 4** | Offline Tamil/English voice chat — STT & TTS (`modules/voice`) | Planned |
| **Phase 5** | Optional offline image generation (RAM/storage-gated), full hardening & release packaging | Planned |

---

## External OCR Workflow (Option 3 — Approved Decision)

Because the offline `tesseract.js` (`tessdata_fast`) pilot produced `0/100` clean candidates (corrupting Tamil spelling like `வென்றான்`→`வென்ரான்`, formulas like `சரி + ந் + த் + உ`, and `(B)/(C)/(D)` option labels despite `85.64%` avg word confidence), **Option 3 (external Google Drive OCR)** is the approved path.

1. **For large PDFs (when ready):** Split into N-page chunks (default `10`) using pure-Python [`split_pdf.py`](tools/pyq-ingest/split_pdf.py):
   ```powershell
   tools\pyq-ingest\.venv\Scripts\python.exe tools\pyq-ingest\split_pdf.py JR_2023_Open_Qns.pdf --pages 10
   ```
   Chunks are saved to `data/raw/split/<slug>/part_01.pdf`, `part_02.pdf`, ... (gitignored) with sizes printed.
2. **External OCR:** Upload each chunk (or full 20-page `JR_2023_TET_Qns.pdf`) to Google Drive → **Open with Google Docs** → **File → Download → Plain Text (.txt)**.
3. **Merge chunks back in order** (for split PDFs):
   ```powershell
   tools\pyq-ingest\.venv\Scripts\python.exe tools\pyq-ingest\split_pdf.py merge <slug>
   ```
   Produces `data/raw/ocr/<PDF_NAME>.txt` with explicit `=== CHUNK part_XX (PAGES A-B) ===` boundary markers.
4. **Parse & review** (`--series A` override records `"series_source": "manual"`; all non-letter noise normalization is logged in `normalisation_log`; zero Tamil letters are silently altered):
   ```powershell
   tools\pyq-ingest\.venv\Scripts\python.exe tools\pyq-ingest\parse_tet_pilot.py `
     --ocr-source external_ocr_google_drive `
     --external-txt data\raw\ocr\JR_2023_TET_Qns.txt `
     --series A
   ```
5. Open `data/review/jr2023_tet.html` offline (uses bundled `noto_sans_tamil.ttf`), review each question against its source page image, and export decisions JSON.
6. *(Once the external-OCR TET pilot is approved, retire `tools/pyq-ingest/ocr/node_modules/` and `tessdata/` to reclaim ~52 MB.)*

---

## Completed Work

### Phase 0, Phase 1 & Phase 2A
- Portable isolated toolchain (`.tools/`), Variant A branding + 4-ray adaptive/monochrome icons inside 66dp safe zone, 5.5s pure Compose Canvas intro, `:ui`, `:security`, `:data` (Room `2.7.2` + SQLCipher `4.12.0`), `:exam`, verified pack importer, **15/15 unit tests passing**, debug APK `36.74 MB` (`versionName 0.3.0`), `aapt2` verified (zero runtime/network permissions).

### Phase 2B — External Google Drive OCR Pilot Complete (`JR_2023_TET_Qns.pdf`)
- Split `JR_2023_TET_Qns.pdf` pp. 1–15 into 3 chunks (`part_01..03.pdf`), copied user's Google Drive OCR `.txt` exports into `data/raw/split/jr2023_tet/` (gitignored), recorded SHA-256 of each part + merged output inside `split_manifest.json`.
- Upgraded [`split_pdf.py`](tools/pyq-ingest/split_pdf.py) with UTF-8 BOM / UTF-16 LE/BE detection, pure-Python `.docx` XML extraction, SHA-256 recording, and strict partial-merge refusal.
- Upgraded [`parse_tet_pilot.py`](tools/pyq-ingest/parse_tet_pilot.py) with cover-page skip (`SEAL`), `--series A` override (`series_source="manual"`), explicit non-letter `normalisation_log`, duplicate/nested option-bleed detection, and QR-glyph (`回回` / CJK) detection.
- **Pilot results (vs. `tesseract.js` `tessdata_fast`):**
  - Parsed blocks: **`100 / 100`** (vs. `96 / 100`)
  - All 4 options present: **`83 / 100`** (vs. `7 / 100`)
  - Strictly clean candidates: **`59 / 100`** (vs. `0 / 100`)
  - Flagged `needs_review`: **`41 / 100`** (`options_count_2`: 12, `options_count_3`: 5, `duplicate_option_bleed`: 14, `nested_option_bleed`: 1, `suspicious_chars`: 11 — mostly QR noise & Google Docs 2-column option reordering)
  - Broken Tamil vowel signs: **`0`** (vs. `2`); stray ZWNJ: **`0`** (vs. hundreds)
  - Offline review HTML regenerated at `data/review/jr2023_tet.html` (bundled `noto_sans_tamil.ttf`, zero CDN).

---

## Pending Work

- **Immediate (waiting for your review):** Open `data/review/jr2023_tet.html` offline, review/fix the 41 flagged items (and spot-check the 59 clean candidates), and export `jr2023_tet_decisions.json`.
- **Next:** Proceed to `JR_2023_Open_Qns.pdf` (General Studies), then `JR_2023_DEPT_Police_Qns.pdf` and 2022 papers; retire `tools/pyq-ingest/ocr/node_modules/` & `tessdata/` (~52 MB) once ready; build `data/packs/tnusrb-si-2021-2025.json` + manifest and import into encrypted Room DB.
- **Phases 3–5:** On-device AI/PDF RAG, offline Tamil/English voice chat, optional image generation & release packaging.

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

## Installed Tools, Fonts, OCR Data & Packages

- **Android portable toolchain (`.tools/`):** Temurin JDK `17.0.21.1+2`, Android `cmdline-tools 19.0`, Gradle `8.13`, `platform-tools 37.0.4`, `platforms;android-36` rev `2`, `build-tools;36.0.0`.
- **Ingestion tools (`tools/pyq-ingest/`):** `pypdf==7.4.1` (`430.5 KB`, `SHA-256: 0704ea479dc0c794e559dfc90fa0855abf13b92dc3a8c67ceef09b77b822391a`), `inspect_pilot.py`, `extract_pages.py`, `split_pdf.py`, `parse_tet_pilot.py`.
- **OCR packages (kept until retired after external OCR pilot):** `tesseract.js@7.0.0`, `tesseract.js-core@7.0.0`, `tessdata_fast` @ `87416418657359cb625c412a48b6e1d6d41c29bd` (`tam.traineddata`: `3,237,963 B`, `SHA-256: d02fbec24be4b07e32e80d0ccfc3b6b67a3c5d61c9d0a7c8532677990912c6ec`; `eng.traineddata`: `4,113,088 B`, `SHA-256: 7d4322bd2a7749724879683fc3912cb542f19906c83bcc1a52132556427170b2`).
- **Bundled variable fonts (`modules/ui/src/main/res/font/`):** `noto_sans_tamil.ttf` (`332.7 KB`, `SHA-256: aa3a9b321f4b0bb2c40203ffbde9af89713227866e0e13f76e5b9eeea727cf88`), `noto_sans.ttf` (`2.00 MB`, `SHA-256: bfb7bb691513f12e734dc346c03a03f784912432d7e3fa8e56efcf906fe86b3d`).
- **App dependencies (`gradle/libs.versions.toml`):** AGP `8.11.0`, Kotlin `2.1.21`, KSP `2.1.21-2.0.2`, `core-ktx 1.16.0`, `appcompat 1.7.1`, `activity-compose 1.10.1`, `compose-bom 2025.12.00`, `navigation-compose 2.8.9`, `room 2.7.2`, `sqlcipher-android 4.12.0`, `sqlite-ktx 2.5.2`, `kotlinx-serialization-json 1.8.1`, `junit 4.13.2` (`testImplementation`).

---

## Disk Space Used

| Folder | Size |
|---|---:|
| `.tools/` (portable JDK, Android SDK, Gradle) | 859.96 MB |
| `.cache/` (Gradle, Android, tool caches) | 1.59 GB |
| `models/` (offline AI models) | 63 B |
| `build/` (all project build outputs) | 165.51 MB |
| `.git/` (repository metadata) | 1.85 MB |
| Source, scripts & docs _(incl. gitignored `data/raw/`, `data/review/`, `.venv/`, `node_modules/`, `tessdata/`)_ | 160.50 MB |
| **Total project folder** | **2.75 GB** |

_Generated on 2026-12-19 17:42:52 +05:30 by `scripts/report-space.ps1`._

---

## Standing Engineering & Security Rules

1. Nothing is ever installed outside the project directory; every new download requires prior approval with name, version, size, and target folder.
2. Zero secrets, tokens, keystores, or credentials in Git, scripts, or remote URLs.
3. Minimal Android permissions, zero ads, zero telemetry, `usesCleartextTraffic="false"`, `allowBackup="false"`, and AES-256 SQLCipher encryption backed by Android Keystore.
4. All dependencies checked and explicitly pinned; never bypass Windows Application Control.
5. After every phase: update `README.md`, run `scripts/report-space`, commit, and push.
