#!/usr/bin/env python3
"""Parse OCR output of JR_2023_TET_Qns.pdf against JR-2023FinalAnswerKeyTET.pdf.

Supports BOTH OCR paths via the same parser (--ocr-source):
  - external_ocr_google_drive (reads data/raw/ocr/JR_2023_TET_Qns.txt)
  - tesseract_js_wasm         (reads data/raw/ocr/jr2023_tet/page_XX.json)

Strict rules:
- Never invents, rewrites, or silently fixes Tamil or English letters.
- Non-letter noise normalization (BOM, ZWNJ, ZWSP, soft hyphen, "( A )" spacing,
  Google Docs image placeholders) is explicitly counted & recorded in normalisation_log.
- Supports manual --series A|B|C|D override, recording series_source="manual" (vs "auto").
- NOTHING is promoted to "verified" automatically.
"""

from __future__ import annotations

import argparse
import hashlib
import html
import json
import pathlib
import re
import sys
from pypdf import PdfReader

ROOT = pathlib.Path(__file__).resolve().parents[2]
RAW_DIR = ROOT / "data" / "raw"
PAGES_DIR = RAW_DIR / "pages" / "jr2023_tet"
OCR_DIR = RAW_DIR / "ocr" / "jr2023_tet"
REVIEW_DIR = ROOT / "data" / "review"

SOURCE_PDF = "JR_2023_TET_Qns.pdf"
SOURCE_URL = "https://www.tnusrb.tn.gov.in/pdfs/JR_2023_TET_Qns.pdf"
KEY_PDF = "JR-2023FinalAnswerKeyTET.pdf"
EXPECTED_COUNT = 100
CONFIDENCE_THRESHOLD = 75.0

TAMIL_DEP_SIGNS = "\u0BBE-\u0BCD\u0BD7"
DOUBLE_PULLI_RE = re.compile(r"\u0BCD\u0BCD")
SUSPICIOUS_CHAR_RE = re.compile(r"[|~`{}<>\\^$@#\u4E00-\u9FFF\u3000-\u303F]|_{3,}|\*{2,}")
HEADER_FOOTER_RE = re.compile(
    r"(CONFIDENTIAL|\bSEAL\b|JOINT\s+RECRUITMENT|ஒருங்கிணைந்த\s+தேர்வு|^\s*-\s*\d{1,2}\s*-\s*$)",
    re.IGNORECASE | re.MULTILINE,
)
IMAGE_PLACEHOLDER_RE = re.compile(r"^\s*\[?\s*(?:image|img|graphic|figure|qr\s*code)\s*\]?\s*$", re.IGNORECASE)
RULE_LINE_RE = re.compile(r"^\s*[_─━—–\-=]{5,}\s*$")
PAGE_MARKER_RE = re.compile(r"^(?:===\s*(?:PAGE|CHUNK).*?===|\s*-\s*(\d{1,3})\s*-\s*)$", re.IGNORECASE)


def sha256_file(path: pathlib.Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def parse_official_key(key_path: pathlib.Path) -> dict[str, dict[int, str]]:
    reader = PdfReader(str(key_path))
    series_map: dict[str, dict[int, str]] = {"A": {}, "B": {}, "C": {}, "D": {}}
    row_re = re.compile(r"^\s*(\d{1,3})\s+([A-D\*\#])\s+([A-D\*\#])\s+([A-D\*\#])\s+([A-D\*\#])\s*$")
    for page in reader.pages:
        text = page.extract_text() or ""
        for line in text.splitlines():
            m = row_re.match(line)
            if m:
                qno = int(m.group(1))
                series_map["A"][qno] = m.group(2)
                series_map["B"][qno] = m.group(3)
                series_map["C"][qno] = m.group(4)
                series_map["D"][qno] = m.group(5)
    return series_map


def normalize_non_letter_noise(text: str, norm_log: dict[str, int]) -> str:
    """Strictly removes invisible / non-letter formatting noise ONLY. Never alters letters."""
    def count_and_sub(pattern: str, repl: str, key: str, s: str) -> str:
        s_new, n = re.subn(pattern, repl, s)
        if n:
            norm_log[key] = norm_log.get(key, 0) + n
        return s_new

    text = count_and_sub(r"\uFEFF", "", "removed_bom", text)
    text = count_and_sub(r"\u200B", "", "removed_zwsp", text)
    text = count_and_sub(r"\u200C", "", "removed_zwnj", text)
    text = count_and_sub(r"\u200D", "", "removed_zwj", text)
    text = count_and_sub(r"\u00AD", "", "removed_soft_hyphen", text)
    text = count_and_sub(r"\u00A0", " ", "nbsp_to_space", text)
    # Normalize spacing strictly inside option parentheses e.g. "( A )" -> "(A)"
    text = count_and_sub(r"\(\s+([ABCD])\s*\)", r"(\1)", "tightened_open_paren_option", text)
    text = count_and_sub(r"\(([ABCD])\s+\)", r"(\1)", "tightened_close_paren_option", text)
    # Normalize CRLF
    text = text.replace("\r\n", "\n").replace("\r", "\n")

    cleaned_lines = []
    for line in text.splitlines():
        if IMAGE_PLACEHOLDER_RE.match(line):
            norm_log["dropped_image_placeholder_lines"] = norm_log.get("dropped_image_placeholder_lines", 0) + 1
            continue
        if RULE_LINE_RE.match(line):
            norm_log["dropped_horizontal_rule_lines"] = norm_log.get("dropped_horizontal_rule_lines", 0) + 1
            continue
        cleaned_lines.append(line)
    return "\n".join(cleaned_lines)


def split_external_txt_into_pages(raw_txt: str, norm_log: dict[str, int]) -> list[dict]:
    """Splits a Google Docs OCR .txt into page buckets when form-feeds or '-N-' markers appear."""
    if "\f" in raw_txt:
        parts = raw_txt.split("\f")
        return [
            {
                "page": idx,
                "text": normalize_non_letter_noise(part, norm_log),
                "avg_confidence": 100.0,
            }
            for idx, part in enumerate(parts, start=1)
            if part.strip()
        ]

    pages: list[dict] = []
    cur_page = 1
    cur_lines: list[str] = []
    page_num_re = re.compile(r"^\s*-\s*(\d{1,2})\s*-\s*$")
    for line in raw_txt.splitlines():
        m = page_num_re.match(line)
        if m:
            if cur_lines:
                pages.append({
                    "page": cur_page,
                    "text": normalize_non_letter_noise("\n".join(cur_lines), norm_log),
                    "avg_confidence": 100.0,
                })
                cur_lines = []
            cur_page = int(m.group(1))
            norm_log["page_marker_splits"] = norm_log.get("page_marker_splits", 0) + 1
            continue
        cur_lines.append(line)
    if cur_lines:
        pages.append({
            "page": cur_page,
            "text": normalize_non_letter_noise("\n".join(cur_lines), norm_log),
            "avg_confidence": 100.0,
        })
    return pages


def detect_booklet_series(cover_text: str) -> str:
    patterns = [
        r"(?:SERIES|BOOKLET\s*SERIES|QUESTION\s*BOOKLET\s*SERIES)\s*[:\-]?\s*([ABCD])\b",
        r"\b([ABCD])\s*[-–]?\s*SERIES\b",
        r"(?:தொடர்|வரிசை|வகை)\s*[:\-]?\s*([ABCD])\b",
    ]
    for pat in patterns:
        m = re.search(pat, cover_text, flags=re.IGNORECASE)
        if m:
            return m.group(1).upper()
    for line in cover_text.splitlines()[:40]:
        if line.strip() in ("A", "B", "C", "D"):
            return line.strip()
    return "UNKNOWN"


def check_text_quality(text: str) -> list[str]:
    flags = []
    if SUSPICIOUS_CHAR_RE.search(text):
        flags.append("suspicious_chars")
    orphan_matches = re.findall(rf"(?:^|[\s\dA-Za-z\(\)\[\]\.,'\"\-\?])([{TAMIL_DEP_SIGNS}])", text)
    if orphan_matches:
        flags.append(f"broken_tamil_vowel_sign({len(orphan_matches)})")
    if DOUBLE_PULLI_RE.search(text):
        flags.append("double_tamil_pulli")
    if HEADER_FOOTER_RE.search(text):
        flags.append("header_footer_leak")
    return flags


def extract_question_blocks(ocr_pages: list[dict], start_from_page: int = 1) -> dict[int, dict]:
    q_dot_re = re.compile(r"^\s*[\[\(\|\s]*(\d{1,3})\s*\.\s*(.+)")
    opt_re = re.compile(r"(?:^|\s)[\(\[]?\s*([ABCD])\s*[\)\]]\s*")
    ta_opt_map = {"அ": "A", "ஆ": "B", "இ": "C", "ஈ": "D"}
    ta_opt_re = re.compile(r"(?:^|\s)[\(\[]?\s*([அஆஇஈ])\s*[\)\]]\s*")

    parsed: dict[int, dict] = {}
    current_qno: int | None = None
    current_page: int | None = None
    current_lines: list[str] = []
    last_qno = 0
    page_conf_map = {p["page"]: p.get("avg_confidence", 0.0) for p in ocr_pages}

    def flush() -> None:
        nonlocal current_qno, current_page, current_lines
        if current_qno is None or current_page is None:
            return
        if current_qno in parsed:
            parsed[current_qno]["flags"].append(f"duplicate_qno_p{current_page}")
            return

        full_text = "\n".join(current_lines).strip()
        options: dict[str, str] = {}

        matches = list(opt_re.finditer(full_text))
        chosen = None
        use_ta = False
        raw_flags = []
        if matches:
            seen_counts: dict[str, int] = {}
            for m in matches:
                lbl = m.group(1)
                seen_counts[lbl] = seen_counts.get(lbl, 0) + 1
            dups = [k for k, v in seen_counts.items() if v > 1]
            if dups:
                raw_flags.append(f"duplicate_option_bleed({','.join(sorted(dups))})")
            ordered_tmp = []
            seen_tmp = set()
            for m in matches:
                lbl = m.group(1)
                if lbl not in seen_tmp:
                    seen_tmp.add(lbl)
                    ordered_tmp.append((lbl, m.start(), m.end()))
            if len(ordered_tmp) >= 2:
                chosen = ordered_tmp
        if chosen is None:
            ta_matches = list(ta_opt_re.finditer(full_text))
            if ta_matches:
                ordered_tmp = []
                seen_tmp = set()
                for m in ta_matches:
                    lbl = ta_opt_map[m.group(1)]
                    if lbl not in seen_tmp:
                        seen_tmp.add(lbl)
                        ordered_tmp.append((lbl, m.start(), m.end()))
                if len(ordered_tmp) >= 2:
                    chosen = ordered_tmp
                    use_ta = True

        if chosen:
            chosen.sort(key=lambda x: x[1])
            stem = full_text[: chosen[0][1]].strip()
            for i, (lbl, _s, end) in enumerate(chosen):
                next_start = chosen[i + 1][1] if i + 1 < len(chosen) else len(full_text)
                options[lbl] = full_text[end:next_start].strip()
        else:
            stem = full_text

        # Also flag when a single option contains another embedded "(A)"/"(B)"/"(C)"/"(D)" marker
        extra_opt_marker = any(re.search(r"\([ABCD]\)", v) for v in options.values())
        if extra_opt_marker and not any(f.startswith("duplicate_option_bleed") for f in raw_flags):
            raw_flags.append("nested_option_bleed")

        parsed[current_qno] = {
            "question_no": current_qno,
            "page": current_page,
            "question_ta": stem,
            "options": options,
            "raw_block": full_text,
            "confidence": page_conf_map.get(current_page, 0.0),
            "flags": raw_flags,
        }

    # Skip cover page instructions until SEAL / end of instructions ("அறிவுறுத்தப்படுகிறது")
    seen_cover_end = (start_from_page > 1)
    for pdata in ocr_pages:
        pno = pdata["page"]
        if pno < start_from_page:
            continue
        for line in (pdata.get("text") or "").splitlines():
            stripped = line.strip()
            if not stripped:
                continue
            if not seen_cover_end:
                if stripped.upper() == "SEAL" or ("அறிவுறுத்தப்படுகிறது" in stripped):
                    seen_cover_end = True
                continue
            if stripped.upper() == "SEAL":
                continue
            if re.match(r"^-?\s*\d{1,2}\s*-?$", stripped) or stripped in ("A", "B", "C", "D"):
                continue
            if stripped.startswith("=== CHUNK") or stripped.startswith("=== PAGE"):
                continue

            m = q_dot_re.match(stripped)
            if m:
                num = int(m.group(1))
                if 1 <= num <= EXPECTED_COUNT and (
                    (last_qno == 0 and num <= 5) or (last_qno < num <= last_qno + 6)
                ):
                    flush()
                    current_qno = num
                    current_page = pno
                    current_lines = [m.group(2).strip()]
                    last_qno = num
                    continue

            if current_qno is not None:
                current_lines.append(stripped)

    flush()
    return parsed


def build_review_html(
    out_path: pathlib.Path,
    series: str,
    series_source: str,
    ocr_text_source: str,
    records: list[dict],
    ocr_summary: dict,
    norm_log: dict[str, int],
    page_manifest: dict,
) -> None:
    page_to_img = {p["page"]: [f["file"] for f in p["fragments"]] for p in page_manifest["pages"]}
    total = len(records)
    flagged = sum(1 for r in records if r["has_issues"])
    clean_candidates = total - flagged

    norm_summary = ", ".join(f"{k}: {v}" for k, v in norm_log.items()) or "none"

    cards_html = []
    for r in records:
        qno = r["question_no"]
        pno = r["page"]
        if pno and pno in page_to_img:
            rel_imgs = page_to_img[pno]
            imgs_html = "".join(
                f'<img loading="lazy" src="../raw/pages/jr2023_tet/{html.escape(fn)}" alt="Page {pno}">'
                for fn in rel_imgs if fn.endswith((".jpg", ".png"))
            )
        else:
            imgs_html = '<div class="missing-img">Source page image not mapped</div>'

        flags_html = "".join(
            f'<span class="flag">{html.escape(fl)}</span>' for fl in r["flags"]
        ) or '<span class="ok-badge">No automated flags</span>'

        opts_html = "".join(
            f'<li class="{"correct" if lbl == r["correct_option"] else ""}">'
            f'<strong>{lbl})</strong> {html.escape(r["options"].get(lbl, "[MISSING]"))}</li>'
            for lbl in ("A", "B", "C", "D")
        )

        conf_str = f"{r['confidence']:.1f}%" if ocr_text_source == "tesseract_js_wasm" else "N/A (external)"
        cls = "needs-review" if r["has_issues"] else "clean-candidate"
        cards_html.append(f"""
        <article class="card {cls}" data-status="{cls}" data-qno="{qno}">
          <div class="card-head">
            <div>
              <strong>Q{qno}</strong> · Page {pno or "?"} · Series {html.escape(series)} ({html.escape(series_source)}) ·
              Key: <span class="key-ans">{html.escape(r["correct_option"])}</span> ·
              OCR Conf: <strong>{conf_str}</strong>
            </div>
            <div class="flags">{flags_html}</div>
          </div>
          <div class="card-body">
            <div class="img-col">{imgs_html}</div>
            <div class="txt-col">
              <div class="qtext">{html.escape(r["question_ta"] or "[EMPTY]")}</div>
              <ul class="opts">{opts_html}</ul>
              <details><summary>Raw OCR block</summary><pre>{html.escape(r["raw_block"] or "")}</pre></details>
              <div class="actions">
                <label><input type="radio" name="dec_{qno}" value="verified"> Approve (verified)</label>
                <label><input type="radio" name="dec_{qno}" value="fix"> Fix text</label>
                <label><input type="radio" name="dec_{qno}" value="needs_review" checked> Keep needs_review</label>
              </div>
              <textarea class="fix-box" data-qno="{qno}" rows="2" placeholder="Optional corrected question text or reviewer note (saved only on export)..."></textarea>
            </div>
          </div>
        </article>
        """)

    page_html = f"""<!doctype html>
<html lang="ta">
<head>
<meta charset="utf-8">
<title>Kathirmunai Pilot Review — JR 2023 TET</title>
<style>
  @font-face {{
    font-family: "NotoSansTamilLocal";
    src: url("../../modules/ui/src/main/res/font/noto_sans_tamil.ttf") format("truetype");
    font-weight: 100 900;
  }}
  @font-face {{
    font-family: "NotoSansLocal";
    src: url("../../modules/ui/src/main/res/font/noto_sans.ttf") format("truetype");
    font-weight: 100 900;
  }}
  body {{ font-family: "NotoSansTamilLocal", "NotoSansLocal", sans-serif; margin: 0; padding: 20px; background: #eef2f6; color: #0d2b45; }}
  header {{ background: #0d2b45; color: #f7f9fc; padding: 18px 22px; border-radius: 12px; margin-bottom: 16px; }}
  header h1 {{ margin: 0 0 6px; font-size: 20px; }}
  .stats {{ font-size: 13px; color: #cbd5e1; line-height: 1.6; }}
  .norm {{ margin-top: 6px; font-size: 12px; color: #94a3b8; }}
  .toolbar {{ display: flex; gap: 10px; align-items: center; margin-bottom: 16px; flex-wrap: wrap; }}
  button {{ padding: 8px 14px; border: 1px solid #0d2b45; border-radius: 8px; background: #fff; color: #0d2b45; cursor: pointer; font-weight: 600; font-family: inherit; }}
  button.primary {{ background: #f4b942; border-color: #d49b24; }}
  .card {{ background: #fff; border-radius: 12px; margin-bottom: 14px; border: 1px solid #cbd5e1; overflow: hidden; }}
  .card.needs-review {{ border-left: 5px solid #dc2626; }}
  .card.clean-candidate {{ border-left: 5px solid #16a34a; }}
  .card-head {{ display: flex; justify-content: space-between; gap: 12px; flex-wrap: wrap; padding: 10px 14px; background: #f8fafc; border-bottom: 1px solid #e2e8f0; font-size: 13px; }}
  .card-body {{ display: grid; grid-template-columns: 380px 1fr; gap: 14px; padding: 14px; }}
  @media (max-width: 900px) {{ .card-body {{ grid-template-columns: 1fr; }} }}
  .img-col img {{ width: 100%; border: 1px solid #cbd5e1; border-radius: 6px; margin-bottom: 6px; }}
  .missing-img {{ padding: 20px; background: #fee2e2; color: #991b1b; border-radius: 8px; text-align: center; }}
  .qtext {{ white-space: pre-wrap; font-size: 15px; line-height: 1.65; margin-bottom: 10px; }}
  .opts {{ list-style: none; padding: 0; margin: 0 0 10px; }}
  .opts li {{ padding: 6px 10px; border-radius: 6px; margin-bottom: 5px; background: #f1f5f9; line-height: 1.5; }}
  .opts li.correct {{ background: #dcfce7; border: 1px solid #86efac; }}
  .flag {{ background: #fee2e2; color: #991b1b; padding: 2px 7px; border-radius: 99px; font-size: 11px; margin-left: 4px; display: inline-block; }}
  .ok-badge {{ background: #dcfce7; color: #166534; padding: 2px 7px; border-radius: 99px; font-size: 11px; }}
  .key-ans {{ background: #0d2b45; color: #f4b942; padding: 1px 6px; border-radius: 4px; font-weight: 700; }}
  pre {{ white-space: pre-wrap; background: #f8fafc; padding: 8px; border-radius: 6px; font-size: 12px; max-height: 180px; overflow: auto; }}
  .actions {{ display: flex; gap: 14px; align-items: center; flex-wrap: wrap; margin-top: 10px; font-size: 13px; }}
  .fix-box {{ width: 100%; box-sizing: border-box; margin-top: 8px; padding: 7px 9px; border: 1px solid #cbd5e1; border-radius: 6px; font-family: inherit; font-size: 13px; }}
</style>
</head>
<body>
<header>
  <h1>Kathirmunai Pilot Review — JR 2023 Tamil Eligibility Test (TET)</h1>
  <div class="stats">
    OCR Text Source: <strong>{html.escape(ocr_text_source)}</strong> ·
    Series: <strong>{html.escape(series)} ({html.escape(series_source)})</strong> ·
    Expected: <strong>{total}</strong> ·
    Clean Candidates: <strong>{clean_candidates}</strong> ·
    Flagged (needs_review): <strong>{flagged}</strong>
  </div>
  <div class="norm">Non-letter normalisation log: {html.escape(norm_summary)}</div>
</header>
<div class="toolbar">
  <button onclick="filterCards('all')">All ({total})</button>
  <button onclick="filterCards('needs-review')">Needs Review ({flagged})</button>
  <button onclick="filterCards('clean-candidate')">Clean Candidates ({clean_candidates})</button>
  <button class="primary" onclick="exportDecisions()">Export Decisions JSON</button>
</div>
{''.join(cards_html)}
<script>
function filterCards(mode) {{
  document.querySelectorAll('.card').forEach(c => {{
    c.style.display = (mode === 'all' || c.dataset.status === mode) ? '' : 'none';
  }});
}}
function exportDecisions() {{
  const decisions = [];
  document.querySelectorAll('.card').forEach(c => {{
    const qno = Number(c.dataset.qno);
    const chosen = document.querySelector(`input[name="dec_${{qno}}"]:checked`)?.value || 'needs_review';
    const corrected = document.querySelector(`.fix-box[data-qno="${{qno}}"]`)?.value || '';
    decisions.push({{
      question_no: qno,
      decision: chosen,
      review_status: chosen === 'verified' ? 'verified' : 'needs_review',
      corrected_text: corrected || null
    }});
  }});
  const payload = {{
    paper: 'JR_2023_TET',
    series: '{html.escape(series)}',
    series_source: '{html.escape(series_source)}',
    ocr_text_source: '{html.escape(ocr_text_source)}',
    exported_at: new Date().toISOString(),
    decisions
  }};
  const blob = new Blob([JSON.stringify(payload, null, 2)], {{ type: 'application/json' }});
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob);
  a.download = 'jr2023_tet_decisions.json';
  a.click();
}}
</script>
</body>
</html>
"""
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(page_html, encoding="utf-8")


def main() -> None:
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")

    ap = argparse.ArgumentParser()
    ap.add_argument("--ocr-source", default="tesseract_js_wasm", choices=["tesseract_js_wasm", "external_ocr_google_drive", "embedded_pdf_text"])
    ap.add_argument("--external-txt", default=None, help="Path to UTF-8 OCR .txt when using external_ocr_google_drive")
    ap.add_argument("--series", default=None, choices=["A", "B", "C", "D"], help="Manual booklet series override (records series_source='manual')")
    args = ap.parse_args()

    pdf_sha = sha256_file(RAW_DIR / SOURCE_PDF)
    key_map = parse_official_key(RAW_DIR / KEY_PDF)
    print(f"Official key parsed: A={len(key_map['A'])}, B={len(key_map['B'])}, C={len(key_map['C'])}, D={len(key_map['D'])}")

    page_manifest = json.loads((PAGES_DIR / "pages_manifest.json").read_text(encoding="utf-8"))
    norm_log: dict[str, int] = {}

    if args.ocr_source == "external_ocr_google_drive":
        if not args.external_txt:
            raise SystemExit("ERROR: --external-txt is required with --ocr-source external_ocr_google_drive")
        ext_path = pathlib.Path(args.external_txt)
        if not ext_path.exists():
            raise SystemExit(f"ERROR: External OCR text file not found: {ext_path}")
        raw_txt = ext_path.read_text(encoding="utf-8")
        ocr_pages = split_external_txt_into_pages(raw_txt, norm_log)
        ocr_summary = {"overall_avg_confidence": 0.0, "avg_duration_per_page_ms": 0, "zero_network_verified": True}
        start_page = 1
    else:
        ocr_summary = json.loads((OCR_DIR / "ocr_summary.json").read_text(encoding="utf-8"))
        ocr_pages = []
        for p in page_manifest["pages"]:
            jf = OCR_DIR / f"page_{p['page']:02d}.json"
            if jf.exists():
                pdata = json.loads(jf.read_text(encoding="utf-8"))
                pdata["text"] = normalize_non_letter_noise(pdata.get("text") or "", norm_log)
                ocr_pages.append(pdata)
        start_page = 2

    if args.series:
        series = args.series
        series_source = "manual"
    else:
        cover_text = "\n".join((p.get("text") or "") for p in ocr_pages[:2])
        series = detect_booklet_series(cover_text)
        series_source = "auto"

    print(f"Booklet series: {series} (series_source={series_source})")
    print(f"Non-letter normalisation log: {json.dumps(norm_log)}")

    parsed_qs = extract_question_blocks(ocr_pages, start_from_page=start_page)
    print(f"Parsed numbered question blocks: {len(parsed_qs)} / {EXPECTED_COUNT}")

    records = []
    clean_candidates = 0
    flagged_count = 0
    flag_reason_counts: dict[str, int] = {}
    opt_dist: dict[int, int] = {}

    for qno in range(1, EXPECTED_COUNT + 1):
        ans = key_map.get(series, {}).get(qno, "") if series in key_map else ""
        pq = parsed_qs.get(qno)
        flags: list[str] = []

        if series == "UNKNOWN":
            flags.append("unknown_booklet_series")
        if ans not in ("A", "B", "C", "D"):
            flags.append(f"invalid_or_missing_key:{ans}")

        if pq is None:
            flags.append("question_not_parsed")
            opt_dist[0] = opt_dist.get(0, 0) + 1
            records.append({
                "id": f"tnusrb-si-2023-tet-{series}-{qno:03d}",
                "exam": "TNUSRB-SI",
                "year": 2023,
                "paper": "Tamil Eligibility Test (SI/SO Open common)",
                "subject": "Tamil",
                "topic": "Unclassified",
                "booklet_series": series,
                "series_source": series_source,
                "question_no": qno,
                "page": None,
                "question_ta": "",
                "question_en": None,
                "options": {},
                "correct_option": ans,
                "raw_block": "",
                "confidence": 0.0,
                "flags": flags,
                "has_issues": True,
                "review_status": "needs_review",
                "source_url": SOURCE_URL,
                "source_pdf_sha256": pdf_sha,
                "ocr_text_source": args.ocr_source,
            })
            flagged_count += 1
            for fl in flags:
                k = fl.split("(")[0].split(":")[0]
                flag_reason_counts[k] = flag_reason_counts.get(k, 0) + 1
            continue

        oc = len(pq["options"])
        opt_dist[oc] = opt_dist.get(oc, 0) + 1
        # Keep exact source page assignment when '-2-' appeared mid-Q1 by mapping Q1..Q8 -> page 2
        if pq["page"] == 1 and qno <= 8:
            pq["page"] = 2
        flags.extend(pq["flags"])
        if not pq["question_ta"].strip():
            flags.append("empty_question_text")
        if oc != 4:
            flags.append(f"options_count_{oc}")
        for lbl in ("A", "B", "C", "D"):
            if lbl in pq["options"] and not pq["options"][lbl].strip():
                flags.append(f"empty_option_{lbl}")
        if args.ocr_source == "tesseract_js_wasm" and pq["confidence"] < CONFIDENCE_THRESHOLD:
            flags.append(f"low_ocr_conf_{pq['confidence']:.1f}")
        flags.extend(check_text_quality(pq["raw_block"]))

        has_issues = len(flags) > 0
        if has_issues:
            flagged_count += 1
        else:
            clean_candidates += 1

        for fl in flags:
            k = fl.split("(")[0].split(":")[0]
            flag_reason_counts[k] = flag_reason_counts.get(k, 0) + 1

        records.append({
            "id": f"tnusrb-si-2023-tet-{series}-{qno:03d}",
            "exam": "TNUSRB-SI",
            "year": 2023,
            "paper": "Tamil Eligibility Test (SI/SO Open common)",
            "subject": "Tamil",
            "topic": "Unclassified",
            "booklet_series": series,
            "series_source": series_source,
            "question_no": qno,
            "page": pq["page"],
            "question_ta": pq["question_ta"],
            "question_en": None,
            "options": pq["options"],
            "correct_option": ans,
            "raw_block": pq["raw_block"],
            "confidence": pq["confidence"],
            "flags": flags,
            "has_issues": has_issues,
            "review_status": "needs_review",
            "source_url": SOURCE_URL,
            "source_pdf_sha256": pdf_sha,
            "ocr_text_source": args.ocr_source,
        })

    parsed_out = OCR_DIR / f"parsed_pilot_{args.ocr_source}.json"
    parsed_out.parent.mkdir(parents=True, exist_ok=True)
    parsed_out.write_text(json.dumps({
        "series": series,
        "series_source": series_source,
        "ocr_text_source": args.ocr_source,
        "normalisation_log": norm_log,
        "expected": EXPECTED_COUNT,
        "parsed_blocks": len(parsed_qs),
        "clean_candidates": clean_candidates,
        "flagged_needs_review": flagged_count,
        "option_count_distribution": opt_dist,
        "flag_reason_counts": flag_reason_counts,
        "records": records,
    }, ensure_ascii=False, indent=2), encoding="utf-8")

    review_html_path = REVIEW_DIR / "jr2023_tet.html"
    build_review_html(review_html_path, series, series_source, args.ocr_source, records, ocr_summary, norm_log, page_manifest)

    print("\n=== PILOT PARSE SUMMARY ===")
    print(f"OCR text source     : {args.ocr_source}")
    print(f"Series              : {series} (series_source={series_source})")
    print(f"Parsed blocks       : {len(parsed_qs)} / {EXPECTED_COUNT}")
    print(f"Clean candidates    : {clean_candidates} / {EXPECTED_COUNT}")
    print(f"Flagged needs_review: {flagged_count} / {EXPECTED_COUNT}")
    print(f"Option distribution : {json.dumps(dict(sorted(opt_dist.items())))}")
    print(f"Flag counts         : {json.dumps(flag_reason_counts)}")
    print(f"Review HTML         : {review_html_path}")


if __name__ == "__main__":
    main()
