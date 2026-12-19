package com.kathirmunai.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OfflineRagEngineTest {

    private fun loadSeededCorpus(): List<RagDocument> {
        // Resolve project root from either module dir (modules/ai) or repo root
        val candidates = listOf(
            File("../../app/src/main/assets/packs"),
            File("app/src/main/assets/packs")
        )
        val packsDir = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate app/src/main/assets/packs from ${File(".").absolutePath}")

        val docs = mutableListOf<RagDocument>()

        // Lightweight regex extraction (zero extra JSON deps in :ai)
        val syllabusText = File(packsDir, "si2025_syllabus.json").readText(Charsets.UTF_8)
        val objRegex = Regex("\\{[^}]+\\}")
        fun strField(obj: String, key: String): String =
            Regex("\"$key\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"").find(obj)?.groupValues?.get(1) ?: ""

        for (m in objRegex.findAll(syllabusText)) {
            val o = m.value
            val id = strField(o, "id")
            val paper = strField(o, "paper")
            val subject = strField(o, "subject")
            val titleTa = strField(o, "title_ta")
            val titleEn = strField(o, "title_en")
            if (id.isNotBlank()) {
                docs += RagDocument(
                    id = "syl-$id",
                    title = "$paper: $titleEn",
                    text = "$titleTa — $titleEn ($subject)",
                    sourceCitation = "SI 2025 Syllabus • $paper",
                    reviewStatus = "verified"
                )
            }
        }

        val tetText = File(packsDir, "tnusrb-si-2023-tet.json").readText(Charsets.UTF_8)
        // Split top-level objects cleanly by matching id blocks
        val blockParts = tetText.split(Regex("(?=\\{\\s*\"id\"\\s*:)"))
        for (block in blockParts) {
            if (!block.trimStart().startsWith("{")) continue
            val id = strField(block, "id")
            val year = Regex("\"year\"\\s*:\\s*(\\d+)").find(block)?.groupValues?.get(1) ?: "2023"
            val paper = strField(block, "paper")
            val series = strField(block, "booklet_series")
            val qno = Regex("\"question_no\"\\s*:\\s*(\\d+)").find(block)?.groupValues?.get(1) ?: "0"
            val qTa = strField(block, "question_ta").replace("\\n", " ")
            val key = strField(block, "correct_option")
            val optMatches = Regex("\"[ABCD]\"\\s*:\\s*\\{\\s*\"ta\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"")
                .findAll(block)
                .map { it.groupValues[1] }
                .joinToString(" ")
            if (id.isNotBlank() && qTa.isNotBlank()) {
                docs += RagDocument(
                    id = id,
                    title = "TNUSRB $year Q$qno",
                    text = "$qTa $optMatches [Key: $key]",
                    sourceCitation = "TNUSRB • $year • $paper • Series $series • Q$qno",
                    reviewStatus = "needs_review"
                )
            }
        }
        return docs
    }

    @Test
    fun seededCorpus_hasSyllabusAndQuestions() {
        val corpus = loadSeededCorpus()
        assertTrue("Expected at least 100 docs, got ${corpus.size}", corpus.size >= 100)
    }

    @Test
    fun tenTamilQueries_returnGroundedCitationsOrHonestNotFound() {
        val corpus = loadSeededCorpus()
        val matchedQueries = listOf(
            "பகுபத பிரிப்பு முறை",
            "அல்லில் ஆயினும் விருந்து",
            "அறம் எனப்படுவது யாதெனக் கேட்பின்",
            "சதம் பொருள்",
            "தோன்றல் விகாரம்",
            "தமிழ்விடு தூது சுவைகள்",
            "யானைப் போரைப் பாதுகாப்பாகக்",
            "பரிபாடல் நூல்களுள்",
            "திருக்குறள் சங்க இலக்கியம்",
            "தர்க்கரீதியான பகுப்பாய்வு"
        )
        matchedQueries.forEach { q ->
            val msg = OfflineRagEngine.answerQuery(q, corpus, isTamil = true)
            assertTrue("Expected Tamil hit for '$q' but got: ${msg.text}", msg.citations.isNotEmpty())
            assertTrue("Expected citation inline for '$q'", msg.text.contains(msg.citations.first()))
        }

        val miss = OfflineRagEngine.answerQuery("குவாண்டம் விண்கலம் அண்டார்டிகா", corpus, isTamil = true)
        assertTrue(miss.citations.isEmpty())
        assertTrue(miss.text.contains("கண்டறிய முடியவில்லை"))
    }

    @Test
    fun tenEnglishQueries_returnGroundedCitationsOrHonestNotFound() {
        val corpus = loadSeededCorpus()
        val matchedQueries = listOf(
            "Volunteer",
            "Tamil Literature",
            "General Science",
            "Indian Polity",
            "Environmental Science",
            "Chemistry",
            "Biology",
            "Logical Analysis",
            "Numerical Analysis",
            "Current Affairs"
        )
        matchedQueries.forEach { q ->
            val msg = OfflineRagEngine.answerQuery(q, corpus, isTamil = false)
            assertTrue("Expected English hit for '$q' but got: ${msg.text}", msg.citations.isNotEmpty())
            assertTrue("Expected citation inline for '$q'", msg.text.contains(msg.citations.first()))
        }

        val miss = OfflineRagEngine.answerQuery("quantum teleportation black hole", corpus, isTamil = false)
        assertTrue(miss.citations.isEmpty())
        assertTrue(miss.text.contains("I could not find this in my sources"))
    }

    @Test
    fun answerQuery_belowThresholdReturnsHonestNotFound() {
        val small = listOf(
            RagDocument("1", "Notes", "Alpha beta gamma", "Note 1", "verified"),
            RagDocument("2", "Notes", "Alpha delta epsilon", "Note 2", "verified")
        )
        // High minScore forces honest fallback
        val msg = OfflineRagEngine.answerQuery("alpha", small, isTamil = false, minScore = 9.0)
        assertTrue(msg.citations.isEmpty())
        assertTrue(msg.text.contains("I could not find this in my sources"))
        assertFalse(msg.text.contains("Found in your offline sources"))
    }

    @Test
    fun chunkTextNote_splitsLongNotesWithOverlap() {
        val text = "word ".repeat(300)
        val chunks = OfflineRagEngine.chunkTextNote("Polity Notes", text, chunkSize = 200, overlap = 40)
        assertTrue(chunks.size >= 4)
        assertTrue(chunks.first().sourceCitation.contains("Polity Notes"))
    }
}
