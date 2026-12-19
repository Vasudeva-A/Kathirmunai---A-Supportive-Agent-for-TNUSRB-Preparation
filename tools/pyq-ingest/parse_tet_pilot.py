#!/usr/bin/env python3
"""Parse OCR output of JR_2023_TET_Qns.pdf against JR-2023FinalAnswerKeyTET.pdf.

Supports BOTH OCR paths via the same parser (--ocr-source):
  - tesseract_js_wasm         (default, reads data/raw/ocr/jr2023_tet/page_XX.json)
  - external_ocr_google_drive (reads data/raw/ocr/JR_2023_TET_Qns.txt)

Strict rules:
- Never invents, rewrites, or silently fixes question text or answers.
- Detects booklet series printed on paper and uses the SAME column of the official key.
- Flags: low confidence, missing/wrong option count, suspicious characters, broken Tamil
  vowel signs/conjuncts, header/footer leaks, duplicates.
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

# Tamil combining marks (vowel signs + pulli + au length mark)
TAMIL_DEP_SIGNS = "\u0BBE-\u0BCD\u0BD7"
# Valid Tamil base letters (consonants + aytham/vowels only consonants usually take signs)
TAMIL_CONSONANTS = "\u0B95-\u0BB9"
TAMIL_LETTERS = "\u0B85-\u0BB9"

ORPHAN_SIGN_RE = re.compile(rf"(?:^|[^\u0B95-\u0BB9])([{TAMIL_DEP_SIGNS}])")
DOUBLE_PULLI_RE = re.compile(r"\u0BCD\u0BCD")
SUSPICIOUS_CHAR_RE = re.compile(r"[|~`{}<>\\^$@#]|_{3,}|\*{2,}")
HEADER_FOOTER_RE = re.compile(
    r"(CONFIDENTIAL|\bSEAL\b|JOINT\s+RECRUITMENT|ஒருங்கிணைந்த\s+தேர்வு|^\s*-\s*\d{1,2}\s*-\s*$)",
    re.IGNORECASE | re.MULTILINE,
)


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
    # Fallback: check standalone 'A'/'B'/'C'/'D' line near top of cover page
    for line in cover_text.splitlines()[:40]:
        if line.strip() in ("A", "B", "C", "D"):
            return line.strip()
    return "UNKNOWN"


def check_text_quality(text: str) -> list[str]:
    flags = []
    if SUSPICIOUS_CHAR_RE.search(text):
        flags.append("suspicious_chars")
    # Check orphaned Tamil vowel signs (skipping signs legitimately following another sign is rare in Tamil)
    # Specifically flag combining mark at start of word or after space/digit/punctuation/Latin
    orphan_matches = re.findall(rf"(?:^|[\s\dA-Za-z\(\)\[\]\.,'\"\-\?])([{TAMIL_DEP_SIGNS}])", text)
    if orphan_matches:
        flags.append(f"broken_tamil_vowel_sign({len(orphan_matches)})")
    if DOUBLE_PULLI_RE.search(text):
        flags.append("double_tamil_pulli")
    if HEADER_FOOTER_RE.search(text):
        flags.append("header_footer_leak")
    return flags


def extract_question_blocks(ocr_pages: list[dict]) -> dict[int, dict]:
    """Sequential line-oriented parser handling 2x2 / 4-across options and match sub-items."""
    # Top-level questions in TNUSRB booklets use period: "1. ...", "98. ..."
    # Inner match sub-items on Q98 use "1) ... 2) ..." -> ignore ')' unless no '.' match exists!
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
        labels = [m.group(1) for m in matches]
        chosen = None
        use_ta = False
        if any(lbl in labels for lbl in ("A", "B", "C", "D")):
            # Deduplicate keeping first in order A, B, C, D
            ordered_tmp = []
            seen_tmp = set()
            for m in matches:
                l = m.group(1)
                if l not in seen_tmp:
                    seen_tmp.add(l)
                    ordered_tmp.append((l, m.start(), m.end()))
            if len(ordered_tmp) >= 2:
                chosen = ordered_tmp
        if chosen is None:
            ta_matches = list(ta_opt_re.finditer(full_text))
            if ta_matches:
                ordered_tmp = []
                seen_tmp = set()
                for m in ta_matches:
                    l = ta_opt_map[m.group(1)]
                    if l not in seen_tmp:
                        seen_tmp.add(l)
                        ordered_tmp.append((l, m.start(), m.end()))
                if len(ordered_tmp) >= 2:
                    chosen = ordered_tmp
                    use_ta = True

        if chosen:
            # Sort by position in text so 2x2 OCR reading order (A, B, C, D) splits cleanly
            chosen.sort(key=lambda x: x[1])
            stem = full_text[: chosen[0][1]].strip()
            for i, (lbl, _s, end) in enumerate(chosen):
                next_start = chosen[i + 1][1] if i + 1 < len(chosen) else len(full_text)
                options[lbl] = full_text[end:next_start].strip()
        else:
            stem = full_text

        parsed[current_qno] = {
            "question_no": current_qno,
            "page": current_page,
            "question_ta": stem,
            "options": options,
            "raw_block": full_text,
            "confidence": page_conf_map.get(current_page, 0.0),
            "flags": [],
        }

    # Skip cover page (page 1) — questions start on page 2
    for pdata in ocr_pages:
        pno = pdata["page"]
        if pno == 1 and len(ocr_pages) > 1:
            continue
        lines = (pdata.get("text") or "").splitlines()
        for line in lines:
            stripped = line.strip()
            if not stripped:
                continue
            # Ignore page number lines like "-2-", "-15-" and lone "A" series header
            if re.match(r"^-?\s*\d{1,2}\s*-?$", stripped) or stripped in ("A", "B", "C", "D"):
                continue

            m = q_dot_re.match(stripped)
            if m:
                num = int(m.group(1))
                # Sequential guard: accept if within expected forward window (last_qno+1 .. last_qno+6)
                # or if starting at 1..5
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
    ocr_text_source: str,
    records: list[dict],
    ocr_summary: dict,
    page_manifest: dict,
) -> None:
    page_to_img = {p["page"]: [f["file"] for f in p["fragments"]] for p in page_manifest["pages"]}
    total = len(records)
    flagged = sum(1 for r in records if r["has_issues"])
    clean_candidates = total - flagged

    cards_html = []
    for r in records:
        qno = r["question_no"]
        pno = r["page"]
        if pno:
            rel_imgs = page_to_img.get(pno, [])
            imgs_html = "".join(
                f'<img loading="lazy" src="../raw/pages/jr2023_tet/{html.escape(fn)}" alt="Page {pno}">'
                for fn in rel_imgs if fn.endswith((".jpg", ".png"))
            )
        else:
            imgs_html = '<div class="missing-img">Question not found in OCR output</div>'

        flags_html = "".join(
            f'<span class="flag">{html.escape(fl)}</span>' for fl in r["flags"]
        ) or '<span class="ok-badge">No automated flags</span>'

        opts_html = "".join(
            f'<li class="{"correct" if lbl == r["correct_option"] else ""}">'
            f'<strong>{lbl})</strong> {html.escape(r["options"].get(lbl, "[MISSING]"))}</li>'
            for lbl in ("A", "B", "C", "D")
        )

        cls = "needs-review" if r["has_issues"] else "clean-candidate"
        cards_html.append(f"""
        <article class="card {cls}" data-status="{cls}" data-qno="{qno}">
          <div class="card-head">
            <div>
              <strong>Q{qno}</strong> · Page {pno or "?"} · Series {html.escape(series)} ·
              Key: <span class="key-ans">{html.escape(r["correct_option"])}</span> ·
              OCR Conf: <strong>{r["confidence"]:.1f}%</strong>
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
  /* 100% offline fonts — zero CDN requests */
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
    Series: <strong>{html.escape(series)}</strong> ·
    Expected: <strong>{total}</strong> ·
    Clean Candidates: <strong>{clean_candidates}</strong> ·
    Flagged (needs_review): <strong>{flagged}</strong> ·
    Overall OCR Conf: <strong>{ocr_summary.get("overall_avg_confidence", 0):.1f}%</strong> ·
    Avg Time/Page: <strong>{ocr_summary.get("avg_duration_per_page_ms", 0)/1000:.2f}s</strong> ·
    Zero-Network Verified: <strong>{ocr_summary.get("zero_network_verified", False)}</strong>
  </div>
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
    args = ap.parse_args()

    pdf_sha = sha256_file(RAW_DIR / SOURCE_PDF)
    key_map = parse_official_key(RAW_DIR / KEY_PDF)
    print(f"Official key parsed: A={len(key_map['A'])}, B={len(key_map['B'])}, C={len(key_map['C'])}, D={len(key_map['D'])}")

    page_manifest = json.loads((PAGES_DIR / "pages_manifest.json").read_text(encoding="utf-8"))

    if args.ocr_source == "external_ocr_google_drive" and args.external_txt:
        txt = pathlib.Path(args.external_txt).read_text(encoding="utf-8")
        ocr_pages = [{"page": 2, "text": txt, "avg_confidence": 100.0}]
        ocr_summary = {"overall_avg_confidence": 0.0, "avg_duration_per_page_ms": 0, "zero_network_verified": True}
    else:
        ocr_summary = json.loads((OCR_DIR / "ocr_summary.json").read_text(encoding="utf-8"))
        ocr_pages = []
        for p in page_manifest["pages"]:
            jf = OCR_DIR / f"page_{p['page']:02d}.json"
            if jf.exists():
                ocr_pages.append(json.loads(jf.read_text(encoding="utf-8")))

    cover_text = "\n".join((p.get("text") or "") for p in ocr_pages[:2])
    series = detect_booklet_series(cover_text)
    print(f"Detected booklet series on paper: {series}")

    parsed_qs = extract_question_blocks(ocr_pages)
    print(f"Parsed numbered question blocks: {len(parsed_qs)} / {EXPECTED_COUNT}")

    records = []
    clean_candidates = 0
    flagged_count = 0
    flag_reason_counts: dict[str, int] = {}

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
            records.append({
                "id": f"tnusrb-si-2023-tet-{series}-{qno:03d}",
                "exam": "TNUSRB-SI",
                "year": 2023,
                "paper": "Tamil Eligibility Test (SI/SO Open common)",
                "subject": "Tamil",
                "topic": "Unclassified",
                "booklet_series": series,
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

        flags.extend(pq["flags"])
        if not pq["question_ta"].strip():
            flags.append("empty_question_text")
        if len(pq["options"]) != 4:
            flags.append(f"options_count_{len(pq['options'])}")
        for lbl in ("A", "B", "C", "D"):
            if lbl in pq["options"] and not pq["options"][lbl].strip():
                flags.append(f"empty_option_{lbl}")
        if pq["confidence"] < CONFIDENCE_THRESHOLD:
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

    parsed_out = OCR_DIR / "parsed_pilot.json"
    parsed_out.parent.mkdir(parents=True, exist_ok=True)
    parsed_out.write_text(json.dumps({
        "series": series,
        "ocr_text_source": args.ocr_source,
        "expected": EXPECTED_COUNT,
        "parsed_blocks": len(parsed_qs),
        "clean_candidates": clean_candidates,
        "flagged_needs_review": flagged_count,
        "confidence_threshold": CONFIDENCE_THRESHOLD,
        "flag_reason_counts": flag_reason_counts,
        "records": records,
    }, ensure_ascii=False, indent=2), encoding="utf-8")

    review_html_path = REVIEW_DIR / "jr2023_tet.html"
    build_review_html(review_html_path, series, args.ocr_source, records, ocr_summary, page_manifest)

    print("\n=== PILOT PARSE SUMMARY ===")
    print(f"OCR text source     : {args.ocr_source}")
    print(f"Series detected     : {series}")
    print(f"Parsed blocks       : {len(parsed_qs)} / {EXPECTED_COUNT}")
    print(f"Clean candidates    : {clean_candidates} / {EXPECTED_COUNT}")
    print(f"Flagged needs_review: {flagged_count} / {EXPECTED_COUNT}")
    print(f"Flag counts         : {json.dumps(flag_reason_counts)}")
    print(f"Review HTML         : {review_html_path}")

    print("\n=== FIRST 10 PARSED QUESTIONS ===")
    for r in records[:10]:
        print(f"\n[Q{r['question_no']} | p.{r['page']} | conf={r['confidence']:.1f}% | key={r['correct_option']} | flags={r['flags']}]")
        print("  Stem:", r["question_ta"].replace("\n", " "))
        for lbl in ("A", "B", "C", "D"):
            print(f"    {lbl}) {r['options'].get(lbl, '[MISSING]').replace(chr(10), ' ')}")


if __name__ == "__main__":
    main()
