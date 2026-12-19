package com.kathirmunai.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

/**
 * All practice and mock-test read queries STRICTLY enforce review_status = 'verified'.
 * Needs-review items are never exposed to learners in practice or mock sessions.
 */
@Dao
interface QuestionDao {

    @Query("SELECT * FROM questions WHERE exam = :exam AND review_status = 'verified' ORDER BY year DESC, paper ASC, question_no ASC")
    suspend fun getVerifiedQuestions(exam: String = "TNUSRB-SI"): List<QuestionEntity>

    @Query(
        """
        SELECT * FROM questions
        WHERE exam = :exam
          AND (:includeNeedsReview = 1 OR review_status = 'verified')
          AND (:year IS NULL OR year = :year)
          AND (:paper IS NULL OR paper = :paper)
          AND (:subject IS NULL OR subject = :subject)
        ORDER BY year DESC, paper ASC, question_no ASC
        """
    )
    suspend fun queryPracticeQuestions(
        exam: String = "TNUSRB-SI",
        includeNeedsReview: Boolean = false,
        year: Int? = null,
        paper: String? = null,
        subject: String? = null
    ): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE exam = :exam AND (:includeNeedsReview = 1 OR review_status = 'verified') AND (question_ta LIKE '%' || :query || '%' OR COALESCE(question_en, '') LIKE '%' || :query || '%' OR subject LIKE '%' || :query || '%' OR topic LIKE '%' || :query || '%') LIMIT :limit")
    suspend fun searchQuestions(
        query: String,
        exam: String = "TNUSRB-SI",
        includeNeedsReview: Boolean = false,
        limit: Int = 30
    ): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE exam = :exam ORDER BY year DESC, paper ASC, question_no ASC")
    suspend fun getAllQuestionsForRag(exam: String = "TNUSRB-SI"): List<QuestionEntity>

    @Query(
        """
        SELECT * FROM questions
        WHERE exam = :exam
          AND review_status = 'verified'
          AND (:year IS NULL OR year = :year)
          AND (:paper IS NULL OR paper = :paper)
          AND (:subject IS NULL OR subject = :subject)
        ORDER BY year DESC, paper ASC, question_no ASC
        """
    )
    suspend fun queryVerified(
        exam: String = "TNUSRB-SI",
        year: Int? = null,
        paper: String? = null,
        subject: String? = null
    ): List<QuestionEntity>

    @Query("SELECT DISTINCT year FROM questions WHERE exam = :exam AND review_status = 'verified' ORDER BY year DESC")
    suspend fun getVerifiedYears(exam: String = "TNUSRB-SI"): List<Int>

    @Query("SELECT DISTINCT subject FROM questions WHERE exam = :exam AND review_status = 'verified' ORDER BY subject ASC")
    suspend fun getVerifiedSubjects(exam: String = "TNUSRB-SI"): List<String>

    @Query("SELECT DISTINCT paper FROM questions WHERE exam = :exam AND review_status = 'verified' ORDER BY paper ASC")
    suspend fun getVerifiedPapers(exam: String = "TNUSRB-SI"): List<String>

    @Query("SELECT COUNT(*) FROM questions WHERE exam = :exam")
    suspend fun countAll(exam: String = "TNUSRB-SI"): Int

    @Query("SELECT COUNT(*) FROM questions WHERE exam = :exam AND review_status = 'verified'")
    suspend fun countVerified(exam: String = "TNUSRB-SI"): Int

    @Query("SELECT COUNT(*) FROM questions WHERE exam = :exam AND review_status = 'needs_review'")
    suspend fun countNeedsReview(exam: String = "TNUSRB-SI"): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(questions: List<QuestionEntity>)

    @Query("SELECT id FROM questions WHERE pack_id = :packId")
    suspend fun getIdsForPack(packId: String): List<String>
}

@Dao
interface SyllabusDao {
    @Query("SELECT * FROM syllabus_topics WHERE exam = :exam ORDER BY order_index ASC")
    suspend fun getTopics(exam: String = "TNUSRB-SI"): List<SyllabusTopicEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(topics: List<SyllabusTopicEntity>)

    @Query("UPDATE syllabus_topics SET completed = :completed WHERE id = :topicId")
    suspend fun setCompleted(topicId: String, completed: Boolean)
}

@Dao
interface AttemptDao {
    @Insert
    suspend fun insertAttempt(attempt: MockAttemptEntity): Long

    @Insert
    suspend fun insertAnswers(answers: List<MockAnswerEntity>)

    @Transaction
    suspend fun saveAttemptWithAnswers(attempt: MockAttemptEntity, answers: List<MockAnswerEntity>): Long {
        val attemptId = insertAttempt(attempt)
        insertAnswers(answers.map { it.copy(attemptId = attemptId) })
        return attemptId
    }

    @Query("SELECT * FROM mock_attempts WHERE exam = :exam ORDER BY submitted_at_ms DESC")
    suspend fun getAttempts(exam: String = "TNUSRB-SI"): List<MockAttemptEntity>

    @Query("SELECT * FROM mock_answers")
    suspend fun getAllAnswers(): List<MockAnswerEntity>
}

@Dao
interface BookmarkDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE question_id = :questionId")
    suspend fun removeBookmark(questionId: String)

    @Query("SELECT question_id FROM bookmarks")
    suspend fun getBookmarkedIds(): List<String>
}

@Dao
interface ImportedPackDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPack(pack: ImportedPackEntity)

    @Query("SELECT * FROM imported_packs WHERE pack_id = :packId LIMIT 1")
    suspend fun getPackById(packId: String): ImportedPackEntity?

    @Query("SELECT * FROM imported_packs ORDER BY imported_at_ms DESC")
    suspend fun getAllPacks(): List<ImportedPackEntity>

    @Query("SELECT COUNT(*) FROM imported_packs")
    suspend fun countPacks(): Int
}
