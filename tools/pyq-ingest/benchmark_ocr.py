#!/usr/bin/env python3
"""Word-by-word neutral benchmark: Vision transcription vs Google Drive OCR (TET pp. 1-5).

Strictly neutral: outputs counts and side-by-side differences with source page crops,
with ZERO verdict on which engine is right. Human eye review decides.
"""

from __future__ import annotations

import difflib
import html
import json
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
VISION_DIR = ROOT / "data" / "raw" / "ocr_vision" / "jr2023_tet"
GOOGLE_TXT = ROOT / "data" / "raw" / "split" / "jr2023_tet" / "part_01.txt"
OUT_HTML = ROOT / "data" / "review" / "ocr_benchmark_tet.html"
OUT_JSON = ROOT / "data" / "raw" / "ocr_vision" / "jr2023_tet" / "benchmark_summary.json"

OPT_LABEL_RE = re.compile(r"^\([ABCD]\)$")
PUNCT_CHARS = set(".,;:!?\"'‘’“”–—-()[]/{}_…·")


def tokenize(text: str) -> list[str]:
    # Strip invisible BOM only for token alignment
    text = text.lstrip("\ufeff")
    return [tok for tok in text.split() if tok]


def strip_punct(tok: str) -> str:
    return "".join(ch for ch in tok if ch not in PUNCT_CHARS)


def classify_diff(tag: str, a_toks: list[str], b_toks: list[str]) -> str:
    a_str = " ".join(a_toks)
    b_str = " ".join(b_toks)

    if any(OPT_LABEL_RE.match(t) for t in a_toks + b_toks):
        return "option_label"
    if tag == "delete":
        if all(ch in PUNCT_CHARS for ch in a_str.replace(" ", "")):
            return "punctuation"
        return "missing"
    if tag == "insert":
        if all(ch in PUNCT_CHARS for ch in b_str.replace(" ", "")):
            return "punctuation"
        return "extra"
    # replace
    a_core = "".join(strip_punct(t) for t in a_toks)
    b_core = "".join(strip_punct(t) for t in b_toks)
    if a_core == b_core:
        return "punctuation"
    return "letter_substitution"


def estimate_page_for_index(idx: int, page_ranges: list[tuple[int, int, int]]) -> int:
    for pno, start, end in page_ranges:
        if start <= idx < end:
            return pno
    return page_ranges[-1][0] if page_ranges else 1


def main() -> None:
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")

    vision_toks: list[str] = []
    page_ranges: list[tuple[int, int, int]] = []
    for pno in range(1, 6):
        txt = (VISION_DIR / f"page_{pno:02d}.txt").read_text(encoding="utf-8")
        toks = tokenize(txt)
        start = len(vision_toks)
        vision_toks.extend(toks)
        page_ranges.append((pno, start, len(vision_toks)))

    google_txt = GOOGLE_TXT.read_text(encoding="utf-8-sig")
    google_toks = tokenize(google_txt)

    sm = difflib.SequenceMatcher(a=vision_toks, b=google_toks, autojunk=False)
    type_counts: dict[str, int] = {
        "letter_substitution": 0,
        "missing": 0,
        "extra": 0,
        "punctuation": 0,
        "option_label": 0,
    }
    diffs = []
    diff_word_count_a = 0
    diff_word_count_b = 0

    for tag, i1, i2, j1, j2 in sm.get_opcodes():
        if tag == "equal":
            continue
        a_slice = vision_toks[i1:i2]
        b_slice = google_toks[j1:j2]
        dtype = classify_diff(tag, a_slice, b_slice)
        # Count differing words (max of side lengths in the changed span)
        word_span = max(len(a_slice), len(b_slice))
        type_counts[dtype] = type_counts.get(dtype, 0) + word_span
        diff_word_count_a += len(a_slice)
        diff_word_count_b += len(b_slice)

        pno = estimate_page_for_index(i1, page_ranges)
        ctx_before = " ".join(vision_toks[max(0, i1 - 4):i1])
        ctx_after = " ".join(vision_toks[i2:min(len(vision_toks), i2 + 4)])
        # Compute vertical band approx on page image for zoomed strip crop
        p_start, p_end = next((s, e) for p, s, e in page_ranges if p == pno)
        rel_y = (i1 - p_start) / max(1, p_end - p_start)
        bg_y = max(0, min(100, int(rel_y * 100)))

        diffs.append({
            "index": len(diffs) + 1,
            "page": pno,
            "type": dtype,
            "op": tag,
            "vision": " ".join(a_slice),
            "google": " ".join(b_slice),
            "context_before": ctx_before,
            "context_after": ctx_after,
            "bg_y": bg_y,
        })

    total_diff_words = sum(type_counts.values())
    summary = {
        "pages": "1-5",
        "vision_total_words": len(vision_toks),
        "google_total_words": len(google_toks),
        "diff_hunks": len(diffs),
        "differing_words_total": total_diff_words,
        "differing_words_vision_side": diff_word_count_a,
        "differing_words_google_side": diff_word_count_b,
        "by_type": type_counts,
        "note": "Neutral diff only. No engine verdict emitted.",
    }
    OUT_JSON.write_text(json.dumps(summary, ensure_ascii=False, indent=2), encoding="utf-8")

    # Build 100%-offline neutral side-by-side HTML
    rows_html = []
    for d in diffs:
        img_rel = f"../raw/pages/jr2023_tet/page_{d['page']:02d}_frag_01.jpg"
        rows_html.append(f"""
        <article class="diff-card" data-type="{html.escape(d['type'])}">
          <div class="diff-head">
            <span><strong>#{d['index']}</strong> · Page {d['page']}</span>
            <span class="badge {html.escape(d['type'])}">{html.escape(d['type'])}</span>
          </div>
          <div class="diff-body">
            <div class="zoom-box" style="background-image:url('{img_rel}'); background-size:115%; background-position:center {d['bg_y']}%;" title="Approx region on Page {d['page']}"></div>
            <div class="sides">
              <div class="ctx">{html.escape(d['context_before'])} … {html.escape(d['context_after'])}</div>
              <div class="pair">
                <div class="col">
                  <div class="lbl">Vision Model</div>
                  <div class="val">{html.escape(d['vision'] or '∅ (absent)')}</div>
                </div>
                <div class="col">
                  <div class="lbl">Google Drive OCR</div>
                  <div class="val">{html.escape(d['google'] or '∅ (absent)')}</div>
                </div>
              </div>
              <details><summary>Open full Page {d['page']} image</summary><img loading="lazy" src="{img_rel}" style="max-width:100%; border-radius:6px; margin-top:6px;"></details>
            </div>
          </div>
        </article>
        """)

    page_html = f"""<!doctype html>
<html lang="ta">
<head>
<meta charset="utf-8">
<title>OCR Benchmark — TET Pages 1-5 (Neutral Diff)</title>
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
  .stats {{ font-size: 13px; color: #cbd5e1; line-height: 1.65; }}
  .toolbar {{ display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 14px; }}
  button {{ padding: 7px 12px; border: 1px solid #0d2b45; border-radius: 8px; background: #fff; color: #0d2b45; cursor: pointer; font-weight: 600; font-family: inherit; font-size: 12px; }}
  .diff-card {{ background: #fff; border: 1px solid #cbd5e1; border-radius: 10px; margin-bottom: 12px; overflow: hidden; }}
  .diff-head {{ display: flex; justify-content: space-between; align-items: center; padding: 8px 14px; background: #f8fafc; border-bottom: 1px solid #e2e8f0; font-size: 13px; }}
  .diff-body {{ display: grid; grid-template-columns: 360px 1fr; gap: 14px; padding: 12px 14px; }}
  @media (max-width: 900px) {{ .diff-body {{ grid-template-columns: 1fr; }} }}
  .zoom-box {{ width: 100%; height: 120px; border: 1px solid #94a3b8; border-radius: 6px; background-repeat: no-repeat; background-color: #fff; }}
  .ctx {{ font-size: 12px; color: #475569; margin-bottom: 8px; }}
  .pair {{ display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }}
  .col {{ background: #f1f5f9; border-radius: 6px; padding: 8px 10px; }}
  .lbl {{ font-size: 11px; font-weight: 700; color: #334155; margin-bottom: 4px; text-transform: uppercase; }}
  .val {{ font-size: 15px; line-height: 1.5; word-break: break-word; }}
  .badge {{ padding: 2px 8px; border-radius: 99px; font-size: 11px; font-weight: 700; }}
  .badge.letter_substitution {{ background: #fee2e2; color: #991b1b; }}
  .badge.missing {{ background: #fef3c7; color: #92400e; }}
  .badge.extra {{ background: #dbeafe; color: #1e40af; }}
  .badge.punctuation {{ background: #e2e8f0; color: #334155; }}
  .badge.option_label {{ background: #ede9fe; color: #5b21b6; }}
</style>
</head>
<body>
<header>
  <h1>Neutral OCR Benchmark — JR 2023 TET Pages 1–5 (No Engine Verdict)</h1>
  <div class="stats">
    Vision words: <strong>{len(vision_toks)}</strong> · Google Drive OCR words: <strong>{len(google_toks)}</strong> ·
    Diff hunks: <strong>{len(diffs)}</strong> · Differing word-ops: <strong>{total_diff_words}</strong><br>
    By type — letter_substitution: <strong>{type_counts['letter_substitution']}</strong> ·
    missing: <strong>{type_counts['missing']}</strong> ·
    extra: <strong>{type_counts['extra']}</strong> ·
    punctuation: <strong>{type_counts['punctuation']}</strong> ·
    option_label: <strong>{type_counts['option_label']}</strong>
  </div>
</header>
<div class="toolbar">
  <button onclick="flt('all')">All hunks ({len(diffs)})</button>
  <button onclick="flt('letter_substitution')">letter_substitution ({type_counts['letter_substitution']})</button>
  <button onclick="flt('option_label')">option_label ({type_counts['option_label']})</button>
  <button onclick="flt('missing')">missing ({type_counts['missing']})</button>
  <button onclick="flt('extra')">extra ({type_counts['extra']})</button>
  <button onclick="flt('punctuation')">punctuation ({type_counts['punctuation']})</button>
</div>
{''.join(rows_html)}
<script>
function flt(t) {{
  document.querySelectorAll('.diff-card').forEach(c => {{
    c.style.display = (t === 'all' || c.dataset.type === t) ? '' : 'none';
  }});
}}
</script>
</body>
</html>
"""
    OUT_HTML.parent.mkdir(parents=True, exist_ok=True)
    OUT_HTML.write_text(page_html, encoding="utf-8")

    print(json.dumps(summary, ensure_ascii=False, indent=2))
    print(f"Benchmark HTML saved: {OUT_HTML}")


if __name__ == "__main__":
    main()
