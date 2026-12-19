package com.kathirmunai.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineRagEngineTest {

    private val docs = listOf(
        RagDocument("1", "Polity — Rights", "Fundamental rights under Article 21 protect life and personal liberty.", "SI 2025 Syllabus • Polity", "verified"),
        RagDocument("2", "Tamil Grammar", "எழுத்து இலக்கணம், சொல் இலக்கணம், பொருள் இலக்கணம், யாப்பு, அணி.", "JR 2023 TET • Tamil", "needs_review"),
        RagDocument("3", "Physics", "Newton second law relates force mass and acceleration F = ma.", "Notes • Physics", "verified")
    )

    @Test
    fun search_ranksTamilAndEnglishMatchesWithCitations() {
        val enHits = OfflineRagEngine.search("Article 21 liberty", docs)
        assertTrue(enHits.isNotEmpty())
        assertEquals("1", enHits.first().document.id)

        val taHits = OfflineRagEngine.search("யாப்பு அணி", docs)
        assertTrue(taHits.isNotEmpty())
        assertEquals("2", taHits.first().document.id)
    }

    @Test
    fun answerQuery_returnsGroundedFallbackWhenNoMatch() {
        val msg = OfflineRagEngine.answerQuery("quantum teleportation", docs, isTamil = false)
        assertTrue(msg.citations.isEmpty())
        assertTrue(msg.text.contains("No grounded match"))
    }

    @Test
    fun chunkTextNote_splitsLongNotesWithOverlap() {
        val text = "word ".repeat(300)
        val chunks = OfflineRagEngine.chunkTextNote("Polity Notes", text, chunkSize = 200, overlap = 40)
        assertTrue(chunks.size >= 4)
        assertTrue(chunks.first().sourceCitation.contains("Polity Notes"))
    }
}
