package com.kathirmunai.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kathirmunai.data.db.MockAnswerEntity
import com.kathirmunai.data.db.MockAttemptEntity
import com.kathirmunai.data.db.QuestionEntity
import com.kathirmunai.data.db.SyllabusTopicEntity
import com.kathirmunai.data.model.QuestionSchemaConstants
import com.kathirmunai.exam.EvaluationSummary
import com.kathirmunai.exam.MockSessionState
import com.kathirmunai.exam.MockTestConfig
import com.kathirmunai.exam.MockTestEngine
import com.kathirmunai.ui.R
import com.kathirmunai.ui.components.GlassCard
import com.kathirmunai.ui.components.GlassCircularRing
import com.kathirmunai.ui.components.KathirmunaiIcons
import com.kathirmunai.ui.theme.BrandColors
import com.kathirmunai.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay

@Composable
internal fun StudyScreenContent(
    isTamil: Boolean,
    initialTab: Int,
    allQuestions: List<QuestionEntity>,
    bookmarkedIds: Set<String>,
    syllabus: List<SyllabusTopicEntity>,
    voiceEnabled: Boolean,
    onToggleBookmark: (String, Boolean) -> Unit,
    onSpeakText: (String) -> Unit,
    onMakePoster: (title: String, points: String) -> Unit,
    onSaveMockAttempt: (MockAttemptEntity, List<MockAnswerEntity>) -> Unit,
    onToggleSyllabusTopic: (String, Boolean) -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val tabs = listOf(
        stringResource(R.string.tab_practice),
        stringResource(R.string.tab_mock),
        stringResource(R.string.tab_syllabus)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        // Segmented Frosted Pills
        Surface(
            shape = CircleShape,
            color = Color(0x30FFFFFF),
            border = BorderStroke(1.dp, Color(0x44FFFFFF)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                tabs.forEachIndexed { idx, title ->
                    val active = idx == selectedTab
                    Surface(
                        shape = CircleShape,
                        color = if (active) BrandColors.PureWhite else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .clickable { selectedTab = idx }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) BrandColors.DeepPine else BrandColors.PureWhite,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "study_tab_switch"
        ) { tab ->
            when (tab) {
                0 -> PracticeTab(
                    isTamil = isTamil,
                    allQuestions = allQuestions,
                    bookmarkedIds = bookmarkedIds,
                    voiceEnabled = voiceEnabled,
                    onToggleBookmark = onToggleBookmark,
                    onSpeakText = onSpeakText,
                    onMakePoster = onMakePoster
                )
                1 -> MockTestTab(
                    isTamil = isTamil,
                    allQuestions = allQuestions,
                    onSaveMockAttempt = onSaveMockAttempt,
                    onBackToStudy = { selectedTab = 0 }
                )
                else -> SyllabusTab(
                    isTamil = isTamil,
                    syllabus = syllabus,
                    onToggleTopic = onToggleSyllabusTopic
                )
            }
        }
    }
}

@Composable
private fun PracticeTab(
    isTamil: Boolean,
    allQuestions: List<QuestionEntity>,
    bookmarkedIds: Set<String>,
    voiceEnabled: Boolean,
    onToggleBookmark: (String, Boolean) -> Unit,
    onSpeakText: (String) -> Unit,
    onMakePoster: (String, String) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val cardText = if (isDark) BrandColors.OffWhite else BrandColors.DeepPine
    val subText = if (isDark) BrandColors.SlateLight else BrandColors.Slate

    var includeNeedsReview by remember { mutableStateOf(false) }
    var selectedYear by remember { mutableStateOf<Int?>(null) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var pickedOption by remember { mutableStateOf<String?>(null) }
    var revealed by remember { mutableStateOf(false) }

    val visibleBase = remember(allQuestions, includeNeedsReview) {
        if (includeNeedsReview) allQuestions
        else allQuestions.filter { it.reviewStatus == QuestionSchemaConstants.REVIEW_VERIFIED }
    }
    val years = remember(visibleBase) { visibleBase.map { it.year }.distinct().sortedDescending() }
    val filtered = remember(visibleBase, selectedYear) {
        if (selectedYear == null) visibleBase else visibleBase.filter { it.year == selectedYear }
    }

    val safeIndex = if (filtered.isEmpty()) 0 else currentIndex.coerceIn(0, filtered.lastIndex)
    val currentQuestion = filtered.getOrNull(safeIndex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Explicit opt-in toggle for needs-review questions
        GlassCard(strong = false, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.practice_include_review),
                    style = MaterialTheme.typography.labelLarge,
                    color = cardText,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = includeNeedsReview,
                    onCheckedChange = {
                        includeNeedsReview = it
                        currentIndex = 0
                        pickedOption = null
                        revealed = false
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = BrandColors.PureWhite,
                        checkedTrackColor = BrandColors.AmberRing
                    )
                )
            }
        }

        if (years.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChipPill(
                    label = if (isTamil) "அனைத்தும்" else "All",
                    selected = selectedYear == null,
                    onClick = { selectedYear = null; currentIndex = 0; pickedOption = null; revealed = false }
                )
                years.forEach { y ->
                    FilterChipPill(
                        label = "$y",
                        selected = selectedYear == y,
                        onClick = { selectedYear = y; currentIndex = 0; pickedOption = null; revealed = false }
                    )
                }
            }
        }

        if (currentQuestion == null) {
            GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.practice_empty_verified),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cardText
                    )
                    Button(
                        onClick = { includeNeedsReview = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandColors.DeepPine)
                    ) {
                        Text(if (isTamil) "முன்னோட்டத்தை இயக்கு" else "Enable Review Preview")
                    }
                }
            }
        } else {
            val isVerified = currentQuestion.reviewStatus == QuestionSchemaConstants.REVIEW_VERIFIED
            val isBookmarked = currentQuestion.id in bookmarkedIds

            GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header Badges
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isVerified) BrandColors.SuccessGreen.copy(alpha = 0.16f)
                            else BrandColors.AmberRing.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = if (isVerified) stringResource(R.string.badge_verified)
                                else stringResource(R.string.badge_needs_review),
                                color = if (isVerified) BrandColors.SuccessGreen else BrandColors.DawnGoldDark,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "${safeIndex + 1} / ${filtered.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = subText
                        )
                    }

                    // Source attribution
                    Text(
                        text = stringResource(
                            R.string.question_source_format,
                            currentQuestion.year,
                            currentQuestion.paper,
                            currentQuestion.bookletSeries,
                            currentQuestion.questionNo
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = subText
                    )

                    // Question stem
                    val qText = if (isTamil) currentQuestion.questionTa
                    else (currentQuestion.questionEn ?: currentQuestion.questionTa)
                    Text(
                        text = qText,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = cardText,
                        lineHeight = 25.sp
                    )

                    // Options A-D
                    val options = listOf(
                        "A" to (if (isTamil) currentQuestion.optionATa else (currentQuestion.optionAEn ?: currentQuestion.optionATa)),
                        "B" to (if (isTamil) currentQuestion.optionBTa else (currentQuestion.optionBEn ?: currentQuestion.optionBTa)),
                        "C" to (if (isTamil) currentQuestion.optionCTa else (currentQuestion.optionCEn ?: currentQuestion.optionCTa)),
                        "D" to (if (isTamil) currentQuestion.optionDTa else (currentQuestion.optionDEn ?: currentQuestion.optionDTa))
                    )
                    options.forEach { (letter, text) ->
                        val isPicked = pickedOption == letter
                        val isCorrect = letter == currentQuestion.correctOption
                        val bg = when {
                            revealed && isCorrect -> BrandColors.SuccessGreen.copy(alpha = 0.20f)
                            revealed && isPicked && !isCorrect -> BrandColors.DangerRed.copy(alpha = 0.16f)
                            isPicked -> BrandColors.DawnGold.copy(alpha = 0.28f)
                            isDark -> Color(0x1EFFFFFF)
                            else -> Color(0x14103438)
                        }
                        val border = when {
                            revealed && isCorrect -> BrandColors.SuccessGreen
                            revealed && isPicked && !isCorrect -> BrandColors.DangerRed
                            isPicked -> BrandColors.DawnGoldDark
                            else -> Color.Transparent
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = bg,
                            border = BorderStroke(1.2.dp, border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!revealed) pickedOption = letter
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isPicked) BrandColors.DeepPine else Color(0x33FFFFFF),
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = letter,
                                            color = if (isPicked) BrandColors.PureWhite else cardText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                                Text(
                                    text = text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cardText,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Feedback banner
                    if (revealed) {
                        val right = pickedOption == currentQuestion.correctOption
                        Text(
                            text = if (right) stringResource(R.string.practice_correct)
                            else stringResource(R.string.practice_wrong, currentQuestion.correctOption),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (right) BrandColors.SuccessGreen else BrandColors.DangerRed
                        )
                    }

                    // Action Icons Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SmallIconAction(
                            icon = KathirmunaiIcons.Bookmark,
                            label = if (isBookmarked) (if (isTamil) "சேமித்தது" else "Saved") else stringResource(R.string.practice_bookmark),
                            active = isBookmarked,
                            onClick = { onToggleBookmark(currentQuestion.id, isBookmarked) }
                        )
                        if (voiceEnabled) {
                            SmallIconAction(
                                icon = KathirmunaiIcons.Speaker,
                                label = stringResource(R.string.practice_speak),
                                active = false,
                                onClick = {
                                    val speech = buildString {
                                        append(qText).append(". ")
                                        options.forEach { (k, v) -> append("$k: $v. ") }
                                    }
                                    onSpeakText(speech)
                                }
                            )
                        }
                        SmallIconAction(
                            icon = KathirmunaiIcons.Poster,
                            label = stringResource(R.string.ai_visual_studio),
                            active = false,
                            onClick = {
                                val pts = options.joinToString("\n") { (k, v) -> "$k) $v" } +
                                    "\n\nAns: ${currentQuestion.correctOption}"
                                onMakePoster(qText.take(80), pts)
                            }
                        )
                    }

                    // Prev / Check / Next
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (safeIndex > 0) {
                                    currentIndex = safeIndex - 1
                                    pickedOption = null
                                    revealed = false
                                }
                            },
                            enabled = safeIndex > 0,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.practice_prev))
                        }
                        Button(
                            onClick = {
                                if (!revealed) {
                                    revealed = true
                                } else if (safeIndex < filtered.lastIndex) {
                                    currentIndex = safeIndex + 1
                                    pickedOption = null
                                    revealed = false
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandColors.DeepPine,
                                contentColor = BrandColors.PureWhite
                            ),
                            modifier = Modifier.weight(1.3f)
                        ) {
                            Text(
                                text = if (!revealed) stringResource(R.string.practice_check)
                                else stringResource(R.string.practice_next),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(92.dp))
    }
}

@Composable
private fun MockTestTab(
    isTamil: Boolean,
    allQuestions: List<QuestionEntity>,
    onSaveMockAttempt: (MockAttemptEntity, List<MockAnswerEntity>) -> Unit,
    onBackToStudy: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val cardText = if (isDark) BrandColors.OffWhite else BrandColors.DeepPine
    val subText = if (isDark) BrandColors.SlateLight else BrandColors.Slate

    var session by remember { mutableStateOf<MockSessionState?>(null) }
    var isPreviewMode by remember { mutableStateOf(false) }
    var startTimeMs by remember { mutableStateOf(0L) }
    var totalDurationSec by remember { mutableStateOf(600L) }
    var summary by remember { mutableStateOf<EvaluationSummary?>(null) }

    // Active countdown timer
    LaunchedEffect(session?.isPaused, session?.isSubmitted, session != null) {
        while (session != null && session?.isPaused == false && session?.isSubmitted == false) {
            delay(1000L)
            session = session?.let { MockTestEngine.tick(it, 1L) }
        }
    }

    val active = session
    if (active == null) {
        val verifiedCount = allQuestions.count { it.reviewStatus == QuestionSchemaConstants.REVIEW_VERIFIED }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.mock_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = cardText
                    )
                    Text(
                        text = stringResource(R.string.mock_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = subText
                    )
                    Button(
                        onClick = {
                            val pool = allQuestions.filter { it.reviewStatus == QuestionSchemaConstants.REVIEW_VERIFIED }
                            if (pool.isNotEmpty()) {
                                isPreviewMode = false
                                totalDurationSec = 600L
                                startTimeMs = System.currentTimeMillis()
                                summary = null
                                session = MockTestEngine.createSession(pool, MockTestConfig("10-Q Drill", 10, 600L))
                            }
                        },
                        enabled = verifiedCount > 0,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandColors.DeepPine),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.mock_start_10))
                    }
                    Button(
                        onClick = {
                            val pool = allQuestions.filter { it.reviewStatus == QuestionSchemaConstants.REVIEW_VERIFIED }
                            if (pool.isNotEmpty()) {
                                isPreviewMode = false
                                totalDurationSec = 1200L
                                startTimeMs = System.currentTimeMillis()
                                summary = null
                                session = MockTestEngine.createSession(pool, MockTestConfig("20-Q Drill", 20, 1200L))
                            }
                        },
                        enabled = verifiedCount > 0,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandColors.DeepNavy),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.mock_start_20))
                    }
                    if (allQuestions.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                val selected = allQuestions.take(15)
                                isPreviewMode = true
                                totalDurationSec = 900L
                                startTimeMs = System.currentTimeMillis()
                                summary = null
                                // Explicit preview mode bypasses strict verified filter per user decision
                                session = MockSessionState(
                                    questions = selected,
                                    remainingSeconds = 900L
                                )
                            },
                            shape = CircleShape,
                            border = BorderStroke(1.2.dp, BrandColors.AmberRing),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.mock_start_preview),
                                color = BrandColors.DawnGoldDark,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(92.dp))
        }
    } else if (active.isSubmitted) {
        val eval = remember(active) {
            summary ?: MockTestEngine.evaluate(active, marksPerCorrect = 1.0, negativeMarksPerWrong = 0.0).also {
                summary = it
                val now = System.currentTimeMillis()
                val attempt = MockAttemptEntity(
                    exam = "TNUSRB-SI",
                    mode = if (isPreviewMode) "mock_preview" else "mock",
                    totalQuestions = it.totalQuestions,
                    correctCount = it.correctCount,
                    wrongCount = it.wrongCount,
                    skippedCount = it.skippedCount,
                    durationSeconds = (totalDurationSec - active.remainingSeconds).coerceAtLeast(1L),
                    startedAtMs = startTimeMs,
                    submittedAtMs = now
                )
                val answers = active.questions.map { q ->
                    val ans = active.answers[q.id]
                    MockAnswerEntity(
                        attemptId = 0,
                        questionId = q.id,
                        subject = q.subject,
                        topic = q.topic,
                        selectedOption = ans?.selectedOption,
                        isCorrect = ans?.selectedOption == q.correctOption,
                        markedForReview = ans?.markedForReview == true
                    )
                }
                onSaveMockAttempt(attempt, answers)
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.mock_result_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = cardText
                    )
                    GlassCircularRing(
                        progress = (eval.accuracyPercent / 100.0).toFloat(),
                        size = 110.dp,
                        strokeWidth = 10.dp,
                        accentColor = if (eval.accuracyPercent >= 60.0) BrandColors.SuccessGreen else BrandColors.AmberRing,
                        centerText = "${eval.accuracyPercent.toInt()}%"
                    )
                    Text(
                        text = stringResource(R.string.mock_score, eval.score, eval.maxScore),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = cardText
                    )
                    Text(
                        text = stringResource(R.string.mock_breakdown, eval.correctCount, eval.wrongCount, eval.skippedCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = subText
                    )
                    Button(
                        onClick = { session = null; summary = null; onBackToStudy() },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandColors.DeepPine),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.mock_done))
                    }
                }
            }
            Spacer(modifier = Modifier.height(92.dp))
        }
    } else {
        val q = active.questions[active.currentIndex.coerceIn(0, active.questions.lastIndex)]
        val ansState = active.answers[q.id]
        val mm = active.remainingSeconds / 60L
        val ss = active.remainingSeconds % 60L

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Timer & Pause Bar
            GlassCard(strong = false, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassCircularRing(
                            progress = active.remainingSeconds.toFloat() / totalDurationSec.coerceAtLeast(1L).toFloat(),
                            size = 44.dp,
                            strokeWidth = 5.dp,
                            accentColor = if (active.remainingSeconds < 60L) BrandColors.DangerRed else BrandColors.DawnGold,
                            centerText = "%d:%02d".format(mm, ss)
                        )
                        Column {
                            Text(
                                text = "Q${active.currentIndex + 1} / ${active.questions.size}",
                                fontWeight = FontWeight.Bold,
                                color = cardText
                            )
                            if (isPreviewMode) {
                                Text(
                                    text = stringResource(R.string.badge_needs_review),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandColors.DawnGoldDark
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { session = MockTestEngine.setPaused(active, !active.isPaused) },
                            shape = CircleShape
                        ) {
                            Text(if (active.isPaused) stringResource(R.string.mock_resume) else stringResource(R.string.mock_pause))
                        }
                    }
                }
            }

            // Palette Row
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                active.questions.forEachIndexed { i, item ->
                    val a = active.answers[item.id]
                    val bg = when {
                        i == active.currentIndex -> BrandColors.DeepPine
                        a?.markedForReview == true -> BrandColors.AmberRing
                        a?.selectedOption != null -> BrandColors.SuccessGreen
                        else -> Color(0x44FFFFFF)
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(bg)
                            .clickable { session = active.copy(currentIndex = i) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${i + 1}",
                            color = BrandColors.PureWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Question Card
            GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isTamil) q.questionTa else (q.questionEn ?: q.questionTa),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = cardText
                    )
                    listOf(
                        "A" to (if (isTamil) q.optionATa else (q.optionAEn ?: q.optionATa)),
                        "B" to (if (isTamil) q.optionBTa else (q.optionBEn ?: q.optionBTa)),
                        "C" to (if (isTamil) q.optionCTa else (q.optionCEn ?: q.optionCTa)),
                        "D" to (if (isTamil) q.optionDTa else (q.optionDEn ?: q.optionDTa))
                    ).forEach { (letter, label) ->
                        val picked = ansState?.selectedOption == letter
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (picked) BrandColors.DawnGold.copy(alpha = 0.30f) else Color(0x18103438),
                            border = BorderStroke(1.2.dp, if (picked) BrandColors.DawnGoldDark else Color.Transparent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { session = MockTestEngine.selectOption(active, q.id, letter) }
                        ) {
                            Text(
                                text = "($letter) $label",
                                color = cardText,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { session = MockTestEngine.toggleMarkForReview(active, q.id) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.mock_mark_review), maxLines = 1)
                        }
                        Button(
                            onClick = { session = MockTestEngine.submit(active) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandColors.DeepNavy),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.mock_submit), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(92.dp))
        }
    }
}

@Composable
private fun SyllabusTab(
    isTamil: Boolean,
    syllabus: List<SyllabusTopicEntity>,
    onToggleTopic: (String, Boolean) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val cardText = if (isDark) BrandColors.OffWhite else BrandColors.DeepPine
    val subText = if (isDark) BrandColors.SlateLight else BrandColors.Slate

    val done = syllabus.count { it.completed }
    val total = syllabus.size.coerceAtLeast(1)
    val grouped = remember(syllabus) { syllabus.groupBy { it.paper } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.syllabus_header),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = cardText
                )
                Text(
                    text = stringResource(R.string.syllabus_progress, done, syllabus.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = subText
                )
                LinearProgressIndicator(
                    progress = { done.toFloat() / total.toFloat() },
                    color = BrandColors.DawnGoldDark,
                    trackColor = Color(0x330D2B45),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                )
            }
        }

        grouped.forEach { (paper, items) ->
            Text(
                text = paper,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = BrandColors.PureWhite
            )
            items.forEach { topic ->
                GlassCard(strong = false, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleTopic(topic.id, !topic.completed) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = topic.completed,
                            onCheckedChange = { onToggleTopic(topic.id, it) },
                            colors = CheckboxDefaults.colors(checkedColor = BrandColors.DeepPine)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isTamil) topic.titleTa else topic.titleEn,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = cardText
                            )
                            Text(
                                text = topic.subject,
                                style = MaterialTheme.typography.labelSmall,
                                color = subText
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(92.dp))
    }
}

@Composable
private fun FilterChipPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = if (selected) BrandColors.DawnGold else Color(0x33FFFFFF),
        border = BorderStroke(1.dp, if (selected) BrandColors.PureWhite else Color(0x44FFFFFF)),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (selected) BrandColors.DeepNavy else BrandColors.PureWhite,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun SmallIconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val fg = if (active) BrandColors.DawnGoldDark else if (isDark) BrandColors.OffWhite else BrandColors.DeepPine
    Surface(
        shape = CircleShape,
        color = if (active) BrandColors.DawnGold.copy(alpha = 0.25f) else Color(0x18103438),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = fg, modifier = Modifier.size(15.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1)
        }
    }
}
