package com.kathirmunai.data.repo

import com.kathirmunai.data.db.BookmarkEntity
import com.kathirmunai.data.db.KathirmunaiDatabase
import com.kathirmunai.data.db.MockAnswerEntity
import com.kathirmunai.data.db.MockAttemptEntity
import com.kathirmunai.data.db.QuestionEntity
import com.kathirmunai.data.db.SyllabusTopicEntity

data class QuestionBankStats(
    val importedPacks: Int = 0,
    val totalQuestions: Int = 0,
    val verifiedCount: Int = 0,
    val needsReviewCount: Int = 0,
    val attemptCount: Int = 0,
    val years: List<Int> = emptyList(),
    val subjects: List<String> = emptyList()
)

class KathirmunaiRepository(
    private val database: KathirmunaiDatabase
) {
    suspend fun getStats(): QuestionBankStats = QuestionBankStats(
        importedPacks = database.importedPackDao().countPacks(),
        totalQuestions = database.questionDao().countAll(),
        verifiedCount = database.questionDao().countVerified(),
        needsReviewCount = database.questionDao().countNeedsReview(),
        attemptCount = database.attemptDao().getAttempts().size,
        years = database.questionDao().getVerifiedYears(),
        subjects = database.questionDao().getVerifiedSubjects()
    )

    suspend fun getVerifiedQuestions(
        year: Int? = null,
        paper: String? = null,
        subject: String? = null
    ): List<QuestionEntity> = database.questionDao().queryVerified(
        year = year,
        paper = paper,
        subject = subject
    )

    suspend fun getPracticeQuestions(
        includeNeedsReview: Boolean = false,
        year: Int? = null,
        paper: String? = null,
        subject: String? = null
    ): List<QuestionEntity> = database.questionDao().queryPracticeQuestions(
        includeNeedsReview = includeNeedsReview,
        year = year,
        paper = paper,
        subject = subject
    )

    suspend fun searchQuestions(query: String, includeNeedsReview: Boolean = true): List<QuestionEntity> =
        if (query.isBlank()) emptyList()
        else database.questionDao().searchQuestions(query = query.trim(), includeNeedsReview = includeNeedsReview)

    suspend fun getAllQuestionsForRag(): List<QuestionEntity> = database.questionDao().getAllQuestionsForRag()

    suspend fun upsertSyllabusTopics(topics: List<SyllabusTopicEntity>) =
        database.syllabusDao().upsertAll(topics)

    suspend fun countImportedPacks(): Int = database.importedPackDao().countPacks()

    suspend fun toggleBookmark(questionId: String, currentlyBookmarked: Boolean) {
        if (currentlyBookmarked) {
            database.bookmarkDao().removeBookmark(questionId)
        } else {
            database.bookmarkDao().addBookmark(BookmarkEntity(questionId, System.currentTimeMillis()))
        }
    }

    suspend fun getBookmarkedIds(): Set<String> = database.bookmarkDao().getBookmarkedIds().toSet()

    suspend fun saveAttempt(attempt: MockAttemptEntity, answers: List<MockAnswerEntity>): Long =
        database.attemptDao().saveAttemptWithAnswers(attempt, answers)

    suspend fun getAttempts(): List<MockAttemptEntity> = database.attemptDao().getAttempts()

    suspend fun getAllAnswers(): List<MockAnswerEntity> = database.attemptDao().getAllAnswers()

    suspend fun getSyllabus(): List<SyllabusTopicEntity> = database.syllabusDao().getTopics()

    suspend fun setSyllabusCompleted(topicId: String, completed: Boolean) =
        database.syllabusDao().setCompleted(topicId, completed)
}
