package com.kathirmunai.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kathirmunai.ai.LocalModelSlot
import com.kathirmunai.ai.RagDocument
import com.kathirmunai.data.db.MockAnswerEntity
import com.kathirmunai.data.db.MockAttemptEntity
import com.kathirmunai.data.db.QuestionEntity
import com.kathirmunai.data.db.SyllabusTopicEntity
import com.kathirmunai.data.repo.QuestionBankStats
import com.kathirmunai.ui.components.FloatingPillBottomNav
import com.kathirmunai.ui.components.GlassBackdrop
import com.kathirmunai.ui.navigation.KathirmunaiDestination
import com.kathirmunai.ui.state.AppLanguage
import com.kathirmunai.ui.state.ThemeMode

@Composable
fun KathirmunaiAppShell(
    currentLanguage: AppLanguage,
    themeMode: ThemeMode,
    voiceEnabled: Boolean,
    includeUnverified: Boolean,
    pinLockEnabled: Boolean,
    bankStats: QuestionBankStats,
    allQuestions: List<QuestionEntity>,
    bookmarkedIds: Set<String>,
    syllabus: List<SyllabusTopicEntity>,
    attempts: List<MockAttemptEntity>,
    allAnswers: List<MockAnswerEntity>,
    ragDocuments: List<RagDocument>,
    linkedModel: LocalModelSlot?,
    statusMessage: String? = null,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleVoice: (Boolean) -> Unit,
    onToggleIncludeUnverified: (Boolean) -> Unit,
    onTogglePinLock: () -> Unit,
    onReplayIntro: () -> Unit,
    onToggleBookmark: (String, Boolean) -> Unit,
    onSpeakText: (String) -> Unit,
    onSaveMockAttempt: (MockAttemptEntity, List<MockAnswerEntity>) -> Unit,
    onToggleSyllabusTopic: (String, Boolean) -> Unit,
    onImportNoteClicked: () -> Unit,
    onLinkGgufClicked: () -> Unit,
    onImportPackClicked: () -> Unit
) {
    val isTamil = currentLanguage == AppLanguage.TAMIL
    var currentDest by remember { mutableStateOf(KathirmunaiDestination.HOME) }
    var studyInitialTab by remember { mutableIntStateOf(0) }

    var showVisualStudio by remember { mutableStateOf(false) }
    var posterTitle by remember { mutableStateOf("") }
    var posterBody by remember { mutableStateOf("") }

    if (showVisualStudio) {
        StudyVisualStudioScreen(
            isTamil = isTamil,
            initialTitle = posterTitle,
            initialPoints = posterBody,
            onClose = { showVisualStudio = false }
        )
        return
    }

    GlassBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            AnimatedContent(
                targetState = currentDest,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                label = "main_nav_transition"
            ) { dest ->
                when (dest) {
                    KathirmunaiDestination.HOME -> HomeScreenContent(
                        isTamil = isTamil,
                        bankStats = bankStats,
                        syllabus = syllabus,
                        attempts = attempts,
                        allAnswers = allAnswers,
                        allQuestions = allQuestions,
                        onToggleLanguage = {
                            onSelectLanguage(
                                if (currentLanguage == AppLanguage.TAMIL) AppLanguage.ENGLISH else AppLanguage.TAMIL
                            )
                        },
                        onOpenVisualStudio = {
                            posterTitle = ""
                            posterBody = ""
                            showVisualStudio = true
                        },
                        onStartStudy = { tab ->
                            studyInitialTab = tab
                            currentDest = KathirmunaiDestination.STUDY
                        },
                        onOpenAiTutor = { currentDest = KathirmunaiDestination.AI_TUTOR }
                    )

                    KathirmunaiDestination.STUDY -> StudyScreenContent(
                        isTamil = isTamil,
                        initialTab = studyInitialTab,
                        includeUnverified = includeUnverified,
                        allQuestions = allQuestions,
                        bookmarkedIds = bookmarkedIds,
                        syllabus = syllabus,
                        voiceEnabled = voiceEnabled,
                        onToggleIncludeUnverified = onToggleIncludeUnverified,
                        onToggleBookmark = onToggleBookmark,
                        onSpeakText = onSpeakText,
                        onMakePoster = { title, pts ->
                            posterTitle = title
                            posterBody = pts
                            showVisualStudio = true
                        },
                        onSaveMockAttempt = onSaveMockAttempt,
                        onToggleSyllabusTopic = onToggleSyllabusTopic
                    )

                    KathirmunaiDestination.STATS -> StatsScreenContent(
                        isTamil = isTamil,
                        attempts = attempts,
                        allAnswers = allAnswers,
                        syllabus = syllabus
                    )

                    KathirmunaiDestination.AI_TUTOR -> AiTutorScreenContent(
                        isTamil = isTamil,
                        ragDocuments = ragDocuments,
                        linkedModel = linkedModel,
                        voiceEnabled = voiceEnabled,
                        onSpeakText = onSpeakText,
                        onImportNoteClicked = onImportNoteClicked,
                        onLinkGgufClicked = onLinkGgufClicked,
                        onOpenVisualStudio = {
                            posterTitle = ""
                            posterBody = ""
                            showVisualStudio = true
                        }
                    )

                    KathirmunaiDestination.SETTINGS -> ProfileSettingsScreenContent(
                        isTamil = isTamil,
                        currentLanguage = currentLanguage,
                        themeMode = themeMode,
                        voiceEnabled = voiceEnabled,
                        includeUnverified = includeUnverified,
                        pinLockEnabled = pinLockEnabled,
                        bankStats = bankStats,
                        syllabusDone = syllabus.count { it.completed },
                        syllabusTotal = syllabus.size,
                        onSelectLanguage = onSelectLanguage,
                        onSelectTheme = onSelectTheme,
                        onToggleVoice = onToggleVoice,
                        onToggleIncludeUnverified = onToggleIncludeUnverified,
                        onTogglePinLock = onTogglePinLock,
                        onImportPackClicked = onImportPackClicked,
                        onReplayIntro = onReplayIntro,
                        statusMessage = statusMessage
                    )
                }
            }

            FloatingPillBottomNav(
                currentRoute = currentDest.route,
                destinations = KathirmunaiDestination.entries,
                labelFor = { stringResource(it.labelRes) },
                onSelect = { currentDest = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
            )
        }
    }
}
