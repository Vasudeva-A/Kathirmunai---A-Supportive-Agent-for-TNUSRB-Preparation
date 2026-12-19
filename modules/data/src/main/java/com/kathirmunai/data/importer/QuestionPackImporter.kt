package com.kathirmunai.data.importer

import com.kathirmunai.data.db.ImportedPackEntity
import com.kathirmunai.data.db.KathirmunaiDatabase
import com.kathirmunai.data.db.QuestionEntity
import com.kathirmunai.data.model.QuestionPackManifest
import com.kathirmunai.data.model.QuestionRecord
import com.kathirmunai.data.model.QuestionSchemaConstants
import com.kathirmunai.security.HashVerifier
import kotlinx.serialization.json.Json

/**
 * Result of validating and importing a question pack.
 */
data class PackValidationResult(
    val validRecords: List<QuestionRecord>,
    val verifiedCount: Int,
    val needsReviewCount: Int,
    val duplicateIds: List<String>,
    val invalidReasons: Map<String, List<String>>
) {
    val isClean: Boolean get() = duplicateIds.isEmpty() && invalidReasons.isEmpty()
}

data class ImportReport(
    val packId: String,
    val version: String,
    val packSha256: String,
    val totalInPack: Int,
    val importedCount: Int,
    val verifiedCount: Int,
    val needsReviewCount: Int,
    val duplicateIds: List<String>,
    val invalidIds: Set<String>,
    val upgradedFromVersion: String? = null,
    val skippedAlreadyCurrent: Boolean = false
)

sealed class PackImportException(message: String) : Exception(message) {
    class ChecksumMismatch(expected: String, actual: String) :
        PackImportException("Pack SHA-256 mismatch! Expected=$expected, actual=$actual. Import aborted.")

    class ManifestParseError(cause: String) :
        PackImportException("Invalid pack manifest: $cause")

    class PackParseError(cause: String) :
        PackImportException("Invalid pack JSON: $cause")
}

/**
 * Validates and imports canonical TNUSRB-SI question packs strictly verbatim.
 * Never rewrites, fixes, or fabricates question text or answers.
 */
object QuestionPackImporter {

    private val json = Json {
        ignoreUnknownKeys = false
        isLenient = false
        explicitNulls = false
    }

    fun parseManifest(manifestJson: String): QuestionPackManifest = try {
        json.decodeFromString(QuestionPackManifest.serializer(), manifestJson)
    } catch (e: Exception) {
        throw PackImportException.ManifestParseError(e.message ?: "unknown")
    }

    fun verifyAndParsePack(
        manifest: QuestionPackManifest,
        packBytes: ByteArray
    ): List<QuestionRecord> {
        val actualSha = HashVerifier.sha256Hex(packBytes)
        if (!HashVerifier.constantTimeHexEquals(actualSha, manifest.packSha256)) {
            throw PackImportException.ChecksumMismatch(manifest.packSha256, actualSha)
        }
        return try {
            val content = packBytes.toString(Charsets.UTF_8)
            json.decodeFromString<List<QuestionRecord>>(content)
        } catch (e: Exception) {
            throw PackImportException.PackParseError(e.message ?: "unknown")
        }
    }

    fun validateRecords(records: List<QuestionRecord>): PackValidationResult {
        val seenIds = mutableSetOf<String>()
        val duplicateIds = mutableListOf<String>()
        val invalidReasons = linkedMapOf<String, List<String>>()
        val valid = mutableListOf<QuestionRecord>()
        var verifiedCount = 0
        var needsReviewCount = 0

        for (r in records) {
            val reasons = mutableListOf<String>()

            if (r.id.isBlank()) reasons += "blank_id"
            if (r.exam != QuestionSchemaConstants.EXAM_TNUSRB_SI) reasons += "unexpected_exam:${r.exam}"
            if (r.year !in 2000..2100) reasons += "invalid_year:${r.year}"
            if (r.paper.isBlank()) reasons += "blank_paper"
            if (r.subject.isBlank()) reasons += "blank_subject"
            if (r.bookletSeries.isBlank()) reasons += "blank_booklet_series"
            if (r.questionNo <= 0) reasons += "invalid_question_no:${r.questionNo}"
            if (r.questionTa.isBlank()) reasons += "blank_question_ta"
            if (r.options.optionA.ta.isBlank()) reasons += "blank_option_A_ta"
            if (r.options.optionB.ta.isBlank()) reasons += "blank_option_B_ta"
            if (r.options.optionC.ta.isBlank()) reasons += "blank_option_C_ta"
            if (r.options.optionD.ta.isBlank()) reasons += "blank_option_D_ta"
            if (r.correctOption !in QuestionSchemaConstants.VALID_OPTIONS) reasons += "invalid_correct_option:${r.correctOption}"
            if (r.reviewStatus !in QuestionSchemaConstants.VALID_REVIEW_STATUS) reasons += "invalid_review_status:${r.reviewStatus}"
            if (r.explanationSource != null && r.explanationSource !in QuestionSchemaConstants.VALID_EXPLANATION_SOURCES) {
                reasons += "invalid_explanation_source:${r.explanationSource}"
            }
            if (r.sourceUrl.isBlank()) reasons += "blank_source_url"
            if (r.sourcePdfSha256.trim().length != 64) reasons += "invalid_source_pdf_sha256"

            if (r.id.isNotBlank() && !seenIds.add(r.id)) {
                duplicateIds += r.id
                continue
            }

            if (reasons.isNotEmpty()) {
                invalidReasons[r.id.ifBlank { "<blank-id>" }] = reasons
            } else {
                valid += r
                if (r.reviewStatus == QuestionSchemaConstants.REVIEW_VERIFIED) {
                    verifiedCount++
                } else {
                    needsReviewCount++
                }
            }
        }

        return PackValidationResult(
            validRecords = valid,
            verifiedCount = verifiedCount,
            needsReviewCount = needsReviewCount,
            duplicateIds = duplicateIds,
            invalidReasons = invalidReasons
        )
    }

    /**
     * Compares numeric dot-separated version strings (e.g. "1.0.0" vs "1.1.0" vs "1.0.10").
     * Returns > 0 if [a] > [b], < 0 if [a] < [b], 0 if equal.
     */
    fun compareVersions(a: String, b: String): Int {
        val pa = a.trim().substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val pb = b.trim().substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val len = maxOf(pa.size, pb.size)
        for (i in 0 until len) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    fun shouldImportOrUpgrade(existingVersion: String?, incomingVersion: String): Boolean =
        existingVersion == null || compareVersions(incomingVersion, existingVersion) > 0

    /**
     * Pure-Kotlin helper used by both unit tests and database upgrade verification.
     * Merges upgraded question records by ID (updating status/text/options) without touching
     * any caller-owned attempts, bookmarks, or syllabus progress collections.
     */
    fun mergeQuestionsPreservingIds(
        existing: List<QuestionEntity>,
        incoming: List<QuestionEntity>
    ): List<QuestionEntity> {
        val byId = LinkedHashMap<String, QuestionEntity>(existing.size + incoming.size)
        for (q in existing) byId[q.id] = q
        for (q in incoming) byId[q.id] = q
        return byId.values.toList()
    }

    suspend fun importIntoDatabase(
        database: KathirmunaiDatabase,
        manifestJson: String,
        packBytes: ByteArray,
        force: Boolean = false,
        nowEpochMs: Long = System.currentTimeMillis()
    ): ImportReport {
        val manifest = parseManifest(manifestJson)
        val existingPack = database.importedPackDao().getPackById(manifest.packId)
        if (!force && !shouldImportOrUpgrade(existingPack?.version, manifest.version)) {
            return ImportReport(
                packId = manifest.packId,
                version = manifest.version,
                packSha256 = manifest.packSha256.lowercase(),
                totalInPack = manifest.totalQuestions,
                importedCount = 0,
                verifiedCount = existingPack?.verifiedCount ?: 0,
                needsReviewCount = existingPack?.needsReviewCount ?: 0,
                duplicateIds = emptyList(),
                invalidIds = emptySet(),
                upgradedFromVersion = null,
                skippedAlreadyCurrent = true
            )
        }

        val records = verifyAndParsePack(manifest, packBytes)
        val validation = validateRecords(records)

        val entities = validation.validRecords.map { it.toEntity(manifest.packId) }
        if (entities.isNotEmpty()) {
            // OnConflictStrategy.REPLACE updates matching question rows by ID ONLY.
            // User tables (mock_attempts, mock_answers, bookmarks, syllabus_topics) are untouched.
            database.questionDao().upsertAll(entities)
        }
        database.importedPackDao().upsertPack(
            ImportedPackEntity(
                packId = manifest.packId,
                exam = manifest.exam,
                version = manifest.version,
                packSha256 = manifest.packSha256.lowercase(),
                totalQuestions = entities.size,
                verifiedCount = validation.verifiedCount,
                needsReviewCount = validation.needsReviewCount,
                importedAtMs = nowEpochMs
            )
        )

        return ImportReport(
            packId = manifest.packId,
            version = manifest.version,
            packSha256 = manifest.packSha256.lowercase(),
            totalInPack = records.size,
            importedCount = entities.size,
            verifiedCount = validation.verifiedCount,
            needsReviewCount = validation.needsReviewCount,
            duplicateIds = validation.duplicateIds,
            invalidIds = validation.invalidReasons.keys,
            upgradedFromVersion = existingPack?.version,
            skippedAlreadyCurrent = false
        )
    }

    /**
     * Converts validated records to Room entities for a pack (public for JVM upgrade tests).
     */
    fun toEntities(records: List<QuestionRecord>, packId: String): List<QuestionEntity> =
        records.map { it.toEntity(packId) }

    private fun QuestionRecord.toEntity(packId: String): QuestionEntity = QuestionEntity(
        id = id,
        exam = exam,
        year = year,
        paper = paper,
        subject = subject,
        topic = topic,
        bookletSeries = bookletSeries,
        questionNo = questionNo,
        questionTa = questionTa,
        questionEn = questionEn,
        optionATa = options.optionA.ta,
        optionAEn = options.optionA.en,
        optionBTa = options.optionB.ta,
        optionBEn = options.optionB.en,
        optionCTa = options.optionC.ta,
        optionCEn = options.optionC.en,
        optionDTa = options.optionD.ta,
        optionDEn = options.optionD.en,
        correctOption = correctOption,
        explanationTa = explanation?.ta,
        explanationEn = explanation?.en,
        explanationSource = explanationSource,
        sourceUrl = sourceUrl,
        sourcePdfSha256 = sourcePdfSha256.lowercase(),
        reviewStatus = reviewStatus,
        packId = packId
    )
}
