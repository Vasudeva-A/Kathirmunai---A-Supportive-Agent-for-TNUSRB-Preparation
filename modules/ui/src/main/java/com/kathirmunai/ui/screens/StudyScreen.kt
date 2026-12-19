package com.kathirmunai.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import com.kathirmunai.exam.MockSessionState
import com.kathirmunai.exam.MockTestConfig
import com.kathirmunai.exam.MockTestEngine
import com.kathirmunai.ui.R
import com.kathirmunai.ui.components.GlassCard
import com.kathirmunai.ui.components.GlassCircularRing
import com.kathirmunai.ui.components.KathirmunaiIcons
import com.kathirmunai.ui.theme.BrandColors
import com.kathirmunai.ui.theme.LocalKathirmunaiPalette
import kotlinx.coroutines.delay

@Composable
internal fun StudyScreenContent(
    isTamil: Boolean,
    initialTab: Int,
    includeUnverified: Boolean,
    allQuestions: List<QuestionEntity>,
    bookmarkedIds: Set<String>,
    syllabus: List<SyllabusTopicEntity>,
    voiceEnabled: Boolean,
    onToggleIncludeUnverified: (Boolean) -> Unit,
    onToggleBookmark: (String, Boolean) -> Unit,
    onSpeakText: (String) -> Unit,
    onMakePoster: (title: String, points: String) -> Unit,
    onSaveMockAttempt: (MockAttemptEntity, List<MockAnswerEntity>) -> Unit,
    onToggleSyllabusTopic: (String, Boolean) -> Unit
) {
    val pal = LocalKathirmunaiPalette.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val tabs = listOf(
        stringResource(R.string.tab_practice),
        stringResource(R.string.tab_mock),
        stringResource(R.string.tab_syllabus)
    )

    val verifiedCount = remember(allQuestions) {
        allQuestions.count { it.reviewStatus == QuestionSchemaConstants.REVIEW_VERIFIED }
    }
    val unverifiedCount = allQuestions.size - verifiedCount

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        // Opaque high-contrast Segmented Tabs
        Surface(
            shape = CircleShape,
            color = pal.navBarContainer,
            border = BorderStroke(1.dp, pal.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                tabs.forEachIndexed { idx, title ->
                    val active = idx == selectedTab
                    Surface(
                        shape = CircleShape,
                        color = if (active) pal.navActiveContainer else pal.navInactiveContainer,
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
                                fontWeight = FontWeight.Bold,
                                color = if (active) pal.navActiveContent else pal.navInactiveContent,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        // Always-visible bank count strip
        Surface(
            shape = CircleShape,
            color = pal.cardSurface,
            border = BorderStroke(1.dp, pal.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.bank_counts_line, verifiedCount, unverifiedCount, allQuestions.size),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = pal.cardText,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "study_tab_switch"
        ) { tab ->
            when (tab) {
                0 -> PracticeTab(
                    isTamil = isTamil,
                    includeUnverified = includeUnverified,
                    allQuestions = allQuestions,
                    unverifiedCount = unverifiedCount,
                    bookmarkedIds = bookmarkedIds,
                    voiceEnabled = voiceEnabled,
                    onToggleIncludeUnverified = onToggleIncludeUnverified,
                    onToggleBookmark = onToggleBookmark,
                    onSpeakText = onSpeakText,
                    onMakePoster = onMakePoster
                )
                1 -> MockTestTab(
                    isTamil = isTamil,
                    includeUnverified = includeUnverified,
                    allQuestions = allQuestions,
                    onToggleIncludeUnverified = onToggleIncludeUnverified,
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
    includeUnverified: Boolean,
    allQuestions: List<QuestionEntity>,
    unverifiedCount: Int,
    bookmarkedIds: Set<String>,
    voiceEnabled: Boolean,
    onToggleIncludeUnverified: (Boolean) -> Unit,
    onToggleBookmark: (String, Boolean) -> Unit,
    onSpeakText: (String) -> Unit,
    onMakePoster: (String, String) -> Unit
) {
    val pal = LocalKathirmunaiPalette.current
    var selectedYear by remember { mutableStateOf<Int?>(null) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var pickedOption by remember { mutableStateOf<String?>(null) }
    var revealed by remember { mutableStateOf(false) }

    val visibleBase = remember(allQuestions, includeUnverified) {
        if (includeUnverified) allQuestions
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
        GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = stringResource(R.string.practice_include_review),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = pal.cardText
                    )
                    Text(
                        text = stringResource(R.string.practice_include_review_desc),
                        style = MaterialTheme.typography.labelSmall,
                        color = pal.cardSubText
                    )
                }
                Switch(
                    checked = includeUnverified,
                    onCheckedChange = {
                        onToggleIncludeUnverified(it)
                        currentIndex = 0
                        pickedOption = null
                        revealed = false
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = pal.primaryBtnContent,
                        checkedTrackColor = pal.primaryBtnContainer,
                        uncheckedThumbColor = pal.cardText,
                        uncheckedTrackColor = pal.disabledBtnContainer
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
                    val emptyMsg = if (!includeUnverified) {
                        stringResource(R.string.practice_empty_verified, unverifiedCount)
                    } else {
                        stringResource(R.string.practice_empty_filter, selectedYear?.toString() ?: "-")
                    }
                    Text(
                        text = emptyMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = pal.cardText
                    )
                    Button(
                        onClick = {
                            if (!includeUnverified) onToggleIncludeUnverified(true)
                            else selectedYear = null
                            currentIndex = 0
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = pal.primaryBtnContainer,
                            contentColor = pal.primaryBtnContent
                        )
                    ) {
                        Text(
                            text = if (!includeUnverified) stringResource(R.string.practice_include_review)
                            else (if (isTamil) "வடிகட்டலை நீக்கு" else "Reset Filters"),
                            fontWeight = FontWeight.Bold
                        )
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
                            shape = RoundedCornerShape(10.dp),
                            color = if (isVerified) pal.badgeVerifiedBg else pal.badgeWarningBg,
                            border = BorderStroke(1.dp, pal.outline.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = if (isVerified) stringResource(R.string.badge_verified)
                                else stringResource(R.string.badge_needs_review),
                                color = if (isVerified) pal.badgeVerifiedFg else pal.badgeWarningFg,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Text(
                            text = "${safeIndex + 1} / ${filtered.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = pal.cardSubText,
                            modifier = Modifier.padding(start = 8.dp)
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
                        color = pal.cardSubText
                    )

                    // Question stem
                    val qText = if (isTamil) currentQuestion.questionTa
                    else (currentQuestion.questionEn ?: currentQuestion.questionTa)
                    Text(
                        text = qText,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = pal.cardText,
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
                            revealed && isCorrect -> pal.badgeVerifiedBg
                            revealed && isPicked && !isCorrect -> Color(0xFFFEE2E2)
                            isPicked -> pal.chipSelectedContainer
                            else -> pal.secondaryBtnContainer
                        }
                        val fg = when {
                            revealed && isCorrect -> pal.badgeVerifiedFg
                            revealed && isPicked && !isCorrect -> Color(0xFF991B1B)
                            isPicked -> pal.chipSelectedContent
                            else -> pal.secondaryBtnContent
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = bg,
                            border = BorderStroke(1.dp, if (isPicked || revealed) pal.outline else pal.outline.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (!revealed) pickedOption = letter }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isPicked) pal.cardSurface else pal.cardSurface.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, pal.outline),
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = letter,
                                            color = pal.cardText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                                Text(
                                    text = text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = fg,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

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

                    // Action Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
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
                            border = BorderStroke(1.dp, pal.outline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = pal.secondaryBtnContainer,
                                contentColor = pal.secondaryBtnContent,
                                disabledContainerColor = pal.disabledBtnContainer,
                                disabledContentColor = pal.disabledBtnContent
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.practice_prev), fontWeight = FontWeight.Bold)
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
                                containerColor = pal.primaryBtnContainer,
                                contentColor = pal.primaryBtnContent,
                                disabledContainerColor = pal.disabledBtnContainer,
                                disabledContentColor = pal.disabledBtnContent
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
    includeUnverified: Boolean,
    allQuestions: List<QuestionEntity>,
    onToggleIncludeUnverified: (Boolean) -> Unit,
    onSaveMockAttempt: (MockAttemptEntity, List<MockAnswerEntity>) -> Unit,
    onBackToStudy: () -> Unit
) {
    val pal = LocalKathirmunaiPalette.current
    var session by remember { mutableStateOf<MockSessionState?>(null) }
    var startTimeMs by remember { mutableStateOf(0L) }
    var totalDurationSec by remember { mutableStateOf(600L) }
    var savedAttemptKey by remember { mutableStateOf<Long?>(null) }

    val eligiblePool = remember(allQuestions, includeUnverified) {
        if (includeUnverified) allQuestions
        else allQuestions.filter { it.reviewStatus == QuestionSchemaConstants.REVIEW_VERIFIED }
    }

    // Active countdown timer
    LaunchedEffect(session?.isPaused, session?.isSubmitted, session != null) {
        while (session != null && session?.isPaused == false && session?.isSubmitted == false) {
            delay(1000L)
            session = session?.let { MockTestEngine.tick(it, 1L) }
        }
    }

    // Persist finished attempt ONCE via LaunchedEffect (never inside composition remember{})
    LaunchedEffect(session?.isSubmitted, startTimeMs) {
        val finished = session
        if (finished != null && finished.isSubmitted && !finished.isEmpty && savedAttemptKey != startTimeMs) {
            savedAttemptKey = startTimeMs
            val (attempt, answers) = MockTestEngine.toAttemptAndAnswers(
                state = finished,
                totalDurationSeconds = totalDurationSec,
                startedAtMs = startTimeMs,
                submittedAtMs = System.currentTimeMillis()
            )
            onSaveMockAttempt(attempt, answers)
        }
    }

    fun launchDrill(requested: Int, durationSec: Long) {
        if (eligiblePool.isEmpty()) return
        totalDurationSec = durationSec
        startTimeMs = System.currentTimeMillis()
        savedAttemptKey = null
        session = MockTestEngine.createSession(
            pool = allQuestions,
            config = MockTestConfig("$requested-Q Drill", requested, durationSec),
            includeNeedsReview = includeUnverified
        )
    }

    val active = session
    if (active == null) {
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
                        color = pal.cardText
                    )
                    Text(
                        text = stringResource(R.string.mock_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.cardSubText
                    )
                    if (eligiblePool.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = pal.badgeWarningBg,
                            border = BorderStroke(1.dp, pal.outline)
                        ) {
                            Text(
                                text = stringResource(R.string.mock_empty_notice),
                                style = MaterialTheme.typography.labelMedium,
                                color = pal.badgeWarningFg,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Button(
                            onClick = { onToggleIncludeUnverified(true) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = pal.primaryBtnContainer,
                                contentColor = pal.primaryBtnContent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.practice_include_review), fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = { launchDrill(10, 600L) },
                        enabled = eligiblePool.isNotEmpty(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = pal.primaryBtnContainer,
                            contentColor = pal.primaryBtnContent,
                            disabledContainerColor = pal.disabledBtnContainer,
                            disabledContentColor = pal.disabledBtnContent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.mock_start_10), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { launchDrill(20, 1200L) },
                        enabled = eligiblePool.isNotEmpty(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = pal.secondaryBtnContainer,
                            contentColor = pal.secondaryBtnContent,
                            disabledContainerColor = pal.disabledBtnContainer,
                            disabledContentColor = pal.disabledBtnContent
                        ),
                        border = BorderStroke(1.dp, pal.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.mock_start_20), fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { launchDrill(15, 900L) },
                        enabled = eligiblePool.isNotEmpty(),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, pal.outline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = pal.secondaryBtnContainer,
                            contentColor = pal.secondaryBtnContent,
                            disabledContainerColor = pal.disabledBtnContainer,
                            disabledContentColor = pal.disabledBtnContent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.mock_start_preview), fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(92.dp))
        }
    } else if (active.isSubmitted) {
        val eval = remember(active) {
            MockTestEngine.evaluate(active, marksPerCorrect = 1.0, negativeMarksPerWrong = 0.0)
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
                        color = pal.cardText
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
                        color = pal.cardText
                    )
                    Text(
                        text = stringResource(R.string.mock_breakdown, eval.correctCount, eval.wrongCount, eval.skippedCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = pal.cardSubText
                    )
                    Button(
                        onClick = { session = null; onBackToStudy() },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = pal.primaryBtnContainer,
                            contentColor = pal.primaryBtnContent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.mock_done), fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(92.dp))
        }
    } else if (active.isEmpty) {
        GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.mock_empty_notice), color = pal.cardText)
                Button(
                    onClick = { session = null },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = pal.primaryBtnContainer,
                        contentColor = pal.primaryBtnContent
                    )
                ) { Text(stringResource(R.string.mock_done)) }
            }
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
            if (active.isShortened) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = pal.badgeWarningBg,
                    border = BorderStroke(1.dp, pal.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.mock_shortened_notice, active.questions.size, active.requestedCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = pal.badgeWarningFg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Timer & Pause Bar
            GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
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
                            size = 46.dp,
                            strokeWidth = 5.dp,
                            accentColor = if (active.remainingSeconds < 60L) BrandColors.DangerRed else BrandColors.DawnGold,
                            centerText = "%d:%02d".format(mm, ss)
                        )
                        Column {
                            Text(
                                text = "Q${active.currentIndex + 1} / ${active.questions.size}",
                                fontWeight = FontWeight.Bold,
                                color = pal.cardText
                            )
                            if (q.reviewStatus != QuestionSchemaConstants.REVIEW_VERIFIED) {
                                Text(
                                    text = stringResource(R.string.badge_needs_review),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = pal.badgeWarningFg
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { session = MockTestEngine.setPaused(active, !active.isPaused) },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, pal.outline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = pal.secondaryBtnContainer,
                            contentColor = pal.secondaryBtnContent
                        )
                    ) {
                        Text(
                            text = if (active.isPaused) stringResource(R.string.mock_resume)
                            else stringResource(R.string.mock_pause),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Palette Row (opaque high-contrast circles)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                active.questions.forEachIndexed { i, item ->
                    val a = active.answers[item.id]
                    val bg = when {
                        i == active.currentIndex -> pal.primaryBtnContainer
                        a?.markedForReview == true -> BrandColors.AmberRing
                        a?.selectedOption != null -> BrandColors.SuccessGreen
                        else -> pal.secondaryBtnContainer
                    }
                    val fg = when {
                        i == active.currentIndex -> pal.primaryBtnContent
                        a?.markedForReview == true -> BrandColors.DeepNavy
                        a?.selectedOption != null -> BrandColors.PureWhite
                        else -> pal.secondaryBtnContent
                    }
                    Surface(
                        shape = CircleShape,
                        color = bg,
                        border = BorderStroke(1.dp, pal.outline),
                        modifier = Modifier
                            .size(36.dp)
                            .clickable { session = MockTestEngine.goToIndex(active, i) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${i + 1}",
                                color = fg,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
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
                        text = stringResource(R.string.question_source_format, q.year, q.paper, q.bookletSeries, q.questionNo),
                        style = MaterialTheme.typography.labelSmall,
                        color = pal.cardSubText
                    )
                    Text(
                        text = if (isTamil) q.questionTa else (q.questionEn ?: q.questionTa),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = pal.cardText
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
                            color = if (picked) pal.chipSelectedContainer else pal.secondaryBtnContainer,
                            border = BorderStroke(1.dp, pal.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { session = MockTestEngine.selectOption(active, q.id, letter) }
                        ) {
                            Text(
                                text = "($letter) $label",
                                color = if (picked) pal.chipSelectedContent else pal.secondaryBtnContent,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // Navigation Prev / Next
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { session = MockTestEngine.goToIndex(active, active.currentIndex - 1) },
                            enabled = active.currentIndex > 0,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, pal.outline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = pal.secondaryBtnContainer,
                                contentColor = pal.secondaryBtnContent,
                                disabledContainerColor = pal.disabledBtnContainer,
                                disabledContentColor = pal.disabledBtnContent
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.practice_prev), fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { session = MockTestEngine.goToIndex(active, active.currentIndex + 1) },
                            enabled = active.currentIndex < active.questions.lastIndex,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, pal.outline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = pal.secondaryBtnContainer,
                                contentColor = pal.secondaryBtnContent,
                                disabledContainerColor = pal.disabledBtnContainer,
                                disabledContentColor = pal.disabledBtnContent
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.practice_next), fontWeight = FontWeight.Bold)
                        }
                    }

                    // Mark for Review / Submit
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { session = MockTestEngine.toggleMarkForReview(active, q.id) },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, pal.outline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (ansState?.markedForReview == true) pal.badgeWarningBg else pal.secondaryBtnContainer,
                                contentColor = if (ansState?.markedForReview == true) pal.badgeWarningFg else pal.secondaryBtnContent
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.mock_mark_review), maxLines = 1, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { session = MockTestEngine.submit(active) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = pal.primaryBtnContainer,
                                contentColor = pal.primaryBtnContent
                            ),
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
    val pal = LocalKathirmunaiPalette.current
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
                    color = pal.cardText
                )
                Text(
                    text = stringResource(R.string.syllabus_progress, done, syllabus.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = pal.cardSubText
                )
                LinearProgressIndicator(
                    progress = { done.toFloat() / total.toFloat() },
                    color = pal.primaryBtnContainer,
                    trackColor = pal.disabledBtnContainer,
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
                color = pal.headerText
            )
            items.forEach { topic ->
                GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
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
                            colors = CheckboxDefaults.colors(
                                checkedColor = pal.primaryBtnContainer,
                                checkmarkColor = pal.primaryBtnContent,
                                uncheckedColor = pal.outline
                            )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isTamil) topic.titleTa else topic.titleEn,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = pal.cardText
                            )
                            Text(
                                text = topic.subject,
                                style = MaterialTheme.typography.labelSmall,
                                color = pal.cardSubText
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
    val pal = LocalKathirmunaiPalette.current
    Surface(
        shape = CircleShape,
        color = if (selected) pal.chipSelectedContainer else pal.chipUnselectedContainer,
        border = BorderStroke(1.dp, pal.outline),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (selected) pal.chipSelectedContent else pal.chipUnselectedContent,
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
    val pal = LocalKathirmunaiPalette.current
    Surface(
        shape = CircleShape,
        color = if (active) pal.chipSelectedContainer else pal.secondaryBtnContainer,
        border = BorderStroke(1.dp, pal.outline),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) pal.chipSelectedContent else pal.secondaryBtnContent,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) pal.chipSelectedContent else pal.secondaryBtnContent,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
