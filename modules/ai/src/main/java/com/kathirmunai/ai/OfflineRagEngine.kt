package com.kathirmunai.ai

import kotlin.math.ln

/**
 * Pure-Kotlin offline RETRIEVAL-ONLY search engine (BM25/TF-IDF) for Tamil & English text.
 * NOT a generative LLM — it finds matching passages from your local question bank,
 * syllabus, and imported notes, and returns their exact source citations.
 *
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
    val engineLabel: String = "offline_bm25_retrieval",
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

    /**
     * Minimum BM25 relevance score required to show a result.
     * Queries scoring below this return an honest "I could not find this in my sources" message.
     */
    const val DEFAULT_MIN_SCORE = 1.6

    private val EN_STOPWORDS = setOf(
        "the", "is", "are", "was", "were", "what", "which", "who", "how", "when", "where",
        "why", "and", "for", "from", "with", "about", "that", "this", "into", "does", "did",
        "can", "will", "you", "your", "tell", "give", "find", "show", "explain", "mean", "meaning"
    )

    private val TA_STOPWORDS = setOf(
        "என்ன", "எது", "யார்", "எங்கே", "எப்போது", "எப்படி", "மற்றும்", "அல்லது",
        "என்ற", "இது", "அந்த", "இந்த", "ஒரு", "பற்றி", "சொல்", "கூறுக", "ஆகும்"
    )

    // Unicode-aware tokenizer supporting Tamil (\u0B80-\u0BFF) + Latin + digits
    private val TOKEN_REGEX = Regex("[\\p{L}\\p{M}\\p{N}]+")

    fun tokenize(text: String): List<String> =
        TOKEN_REGEX.findAll(text.lowercase())
            .map { it.value }
            .filter { it.length >= 2 }
            .toList()

    private fun tokenizeQuery(query: String): List<String> {
        val raw = tokenize(query).distinct()
        val filtered = raw.filter { it !in EN_STOPWORDS && it !in TA_STOPWORDS }
        return if (filtered.isNotEmpty()) filtered else raw
    }

    fun search(
        query: String,
        documents: List<RagDocument>,
        topK: Int = 5,
        minScore: Double = DEFAULT_MIN_SCORE
    ): List<RagHit> {
        val queryTokens = tokenizeQuery(query)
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

            if (score >= minScore) {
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
     * Returns matching passages with explicit citations (year, paper, Q# / syllabus / note).
     * Never fabricates or generates prose — returns an explicit "not found" message when below threshold.
     */
    fun answerQuery(
        query: String,
        documents: List<RagDocument>,
        isTamil: Boolean,
        minScore: Double = DEFAULT_MIN_SCORE
    ): ChatMessage {
        val hits = search(query, documents, topK = 3, minScore = minScore)
        if (hits.isEmpty()) {
            val fallback = if (isTamil) {
                "எனது உள்ளூர் ஆதாரங்களில் இதைக் கண்டறிய முடியவில்லை. வேறு முக்கியச் சொல்லை முயற்சிக்கவும் அல்லது .txt/.md குறிப்பைச் சேர்க்கவும்."
            } else {
                "I could not find this in my sources. Try a specific Tamil or English keyword from the syllabus, question bank, or import a .txt/.md note."
            }
            return ChatMessage(
                id = "ret-${System.nanoTime()}",
                isUser = false,
                text = fallback,
                citations = emptyList(),
                engineLabel = "offline_bm25_retrieval"
            )
        }

        val header = if (isTamil) {
            "உங்கள் உள்ளூர் ஆதாரங்களிலிருந்து கிடைத்த பொருத்தங்கள் (தேடல் மட்டும்):\n\n"
        } else {
            "Found in your offline sources (retrieval only):\n\n"
        }
        val body = hits.mapIndexed { idx, h ->
            val statusTag = if (h.document.reviewStatus == "verified") "" else {
                if (isTamil) " [சரிபார்க்கப்படாத OCR]" else " [Unverified OCR]"
            }
            "${idx + 1}. ${h.document.sourceCitation}$statusTag\n${h.snippet}"
        }.joinToString("\n\n")

        return ChatMessage(
            id = "ret-${System.nanoTime()}",
            isUser = false,
            text = header + body,
            citations = hits.map { it.document.sourceCitation },
            engineLabel = "offline_bm25_retrieval"
        )
    }

    /**
     * Splits an imported plain-text study note into overlapping retrieval chunks.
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
 * Curated offline exam guidance ("How to Crack TNUSRB SI") & local exam info cards.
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
