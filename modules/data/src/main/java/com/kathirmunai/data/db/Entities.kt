package com.kathirmunai.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "questions",
    indices = [
        Index(value = ["exam", "review_status"]),
        Index(value = ["year", "paper"]),
        Index(value = ["subject", "topic"]),
        Index(value = ["pack_id"])
    ]
)
data class QuestionEntity(
    @PrimaryKey val id: String,
    val exam: String,
    val year: Int,
    val paper: String,
    val subject: String,
    val topic: String,
    @ColumnInfo(name = "booklet_series") val bookletSeries: String,
    @ColumnInfo(name = "question_no") val questionNo: Int,
    @ColumnInfo(name = "question_ta") val questionTa: String,
    @ColumnInfo(name = "question_en") val questionEn: String?,
    @ColumnInfo(name = "option_a_ta") val optionATa: String,
    @ColumnInfo(name = "option_a_en") val optionAEn: String?,
    @ColumnInfo(name = "option_b_ta") val optionBTa: String,
    @ColumnInfo(name = "option_b_en") val optionBEn: String?,
    @ColumnInfo(name = "option_c_ta") val optionCTa: String,
    @ColumnInfo(name = "option_c_en") val optionCEn: String?,
    @ColumnInfo(name = "option_d_ta") val optionDTa: String,
    @ColumnInfo(name = "option_d_en") val optionDEn: String?,
    @ColumnInfo(name = "correct_option") val correctOption: String,
    @ColumnInfo(name = "explanation_ta") val explanationTa: String?,
    @ColumnInfo(name = "explanation_en") val explanationEn: String?,
    @ColumnInfo(name = "explanation_source") val explanationSource: String?,
    @ColumnInfo(name = "source_url") val sourceUrl: String,
    @ColumnInfo(name = "source_pdf_sha256") val sourcePdfSha256: String,
    @ColumnInfo(name = "review_status") val reviewStatus: String,
    @ColumnInfo(name = "pack_id") val packId: String
)

@Entity(tableName = "syllabus_topics")
data class SyllabusTopicEntity(
    @PrimaryKey val id: String,
    val exam: String,
    val paper: String,
    val subject: String,
    @ColumnInfo(name = "title_ta") val titleTa: String,
    @ColumnInfo(name = "title_en") val titleEn: String,
    @ColumnInfo(name = "order_index") val orderIndex: Int,
    val completed: Boolean = false
)

@Entity(tableName = "mock_attempts")
data class MockAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exam: String,
    val mode: String, // "practice" | "mock"
    @ColumnInfo(name = "total_questions") val totalQuestions: Int,
    @ColumnInfo(name = "correct_count") val correctCount: Int,
    @ColumnInfo(name = "wrong_count") val wrongCount: Int,
    @ColumnInfo(name = "skipped_count") val skippedCount: Int,
    @ColumnInfo(name = "duration_seconds") val durationSeconds: Long,
    @ColumnInfo(name = "started_at_ms") val startedAtMs: Long,
    @ColumnInfo(name = "submitted_at_ms") val submittedAtMs: Long
)

@Entity(
    tableName = "mock_answers",
    indices = [Index(value = ["attempt_id"]), Index(value = ["question_id"])]
)
data class MockAnswerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "attempt_id") val attemptId: Long,
    @ColumnInfo(name = "question_id") val questionId: String,
    val subject: String,
    val topic: String,
    @ColumnInfo(name = "selected_option") val selectedOption: String?,
    @ColumnInfo(name = "is_correct") val isCorrect: Boolean,
    @ColumnInfo(name = "marked_for_review") val markedForReview: Boolean
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey @ColumnInfo(name = "question_id") val questionId: String,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long
)

@Entity(tableName = "imported_packs")
data class ImportedPackEntity(
    @PrimaryKey @ColumnInfo(name = "pack_id") val packId: String,
    val exam: String,
    val version: String,
    @ColumnInfo(name = "pack_sha256") val packSha256: String,
    @ColumnInfo(name = "total_questions") val totalQuestions: Int,
    @ColumnInfo(name = "verified_count") val verifiedCount: Int,
    @ColumnInfo(name = "needs_review_count") val needsReviewCount: Int,
    @ColumnInfo(name = "imported_at_ms") val importedAtMs: Long
)
