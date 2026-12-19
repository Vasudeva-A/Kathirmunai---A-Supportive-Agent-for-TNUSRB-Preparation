package com.kathirmunai.exam

import com.kathirmunai.data.db.MockAnswerEntity
import com.kathirmunai.data.db.QuestionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExamEnginesTest {

    private fun q(id: String, subject: String, correct: String, status: String = "verified") = QuestionEntity(
        id = id,
        exam = "TNUSRB-SI",
        year = 2023,
        paper = "General Studies",
        subject = subject,
        topic = "Topic-$subject",
        bookletSeries = "A",
        questionNo = 1,
        questionTa = "வினா $id",
        questionEn = "Q $id",
        optionATa = "அ", optionAEn = "A",
        optionBTa = "ஆ", optionBEn = "B",
        optionCTa = "இ", optionCEn = "C",
        optionDTa = "ஈ", optionDEn = "D",
        correctOption = correct,
        explanationTa = null,
        explanationEn = null,
        explanationSource = null,
        sourceUrl = "https://www.tnusrb.tn.gov.in/test.pdf",
        sourcePdfSha256 = "a".repeat(64),
        reviewStatus = status,
        packId = "test-pack"
    )

    @Test
    fun createSession_excludesNeedsReviewQuestions() {
        val pool = listOf(
            q("1", "Polity", "A", "verified"),
            q("2", "History", "B", "needs_review"),
            q("3", "Science", "C", "verified")
        )
        val session = MockTestEngine.createSession(pool, MockTestConfig("Mini", 10, 60))
        assertEquals(2, session.questions.size)
        assertTrue(session.questions.none { it.id == "2" })
    }

    @Test
    fun tick_respectsPauseAndAutoSubmitsAtZero() {
        val pool = listOf(q("1", "Polity", "A"))
        val start = MockTestEngine.createSession(pool, MockTestConfig("Mini", 1, 5))
        val paused = MockTestEngine.setPaused(start, true)
        assertEquals(5L, MockTestEngine.tick(paused, 3).remainingSeconds)

        val resumed = MockTestEngine.setPaused(paused, false)
        val after3 = MockTestEngine.tick(resumed, 3)
        assertFalse(after3.isSubmitted)
        assertEquals(2L, after3.remainingSeconds)

        val done = MockTestEngine.tick(after3, 5)
        assertTrue(done.isSubmitted)
        assertEquals(0L, done.remainingSeconds)
    }

    @Test
    fun evaluate_computesExactScoreAndSubjectBreakdown() {
        val pool = listOf(
            q("1", "Polity", "A"),
            q("2", "Polity", "B"),
            q("3", "History", "C")
        )
        var session = MockTestEngine.createSession(pool, MockTestConfig("Mini", 3, 60))
        session = MockTestEngine.selectOption(session, "1", "A") // correct
        session = MockTestEngine.selectOption(session, "2", "D") // wrong
        // 3 skipped
        session = MockTestEngine.toggleMarkForReview(session, "2")
        assertTrue(session.answers["2"]?.markedForReview == true)

        val eval = MockTestEngine.evaluate(session, marksPerCorrect = 0.5, negativeMarksPerWrong = 0.0)
        assertEquals(3, eval.totalQuestions)
        assertEquals(1, eval.correctCount)
        assertEquals(1, eval.wrongCount)
        assertEquals(1, eval.skippedCount)
        assertEquals(0.5, eval.score, 0.0001)
        assertEquals(1.5, eval.maxScore, 0.0001)
        assertEquals(2, eval.bySubject.size)
        // History (0%) sorted before Polity (50%)
        assertEquals("History", eval.bySubject.first().subject)
    }

    @Test
    fun weakAreaAnalyzer_andDailyStudyPlanner_allocateAllMinutes() {
        val answers = listOf(
            MockAnswerEntity(attemptId = 1, questionId = "1", subject = "Maths", topic = "Ratio", selectedOption = "A", isCorrect = false, markedForReview = false),
            MockAnswerEntity(attemptId = 1, questionId = "2", subject = "Maths", topic = "Ratio", selectedOption = "B", isCorrect = false, markedForReview = false),
            MockAnswerEntity(attemptId = 1, questionId = "3", subject = "Polity", topic = "Rights", selectedOption = "C", isCorrect = true, markedForReview = false)
        )
        val weak = WeakAreaAnalyzer.rankWeakAreas(answers)
        assertEquals("Maths", weak.first().subject)
        assertEquals(0.0, weak.first().accuracyPercent, 0.01)

        val plan = DailyStudyPlanner.buildPlan(
            dailyMinutes = 60,
            weakAreas = weak,
            uncompletedSyllabusTopics = listOf("History" to "Sangam Age")
        )
        assertEquals(60, plan.sumOf { it.allocatedMinutes })
        assertEquals("weak_area", plan.first().reason)
    }

    @Test
    fun fullLifecycle_startAnswerMarkPauseResumeTimerEndEvaluateHistory() {
        val pool = listOf(
            q("1", "Tamil", "A", "needs_review"),
            q("2", "Tamil", "B", "needs_review"),
            q("3", "History", "C", "needs_review")
        )
        // 1. Requested 10, only 3 available -> shortened cleanly with includeNeedsReview = true
        var session = MockTestEngine.createSession(
            pool = pool,
            config = MockTestConfig("10-Q Drill", 10, 120),
            includeNeedsReview = true
        )
        assertEquals(3, session.questions.size)
        assertEquals(10, session.requestedCount)
        assertTrue(session.isShortened)
        assertTrue(session.includesNeedsReview)
        assertFalse(session.isEmpty)

        // 2. Answer Q1 correctly, navigate to Q2 and mark for review with wrong answer, leave Q3 skipped
        session = MockTestEngine.selectOption(session, "1", "A")
        session = MockTestEngine.goToIndex(session, 1)
        assertEquals(1, session.currentIndex)
        session = MockTestEngine.selectOption(session, "2", "D")
        session = MockTestEngine.toggleMarkForReview(session, "2")
        assertTrue(session.answers["2"]?.markedForReview == true)

        // Bounds check on navigation
        session = MockTestEngine.goToIndex(session, 99)
        assertEquals(2, session.currentIndex)

        // 3. Pause -> ticks do not decrement -> Resume -> timer hits 0 -> auto-submit
        session = MockTestEngine.setPaused(session, true)
        session = MockTestEngine.tick(session, 60)
        assertEquals(120L, session.remainingSeconds)
        assertFalse(session.isSubmitted)

        session = MockTestEngine.setPaused(session, false)
        session = MockTestEngine.tick(session, 50)
        assertEquals(70L, session.remainingSeconds)
        assertFalse(session.isSubmitted)

        session = MockTestEngine.tick(session, 70)
        assertEquals(0L, session.remainingSeconds)
        assertTrue(session.isSubmitted)

        // Answers locked after submission
        val afterSubmit = MockTestEngine.selectOption(session, "3", "C")
        assertEquals(null, afterSubmit.answers["3"]?.selectedOption)

        // 4. Evaluate + build history attempt & answers
        val (attempt, answers) = MockTestEngine.toAttemptAndAnswers(
            state = session,
            totalDurationSeconds = 120L,
            startedAtMs = 10_000L,
            submittedAtMs = 130_000L
        )
        assertEquals("mock_unverified", attempt.mode)
        assertEquals(3, attempt.totalQuestions)
        assertEquals(1, attempt.correctCount)
        assertEquals(1, attempt.wrongCount)
        assertEquals(1, attempt.skippedCount)
        assertEquals(120L, attempt.durationSeconds)
        assertEquals(3, answers.size)
        assertTrue(answers.first { it.questionId == "1" }.isCorrect)
        assertTrue(answers.first { it.questionId == "2" }.markedForReview)
    }

    @Test
    fun createSession_withEmptyEligiblePool_returnsEmptyStateWithoutCrashing() {
        val pool = listOf(q("1", "Tamil", "A", "needs_review"))
        val session = MockTestEngine.createSession(
            pool = pool,
            config = MockTestConfig("Verified Drill", 10, 600),
            includeNeedsReview = false
        )
        assertTrue(session.isEmpty)
        assertTrue(session.isShortened)
        val eval = MockTestEngine.evaluate(session)
        assertEquals(0, eval.totalQuestions)
        assertEquals(0.0, eval.accuracyPercent, 0.0001)
    }
}
