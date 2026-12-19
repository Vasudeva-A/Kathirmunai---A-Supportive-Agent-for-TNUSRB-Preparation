#!/usr/bin/env python3
"""Apply human review decisions JSON to parsed questions and emit the canonical
Kathirmunai question pack JSON + manifest (strictly compatible with :data QuestionPackImporter).

Rules:
- review_status becomes "verified" ONLY when human decision is "approve" or "fix".
- "reject" questions are excluded from the pack and logged in the audit file.
- Unreviewed / "pending" questions remain "needs_review".
- Never auto-fixes option bleed or letters; only explicit human corrected_fields apply.
- Companion audit JSON preserves original_ocr_text, changed=true/false, and timestamp.
"""

from __future__ import annotations

import argparse
import datetime as dt
import hashlib
import json
import pathlib
import sys


def sha256_bytes(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def apply_decisions(
    parsed_data: dict,
    decisions_data: dict,
    pack_id: str,
    version: str = "1.0.0",
) -> tuple[list[dict], dict, list[dict]]:
    dec_by_qno = {int(d["question_no"]): d for d in decisions_data.get("decisions", [])}

    pack_records: list[dict] = []
    audit_records: list[dict] = []
    counts_by_year: dict[str, int] = {}
    counts_by_paper: dict[str, int] = {}
    counts_by_subject: dict[str, int] = {}
    verified_count = 0
    needs_review_count = 0
    rejected_count = 0

    for rec in parsed_data["records"]:
        qno = int(rec["question_no"])
        dec = dec_by_qno.get(qno, {})
        action = dec.get("decision", "pending")
        verification_method = dec.get("verification_method")
        if action in ("approve", "fix", "reject") and verification_method not in ("individual", "sample_checked_bulk"):
            verification_method = "individual"
        corr = dec.get("corrected_fields") or {}
        ts = dec.get("timestamp")
        orig_ocr = dec.get("original_ocr_text") or rec.get("raw_block", "")

        if action == "reject":
            rejected_count += 1
            audit_records.append({
                "id": rec["id"],
                "question_no": qno,
                "decision": "reject",
                "verification_method": verification_method,
                "review_status": "excluded",
                "changed": False,
                "original_ocr_text": orig_ocr,
                "note": corr.get("note"),
                "timestamp": ts,
            })
            continue

        q_ta = rec.get("question_ta", "")
        opts = {k: str(v) for k, v in (rec.get("options") or {}).items()}
        changed = False

        if action == "fix":
            if corr.get("question_ta"):
                q_ta = corr["question_ta"]
                changed = True
            opt_fixes = corr.get("options_ta") or {}
            for lbl in ("A", "B", "C", "D"):
                if opt_fixes.get(lbl):
                    opts[lbl] = opt_fixes[lbl]
                    changed = True

        # STRICT GATE: ONLY explicit human "approve" or "fix" promotes to "verified".
        # Never promote automatically even when automated checks passed!
        review_status = "verified" if action in ("approve", "fix") else "needs_review"

        # Build canonical record matching Kotlin QuestionPackModels.kt (ignoreUnknownKeys = false!)
        canonical_options = {
            lbl: {"ta": opts.get(lbl, ""), "en": None}
            for lbl in ("A", "B", "C", "D")
        }
        canonical = {
            "id": rec["id"],
            "exam": rec["exam"],
            "year": int(rec["year"]),
            "paper": rec["paper"],
            "subject": rec["subject"],
            "topic": rec["topic"],
            "booklet_series": rec["booklet_series"],
            "question_no": qno,
            "question_ta": q_ta,
            "question_en": rec.get("question_en"),
            "options": canonical_options,
            "correct_option": rec["correct_option"],
            "explanation": None,
            "explanation_source": None,
            "source_url": rec["source_url"],
            "source_pdf_sha256": rec["source_pdf_sha256"],
            "review_status": review_status,
        }
        pack_records.append(canonical)

        if review_status == "verified":
            verified_count += 1
        else:
            needs_review_count += 1

        yk = str(canonical["year"])
        counts_by_year[yk] = counts_by_year.get(yk, 0) + 1
        counts_by_paper[canonical["paper"]] = counts_by_paper.get(canonical["paper"], 0) + 1
        counts_by_subject[canonical["subject"]] = counts_by_subject.get(canonical["subject"], 0) + 1

        audit_records.append({
            "id": rec["id"],
            "question_no": qno,
            "decision": action,
            "verification_method": verification_method if action in ("approve", "fix") else None,
            "review_status": review_status,
            "changed": changed,
            "original_ocr_text": orig_ocr,
            "ocr_text_source": rec.get("ocr_text_source"),
            "series_source": rec.get("series_source"),
            "note": corr.get("note"),
            "timestamp": ts,
        })

    pack_bytes = json.dumps(pack_records, ensure_ascii=False, indent=2).encode("utf-8")
    manifest = {
        "pack_id": pack_id,
        "exam": parsed_data.get("exam", "TNUSRB-SI"),
        "version": version,
        "generated_at": dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "pack_file": f"{pack_id}.json",
        "pack_sha256": sha256_bytes(pack_bytes),
        "total_questions": len(pack_records),
        "verified_count": verified_count,
        "needs_review_count": needs_review_count,
        "counts_by_year": counts_by_year,
        "counts_by_paper": counts_by_paper,
        "counts_by_subject": counts_by_subject,
    }
    return pack_records, manifest, audit_records


def main() -> None:
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")

    ap = argparse.ArgumentParser()
    ap.add_argument("--parsed", required=True)
    ap.add_argument("--decisions", required=True)
    ap.add_argument("--pack-id", required=True)
    ap.add_argument("--version", default="1.0.0")
    ap.add_argument("--out-dir", default="data/packs")
    args = ap.parse_args()

    parsed_data = json.loads(pathlib.Path(args.parsed).read_text(encoding="utf-8"))
    decisions_data = json.loads(pathlib.Path(args.decisions).read_text(encoding="utf-8"))

    pack_records, manifest, audit_records = apply_decisions(
        parsed_data, decisions_data, args.pack_id, args.version
    )

    out_dir = pathlib.Path(args.out_dir)
    out_dir.mkdir(parents=True, exist_ok=True)
    pack_path = out_dir / f"{args.pack_id}.json"
    manifest_path = out_dir / f"{args.pack_id}.manifest.json"
    audit_path = out_dir / f"{args.pack_id}.audit.json"

    pack_path.write_text(json.dumps(pack_records, ensure_ascii=False, indent=2), encoding="utf-8")
    manifest_path.write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")
    audit_path.write_text(json.dumps(audit_records, ensure_ascii=False, indent=2), encoding="utf-8")

    print(f"Pack written    : {pack_path} ({manifest['total_questions']} Qs, verified={manifest['verified_count']}, needs_review={manifest['needs_review_count']})")
    print(f"Manifest written: {manifest_path} (SHA-256={manifest['pack_sha256']})")
    print(f"Audit written   : {audit_path}")


if __name__ == "__main__":
    main()
