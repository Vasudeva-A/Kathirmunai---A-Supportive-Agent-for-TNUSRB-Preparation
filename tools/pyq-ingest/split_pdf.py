#!/usr/bin/env python3
"""Split a scanned PDF into N-page chunks for external OCR (e.g. Google Drive),
and merge the resulting OCR .txt / .docx files back in strict page order.

Uses pure-Python pypdf + stdlib (zipfile/xml) only — zero native DLL dependencies.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import pathlib
import re
import sys
import xml.etree.ElementTree as ET
import zipfile
from pypdf import PdfReader, PdfWriter

ROOT = pathlib.Path(__file__).resolve().parents[2]
RAW_DIR = ROOT / "data" / "raw"
SPLIT_DIR = RAW_DIR / "split"
OCR_DIR = RAW_DIR / "ocr"


def sha256_file(path: pathlib.Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def read_text_tolerant(path: pathlib.Path) -> tuple[str, str]:
    """Reads .txt (UTF-8 w/ or w/o BOM, UTF-16 LE/BE) or .docx (pure-Python zipfile + XML)."""
    if path.suffix.lower() == ".docx":
        with zipfile.ZipFile(path, "r") as zf:
            xml_bytes = zf.read("word/document.xml")
        root = ET.fromstring(xml_bytes)
        ns = {"w": "http://schemas.openxmlformats.org/wordprocessingml/2006/main"}
        paras = []
        for p in root.findall(".//w:p", ns):
            texts = [t.text for t in p.findall(".//w:t", ns) if t.text]
            paras.append("".join(texts))
        return "\n".join(paras), "docx-xml-utf8"

    raw = path.read_bytes()
    if raw.startswith(b"\xef\xbb\xbf"):
        return raw.decode("utf-8-sig"), "utf-8-sig"
    if raw.startswith(b"\xff\xfe"):
        return raw.decode("utf-16-le").lstrip("\ufeff"), "utf-16-le"
    if raw.startswith(b"\xfe\xff"):
        return raw.decode("utf-16-be").lstrip("\ufeff"), "utf-16-be"
    return raw.decode("utf-8"), "utf-8"


def cmd_split(pdf_name: str, chunk_size: int, out_slug: str | None, max_page: int | None) -> None:
    pdf_path = pathlib.Path(pdf_name)
    if not pdf_path.is_absolute():
        pdf_path = RAW_DIR / pdf_name
    if not pdf_path.exists():
        raise FileNotFoundError(f"PDF not found: {pdf_path}")

    slug = out_slug or re.sub(r"[^a-zA-Z0-9_-]+", "_", pdf_path.stem).strip("_").lower()
    out_dir = SPLIT_DIR / slug
    out_dir.mkdir(parents=True, exist_ok=True)

    reader = PdfReader(str(pdf_path))
    if reader.is_encrypted:
        raise RuntimeError(f"PDF is encrypted: {pdf_path}")

    total_pages = min(len(reader.pages), max_page) if max_page else len(reader.pages)
    chunks = []
    part_no = 1
    for start in range(0, total_pages, chunk_size):
        end = min(start + chunk_size, total_pages)
        writer = PdfWriter()
        for i in range(start, end):
            writer.add_page(reader.pages[i])
        out_name = f"part_{part_no:02d}.pdf"
        out_path = out_dir / out_name
        with out_path.open("wb") as f:
            writer.write(f)
        size_bytes = out_path.stat().st_size
        print(
            f"  {out_name}: pages {start + 1:03d}-{end:03d} ({end - start} pages) | "
            f"{size_bytes / (1024 * 1024):.2f} MB ({size_bytes:,} bytes)"
        )
        chunks.append({
            "part": part_no,
            "file": out_name,
            "txt_expected": f"part_{part_no:02d}.txt",
            "start_page": start + 1,
            "end_page": end,
            "page_count": end - start,
            "size_bytes": size_bytes,
            "pdf_sha256": sha256_file(out_path),
        })
        part_no += 1

    manifest = {
        "source_pdf": pdf_path.name,
        "slug": slug,
        "total_pages": total_pages,
        "chunk_size": chunk_size,
        "chunk_count": len(chunks),
        "chunks": chunks,
    }
    manifest_path = out_dir / "split_manifest.json"
    manifest_path.write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    print(f"Done: {len(chunks)} chunks ({total_pages} pages) -> {out_dir}")
    print(f"Manifest saved: {manifest_path}")


def cmd_merge(slug: str, txt_dir_arg: str | None, out_file_arg: str | None) -> None:
    split_manifest_path = SPLIT_DIR / slug / "split_manifest.json"
    if not split_manifest_path.exists():
        raise FileNotFoundError(f"split_manifest.json not found: {split_manifest_path}")
    manifest = json.loads(split_manifest_path.read_text(encoding="utf-8"))

    first_txt = manifest["chunks"][0]["txt_expected"]
    first_docx = first_txt.replace(".txt", ".docx")
    if txt_dir_arg:
        txt_dir = pathlib.Path(txt_dir_arg)
    elif (SPLIT_DIR / slug / first_txt).exists() or (SPLIT_DIR / slug / first_docx).exists():
        txt_dir = SPLIT_DIR / slug
    else:
        txt_dir = OCR_DIR / slug

    out_file = pathlib.Path(out_file_arg) if out_file_arg else (OCR_DIR / f"{manifest['source_pdf'].replace('.pdf', '')}.txt")
    out_file.parent.mkdir(parents=True, exist_ok=True)

    merged_parts = []
    missing = []
    for ch in manifest["chunks"]:
        cand_txt = txt_dir / ch["txt_expected"]
        cand_docx = txt_dir / ch["txt_expected"].replace(".txt", ".docx")
        if cand_txt.exists():
            src_path = cand_txt
        elif cand_docx.exists():
            src_path = cand_docx
        else:
            missing.append(str(cand_txt))
            continue

        content, encoding_used = read_text_tolerant(src_path)
        sha = sha256_file(src_path)
        ch["ocr_file"] = src_path.name
        ch["ocr_size_bytes"] = src_path.stat().st_size
        ch["ocr_sha256"] = sha
        ch["ocr_encoding"] = encoding_used

        marker = f"=== CHUNK {ch['file']} (PAGES {ch['start_page']}-{ch['end_page']}) ==="
        merged_parts.append(f"{marker}\n{content.strip()}\n")
        print(f"  [OK] {src_path.name} ({encoding_used}, {ch['ocr_size_bytes']:,} B, SHA-256: {sha[:16]}...)")

    if missing:
        raise FileNotFoundError(
            "Missing OCR .txt/.docx chunk(s) — refusing partial merge:\n  " + "\n  ".join(missing)
        )

    final_text = "\n\n".join(merged_parts)
    out_file.write_text(final_text, encoding="utf-8")
    merged_sha = sha256_file(out_file)
    manifest["merged_ocr_file"] = out_file.name
    manifest["merged_ocr_sha256"] = merged_sha
    split_manifest_path.write_text(json.dumps(manifest, indent=2), encoding="utf-8")

    print(
        f"Merged {len(merged_parts)} chunk(s) ({manifest['total_pages']} pages) -> "
        f"{out_file} ({len(final_text):,} chars, SHA-256: {merged_sha})"
    )


def main() -> None:
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")

    ap = argparse.ArgumentParser(description="Split scanned PDFs into chunks and merge OCR .txt/.docx parts.")
    sub = ap.add_subparsers(dest="cmd", required=True)

    sp = sub.add_parser("split", help="Split PDF into N-page chunks")
    sp.add_argument("pdf", help="PDF filename in data/raw/ or absolute path")
    sp.add_argument("--pages", type=int, default=10, help="Pages per chunk (default: 10)")
    sp.add_argument("--max-page", type=int, default=None, help="Only include pages 1..MAX_PAGE")
    sp.add_argument("--slug", default=None, help="Output folder slug under data/raw/split/")

    mp = sub.add_parser("merge", help="Merge part_XX.txt/.docx files back into one OCR .txt file")
    mp.add_argument("slug", help="Folder slug under data/raw/split/")
    mp.add_argument("--txt-dir", default=None, help="Directory holding part_XX.txt/.docx")
    mp.add_argument("--out", default=None, help="Output merged .txt path")

    args = ap.parse_args()
    if args.cmd == "split":
        cmd_split(args.pdf, args.pages, args.slug, args.max_page)
    else:
        cmd_merge(args.slug, args.txt_dir, args.out)


if __name__ == "__main__":
    main()
