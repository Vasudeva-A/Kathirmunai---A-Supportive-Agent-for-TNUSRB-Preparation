package com.kathirmunai.data.importer

import com.kathirmunai.security.HashVerifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestionPackImporterTest {

    private val dummyPdfHash = "a".repeat(64)

    private fun samplePackJson(
        status1: String = "verified",
        status2: String = "needs_review",
        includeDuplicate: Boolean = false
    ): String {
        val dup = if (includeDuplicate) {
            """
            ,{
              "id": "tnusrb-si-2023-gs-A-001",
              "exam": "TNUSRB-SI",
              "year": 2023,
              "paper": "General Studies",
              "subject": "Polity",
              "topic": "Constitution",
              "booklet_series": "A",
              "question_no": 1,
              "question_ta": "வினா 1",
              "question_en": "Question 1",
              "options": {
                "A": {"ta": "அ", "en": "Opt A"},
                "B": {"ta": "ஆ", "en": "Opt B"},
                "C": {"ta": "இ", "en": "Opt C"},
                "D": {"ta": "ஈ", "en": "Opt D"}
              },
              "correct_option": "B",
              "explanation": null,
              "explanation_source": null,
              "source_url": "https://www.tnusrb.tn.gov.in/sample.pdf",
              "source_pdf_sha256": "$dummyPdfHash",
              "review_status": "verified"
            }
            """.trimIndent()
        } else ""

        return """
            [
              {
                "id": "tnusrb-si-2023-gs-A-001",
                "exam": "TNUSRB-SI",
                "year": 2023,
                "paper": "General Studies",
                "subject": "Polity",
                "topic": "Constitution",
                "booklet_series": "A",
                "question_no": 1,
                "question_ta": "வினா 1",
                "question_en": "Question 1",
                "options": {
                  "A": {"ta": "அ", "en": "Opt A"},
                  "B": {"ta": "ஆ", "en": "Opt B"},
                  "C": {"ta": "இ", "en": "Opt C"},
                  "D": {"ta": "ஈ", "en": "Opt D"}
                },
                "correct_option": "B",
                "explanation": {"ta": "விளக்கம்", "en": "Official key"},
                "explanation_source": "official",
                "source_url": "https://www.tnusrb.tn.gov.in/sample.pdf",
                "source_pdf_sha256": "$dummyPdfHash",
                "review_status": "$status1"
              },
              {
                "id": "tnusrb-si-2023-gs-A-002",
                "exam": "TNUSRB-SI",
                "year": 2023,
                "paper": "General Studies",
                "subject": "History",
                "topic": "Tamil Nadu",
                "booklet_series": "A",
                "question_no": 2,
                "question_ta": "வினா 2",
                "question_en": null,
                "options": {
                  "A": {"ta": "அ"},
                  "B": {"ta": "ஆ"},
                  "C": {"ta": "இ"},
                  "D": {"ta": "ஈ"}
                },
                "correct_option": "D",
                "explanation": null,
                "explanation_source": null,
                "source_url": "https://www.tnusrb.tn.gov.in/sample.pdf",
                "source_pdf_sha256": "$dummyPdfHash",
                "review_status": "$status2"
              }
              $dup
            ]
        """.trimIndent()
    }

    private fun manifestFor(packBytes: ByteArray, overrideSha: String? = null): String {
        val sha = overrideSha ?: HashVerifier.sha256Hex(packBytes)
        return """
            {
              "pack_id": "tnusrb-si-test",
              "exam": "TNUSRB-SI",
              "version": "1.0.0",
              "generated_at": "2026-12-19T00:00:00Z",
              "pack_file": "tnusrb-si-test.json",
              "pack_sha256": "$sha",
              "total_questions": 2,
              "verified_count": 1,
              "needs_review_count": 1
            }
        """.trimIndent()
    }

    @Test
    fun verifyAndParsePack_succeedsWhenSha256MatchesAndCountsStatuses() {
        val packBytes = samplePackJson().toByteArray(Charsets.UTF_8)
        val manifest = QuestionPackImporter.parseManifest(manifestFor(packBytes))
        val records = QuestionPackImporter.verifyAndParsePack(manifest, packBytes)
        val validation = QuestionPackImporter.validateRecords(records)

        assertTrue(validation.isClean)
        assertEquals(2, validation.validRecords.size)
        assertEquals(1, validation.verifiedCount)
        assertEquals(1, validation.needsReviewCount)
    }

    @Test(expected = PackImportException.ChecksumMismatch::class)
    fun verifyAndParsePack_throwsOnTamperedChecksum() {
        val packBytes = samplePackJson().toByteArray(Charsets.UTF_8)
        val manifest = QuestionPackImporter.parseManifest(manifestFor(packBytes, overrideSha = "0".repeat(64)))
        QuestionPackImporter.verifyAndParsePack(manifest, packBytes)
    }

    @Test
    fun validateRecords_detectsDuplicatesAndInvalidFields() {
        val packBytes = samplePackJson(status1 = "bad_status", includeDuplicate = true).toByteArray(Charsets.UTF_8)
        val manifest = QuestionPackImporter.parseManifest(manifestFor(packBytes))
        val records = QuestionPackImporter.verifyAndParsePack(manifest, packBytes)
        val validation = QuestionPackImporter.validateRecords(records)

        assertFalse(validation.isClean)
        assertEquals(listOf("tnusrb-si-2023-gs-A-001"), validation.duplicateIds)
        assertTrue(validation.invalidReasons.containsKey("tnusrb-si-2023-gs-A-001"))
        assertEquals(1, validation.validRecords.size)
    }
}
