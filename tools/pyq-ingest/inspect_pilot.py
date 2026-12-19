#!/usr/bin/env python3
"""Pilot inspector for TNUSRB JR 2023 TET question paper + final answer key.

Uses pure-Python pypdf only (zero native DLL dependencies).
"""

from __future__ import annotations

import pathlib
import sys
from pypdf import PdfReader

RAW_DIR = pathlib.Path(__file__).resolve().parents[2] / "data" / "raw"
TAMIL_START, TAMIL_END = 0x0B80, 0x0BFF


def analyze_pdf(filename: str, sample_pages: int = 3) -> None:
    path = RAW_DIR / filename
    print("=" * 72)
    print(f"PDF: {filename} ({path.stat().st_size:,} bytes)")
    reader = PdfReader(str(path))
    print(f"Encrypted: {reader.is_encrypted}")
    if reader.is_encrypted:
        print("STOP: PDF is encrypted; skipping decryption to avoid native deps.")
        return

    num_pages = len(reader.pages)
    print(f"Pages: {num_pages}")

    total_chars = 0
    total_tamil = 0
    total_images = 0

    for i, page in enumerate(reader.pages):
        text = page.extract_text() or ""
        tamil_chars = sum(1 for ch in text if TAMIL_START <= ord(ch) <= TAMIL_END)
        ascii_letters = sum(1 for ch in text if ch.isascii() and ch.isalpha())
        img_count = len(page.images) if hasattr(page, "images") else 0
        total_chars += len(text)
        total_tamil += tamil_chars
        total_images += img_count
        print(
            f"  Page {i+1:02d}: chars={len(text):5d} | tamil_unicode={tamil_chars:5d} "
            f"| ascii_alpha={ascii_letters:5d} | images={img_count}"
        )

    print(
        f"TOTAL: chars={total_chars} | tamil_unicode={total_tamil} | images={total_images}"
    )

    if total_chars == 0 and total_images > 0:
        print("DIAGNOSIS: SCANNED IMAGE PDF (no embedded text layer).")
    elif total_tamil > 50:
        print("DIAGNOSIS: TEXT-BASED PDF WITH REAL TAMIL UNICODE.")
    elif total_chars > 200 and total_tamil == 0:
        print("DIAGNOSIS: TEXT-BASED BUT NO TAMIL UNICODE (English-only OR legacy font encoding).")
    else:
        print("DIAGNOSIS: MIXED / VERY LOW TEXT — inspect raw samples below.")

    for i in range(min(sample_pages, num_pages)):
        print(f"\n--- RAW TEXT SAMPLE: {filename} Page {i+1} ---")
        txt = reader.pages[i].extract_text() or ""
        print(txt[:2500])


def main() -> None:
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    analyze_pdf("JR_2023_TET_Qns.pdf", sample_pages=3)
    analyze_pdf("JR-2023FinalAnswerKeyTET.pdf", sample_pages=4)


if __name__ == "__main__":
    main()
