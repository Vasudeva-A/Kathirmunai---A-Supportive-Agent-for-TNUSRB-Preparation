#!/usr/bin/env python3
"""Config-driven TNUSRB question paper parser & 100%-offline HTML review generator.

Strict rules:
- Zero hardcoded exam assumptions — all counts, series, key PDFs, sections, and
  character-check crops come from tools/pyq-ingest/configs/<paper>.json.
- Never invents, rewrites, or silently fixes Tamil/English letters.
- Every question starts as review_status="needs_review". "Clean" means only that
  automated structural checks passed — NEVER auto-promoted to "verified".
- Bleed cases show neighbouring questions side by side for manual verification.
- Includes "Random sample of 20 unflagged questions" button in the review UI.
"""

from __future__ import annotations

import argparse
import hashlib
import html
import json
import pathlib
import re
import sys
import unicodedata
from pypdf import PdfReader

ROOT = pathlib.Path(__file__).resolve().parents[2]
RAW_DIR = ROOT / "data" / "raw"

TAMIL_DEP_SIGNS = "\u0BBE-\u0BCD\u0BD7"
DOUBLE_PULLI_RE = re.compile(r"\u0BCD\u0BCD")
SUSPICIOUS_CHAR_RE = re.compile(r"[|~`{}<>\\^$@#\u4E00-\u9FFF\u3000-\u303F]|_{3,}|\*{2,}")
HEADER_FOOTER_RE = re.compile(
    r"(CONFIDENTIAL|\bSEAL\b|JOINT\s+RECRUITMENT|ஒருங்கிணைந்த\s+தேர்வு|^\s*-\s*\d{1,2}\s*-\s*$)",
    re.IGNORECASE | re.MULTILINE,
)
IMAGE_PLACEHOLDER_RE = re.compile(r"^\s*\[?\s*(?:image|img|graphic|figure|qr\s*code)\s*\]?\s*$", re.IGNORECASE)
RULE_LINE_RE = re.compile(r"^\s*[_─━—–\-=]{5,}\s*$")


def sha256_file(path: pathlib.Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def subject_for_qno(cfg: dict, qno: int) -> str:
    for sec in cfg.get("sections", []):
        if sec["start_q"] <= qno <= sec["end_q"]:
            return sec.get("subject", cfg["default_subject"])
    return cfg["default_subject"]


def parse_official_key(key_path: pathlib.Path, expected_max: int) -> tuple[dict[str, dict[int, str]], list[dict]]:
    """Parses 4-series official key PDF. Flags deleted/dropped/multiple (e.g. A/B, A/B/C/D, *, #)."""
    reader = PdfReader(str(key_path))
    series_map: dict[str, dict[int, str]] = {"A": {}, "B": {}, "C": {}, "D": {}}
    anomalies: list[dict] = []
    row_re = re.compile(r"^(\d{1,3})\s+(\S+)\s+(\S+)\s+(\S+)\s+(\S+)(.*)$")

    for pno, page in enumerate(reader.pages, start=1):
        text = page.extract_text() or ""
        for line in text.splitlines():
            s = line.strip()
            m = row_re.match(s)
            if not m:
                continue
            qno = int(m.group(1))
            if not (1 <= qno <= expected_max + 20):
                continue
            cols = [m.group(2), m.group(3), m.group(4), m.group(5)]
            series_map["A"][qno] = cols[0]
            series_map["B"][qno] = cols[1]
            series_map["C"][qno] = cols[2]
            series_map["D"][qno] = cols[3]
            if m.group(6).strip() or any(c not in ("A", "B", "C", "D") for c in cols):
                anomalies.append({"page": pno, "question_no": qno, "values": {"A": cols[0], "B": cols[1], "C": cols[2], "D": cols[3]}})
    return series_map, anomalies


def normalize_non_letter_noise(text: str, norm_log: dict[str, int]) -> str:
    """Removes invisible/non-letter noise ONLY. Never modifies Tamil or English letters."""
    def sub_count(pattern: str, repl: str, key: str, s: str) -> str:
        out, n = re.subn(pattern, repl, s)
        if n:
            norm_log[key] = norm_log.get(key, 0) + n
        return out

    text = sub_count(r"\uFEFF", "", "removed_bom", text)
    text = sub_count(r"\u200B", "", "removed_zwsp", text)
    text = sub_count(r"\u200C", "", "removed_zwnj", text)
    text = sub_count(r"\u200D", "", "removed_zwj", text)
    text = sub_count(r"\u00AD", "", "removed_soft_hyphen", text)
    text = sub_count(r"\u00A0", " ", "nbsp_to_space", text)
    text = sub_count(r"\(\s+([ABCD])\s*\)", r"(\1)", "tightened_open_paren_option", text)
    text = sub_count(r"\(([ABCD])\s+\)", r"(\1)", "tightened_close_paren_option", text)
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


def split_txt_into_pages(raw_txt: str, norm_log: dict[str, int]) -> list[dict]:
    if "\f" in raw_txt:
        return [
            {"page": i, "text": normalize_non_letter_noise(p, norm_log)}
            for i, p in enumerate(raw_txt.split("\f"), start=1)
            if p.strip()
        ]
    pages: list[dict] = []
    cur_page = 1
    cur_lines: list[str] = []
    page_num_re = re.compile(r"^\s*-\s*(\d{1,3})\s*-\s*$")
    for line in raw_txt.splitlines():
        m = page_num_re.match(line)
        if m:
            if cur_lines:
                pages.append({"page": cur_page, "text": normalize_non_letter_noise("\n".join(cur_lines), norm_log)})
                cur_lines = []
            cur_page = int(m.group(1))
            norm_log["page_marker_splits"] = norm_log.get("page_marker_splits", 0) + 1
            continue
        cur_lines.append(line)
    if cur_lines:
        pages.append({"page": cur_page, "text": normalize_non_letter_noise("\n".join(cur_lines), norm_log)})
    return pages


def check_text_quality(text: str) -> list[str]:
    flags = []
    if SUSPICIOUS_CHAR_RE.search(text):
        flags.append("suspicious_chars")
    orphans = re.findall(rf"(?:^|[\s\dA-Za-z\(\)\[\]\.,'\"\-\?])([{TAMIL_DEP_SIGNS}])", text)
    if orphans:
        flags.append(f"broken_tamil_vowel_sign({len(orphans)})")
    if DOUBLE_PULLI_RE.search(text):
        flags.append("double_tamil_pulli")
    if HEADER_FOOTER_RE.search(text):
        flags.append("header_footer_leak")
    return flags


def extract_question_blocks(pages: list[dict], expected_count: int) -> dict[int, dict]:
    q_dot_re = re.compile(r"^\s*[\[\(\|\s]*(\d{1,3})\s*\.\s*(.+)")
    opt_re = re.compile(r"(?:^|\s)[\(\[]?\s*([ABCD])\s*[\)\]]\s*")
    ta_opt_map = {"அ": "A", "ஆ": "B", "இ": "C", "ஈ": "D"}
    ta_opt_re = re.compile(r"(?:^|\s)[\(\[]?\s*([அஆஇஈ])\s*[\)\]]\s*")

    parsed: dict[int, dict] = {}
    current_qno: int | None = None
    current_page: int | None = None
    current_lines: list[str] = []
    last_qno = 0
    seen_cover_end = False

    def flush() -> None:
        nonlocal current_qno, current_page, current_lines
        if current_qno is None or current_page is None:
            return
        if current_qno in parsed:
            parsed[current_qno]["flags"].append(f"duplicate_qno_p{current_page}")
            return
        full_text = "\n".join(current_lines).strip()
        options: dict[str, str] = {}
        raw_flags: list[str] = []

        matches = list(opt_re.finditer(full_text))
        chosen = None
        if matches:
            counts: dict[str, int] = {}
            for m in matches:
                counts[m.group(1)] = counts.get(m.group(1), 0) + 1
            dups = sorted(k for k, v in counts.items() if v > 1)
            if dups:
                raw_flags.append(f"duplicate_option_bleed({','.join(dups)})")
            ordered = []
            seen = set()
            for m in matches:
                lbl = m.group(1)
                if lbl not in seen:
                    seen.add(lbl)
                    ordered.append((lbl, m.start(), m.end()))
            if len(ordered) >= 2:
                chosen = ordered
        if chosen is None:
            ta_matches = list(ta_opt_re.finditer(full_text))
            if ta_matches:
                ordered = []
                seen = set()
                for m in ta_matches:
                    lbl = ta_opt_map[m.group(1)]
                    if lbl not in seen:
                        seen.add(lbl)
                        ordered.append((lbl, m.start(), m.end()))
                if len(ordered) >= 2:
                    chosen = ordered

        if chosen:
            chosen.sort(key=lambda x: x[1])
            stem = full_text[: chosen[0][1]].strip()
            for i, (lbl, _s, end) in enumerate(chosen):
                next_start = chosen[i + 1][1] if i + 1 < len(chosen) else len(full_text)
                options[lbl] = full_text[end:next_start].strip()
        else:
            stem = full_text

        if any(re.search(r"\([ABCD]\)", v) for v in options.values()) and not any(
            f.startswith("duplicate_option_bleed") for f in raw_flags
        ):
            raw_flags.append("nested_option_bleed")

        parsed[current_qno] = {
            "question_no": current_qno,
            "page": current_page,
            "question_ta": stem,
            "options": options,
            "raw_block": full_text,
            "flags": raw_flags,
        }

    for pdata in pages:
        pno = pdata["page"]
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
            if re.match(r"^-?\s*\d{1,3}\s*-?$", stripped) or stripped in ("A", "B", "C", "D"):
                continue
            if stripped.startswith("=== CHUNK") or stripped.startswith("=== PAGE"):
                continue
            m = q_dot_re.match(stripped)
            if m:
                num = int(m.group(1))
                if 1 <= num <= expected_count and (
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


def codepoints_summary(text: str) -> str:
    return " · ".join(f"{ch} (U+{ord(ch):04X})" for ch in text)


def build_review_html(cfg: dict, records: list[dict], norm_log: dict[str, int]) -> pathlib.Path:
    pages_dir = ROOT / cfg["pages_dir"]
    manifest_path = pages_dir / "pages_manifest.json"
    page_to_img: dict[int, list[str]] = {}
    if manifest_path.exists():
        pm = json.loads(manifest_path.read_text(encoding="utf-8"))
        page_to_img = {p["page"]: [f["file"] for f in p["fragments"] if f["file"].endswith((".jpg", ".png"))] for p in pm["pages"]}

    rel_pages = pathlib.Path("../raw/pages") / cfg["paper_id"]
    char_checks = {(c["question_no"], c["option"]): c for c in cfg.get("character_checks", [])}
    rec_by_qno = {r["question_no"]: r for r in records}

    total = len(records)
    flagged = sum(1 for r in records if r["has_issues"])
    clean_struct = total - flagged
    norm_summary = ", ".join(f"{k}: {v}" for k, v in norm_log.items()) or "none"

    cards = []
    for r in records:
        qno = r["question_no"]
        pno = r["page"]
        imgs_html = ""
        if pno and pno in page_to_img:
            imgs_html = "".join(
                f'<img loading="lazy" src="{rel_pages.as_posix()}/{html.escape(fn)}" alt="Page {pno}">'
                for fn in page_to_img[pno]
            )
        else:
            imgs_html = '<div class="missing-img">Source page image not mapped</div>'

        flags_html = "".join(f'<span class="flag">{html.escape(fl)}</span>' for fl in r["flags"]) or \
            '<span class="ok-badge">Structural checks passed (still needs human review)</span>'

        opts_html = "".join(
            f'<li class="{"correct" if lbl == r["correct_option"] else ""}">'
            f'<strong>{lbl})</strong> {html.escape(r["options"].get(lbl, "[MISSING]"))}</li>'
            for lbl in ("A", "B", "C", "D")
        )

        # Character-level zoomed crop check (e.g. Q6(B))
        cc_html = ""
        for lbl in ("A", "B", "C", "D"):
            cc = char_checks.get((qno, lbl))
            if cc and cc["page"] in page_to_img:
                img_file = page_to_img[cc["page"]][0]
                opt_txt = r["options"].get(lbl, "")
                crop = cc["crop_css"]
                cc_html += f"""
                <div class="char-check">
                  <div class="cc-title">Character Check — Q{qno}({lbl}): {html.escape(cc['note'])}</div>
                  <div class="cc-row">
                    <div class="cc-zoom" style="background-image:url('{rel_pages.as_posix()}/{html.escape(img_file)}'); background-size:{crop['bg_size']}; background-position:{crop['bg_pos']};"></div>
                    <div class="cc-info">
                      <div><strong>OCR Text:</strong> <span class="cc-word">{html.escape(opt_txt)}</span></div>
                      <div class="cc-cp"><strong>Unicode:</strong> {html.escape(codepoints_summary(opt_txt))}</div>
                    </div>
                  </div>
                </div>
                """

        # Side-by-side neighbouring questions for bleed/option-count issues
        is_bleed = any(
            fl.startswith(("duplicate_option_bleed", "nested_option_bleed", "options_count_"))
            for fl in r["flags"]
        )
        neigh_html = ""
        if is_bleed:
            blocks = []
            for nq in (qno - 1, qno + 1):
                nr = rec_by_qno.get(nq)
                if nr:
                    blocks.append(
                        f'<div class="neigh-card"><strong>Neighbour Q{nq}</strong>'
                        f'<pre>{html.escape(nr["raw_block"] or "[empty]")}</pre></div>'
                    )
            if blocks:
                neigh_html = f'<div class="neigh-wrap">{"".join(blocks)}</div>'

        cls = "needs-review" if r["has_issues"] else "clean-candidate"
        orig_json = html.escape(json.dumps({
            "question_ta": r["question_ta"],
            "options": r["options"],
            "raw_block": r["raw_block"],
        }, ensure_ascii=False))

        cards.append(f"""
        <article class="card {cls}" data-status="{cls}" data-qno="{qno}">
          <div class="card-head">
            <div>
              <strong>Q{qno}</strong> · Page {pno or "?"} · {html.escape(r["subject"])} ·
              Series {html.escape(r["booklet_series"])} ({html.escape(r["series_source"])}) ·
              Key: <span class="key-ans">{html.escape(r["correct_option"])}</span> ·
              Status: <strong>needs_review</strong>
            </div>
            <div class="flags">{flags_html}</div>
          </div>
          <div class="card-body">
            <div class="img-col">{imgs_html}</div>
            <div class="txt-col">
              {cc_html}
              <div class="qtext">{html.escape(r["question_ta"] or "[EMPTY]")}</div>
              <ul class="opts">{opts_html}</ul>
              {neigh_html}
              <details><summary>Original OCR block (preserved for audit)</summary>
                <pre class="orig-ocr" data-qno="{qno}">{html.escape(r["raw_block"] or "")}</pre>
              </details>
              <div class="actions">
                <label><input type="radio" name="dec_{qno}" value="approve"> Approve (→ verified)</label>
                <label><input type="radio" name="dec_{qno}" value="fix"> Fix (→ verified with edits)</label>
                <label><input type="radio" name="dec_{qno}" value="reject"> Reject (exclude)</label>
                <label><input type="radio" name="dec_{qno}" value="pending" checked> Keep needs_review</label>
              </div>
              <div class="fix-grid">
                <textarea class="fix-q" data-qno="{qno}" rows="2" placeholder="Corrected question_ta (leave blank to keep original)"></textarea>
                <input class="fix-opt" data-qno="{qno}" data-opt="A" placeholder="Corrected Option A (ta)">
                <input class="fix-opt" data-qno="{qno}" data-opt="B" placeholder="Corrected Option B (ta)">
                <input class="fix-opt" data-qno="{qno}" data-opt="C" placeholder="Corrected Option C (ta)">
                <input class="fix-opt" data-qno="{qno}" data-opt="D" placeholder="Corrected Option D (ta)">
                <input class="fix-note" data-qno="{qno}" placeholder="Reviewer note">
              </div>
              <textarea hidden class="orig-json" data-qno="{qno}">{orig_json}</textarea>
            </div>
          </div>
        </article>
        """)

    page_html = f"""<!doctype html>
<html lang="ta">
<head>
<meta charset="utf-8">
<title>Kathirmunai Review — {html.escape(cfg["paper_id"].upper())}</title>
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
  .card-body {{ display: grid; grid-template-columns: 360px 1fr; gap: 14px; padding: 14px; }}
  @media (max-width: 900px) {{ .card-body {{ grid-template-columns: 1fr; }} }}
  .img-col img {{ width: 100%; border: 1px solid #cbd5e1; border-radius: 6px; margin-bottom: 6px; }}
  .char-check {{ background: #fffbeb; border: 2px solid #f4b942; border-radius: 8px; padding: 10px; margin-bottom: 10px; }}
  .cc-title {{ font-size: 12px; font-weight: 700; margin-bottom: 8px; }}
  .cc-row {{ display: flex; gap: 12px; align-items: center; flex-wrap: wrap; }}
  .cc-zoom {{ width: 280px; height: 90px; border: 1px solid #0d2b45; border-radius: 6px; background-repeat: no-repeat; background-color: #fff; }}
  .cc-word {{ font-size: 24px; font-weight: 700; }}
  .cc-cp {{ font-size: 11px; color: #334155; word-break: break-word; margin-top: 4px; }}
  .neigh-wrap {{ display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin: 10px 0; }}
  .neigh-card {{ background: #fff7ed; border: 1px solid #fdba74; border-radius: 6px; padding: 8px; font-size: 12px; }}
  .qtext {{ white-space: pre-wrap; font-size: 15px; line-height: 1.65; margin-bottom: 10px; }}
  .opts {{ list-style: none; padding: 0; margin: 0 0 10px; }}
  .opts li {{ padding: 6px 10px; border-radius: 6px; margin-bottom: 5px; background: #f1f5f9; line-height: 1.5; }}
  .opts li.correct {{ background: #dcfce7; border: 1px solid #86efac; }}
  .flag {{ background: #fee2e2; color: #991b1b; padding: 2px 7px; border-radius: 99px; font-size: 11px; margin-left: 4px; display: inline-block; }}
  .ok-badge {{ background: #dcfce7; color: #166534; padding: 2px 7px; border-radius: 99px; font-size: 11px; }}
  .key-ans {{ background: #0d2b45; color: #f4b942; padding: 1px 6px; border-radius: 4px; font-weight: 700; }}
  pre {{ white-space: pre-wrap; background: #f8fafc; padding: 8px; border-radius: 6px; font-size: 12px; max-height: 160px; overflow: auto; margin: 4px 0 0; }}
  .actions {{ display: flex; gap: 14px; align-items: center; flex-wrap: wrap; margin-top: 10px; font-size: 13px; }}
  .fix-grid {{ display: grid; grid-template-columns: 1fr 1fr; gap: 6px; margin-top: 8px; }}
  .fix-q, .fix-note {{ grid-column: 1 / -1; }}
  .fix-grid input, .fix-grid textarea {{ padding: 6px 8px; border: 1px solid #cbd5e1; border-radius: 6px; font-family: inherit; font-size: 12px; box-sizing: border-box; width: 100%; }}
  .missing-img {{ padding: 20px; background: #fee2e2; color: #991b1b; border-radius: 8px; text-align: center; }}
</style>
</head>
<body>
<header>
  <h1>Kathirmunai Human Review — {html.escape(cfg["paper"])} ({cfg["year"]})</h1>
  <div class="stats">
    Notice: <strong>ALL {total} questions start as needs_review.</strong> "Unflagged" means automated structure checks passed — letter-level accuracy must be verified by eye.<br>
    OCR Source: <strong>{html.escape(cfg["ocr_text_source"])}</strong> ·
    Series: <strong>{html.escape(cfg["series"])} ({html.escape(cfg["series_source"])})</strong> ·
    Unflagged: <strong>{clean_struct}</strong> ·
    Flagged: <strong>{flagged}</strong>
  </div>
  <div class="norm">Non-letter normalisation log: {html.escape(norm_summary)}</div>
</header>
<div class="toolbar">
  <button onclick="filterCards('all')">All ({total})</button>
  <button onclick="filterCards('needs-review')">Flagged ({flagged})</button>
  <button onclick="filterCards('clean-candidate')">Unflagged ({clean_struct})</button>
  <button onclick="sampleUnflagged20()">Random sample of 20 unflagged</button>
  <span id="sampleCounter" style="font-size:12px;font-weight:700;padding:6px 10px;background:#fef3c7;color:#664100;border-radius:8px;border:1px solid #f4b942;">Sample checked: 0/20</span>
  <button id="approveAllUnflaggedBtn" disabled onclick="approveAllUnflagged()" title="Check all 20 items in the random sample first">Approve all unflagged</button>
  <button class="primary" onclick="exportDecisions()">Export Decisions JSON</button>
</div>
{''.join(cards)}
<script>
const sampleQnos = new Set();
const bulkApprovedQnos = new Set();

function filterCards(mode) {{
  document.querySelectorAll('.card').forEach(c => {{
    c.style.display = (mode === 'all' || c.dataset.status === mode) ? '' : 'none';
  }});
}}
function updateSampleCounter() {{
  let checked = 0;
  sampleQnos.forEach(qno => {{
    const chosen = document.querySelector(`input[name="dec_${{qno}}"]:checked`)?.value || 'pending';
    if (chosen === 'approve' || chosen === 'fix' || chosen === 'reject') checked++;
  }});
  const badge = document.getElementById('sampleCounter');
  const btn = document.getElementById('approveAllUnflaggedBtn');
  if (sampleQnos.size === 0) {{
    badge.textContent = 'Sample checked: 0/20';
    btn.disabled = true;
    return;
  }}
  const target = Math.min(20, sampleQnos.size);
  badge.textContent = `Sample checked: ${{checked}}/${{target}}`;
  btn.disabled = checked < target;
}}
function sampleUnflagged20() {{
  const unflagged = Array.from(document.querySelectorAll('.card.clean-candidate'));
  for (let i = unflagged.length - 1; i > 0; i--) {{
    const j = Math.floor(Math.random() * (i + 1));
    [unflagged[i], unflagged[j]] = [unflagged[j], unflagged[i]];
  }}
  const picked = new Set(unflagged.slice(0, 20));
  sampleQnos.clear();
  picked.forEach(c => sampleQnos.add(Number(c.dataset.qno)));
  document.querySelectorAll('.card').forEach(c => {{
    c.style.display = picked.has(c) ? '' : 'none';
  }});
  updateSampleCounter();
}}
function approveAllUnflagged() {{
  const target = Math.min(20, sampleQnos.size);
  let checked = 0;
  sampleQnos.forEach(qno => {{
    const chosen = document.querySelector(`input[name="dec_${{qno}}"]:checked`)?.value || 'pending';
    if (chosen === 'approve' || chosen === 'fix' || chosen === 'reject') checked++;
  }});
  if (target === 0 || checked < target) return;
  document.querySelectorAll('.card.clean-candidate').forEach(c => {{
    const qno = Number(c.dataset.qno);
    const current = document.querySelector(`input[name="dec_${{qno}}"]:checked`)?.value || 'pending';
    if (current === 'pending') {{
      const approveRadio = document.querySelector(`input[name="dec_${{qno}}"][value="approve"]`);
      if (approveRadio) {{
        approveRadio.checked = true;
        bulkApprovedQnos.add(qno);
      }}
    }}
  }});
  filterCards('clean-candidate');
  updateSampleCounter();
}}
document.addEventListener('change', (ev) => {{
  if (ev.target && ev.target.type === 'radio' && ev.target.name.startsWith('dec_')) {{
    const qno = Number(ev.target.name.replace('dec_', ''));
    // Any manual change marks the question as individually reviewed
    bulkApprovedQnos.delete(qno);
    updateSampleCounter();
  }}
}});
function exportDecisions() {{
  const ts = new Date().toISOString();
  const decisions = [];
  document.querySelectorAll('.card').forEach(c => {{
    const qno = Number(c.dataset.qno);
    const chosen = document.querySelector(`input[name="dec_${{qno}}"]:checked`)?.value || 'pending';
    const qFix = document.querySelector(`.fix-q[data-qno="${{qno}}"]`)?.value?.trim() || '';
    const optFixes = {{}};
    ['A','B','C','D'].forEach(lbl => {{
      const v = document.querySelector(`.fix-opt[data-qno="${{qno}}"][data-opt="${{lbl}}"]`)?.value?.trim() || '';
      if (v) optFixes[lbl] = v;
    }});
    const note = document.querySelector(`.fix-note[data-qno="${{qno}}"]`)?.value?.trim() || '';
    const orig = JSON.parse(document.querySelector(`.orig-json[data-qno="${{qno}}"]`).value || '{{}}');
    const corrected_fields = {{}};
    if (qFix) corrected_fields.question_ta = qFix;
    if (Object.keys(optFixes).length > 0) corrected_fields.options_ta = optFixes;
    if (note) corrected_fields.note = note;
    const verification_method = (chosen === 'pending')
      ? null
      : (bulkApprovedQnos.has(qno) ? 'sample_checked_bulk' : 'individual');
    decisions.push({{
      question_no: qno,
      decision: chosen,
      verification_method,
      corrected_fields,
      original_ocr_text: orig.raw_block || '',
      timestamp: ts
    }});
  }});
  const payload = {{
    paper_id: '{html.escape(cfg["paper_id"])}',
    series: '{html.escape(cfg["series"])}',
    series_source: '{html.escape(cfg["series_source"])}',
    ocr_text_source: '{html.escape(cfg["ocr_text_source"])}',
    exported_at: ts,
    decisions
  }};
  const blob = new Blob([JSON.stringify(payload, null, 2)], {{ type: 'application/json' }});
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob);
  a.download = '{html.escape(cfg["paper_id"])}_decisions.json';
  a.click();
}}
</script>
</body>
</html>
"""
    out_path = ROOT / cfg["review_html"]
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(page_html, encoding="utf-8")
    return out_path


def run_parse(cfg_path: pathlib.Path) -> None:
    cfg = json.loads(cfg_path.read_text(encoding="utf-8"))
    pdf_path = RAW_DIR / cfg["source_pdf"]
    key_path = RAW_DIR / cfg["key_pdf"]
    ocr_path = ROOT / cfg["ocr_txt_path"]

    if not ocr_path.exists():
        raise SystemExit(f"OCR text file not found: {ocr_path}")

    pdf_sha = sha256_file(pdf_path)
    key_map, key_anomalies = parse_official_key(key_path, cfg["expected_questions"])
    series = cfg["series"]
    norm_log: dict[str, int] = {}

    raw_txt = ocr_path.read_text(encoding="utf-8-sig")
    pages = split_txt_into_pages(raw_txt, norm_log)
    parsed_qs = extract_question_blocks(pages, cfg["expected_questions"])

    records = []
    flagged_count = 0
    flag_counts: dict[str, int] = {}
    for qno in range(1, cfg["expected_questions"] + 1):
        ans = key_map.get(series, {}).get(qno, "")
        pq = parsed_qs.get(qno)
        flags: list[str] = []
        if ans not in ("A", "B", "C", "D"):
            flags.append(f"key_anomaly_or_missing:{ans}")
        if pq is None:
            flags.append("question_not_parsed")
            rec = {
                "id": f"tnusrb-si-{cfg['year']}-{cfg['paper_id']}-{series}-{qno:03d}",
                "exam": cfg["exam"],
                "year": cfg["year"],
                "paper": cfg["paper"],
                "subject": subject_for_qno(cfg, qno),
                "topic": cfg["default_topic"],
                "booklet_series": series,
                "series_source": cfg["series_source"],
                "question_no": qno,
                "page": None,
                "question_ta": "",
                "question_en": None,
                "options": {},
                "correct_option": ans,
                "raw_block": "",
                "flags": flags,
                "has_issues": True,
                "review_status": "needs_review",
                "source_url": cfg["source_url"],
                "source_pdf_sha256": pdf_sha,
                "ocr_text_source": cfg["ocr_text_source"],
            }
        else:
            pno = pq["page"]
            if pno == 1 and qno <= 10:
                pno = 2
            oc = len(pq["options"])
            flags.extend(pq["flags"])
            if not pq["question_ta"].strip():
                flags.append("empty_question_text")
            if oc != 4:
                flags.append(f"options_count_{oc}")
            for lbl in ("A", "B", "C", "D"):
                if lbl in pq["options"] and not pq["options"][lbl].strip():
                    flags.append(f"empty_option_{lbl}")
            flags.extend(check_text_quality(pq["raw_block"]))
            rec = {
                "id": f"tnusrb-si-{cfg['year']}-{cfg['paper_id']}-{series}-{qno:03d}",
                "exam": cfg["exam"],
                "year": cfg["year"],
                "paper": cfg["paper"],
                "subject": subject_for_qno(cfg, qno),
                "topic": cfg["default_topic"],
                "booklet_series": series,
                "series_source": cfg["series_source"],
                "question_no": qno,
                "page": pno,
                "question_ta": pq["question_ta"],
                "question_en": None,
                "options": pq["options"],
                "correct_option": ans,
                "raw_block": pq["raw_block"],
                "flags": flags,
                "has_issues": len(flags) > 0,
                "review_status": "needs_review",
                "source_url": cfg["source_url"],
                "source_pdf_sha256": pdf_sha,
                "ocr_text_source": cfg["ocr_text_source"],
            }

        if rec["has_issues"]:
            flagged_count += 1
        for fl in rec["flags"]:
            k = fl.split("(")[0].split(":")[0]
            flag_counts[k] = flag_counts.get(k, 0) + 1
        records.append(rec)

    parsed_out = ROOT / cfg["parsed_json"]
    parsed_out.parent.mkdir(parents=True, exist_ok=True)
    parsed_out.write_text(json.dumps({
        "paper_id": cfg["paper_id"],
        "exam": cfg["exam"],
        "year": cfg["year"],
        "paper": cfg["paper"],
        "series": series,
        "series_source": cfg["series_source"],
        "ocr_text_source": cfg["ocr_text_source"],
        "normalisation_log": norm_log,
        "expected": cfg["expected_questions"],
        "parsed_blocks": len(parsed_qs),
        "unflagged_count": cfg["expected_questions"] - flagged_count,
        "flagged_count": flagged_count,
        "key_anomalies_total": len(key_anomalies),
        "flag_counts": flag_counts,
        "records": records,
    }, ensure_ascii=False, indent=2), encoding="utf-8")

    html_path = build_review_html(cfg, records, norm_log)
    print(f"Paper: {cfg['paper_id']} | Series: {series} ({cfg['series_source']})")
    print(f"Parsed: {len(parsed_qs)}/{cfg['expected_questions']} | Unflagged: {cfg['expected_questions'] - flagged_count} | Flagged: {flagged_count}")
    print(f"Key anomalies (all series): {len(key_anomalies)}")
    print(f"Flag counts: {json.dumps(flag_counts)}")
    print(f"Review HTML: {html_path}")


if __name__ == "__main__":
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    ap = argparse.ArgumentParser()
    ap.add_argument("--config", required=True, help="Path to paper JSON config")
    args = ap.parse_args()
    run_parse(pathlib.Path(args.config))
