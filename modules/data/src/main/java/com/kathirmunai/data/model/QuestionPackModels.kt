package com.kathirmunai.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Exact canonical JSON schema shared between the Android pack importer (:data)
 * and the Python PYQ ingestion pipeline (tools/pyq-ingest/).
 */
@Serializable
data class LocalizedText(
    val ta: String,
    val en: String? = null
)

@Serializable
data class QuestionOptions(
    @SerialName("A") val optionA: LocalizedText,
    @SerialName("B") val optionB: LocalizedText,
    @SerialName("C") val optionC: LocalizedText,
    @SerialName("D") val optionD: LocalizedText
) {
    fun asMap(): Map<String, LocalizedText> = linkedMapOf(
        "A" to optionA,
        "B" to optionB,
        "C" to optionC,
        "D" to optionD
    )
}

@Serializable
data class QuestionRecord(
    val id: String,
    val exam: String,
    val year: Int,
    val paper: String,
    val subject: String,
    val topic: String,
    @SerialName("booklet_series") val bookletSeries: String,
    @SerialName("question_no") val questionNo: Int,
    @SerialName("question_ta") val questionTa: String,
    @SerialName("question_en") val questionEn: String? = null,
    val options: QuestionOptions,
    @SerialName("correct_option") val correctOption: String,
    val explanation: LocalizedText? = null,
    @SerialName("explanation_source") val explanationSource: String? = null,
    @SerialName("source_url") val sourceUrl: String,
    @SerialName("source_pdf_sha256") val sourcePdfSha256: String,
    @SerialName("review_status") val reviewStatus: String
)

@Serializable
data class QuestionPackManifest(
    @SerialName("pack_id") val packId: String,
    val exam: String,
    val version: String,
    @SerialName("generated_at") val generatedAt: String,
    @SerialName("pack_file") val packFile: String,
    @SerialName("pack_sha256") val packSha256: String,
    @SerialName("total_questions") val totalQuestions: Int,
    @SerialName("verified_count") val verifiedCount: Int,
    @SerialName("needs_review_count") val needsReviewCount: Int,
    @SerialName("counts_by_year") val countsByYear: Map<String, Int> = emptyMap(),
    @SerialName("counts_by_paper") val countsByPaper: Map<String, Int> = emptyMap(),
    @SerialName("counts_by_subject") val countsBySubject: Map<String, Int> = emptyMap()
)

object QuestionSchemaConstants {
    const val EXAM_TNUSRB_SI = "TNUSRB-SI"
    const val REVIEW_VERIFIED = "verified"
    const val REVIEW_NEEDS_REVIEW = "needs_review"

    val VALID_OPTIONS = setOf("A", "B", "C", "D")
    val VALID_REVIEW_STATUS = setOf(REVIEW_VERIFIED, REVIEW_NEEDS_REVIEW)
    val VALID_EXPLANATION_SOURCES = setOf("official", "ai_generated_unverified")
}
