package com.kathirmunai

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.kathirmunai.ai.LocalModelSlot
import com.kathirmunai.ai.OfflineRagEngine
import com.kathirmunai.ai.RagDocument
import com.kathirmunai.data.db.KathirmunaiDatabaseFactory
import com.kathirmunai.data.db.MockAnswerEntity
import com.kathirmunai.data.db.MockAttemptEntity
import com.kathirmunai.data.db.QuestionEntity
import com.kathirmunai.data.db.SyllabusTopicEntity
import com.kathirmunai.data.importer.QuestionPackImporter
import com.kathirmunai.data.repo.KathirmunaiRepository
import com.kathirmunai.data.repo.QuestionBankStats
import com.kathirmunai.security.HashVerifier
import com.kathirmunai.security.PinLockManager
import com.kathirmunai.ui.R
import com.kathirmunai.ui.intro.KathirmunaiIntroScreen
import com.kathirmunai.ui.screens.KathirmunaiAppShell
import com.kathirmunai.ui.screens.PinLockScreen
import com.kathirmunai.ui.state.AppLanguage
import com.kathirmunai.ui.state.KathirmunaiPreferences
import com.kathirmunai.ui.state.UiSessionReducer
import com.kathirmunai.ui.theme.KathirmunaiTheme
import com.kathirmunai.voice.OfflineTtsController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: KathirmunaiPreferences
    private lateinit var pinLockManager: PinLockManager
    private var ttsController: OfflineTtsController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = KathirmunaiPreferences(this)
        pinLockManager = PinLockManager(this)
        ttsController = OfflineTtsController(this)

        val savedLanguage = prefs.getLanguage()
        if (savedInstanceState == null) {
            val active = AppCompatDelegate.getApplicationLocales()
            if (active.isEmpty || AppLanguage.fromTag(active.toLanguageTags()) != savedLanguage) {
                prefs.setLanguage(savedLanguage, applySystemLocale = true)
            }
        }

        enableEdgeToEdge()
        setContent {
            val scope = rememberCoroutineScope()
            var session by remember {
                mutableStateOf(prefs.loadSessionState(defaultIncludeUnverified = BuildConfig.DEBUG))
            }

            var pinLockEnabled by remember { mutableStateOf(pinLockManager.isLockEnabled()) }
            var isUnlocked by remember { mutableStateOf(!pinLockManager.isLockEnabled()) }
            var pinMode by remember { mutableStateOf<String?>(null) } // "setup" | "disable"
            var pinError by remember { mutableStateOf<String?>(null) }

            var bankStats by remember { mutableStateOf(QuestionBankStats()) }
            var allQuestions by remember { mutableStateOf<List<QuestionEntity>>(emptyList()) }
            var bookmarkedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
            var syllabus by remember { mutableStateOf<List<SyllabusTopicEntity>>(emptyList()) }
            var attempts by remember { mutableStateOf<List<MockAttemptEntity>>(emptyList()) }
            var allAnswers by remember { mutableStateOf<List<MockAnswerEntity>>(emptyList()) }
            var importedNoteDocs by remember { mutableStateOf<List<RagDocument>>(emptyList()) }
            var linkedModel by remember { mutableStateOf<LocalModelSlot?>(null) }
            var statusMessage by remember { mutableStateOf<String?>(null) }

            suspend fun reloadData() {
                withContext(Dispatchers.IO) {
                    val db = KathirmunaiDatabaseFactory.getInstance(applicationContext)
                    val repo = KathirmunaiRepository(db)
                    val loadedStats = repo.getStats()
                    val loadedQuestions = repo.getAllQuestionsForRag()
                    val loadedBookmarks = repo.getBookmarkedIds()
                    val loadedSyllabus = repo.getSyllabus()
                    val loadedAttempts = repo.getAttempts()
                    val loadedAnswers = repo.getAllAnswers()
                    withContext(Dispatchers.Main) {
                        bankStats = loadedStats
                        allQuestions = loadedQuestions
                        bookmarkedIds = loadedBookmarks
                        syllabus = loadedSyllabus
                        attempts = loadedAttempts
                        allAnswers = loadedAnswers
                    }
                }
            }

            LaunchedEffect(Unit) {
                withContext(Dispatchers.IO) {
                    val db = KathirmunaiDatabaseFactory.getInstance(applicationContext)
                    AssetPackSeeder.seedIfNeeded(applicationContext, db)
                }
                reloadData()
            }

            val ragDocuments = remember(allQuestions, syllabus, importedNoteDocs) {
                buildRagCorpus(allQuestions, syllabus, importedNoteDocs)
            }

            // SAF launcher for importing .txt / .md study notes into offline RAG
            val notePicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null) {
                    scope.launch {
                        val docs = withContext(Dispatchers.IO) {
                            try {
                                val name = queryDisplayName(uri) ?: "study_note.txt"
                                val text = contentResolver.openInputStream(uri)
                                    ?.bufferedReader(Charsets.UTF_8)
                                    ?.use { it.readText() }
                                    ?: ""
                                OfflineRagEngine.chunkTextNote(name, text)
                            } catch (_: Exception) {
                                emptyList()
                            }
                        }
                        if (docs.isNotEmpty()) {
                            importedNoteDocs = importedNoteDocs + docs
                            statusMessage = "Indexed ${docs.size} note chunks offline"
                        } else {
                            statusMessage = "Could not read selected note"
                        }
                    }
                }
            }

            // SAF launcher for linking an optional user-provided .gguf model (computes SHA-256)
            val modelPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null) {
                    scope.launch {
                        val slot = withContext(Dispatchers.IO) {
                            try {
                                val name = queryDisplayName(uri) ?: "local-model.gguf"
                                val size = queryFileSize(uri)
                                val sha = contentResolver.openInputStream(uri)?.use {
                                    HashVerifier.sha256Hex(it)
                                } ?: ""
                                if (sha.length == 64) {
                                    LocalModelSlot(
                                        fileName = name,
                                        sizeBytes = size,
                                        sha256 = sha,
                                        registeredAtMs = System.currentTimeMillis()
                                    )
                                } else null
                            } catch (_: Exception) {
                                null
                            }
                        }
                        if (slot != null) {
                            linkedModel = slot
                            statusMessage = "Linked ${slot.fileName} (SHA-256 verified)"
                        } else {
                            statusMessage = "Could not inspect model file"
                        }
                    }
                }
            }

            // SAF launcher for importing a companion question pack (.json)
            var pendingManifestJson by remember { mutableStateOf<String?>(null) }
            val packPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null) {
                    scope.launch {
                        val resultText = withContext(Dispatchers.IO) {
                            try {
                                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                    ?: return@withContext "Empty file"
                                val text = bytes.toString(Charsets.UTF_8)
                                if (pendingManifestJson == null && text.contains("\"pack_sha256\"")) {
                                    pendingManifestJson = text
                                    "Manifest loaded. Now select the matching pack .json file."
                                } else {
                                    val manifest = pendingManifestJson
                                        ?: return@withContext "Select the .manifest.json file first, then the pack .json file."
                                    pendingManifestJson = null
                                    val db = KathirmunaiDatabaseFactory.getInstance(applicationContext)
                                    val report = QuestionPackImporter.importIntoDatabase(db, manifest, bytes)
                                    "Imported ${report.importedCount} Qs (${report.verifiedCount} verified)"
                                }
                            } catch (e: Exception) {
                                pendingManifestJson = null
                                "Import aborted: ${e.message ?: "error"}"
                            }
                        }
                        statusMessage = resultText
                        reloadData()
                    }
                }
            }

            KathirmunaiTheme(
                isTamil = session.language == AppLanguage.TAMIL,
                themeMode = session.themeMode
            ) {
                val isTamil = session.language == AppLanguage.TAMIL
                val wrongPinMsg = stringResource(R.string.pin_wrong)
                val cancelText = if (isTamil) "ரத்து செய்" else "Cancel"

                when {
                    !session.introSeen -> {
                        KathirmunaiIntroScreen(
                            onFinished = {
                                prefs.setIntroSeen(true)
                                session = UiSessionReducer.markIntroSeen(session)
                            }
                        )
                    }

                    pinLockEnabled && !isUnlocked -> {
                        PinLockScreen(
                            title = stringResource(R.string.pin_enter_title),
                            subtitle = stringResource(R.string.pin_subtitle),
                            errorMessage = pinError,
                            cancelLabel = cancelText,
                            onPinComplete = { pin ->
                                if (pinLockManager.verifyPin(pin)) {
                                    pinError = null
                                    isUnlocked = true
                                } else {
                                    pinError = wrongPinMsg
                                }
                            }
                        )
                    }

                    pinMode != null -> {
                        val isSetup = pinMode == "setup"
                        PinLockScreen(
                            title = if (isSetup) stringResource(R.string.pin_setup_title)
                            else stringResource(R.string.pin_enter_title),
                            subtitle = stringResource(R.string.pin_subtitle),
                            errorMessage = pinError,
                            cancelLabel = cancelText,
                            onPinComplete = { pin ->
                                if (isSetup) {
                                    if (pinLockManager.enablePin(pin)) {
                                        pinLockEnabled = true
                                        isUnlocked = true
                                        pinError = null
                                        pinMode = null
                                        statusMessage = if (isTamil) "PIN பூட்டு இயக்கப்பட்டது" else "PIN Lock enabled"
                                    }
                                } else {
                                    if (pinLockManager.verifyPin(pin)) {
                                        pinLockManager.disableLock()
                                        pinLockEnabled = false
                                        pinError = null
                                        pinMode = null
                                        statusMessage = if (isTamil) "PIN பூட்டு முடக்கப்பட்டது" else "PIN Lock disabled"
                                    } else {
                                        pinError = wrongPinMsg
                                    }
                                }
                            },
                            onCancel = {
                                pinError = null
                                pinMode = null
                            }
                        )
                    }

                    else -> {
                        Crossfade(
                            targetState = true,
                            animationSpec = tween(250),
                            label = "shell_fade"
                        ) { _ ->
                            KathirmunaiAppShell(
                                currentLanguage = session.language,
                                themeMode = session.themeMode,
                                voiceEnabled = session.voiceEnabled,
                                includeUnverified = session.includeUnverified,
                                pinLockEnabled = pinLockEnabled,
                                bankStats = bankStats,
                                allQuestions = allQuestions,
                                bookmarkedIds = bookmarkedIds,
                                syllabus = syllabus,
                                attempts = attempts,
                                allAnswers = allAnswers,
                                ragDocuments = ragDocuments,
                                linkedModel = linkedModel,
                                statusMessage = statusMessage,
                                onSelectLanguage = { newLanguage ->
                                    if (newLanguage != session.language) {
                                        session = UiSessionReducer.selectLanguage(session, newLanguage)
                                        prefs.setLanguage(newLanguage, applySystemLocale = true)
                                    }
                                },
                                onSelectTheme = { mode ->
                                    session = UiSessionReducer.selectTheme(session, mode)
                                    prefs.setThemeMode(mode)
                                },
                                onToggleVoice = { enabled ->
                                    session = session.copy(voiceEnabled = enabled)
                                    prefs.setVoiceEnabled(enabled)
                                    if (!enabled) ttsController?.stop()
                                },
                                onToggleIncludeUnverified = { include ->
                                    session = UiSessionReducer.setIncludeUnverified(session, include)
                                    prefs.setIncludeUnverified(include)
                                },
                                onTogglePinLock = {
                                    pinError = null
                                    pinMode = if (pinLockEnabled) "disable" else "setup"
                                },
                                onReplayIntro = {
                                    prefs.setIntroSeen(false)
                                    session = UiSessionReducer.requestIntroReplay(session)
                                },
                                onToggleBookmark = { questionId, wasBookmarked ->
                                    scope.launch {
                                        withContext(Dispatchers.IO) {
                                            val db = KathirmunaiDatabaseFactory.getInstance(applicationContext)
                                            KathirmunaiRepository(db).toggleBookmark(questionId, wasBookmarked)
                                        }
                                        reloadData()
                                    }
                                },
                                onSpeakText = { text ->
                                    if (session.voiceEnabled) {
                                        ttsController?.speak(text, isTamil = isTamil)
                                    }
                                },
                                onSaveMockAttempt = { attempt, answers ->
                                    scope.launch {
                                        withContext(Dispatchers.IO) {
                                            val db = KathirmunaiDatabaseFactory.getInstance(applicationContext)
                                            KathirmunaiRepository(db).saveAttempt(attempt, answers)
                                        }
                                        reloadData()
                                    }
                                },
                                onToggleSyllabusTopic = { topicId, completed ->
                                    scope.launch {
                                        withContext(Dispatchers.IO) {
                                            val db = KathirmunaiDatabaseFactory.getInstance(applicationContext)
                                            KathirmunaiRepository(db).setSyllabusCompleted(topicId, completed)
                                        }
                                        reloadData()
                                    }
                                },
                                onImportNoteClicked = {
                                    notePicker.launch(arrayOf("text/plain", "text/markdown", "text/*"))
                                },
                                onLinkGgufClicked = {
                                    modelPicker.launch(arrayOf("*/*"))
                                },
                                onImportPackClicked = {
                                    packPicker.launch(arrayOf("application/json", "*/*"))
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        ttsController?.release()
        ttsController = null
        super.onDestroy()
    }

    private fun buildRagCorpus(
        questions: List<QuestionEntity>,
        syllabus: List<SyllabusTopicEntity>,
        noteDocs: List<RagDocument>
    ): List<RagDocument> {
        val docs = mutableListOf<RagDocument>()
        syllabus.forEach { t ->
            docs += RagDocument(
                id = "syl-${t.id}",
                title = "${t.paper}: ${t.titleEn}",
                text = "${t.titleTa} — ${t.titleEn} (${t.subject})",
                sourceCitation = "SI 2025 Syllabus • ${t.paper}",
                reviewStatus = "verified"
            )
        }
        questions.forEach { q ->
            val combined = buildString {
                append(q.questionTa)
                if (!q.questionEn.isNullOrBlank()) append(" ").append(q.questionEn)
                append(" (A) ").append(q.optionATa)
                append(" (B) ").append(q.optionBTa)
                append(" (C) ").append(q.optionCTa)
                append(" (D) ").append(q.optionDTa)
                append(" [Key: ").append(q.correctOption).append("]")
            }
            docs += RagDocument(
                id = q.id,
                title = "TNUSRB ${q.year} Q${q.questionNo} (${q.subject})",
                text = combined,
                sourceCitation = "TNUSRB • ${q.year} • ${q.paper} • Series ${q.bookletSeries} • Q${q.questionNo}",
                reviewStatus = q.reviewStatus
            )
        }
        docs += noteDocs
        return docs
    }

    private fun queryDisplayName(uri: Uri): String? =
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }

    private fun queryFileSize(uri: Uri): Long =
        contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getLong(0) else 0L
        } ?: 0L
}
