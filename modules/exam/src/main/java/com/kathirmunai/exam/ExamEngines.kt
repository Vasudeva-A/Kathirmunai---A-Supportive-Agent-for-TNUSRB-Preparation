package com.kathirmunai.exam

import com.kathirmunai.data.db.QuestionEntity
import com.kathirmunai.data.model.QuestionSchemaConstants

/**
 * Pure Kotlin models and engines for practice, timed mock tests, analytics, and daily study planning.
 * Strictly enforces that ONLY review_status == "verified" questions enter exams.
 */
data class MockTestConfig(
    val title: String,
    val questionCount: Int,
    val durationSeconds: Long,
    val marksPerCorrect: Double = 0.5,
    val negativeMarksPerWrong: Double = 0.0
)

data class AnswerState(
    val selectedOption: String? = null,
    val markedForReview: Boolean = false
)

data class MockSessionState(
    val questions: List<QuestionEntity>,
    val answers: Map<String, AnswerState> = emptyMap(),
    val currentIndex: Int = 0,
    val remainingSeconds: Long,
    val isPaused: Boolean = false,
    val isSubmitted: Boolean = false,
    val requestedCount: Int = questions.size,
    val includesNeedsReview: Boolean = false
) {
    val isShortened: Boolean get() = questions.size < requestedCount
    val isEmpty: Boolean get() = questions.isEmpty()
}

data class SubjectBreakdown(
    val subject: String,
    val total: Int,
    val correct: Int,
    val wrong: Int,
    val skipped: Int
) {
    val accuracyPercent: Double
        get() = if (total == 0) 0.0 else (correct.toDouble() / total.toDouble()) * 100.0
}

data class EvaluationSummary(
    val totalQuestions: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val skippedCount: Int,
    val score: Double,
    val maxScore: Double,
    val accuracyPercent: Double,
    val bySubject: List<SubjectBreakdown>
)

data class WeakAreaItem(
    val subject: String,
    val topic: String,
    val attempts: Int,
    val correct: Int,
    val accuracyPercent: Double
)

data class StudyPlanItem(
    val subject: String,
    val topic: String,
    val allocatedMinutes: Int,
    val reason: String // "weak_area" | "unstarted_syllabus" | "revision"
)

object MockTestEngine {

    /**
     * Builds a mock test session using [min(requested, available)] questions.
     * Enforces verified-only unless [includeNeedsReview] is explicitly enabled by the caller.
     */
    fun createSession(
        pool: List<QuestionEntity>,
        config: MockTestConfig,
        includeNeedsReview: Boolean = false
    ): MockSessionState {
        val eligible = if (includeNeedsReview) pool
        else pool.filter { it.reviewStatus == QuestionSchemaConstants.REVIEW_VERIFIED }
        val requested = config.questionCount.coerceAtLeast(0)
        val selected = eligible.take(requested)
        return MockSessionState(
            questions = selected,
            answers = emptyMap(),
            currentIndex = 0,
            remainingSeconds = config.durationSeconds.coerceAtLeast(0L),
            isPaused = false,
            isSubmitted = false,
            requestedCount = requested,
            includesNeedsReview = includeNeedsReview
        )
    }

    fun goToIndex(state: MockSessionState, index: Int): MockSessionState {
        if (state.questions.isEmpty()) return state
        return state.copy(currentIndex = index.coerceIn(0, state.questions.lastIndex))
    }

    fun toAttemptAndAnswers(
        state: MockSessionState,
        totalDurationSeconds: Long,
        startedAtMs: Long,
        submittedAtMs: Long
    ): Pair<com.kathirmunai.data.db.MockAttemptEntity, List<com.kathirmunai.data.db.MockAnswerEntity>> {
        val eval = evaluate(state, marksPerCorrect = 1.0, negativeMarksPerWrong = 0.0)
        val attempt = com.kathirmunai.data.db.MockAttemptEntity(
            exam = QuestionSchemaConstants.EXAM_TNUSRB_SI,
            mode = if (state.includesNeedsReview) "mock_unverified" else "mock",
            totalQuestions = eval.totalQuestions,
            correctCount = eval.correctCount,
            wrongCount = eval.wrongCount,
            skippedCount = eval.skippedCount,
            durationSeconds = (totalDurationSeconds - state.remainingSeconds).coerceAtLeast(1L),
            startedAtMs = startedAtMs,
            submittedAtMs = submittedAtMs
        )
        val answers = state.questions.map { q ->
            val ans = state.answers[q.id]
            com.kathirmunai.data.db.MockAnswerEntity(
                attemptId = 0,
                questionId = q.id,
                subject = q.subject,
                topic = q.topic,
                selectedOption = ans?.selectedOption,
                isCorrect = ans?.selectedOption == q.correctOption,
                markedForReview = ans?.markedForReview == true
            )
        }
        return attempt to answers
    }

    fun selectOption(state: MockSessionState, questionId: String, option: String): MockSessionState {
        if (state.isSubmitted) return state
        val prev = state.answers[questionId] ?: AnswerState()
        val updated = state.answers.toMutableMap().apply {
            put(questionId, prev.copy(selectedOption = option))
        }
        return state.copy(answers = updated)
    }

    fun toggleMarkForReview(state: MockSessionState, questionId: String): MockSessionState {
        if (state.isSubmitted) return state
        val prev = state.answers[questionId] ?: AnswerState()
        val updated = state.answers.toMutableMap().apply {
            put(questionId, prev.copy(markedForReview = !prev.markedForReview))
        }
        return state.copy(answers = updated)
    }

    fun tick(state: MockSessionState, elapsedSeconds: Long = 1L): MockSessionState {
        if (state.isSubmitted || state.isPaused) return state
        val next = (state.remainingSeconds - elapsedSeconds.coerceAtLeast(0L)).coerceAtLeast(0L)
        return state.copy(
            remainingSeconds = next,
            isSubmitted = next == 0L
        )
    }

    fun setPaused(state: MockSessionState, paused: Boolean): MockSessionState =
        if (state.isSubmitted) state else state.copy(isPaused = paused)

    fun submit(state: MockSessionState): MockSessionState =
        state.copy(isSubmitted = true, isPaused = false)

    fun evaluate(
        state: MockSessionState,
        marksPerCorrect: Double = 0.5,
        negativeMarksPerWrong: Double = 0.0
    ): EvaluationSummary {
        var correct = 0
        var wrong = 0
        var skipped = 0
        val subjectStats = linkedMapOf<String, IntArray>() // [total, correct, wrong, skipped]

        for (q in state.questions) {
            val selected = state.answers[q.id]?.selectedOption
            val bucket = subjectStats.getOrPut(q.subject) { IntArray(4) }
            bucket[0]++
            when {
                selected == null -> {
                    skipped++
                    bucket[3]++
                }
                selected == q.correctOption -> {
                    correct++
                    bucket[1]++
                }
                else -> {
                    wrong++
                    bucket[2]++
                }
            }
        }

        val total = state.questions.size
        val score = (correct * marksPerCorrect - wrong * negativeMarksPerWrong).coerceAtLeast(0.0)
        val maxScore = total * marksPerCorrect
        val accuracy = if (total == 0) 0.0 else (correct.toDouble() / total.toDouble()) * 100.0

        val bySubject = subjectStats.entries.map { (subject, arr) ->
            SubjectBreakdown(
                subject = subject,
                total = arr[0],
                correct = arr[1],
                wrong = arr[2],
                skipped = arr[3]
            )
        }.sortedBy { it.accuracyPercent }

        return EvaluationSummary(
            totalQuestions = total,
            correctCount = correct,
            wrongCount = wrong,
            skippedCount = skipped,
            score = score,
            maxScore = maxScore,
            accuracyPercent = accuracy,
            bySubject = bySubject
        )
    }
}

object WeakAreaAnalyzer {
    fun rankWeakAreas(answers: List<com.kathirmunai.data.db.MockAnswerEntity>): List<WeakAreaItem> {
        if (answers.isEmpty()) return emptyList()
        return answers
            .groupBy { it.subject to it.topic }
            .map { (key, list) ->
                val correct = list.count { it.isCorrect }
                WeakAreaItem(
                    subject = key.first,
                    topic = key.second,
                    attempts = list.size,
                    correct = correct,
                    accuracyPercent = (correct.toDouble() / list.size.toDouble()) * 100.0
                )
            }
            .sortedWith(compareBy<WeakAreaItem> { it.accuracyPercent }.thenByDescending { it.attempts })
    }
}

object DailyStudyPlanner {
    fun buildPlan(
        dailyMinutes: Int,
        weakAreas: List<WeakAreaItem>,
        uncompletedSyllabusTopics: List<Pair<String, String>> // (subject, topic)
    ): List<StudyPlanItem> {
        if (dailyMinutes <= 0) return emptyList()
        val plan = mutableListOf<StudyPlanItem>()
        var remaining = dailyMinutes

        // 1. Prioritize up to 2 weak areas (up to 50% of time)
        val topWeak = weakAreas.filter { it.accuracyPercent < 70.0 }.take(2)
        if (topWeak.isNotEmpty()) {
            val weakBudget = (dailyMinutes * 0.5).toInt()
            val perItem = (weakBudget / topWeak.size).coerceAtLeast(15)
            for (w in topWeak) {
                val alloc = minOf(perItem, remaining)
                if (alloc > 0) {
                    plan += StudyPlanItem(w.subject, w.topic, alloc, "weak_area")
                    remaining -= alloc
                }
            }
        }

        // 2. Cover uncompleted syllabus topics with remaining time
        val newTopics = uncompletedSyllabusTopics.take(2)
        if (newTopics.isNotEmpty() && remaining > 0) {
            val perTopic = (remaining / newTopics.size).coerceAtLeast(10)
            for ((subject, topic) in newTopics) {
                val alloc = minOf(perTopic, remaining)
                if (alloc > 0) {
                    plan += StudyPlanItem(subject, topic, alloc, "unstarted_syllabus")
                    remaining -= alloc
                }
            }
        }

        // 3. Any leftover time goes to revision
        if (remaining > 0) {
            plan += StudyPlanItem("Revision", "Mixed PYQ Review", remaining, "revision")
        }

        return plan
    }
}
