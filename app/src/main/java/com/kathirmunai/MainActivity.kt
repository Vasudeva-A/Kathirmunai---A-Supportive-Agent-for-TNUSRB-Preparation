package com.kathirmunai

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.kathirmunai.data.db.KathirmunaiDatabaseFactory
import com.kathirmunai.data.repo.KathirmunaiRepository
import com.kathirmunai.data.repo.QuestionBankStats
import com.kathirmunai.ui.intro.KathirmunaiIntroScreen
import com.kathirmunai.ui.screens.KathirmunaiAppShell
import com.kathirmunai.ui.state.AppLanguage
import com.kathirmunai.ui.state.KathirmunaiPreferences
import com.kathirmunai.ui.state.UiSessionReducer
import com.kathirmunai.ui.theme.KathirmunaiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: KathirmunaiPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = KathirmunaiPreferences(this)

        val savedLanguage = prefs.getLanguage()
        if (savedInstanceState == null) {
            val active = AppCompatDelegate.getApplicationLocales()
            if (active.isEmpty || AppLanguage.fromTag(active.toLanguageTags()) != savedLanguage) {
                prefs.setLanguage(savedLanguage, applySystemLocale = true)
            }
        }

        enableEdgeToEdge()
        setContent {
            var session by remember { mutableStateOf(prefs.loadSessionState()) }
            var bankStats by remember { mutableStateOf(QuestionBankStats()) }

            LaunchedEffect(Unit) {
                bankStats = withContext(Dispatchers.IO) {
                    val db = KathirmunaiDatabaseFactory.getInstance(applicationContext)
                    KathirmunaiRepository(db).getStats()
                }
            }

            KathirmunaiTheme(isTamil = session.language == AppLanguage.TAMIL) {
                Crossfade(
                    targetState = !session.introSeen,
                    animationSpec = tween(durationMillis = 380),
                    label = "intro_to_shell"
                ) { showIntro ->
                    if (showIntro) {
                        KathirmunaiIntroScreen(
                            onFinished = {
                                prefs.setIntroSeen(true)
                                session = UiSessionReducer.markIntroSeen(session)
                            }
                        )
                    } else {
                        KathirmunaiAppShell(
                            currentLanguage = session.language,
                            onSelectLanguage = { newLanguage ->
                                if (newLanguage != session.language) {
                                    session = UiSessionReducer.selectLanguage(session, newLanguage)
                                    prefs.setLanguage(newLanguage, applySystemLocale = true)
                                }
                            },
                            onReplayIntro = {
                                prefs.setIntroSeen(false)
                                session = UiSessionReducer.requestIntroReplay(session)
                            },
                            bankStats = bankStats
                        )
                    }
                }
            }
        }
    }
}
