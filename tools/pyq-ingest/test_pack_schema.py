#!/usr/bin/env python3
"""Unit tests verifying apply_decisions.py outputs match the Android :data importer schema
(QuestionPackModels.kt, ignoreUnknownKeys = false).
"""

from __future__ import annotations

import hashlib
import json
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import apply_decisions  # noqa: E402

EXPECTED_QUESTION_KEYS = {
    "id", "exam", "year", "paper", "subject", "topic",
    "booklet_series", "question_no", "question_ta", "question_en",
    "options", "correct_option", "explanation", "explanation_source",
    "source_url", "source_pdf_sha256", "review_status",
}

EXPECTED_MANIFEST_KEYS = {
    "pack_id", "exam", "version", "generated_at", "pack_file",
    "pack_sha256", "total_questions", "verified_count", "needs_review_count",
    "counts_by_year", "counts_by_paper", "counts_by_subject",
}


class PackSchemaTest(unittest.TestCase):

    def _sample_parsed(self) -> dict:
        pdf_sha = "a" * 64
        base = lambda qno, qta: {
            "id": f"tnusrb-si-2023-jr2023_tet-A-{qno:03d}",
            "exam": "TNUSRB-SI",
            "year": 2023,
            "paper": "Tamil Eligibility Test",
            "subject": "Tamil",
            "topic": "Unclassified",
            "booklet_series": "A",
            "series_source": "manual",
            "question_no": qno,
            "question_ta": qta,
            "question_en": None,
            "options": {"A": "அ", "B": "ஆ", "C": "இ", "D": "ஈ"},
            "correct_option": "B",
            "raw_block": f"{qno}. {qta} (A) அ (B) ஆ (C) இ (D) ஈ",
            "source_url": "https://www.tnusrb.tn.gov.in/pdfs/JR_2023_TET_Qns.pdf",
            "source_pdf_sha256": pdf_sha,
            "ocr_text_source": "external_ocr_google_drive",
            "review_status": "needs_review",
        }
        return {
            "exam": "TNUSRB-SI",
            "records": [
                base(1, "வினா 1"),
                base(2, "வினா 2 (பிழை)"),
                base(3, "வினா 3 (நிராகரி)"),
                base(4, "வினா 4 (நிலுவை)"),
            ],
        }

    def test_apply_decisions_matches_android_importer_schema_and_audit(self) -> None:
        parsed = self._sample_parsed()
        decisions = {
            "decisions": [
                {"question_no": 1, "decision": "approve", "corrected_fields": {}, "original_ocr_text": "orig 1", "timestamp": "2026-12-19T12:00:00Z"},
                {"question_no": 2, "decision": "fix", "corrected_fields": {"question_ta": "வினா 2 (திருத்தப்பட்டது)", "options_ta": {"B": "ஆ2"}}, "original_ocr_text": "orig 2", "timestamp": "2026-12-19T12:01:00Z"},
                {"question_no": 3, "decision": "reject", "corrected_fields": {"note": "unreadable"}, "original_ocr_text": "orig 3", "timestamp": "2026-12-19T12:02:00Z"},
                {"question_no": 4, "decision": "pending", "corrected_fields": {}, "original_ocr_text": "orig 4", "timestamp": "2026-12-19T12:03:00Z"},
            ]
        }

        pack, manifest, audit = apply_decisions.apply_decisions(parsed, decisions, "test-pack", "1.0.0")

        # Strict manifest schema check
        self.assertEqual(set(manifest.keys()), EXPECTED_MANIFEST_KEYS)
        pack_bytes = json.dumps(pack, ensure_ascii=False, indent=2).encode("utf-8")
        self.assertEqual(manifest["pack_sha256"], hashlib.sha256(pack_bytes).hexdigest())
        self.assertEqual(manifest["total_questions"], 3)  # Q3 rejected/excluded
        self.assertEqual(manifest["verified_count"], 2)   # Q1 approve + Q2 fix
        self.assertEqual(manifest["needs_review_count"], 1)  # Q4 pending stays needs_review

        # Strict per-question schema check (no unknown keys for ignoreUnknownKeys=false)
        for q in pack:
            self.assertEqual(set(q.keys()), EXPECTED_QUESTION_KEYS)
            self.assertEqual(set(q["options"].keys()), {"A", "B", "C", "D"})
            for lbl in ("A", "B", "C", "D"):
                self.assertEqual(set(q["options"][lbl].keys()), {"ta", "en"})
            self.assertIn(q["review_status"], {"verified", "needs_review"})
            self.assertIn(q["correct_option"], {"A", "B", "C", "D"})
            self.assertIsNone(q["explanation_source"])

        # Audit trail checks
        by_q = {a["question_no"]: a for a in audit}
        self.assertEqual(by_q[1]["changed"], False)
        self.assertEqual(by_q[1]["original_ocr_text"], "orig 1")
        self.assertEqual(by_q[2]["changed"], True)
        self.assertEqual(by_q[2]["original_ocr_text"], "orig 2")
        self.assertEqual(by_q[3]["review_status"], "excluded")
        self.assertEqual(by_q[4]["review_status"], "needs_review")


if __name__ == "__main__":
    unittest.main()
