#!/usr/bin/env python3
"""Extract embedded page scan images from a scanned PDF using pure-Python pypdf + stdlib.

Zero Pillow / zero native DLL dependencies (avoids Windows Application Control blocks).
Supports:
- /DCTDecode -> raw .jpg bytes directly
- /FlateDecode -> standard-library PNG writer (RGB / Grayscale / 1-bit)
- Logs any other filter cleanly without crashing.
"""

from __future__ import annotations

import json
import pathlib
import struct
import sys
import zlib
from pypdf import PdfReader

ROOT = pathlib.Path(__file__).resolve().parents[2]
RAW_DIR = ROOT / "data" / "raw"
PAGES_DIR = RAW_DIR / "pages"


def png_chunk(chunk_type: bytes, data: bytes) -> bytes:
    return struct.pack(">I", len(data)) + chunk_type + data + struct.pack(">I", zlib.crc32(chunk_type + data) & 0xFFFFFFFF)


def write_png_from_raw(out_path: pathlib.Path, width: int, height: int, raw: bytes, color_type: int, bit_depth: int) -> None:
    if color_type == 2:  # RGB
        bpp = 3 * bit_depth // 8
        row_len = width * bpp
    elif color_type == 0:  # Grayscale
        row_len = (width * bit_depth + 7) // 8
    else:
        raise ValueError(f"Unsupported PNG color_type={color_type}")

    # Prepend filter byte 0 to each scanline
    scanlines = bytearray()
    for y in range(height):
        start = y * row_len
        scanlines.append(0)
        scanlines.extend(raw[start : start + row_len])

    ihdr = struct.pack(">IIBBBBB", width, height, bit_depth, color_type, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n"
    png += png_chunk(b"IHDR", ihdr)
    png += png_chunk(b"IDAT", zlib.compress(bytes(scanlines), level=6))
    png += png_chunk(b"IEND", b"")
    out_path.write_bytes(png)


def extract_pdf_images(pdf_name: str, slug: str) -> None:
    pdf_path = RAW_DIR / pdf_name
    out_dir = PAGES_DIR / slug
    out_dir.mkdir(parents=True, exist_ok=True)

    reader = PdfReader(str(pdf_path))
    if reader.is_encrypted:
        raise RuntimeError(f"PDF is encrypted: {pdf_name}")

    manifest_pages = []
    total_images = 0

    for page_idx, page in enumerate(reader.pages, start=1):
        fragments = []
        res = page.get("/Resources")
        xobjs = res.get_object().get("/XObject") if res else None
        if xobjs:
            xobjs = xobjs.get_object()
            # Keep deterministic order (sorted by XObject name like /Im0, /Im1, /X0...)
            img_items = []
            for key, ref in xobjs.items():
                obj = ref.get_object()
                if obj.get("/Subtype") == "/Image":
                    img_items.append((str(key), obj))

            # Sort numerically if possible (e.g., /Im1, /Im2, /Im10)
            import re
            def sort_key(item):
                name = item[0]
                nums = [int(n) for n in re.findall(r"\d+", name)]
                return (nums, name)
            img_items.sort(key=sort_key)

            for img_idx, (name, obj) in enumerate(img_items, start=1):
                w = int(obj.get("/Width", 0))
                h = int(obj.get("/Height", 0))
                bpc = int(obj.get("/BitsPerComponent", 8))
                filt = obj.get("/Filter")
                filt_str = str(filt) if filt is not None else "None"
                cs = obj.get("/ColorSpace")
                cs_str = str(cs) if cs is not None else "Unknown"

                # Handle filter lists like ['/FlateDecode', '/DCTDecode'] (zlib-wrapped JPEG!)
                raw_bytes = getattr(obj, "_data", None)
                if filt_str == "/DCTDecode" or ("DCTDecode" in filt_str and raw_bytes and raw_bytes[:2] == b"\xff\xd8"):
                    out_name = f"page_{page_idx:02d}_frag_{img_idx:02d}.jpg"
                    out_path = out_dir / out_name
                    out_path.write_bytes(raw_bytes if raw_bytes is not None else obj.get_data())
                    size_bytes = out_path.stat().st_size
                    ext = ".jpg"
                elif filt_str == "['/FlateDecode', '/DCTDecode']":
                    jpeg_bytes = zlib.decompress(raw_bytes)
                    if jpeg_bytes[:2] != b"\xff\xd8":
                        raise ValueError(f"P{page_idx:02d} {name}: expected JPEG header after zlib decompress")
                    out_name = f"page_{page_idx:02d}_frag_{img_idx:02d}.jpg"
                    out_path = out_dir / out_name
                    out_path.write_bytes(jpeg_bytes)
                    size_bytes = out_path.stat().st_size
                    ext = ".jpg"
                elif filt_str == "/CCITTFaxDecode":
                    # pypdf decodes CCITTFaxDecode in pure Python; wrap 1-bit pixels in PNG (invert if BlackIs1 is False)
                    decoded = obj.get_data()
                    parms = obj.get("/DecodeParms")
                    parms_obj = parms.get_object() if parms else {}
                    black_is_1 = bool(parms_obj.get("/BlackIs1", False)) if hasattr(parms_obj, "get") else False
                    if not black_is_1:
                        decoded = bytes(b ^ 0xFF for b in decoded)
                    out_name = f"page_{page_idx:02d}_frag_{img_idx:02d}.png"
                    out_path = out_dir / out_name
                    # In PNG 1-bit grayscale, 0=black, 1=white. PDF CCITT default BlackIs1=False (0=white,1=black) -> invert for PNG
                    write_png_from_raw(out_path, w, h, decoded, 0, 1)
                    size_bytes = out_path.stat().st_size
                    ext = ".png"
                elif filt_str == "/FlateDecode":
                    decoded = obj.get_data()
                    if "RGB" in cs_str:
                        color_type = 2
                    elif "Gray" in cs_str:
                        color_type = 0
                    else:
                        color_type = 2 if len(decoded) >= w * h * 3 else 0
                    out_name = f"page_{page_idx:02d}_frag_{img_idx:02d}.png"
                    out_path = out_dir / out_name
                    write_png_from_raw(out_path, w, h, decoded, color_type, bpc)
                    size_bytes = out_path.stat().st_size
                    ext = ".png"
                else:
                    # Save unsupported stream metadata so we know what filter it is
                    out_name = f"page_{page_idx:02d}_frag_{img_idx:02d}.unsupported"
                    size_bytes = len(raw_bytes) if raw_bytes else 0
                    ext = ".unsupported"
                    print(f"  [WARN] P{page_idx:02d} {name}: unsupported filter={filt_str} cs={cs_str} {w}x{h} bpc={bpc}")

                fragments.append({
                    "fragment": img_idx,
                    "xobject": name,
                    "file": out_name,
                    "ext": ext,
                    "width": w,
                    "height": h,
                    "bpc": bpc,
                    "filter": filt_str,
                    "colorspace": cs_str,
                    "size_bytes": size_bytes,
                })
                total_images += 1

        print(
            f"Page {page_idx:02d}: {len(fragments)} img(s) -> "
            + ", ".join(f"{f['file']} ({f['width']}x{f['height']} {f['filter']})" for f in fragments)
        )
        manifest_pages.append({"page": page_idx, "fragments": fragments})

    manifest = {
        "source_pdf": pdf_name,
        "slug": slug,
        "page_count": len(reader.pages),
        "total_images": total_images,
        "pages": manifest_pages,
    }
    manifest_path = out_dir / "pages_manifest.json"
    manifest_path.write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    print(f"Done: extracted {total_images} image(s) from {len(reader.pages)} pages -> {out_dir}")


if __name__ == "__main__":
    pdf = sys.argv[1] if len(sys.argv) > 1 else "JR_2023_TET_Qns.pdf"
    slug = sys.argv[2] if len(sys.argv) > 2 else "jr2023_tet"
    extract_pdf_images(pdf, slug)
