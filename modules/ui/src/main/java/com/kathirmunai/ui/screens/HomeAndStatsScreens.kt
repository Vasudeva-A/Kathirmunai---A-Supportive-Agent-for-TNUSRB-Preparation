package com.kathirmunai.ui.screens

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kathirmunai.ai.OfflineGuidance
import com.kathirmunai.data.db.MockAnswerEntity
import com.kathirmunai.data.db.MockAttemptEntity
import com.kathirmunai.data.db.QuestionEntity
import com.kathirmunai.data.db.SyllabusTopicEntity
import com.kathirmunai.data.repo.QuestionBankStats
import com.kathirmunai.exam.DailyStudyPlanner
import com.kathirmunai.exam.WeakAreaAnalyzer
import com.kathirmunai.ui.R
import com.kathirmunai.ui.components.GlassBarChart
import com.kathirmunai.ui.components.GlassCard
import com.kathirmunai.ui.components.GlassCircularRing
import com.kathirmunai.ui.components.GlassWaveSparkline
import com.kathirmunai.ui.components.KathirmunaiIcons
import com.kathirmunai.ui.components.KathirmunaiLogo
import com.kathirmunai.ui.theme.BrandColors
import com.kathirmunai.ui.theme.LocalIsDarkTheme
import com.kathirmunai.ui.theme.LocalKathirmunaiPalette
import kotlin.math.roundToInt

@Composable
internal fun HomeScreenContent(
    isTamil: Boolean,
    bankStats: QuestionBankStats,
    syllabus: List<SyllabusTopicEntity>,
    attempts: List<MockAttemptEntity>,
    allAnswers: List<MockAnswerEntity>,
    allQuestions: List<QuestionEntity>,
    onToggleLanguage: () -> Unit,
    onOpenVisualStudio: () -> Unit,
    onStartStudy: (Int) -> Unit,
    onOpenAiTutor: () -> Unit
) {
    val pal = LocalKathirmunaiPalette.current
    val cardText = pal.cardText
    val subText = pal.cardSubText

    var searchQuery by remember { mutableStateOf("") }
    val searchHits = remember(searchQuery, allQuestions, isTamil) {
        val q = searchQuery.trim().lowercase()
        if (q.length < 2) emptyList()
        else allQuestions.filter {
            it.questionTa.lowercase().contains(q) ||
                (it.questionEn?.lowercase()?.contains(q) == true) ||
                it.subject.lowercase().contains(q) ||
                it.topic.lowercase().contains(q)
        }.take(6)
    }
    val syllabusDone = syllabus.count { it.completed }
    val syllabusTotal = syllabus.size.coerceAtLeast(1)
    val syllabusRatio = syllabusDone.toFloat() / syllabusTotal.toFloat()

    val weakAreas = remember(allAnswers) { WeakAreaAnalyzer.rankWeakAreas(allAnswers) }
    val dailyPlan = remember(weakAreas, syllabus) {
        val uncompleted = syllabus.filter { !it.completed }.map {
            it.subject to (if (isTamil) it.titleTa else it.titleEn)
        }
        DailyStudyPlanner.buildPlan(
            dailyMinutes = 60,
            weakAreas = weakAreas,
            uncompletedSyllabusTopics = uncompleted
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Top Bar: Logo + Quick Circular Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = BrandColors.DeepNavy,
                    border = BorderStroke(1.dp, Color(0x66FFFFFF)),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        KathirmunaiLogo(size = 30.dp)
                    }
                }
                Column {
                    Text(
                        text = stringResource(R.string.brand_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = BrandColors.PureWhite
                    )
                    Text(
                        text = stringResource(R.string.brand_tagline),
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandColors.DawnGoldBright
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = CircleShape,
                    color = pal.navInactiveContainer,
                    border = BorderStroke(1.dp, pal.outline),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleLanguage)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isTamil) "EN" else "த",
                            color = pal.navInactiveContent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = pal.navInactiveContainer,
                    border = BorderStroke(1.dp, pal.outline),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenVisualStudio)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = KathirmunaiIcons.Poster,
                            contentDescription = stringResource(R.string.ai_visual_studio),
                            tint = pal.navInactiveContent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = pal.navInactiveContainer,
                    border = BorderStroke(1.dp, pal.outline),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = KathirmunaiIcons.Shield,
                            contentDescription = stringResource(R.string.home_offline_badge),
                            tint = BrandColors.DawnGoldBright,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // Greeting
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.home_welcome),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = BrandColors.PureWhite
            )
            Text(
                text = stringResource(R.string.home_snapshot),
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xE0FFFFFF)
            )
        }

        // Frosted Offline Search Pill
        GlassCard(cornerRadius = 30.dp, strong = false, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = KathirmunaiIcons.Search,
                    contentDescription = null,
                    tint = cardText.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.home_search_hint),
                            color = cardText.copy(alpha = 0.58f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = cardText),
                        cursorBrush = SolidColor(BrandColors.DawnGoldDark),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Text(
                        text = "✕",
                        color = cardText.copy(alpha = 0.7f),
                        modifier = Modifier
                            .clickable { searchQuery = "" }
                            .padding(horizontal = 4.dp)
                    )
                }
            }
        }

        // Live Search Results
        if (searchQuery.trim().length >= 2) {
            GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_search_results, searchHits.size),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = cardText
                    )
                    if (searchHits.isEmpty()) {
                        Text(
                            text = if (isTamil) "பொருந்தும் வினாக்கள் இல்லை." else "No matching offline questions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = subText
                        )
                    } else {
                        searchHits.forEach { q ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = pal.secondaryBtnContainer,
                                border = BorderStroke(1.dp, pal.outline.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onStartStudy(0) }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "Q${q.questionNo} • ${q.subject} (${q.year})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = pal.secondaryBtnContent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isTamil) q.questionTa else (q.questionEn ?: q.questionTa),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = pal.cardText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Horizontal Today's Stats Rings (matching assets/design.jpg)
        Text(
            text = stringResource(R.string.home_today_stats),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = BrandColors.PureWhite
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatRingCard(
                label = stringResource(R.string.home_stat_bank),
                valueText = "${bankStats.totalQuestions}",
                progress = (bankStats.totalQuestions / 100f).coerceIn(0.08f, 1f),
                subLabel = if (isTamil) "${bankStats.verifiedCount} ✓ / ${bankStats.needsReviewCount} !" else "${bankStats.verifiedCount} ok / ${bankStats.needsReviewCount} OCR",
                accent = BrandColors.AmberRing,
                onClick = { onStartStudy(0) }
            )
            StatRingCard(
                label = stringResource(R.string.home_stat_syllabus),
                valueText = "${(syllabusRatio * 100).roundToInt()}%",
                progress = syllabusRatio.coerceAtLeast(0.04f),
                subLabel = "$syllabusDone/${syllabus.size}",
                accent = BrandColors.DawnGold,
                onClick = { onStartStudy(2) }
            )
            StatRingCard(
                label = stringResource(R.string.home_stat_mocks),
                valueText = "${attempts.size}",
                progress = (attempts.size / 10f).coerceIn(0.08f, 1f),
                subLabel = if (attempts.isEmpty()) (if (isTamil) "தொடங்கவும்" else "Start") else "${attempts.first().correctCount}/${attempts.first().totalQuestions}",
                accent = BrandColors.SuccessGreen,
                onClick = { onStartStudy(1) }
            )
        }

        // Today's Study Plan Hero Card
        GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.home_today_plan),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cardText
                        )
                        Text(
                            text = if (isTamil) "60 நிமிட இணையமில்லாத் திட்டம்" else "60-min offline daily agent plan",
                            style = MaterialTheme.typography.labelSmall,
                            color = subText
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = BrandColors.DawnGoldContainerLight
                    ) {
                        Text(
                            text = "TNUSRB SI",
                            color = BrandColors.DeepNavy,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                dailyPlan.take(3).forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (item.reason == "weak_area") BrandColors.AmberRing else BrandColors.DeepPine)
                            )
                            Text(
                                text = item.topic,
                                style = MaterialTheme.typography.bodySmall,
                                color = cardText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${item.allocatedMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BrandColors.DawnGoldDark
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onStartStudy(0) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = pal.primaryBtnContainer,
                            contentColor = pal.primaryBtnContent
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.home_start_session), fontWeight = FontWeight.Bold)
                    }
                    Surface(
                        shape = CircleShape,
                        color = pal.secondaryBtnContainer,
                        border = BorderStroke(1.dp, pal.outline),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onOpenAiTutor)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = KathirmunaiIcons.Search,
                                contentDescription = null,
                                tint = pal.secondaryBtnContent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.nav_ai_tutor),
                                style = MaterialTheme.typography.labelLarge,
                                color = pal.secondaryBtnContent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Offline Exam Guide & Notifications
        Text(
            text = stringResource(R.string.home_guide_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = BrandColors.PureWhite
        )
        OfflineGuidance.cards.forEach { card ->
            GlassCard(strong = false, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isTamil) card.titleTa else card.titleEn,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = cardText
                    )
                    Text(
                        text = if (isTamil) card.bodyTa else card.bodyEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = subText,
                        lineHeight = 19.sp
                    )
                }
            }
        }

        // Privacy Pill Footer
        val isDarkFooter = LocalIsDarkTheme.current
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.home_offline_badge),
                style = MaterialTheme.typography.labelSmall,
                color = if (isDarkFooter) BrandColors.SlateLight else BrandColors.DeepPine,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(92.dp))
    }
}

@Composable
private fun StatRingCard(
    label: String,
    valueText: String,
    progress: Float,
    subLabel: String,
    accent: Color,
    onClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val cardText = if (isDark) BrandColors.OffWhite else BrandColors.DeepPine
    GlassCard(
        cornerRadius = 22.dp,
        strong = true,
        onClick = onClick,
        modifier = Modifier.width(142.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassCircularRing(
                progress = progress,
                size = 58.dp,
                strokeWidth = 6.dp,
                accentColor = accent,
                centerText = valueText
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = cardText,
                maxLines = 1
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = cardText.copy(alpha = 0.65f),
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun StatsScreenContent(
    isTamil: Boolean,
    attempts: List<MockAttemptEntity>,
    allAnswers: List<MockAnswerEntity>,
    syllabus: List<SyllabusTopicEntity>
) {
    val pal = LocalKathirmunaiPalette.current
    val cardText = pal.cardText
    val subText = pal.cardSubText

    val subjectAccuracy = remember(allAnswers) {
        if (allAnswers.isEmpty()) {
            listOf("Tamil" to 0.08f, "GK" to 0.08f, "Psych" to 0.08f, "Polity" to 0.08f, "Hist" to 0.08f)
        } else {
            allAnswers.groupBy { it.subject }
                .entries
                .take(6)
                .map { (subject, list) ->
                    val ratio = list.count { it.isCorrect }.toFloat() / list.size.coerceAtLeast(1).toFloat()
                    subject to ratio.coerceAtLeast(0.06f)
                }
        }
    }

    val scoreTrend = remember(attempts) {
        if (attempts.isEmpty()) emptyList()
        else attempts.take(10).reversed().map {
            (it.correctCount.toFloat() / it.totalQuestions.coerceAtLeast(1).toFloat()).coerceIn(0.05f, 1f)
        }
    }

    val weakArea = remember(allAnswers) {
        WeakAreaAnalyzer.rankWeakAreas(allAnswers).firstOrNull()
    }
    val syllabusDone = syllabus.count { it.completed }
    val syllabusTotal = syllabus.size.coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.stats_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = BrandColors.PureWhite
        )

        // Bar Chart Card (matching assets/design.jpg Statistic screen)
        GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.stats_subject_chart),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = cardText
                )
                GlassBarChart(items = subjectAccuracy, height = 152.dp)
                if (allAnswers.isEmpty()) {
                    Text(
                        text = stringResource(R.string.stats_none_yet),
                        style = MaterialTheme.typography.labelSmall,
                        color = subText
                    )
                }
            }
        }

        // 2-Column Frosted Metrics Grid with Wave Sparkline
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassCard(strong = true, modifier = Modifier.weight(1f)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.stats_score_trend),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = cardText
                    )
                    GlassWaveSparkline(values = scoreTrend, height = 74.dp)
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = stringResource(R.string.stats_attempts),
                            style = MaterialTheme.typography.labelSmall,
                            color = subText
                        )
                        Text(
                            text = "${attempts.size}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = cardText
                        )
                    }
                }
                GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = stringResource(R.string.home_stat_syllabus),
                            style = MaterialTheme.typography.labelSmall,
                            color = subText
                        )
                        Text(
                            text = "$syllabusDone/$syllabusTotal",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = cardText
                        )
                    }
                }
            }
        }

        // Weak Area Focus Card
        GlassCard(strong = false, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.stats_weak_area),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = BrandColors.AmberRing
                )
                Text(
                    text = if (weakArea != null) {
                        "${weakArea.subject} • ${weakArea.topic} (${weakArea.accuracyPercent.roundToInt()}%)"
                    } else {
                        stringResource(R.string.stats_none_yet)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = cardText
                )
            }
        }

        // Recent Attempts List
        if (attempts.isNotEmpty()) {
            attempts.take(6).forEach { a ->
                GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (a.mode == "mock_unverified" || a.mode == "mock_preview") {
                                    if (isTamil) "மாதிரித் தேர்வு (OCR)" else "Mock Test (Unverified OCR)"
                                } else {
                                    if (isTamil) "மாதிரித் தேர்வு" else "Verified Mock Test"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = cardText
                            )
                            Text(
                                text = stringResource(R.string.mock_breakdown, a.correctCount, a.wrongCount, a.skippedCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = subText
                            )
                        }
                        val pct = ((a.correctCount.toFloat() / a.totalQuestions.coerceAtLeast(1)) * 100f).roundToInt()
                        GlassCircularRing(
                            progress = pct / 100f,
                            size = 44.dp,
                            strokeWidth = 5.dp,
                            accentColor = if (pct >= 60) BrandColors.SuccessGreen else BrandColors.AmberRing,
                            centerText = "$pct%"
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(92.dp))
    }
}
