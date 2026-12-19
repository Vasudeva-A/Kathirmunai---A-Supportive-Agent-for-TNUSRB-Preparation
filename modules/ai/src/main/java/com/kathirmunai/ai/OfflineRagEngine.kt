package com.kathirmunai.ai

import kotlin.math.ln

/**
 * Pure-Kotlin offline BM25 / TF-IDF retrieval engine for Tamil & English text.
 * Runs 100% on-device with ZERO network calls and ZERO model download required.
 */
data class RagDocument(
    val id: String,
    val title: String,
    val text: String,
    val sourceCitation: String,
    val reviewStatus: String = "verified"
)

data class RagHit(
    val document: RagDocument,
    val score: Double,
    val snippet: String
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val citations: List<String> = emptyList(),
    val engineLabel: String = "offline_rag_bm25",
    val timestampMs: Long = System.currentTimeMillis()
)

data class LocalModelSlot(
    val fileName: String,
    val sizeBytes: Long,
    val sha256: String,
    val registeredAtMs: Long
)

object OfflineRagEngine {

    private const val K1 = 1.5
    private const val B = 0.75

    // Unicode-aware tokenizer supporting Tamil (\u0B80-\u0BFF) + Latin + digits
    private val TOKEN_REGEX = Regex("[\\p{L}\\p{M}\\p{N}]+")

    fun tokenize(text: String): List<String> =
        TOKEN_REGEX.findAll(text.lowercase())
            .map { it.value }
            .filter { it.length >= 2 }
            .toList()

    fun search(query: String, documents: List<RagDocument>, topK: Int = 5): List<RagHit> {
        val queryTokens = tokenize(query).distinct()
        if (queryTokens.isEmpty() || documents.isEmpty()) return emptyList()

        val tokenizedDocs = documents.map { tokenize(it.title + " " + it.text) }
        val avgDl = tokenizedDocs.map { it.size }.average().coerceAtLeast(1.0)
        val n = documents.size.toDouble()

        val df = mutableMapOf<String, Int>()
        for (docTokens in tokenizedDocs) {
            val unique = docTokens.toSet()
            for (qt in queryTokens) {
                if (qt in unique) df[qt] = (df[qt] ?: 0) + 1
            }
        }

        val hits = mutableListOf<RagHit>()
        for (idx in documents.indices) {
            val docTokens = tokenizedDocs[idx]
            if (docTokens.isEmpty()) continue
            val dl = docTokens.size.toDouble()
            val tfMap = docTokens.groupingBy { it }.eachCount()

            var score = 0.0
            for (qt in queryTokens) {
                val tf = (tfMap[qt] ?: 0).toDouble()
                if (tf <= 0.0) continue
                val docFreq = (df[qt] ?: 0).toDouble()
                val idf = ln(((n - docFreq + 0.5) / (docFreq + 0.5)) + 1.0)
                val denom = tf + K1 * (1.0 - B + B * (dl / avgDl))
                score += idf * ((tf * (K1 + 1.0)) / denom)
            }

            if (score > 0.0) {
                val snippet = buildSnippet(documents[idx].text, queryTokens)
                hits += RagHit(documents[idx], score, snippet)
            }
        }

        return hits.sortedByDescending { it.score }.take(topK)
    }

    private fun buildSnippet(text: String, queryTokens: List<String>, maxChars: Int = 220): String {
        val clean = text.replace(Regex("\\s+"), " ").trim()
        if (clean.length <= maxChars) return clean
        val lower = clean.lowercase()
        val firstHit = queryTokens.mapNotNull { qt ->
            val pos = lower.indexOf(qt)
            if (pos >= 0) pos else null
        }.minOrNull() ?: 0
        val start = (firstHit - 40).coerceAtLeast(0)
        val end = (start + maxChars).coerceAtMost(clean.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < clean.length) "…" else ""
        return prefix + clean.substring(start, end).trim() + suffix
    }

    /**
     * Generates a strictly grounded offline answer with citations (never hallucinates).
     */
    fun answerQuery(
        query: String,
        documents: List<RagDocument>,
        isTamil: Boolean
    ): ChatMessage {
        val hits = search(query, documents, topK = 3)
        if (hits.isEmpty()) {
            val fallback = if (isTamil) {
                "உள்ளூர் வினாத்தொகுப்பு மற்றும் பாடத்திட்டத்தில் இதற்குப் பொருத்தமான தகவல் கிடைக்கவில்லை. கீழ்க்கண்ட முக்கியச் சொற்கள் அல்லது உங்கள் சொந்த குறிப்பு (.txt/.md) கோப்பைச் சேர்த்து மீண்டும் முயற்சிக்கவும்."
            } else {
                "No grounded match was found in your offline syllabus, question bank, or imported notes. Try another keyword or import a .txt/.md study note below."
            }
            return ChatMessage(
                id = "ai-${System.nanoTime()}",
                isUser = false,
                text = fallback,
                citations = emptyList(),
                engineLabel = "offline_rag_bm25"
            )
        }

        val header = if (isTamil) {
            "உள்ளூர் தரவுகளிலிருந்து கண்டறிந்த தகவல்கள்:\n\n"
        } else {
            "Grounded matches from your offline library:\n\n"
        }
        val body = hits.mapIndexed { idx, h ->
            val tag = if (h.document.reviewStatus == "verified") "" else {
                if (isTamil) " [ஆய்வில்]" else " [needs_review]"
            }
            "${idx + 1}. ${h.document.title}$tag\n${h.snippet}"
        }.joinToString("\n\n")

        return ChatMessage(
            id = "ai-${System.nanoTime()}",
            isUser = false,
            text = header + body,
            citations = hits.map { it.document.sourceCitation },
            engineLabel = "offline_rag_bm25"
        )
    }

    /**
     * Splits an imported plain-text study note into overlapping RAG chunks.
     */
    fun chunkTextNote(
        noteTitle: String,
        content: String,
        chunkSize: Int = 500,
        overlap: Int = 80
    ): List<RagDocument> {
        val normalized = content.replace("\r\n", "\n").trim()
        if (normalized.isEmpty()) return emptyList()
        val docs = mutableListOf<RagDocument>()
        var start = 0
        var part = 1
        while (start < normalized.length) {
            val end = (start + chunkSize).coerceAtMost(normalized.length)
            val slice = normalized.substring(start, end).trim()
            if (slice.isNotEmpty()) {
                docs += RagDocument(
                    id = "note-${noteTitle.hashCode()}-$part",
                    title = "$noteTitle (Part $part)",
                    text = slice,
                    sourceCitation = "Local Note: $noteTitle • Part $part",
                    reviewStatus = "verified"
                )
            }
            if (end >= normalized.length) break
            start = (end - overlap).coerceAtLeast(start + 1)
            part++
        }
        return docs
    }
}

/**
 * Curated offline exam guidance ("How to Crack TNUSRB SI") & local exam notification feed.
 */
object OfflineGuidance {
    data class GuideCard(
        val id: String,
        val titleTa: String,
        val titleEn: String,
        val bodyTa: String,
        val bodyEn: String
    )

    val cards: List<GuideCard> = listOf(
        GuideCard(
            id = "pattern",
            titleTa = "TNUSRB SI தேர்வு அமைப்பு (2025)",
            titleEn = "TNUSRB SI Exam Pattern (2025)",
            bodyTa = "பகுதி 1: தமிழ் மொழித் தகுதித் தேர்வு (100 வினாக்கள், 100 மதிப்பெண்கள், குறைந்தது 40 மதிப்பெண்கள் தகுதி). பகுதி 2: முதன்மை எழுத்துத் தேர்வு (140 வினாக்கள், 70 மதிப்பெண்கள் — பொது அறிவு 80, உளவியல் 60, காலம் 2½ மணி).",
            bodyEn = "Part 1: Tamil Eligibility Test (100 Qs, 100 marks, 40 marks qualifying). Part 2: Main Written Exam (140 Qs, 70 marks — GK 80, Psychology 60, 2½ hours; min 25 marks to qualify)."
        ),
        GuideCard(
            id = "strategy",
            titleTa = "தினசரி தயாரிப்பு உத்தி",
            titleEn = "Daily Preparation Strategy",
            bodyTa = "6–10ஆம் வகுப்பு சமச்சீர் தமிழ் மற்றும் அறிவியல் பாடப்புத்தகங்களை முதலில் நிறைவு செய்யவும். தினமும் 30 நிமிடம் உளவியல் (எண் & தர்க்க பகுப்பாய்வு) மற்றும் முந்தைய ஆண்டு வினாக்களைப் பயிற்சி செய்யவும்.",
            bodyEn = "Complete 6th–10th Samacheer Tamil & Science textbooks first. Spend 30 minutes daily on Psychology (Numerical & Logical Analysis) plus previous-year questions."
        ),
        GuideCard(
            id = "physical",
            titleTa = "உடற்தகுதி & சான்றிதழ் சரிபார்ப்பு",
            titleEn = "Physical Efficiency & Verification",
            bodyTa = "எழுத்துத் தேர்வோடு சேர்த்து தினமும் ஓட்டம், நீளம் தாண்டுதல் மற்றும் கயிறு ஏறுதல் பயிற்சியையும் தொடரவும். அசல் சான்றிதழ்களைத் தயாராக வைத்திருக்கவும்.",
            bodyEn = "Train consistently for running, long jump, and rope climbing alongside written prep. Keep original certificates ready for CV-PMT-ET-PET."
        )
    )
}
