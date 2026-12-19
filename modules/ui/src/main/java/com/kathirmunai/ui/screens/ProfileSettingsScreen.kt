package com.kathirmunai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kathirmunai.data.repo.QuestionBankStats
import com.kathirmunai.ui.R
import com.kathirmunai.ui.components.GlassCard
import com.kathirmunai.ui.components.KathirmunaiIcons
import com.kathirmunai.ui.components.KathirmunaiLogo
import com.kathirmunai.ui.state.AppLanguage
import com.kathirmunai.ui.state.ThemeMode
import com.kathirmunai.ui.theme.BrandColors
import com.kathirmunai.ui.theme.LocalKathirmunaiPalette

@Composable
internal fun ProfileSettingsScreenContent(
    isTamil: Boolean,
    currentLanguage: AppLanguage,
    themeMode: ThemeMode,
    voiceEnabled: Boolean,
    includeUnverified: Boolean,
    pinLockEnabled: Boolean,
    bankStats: QuestionBankStats,
    syllabusDone: Int,
    syllabusTotal: Int,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleVoice: (Boolean) -> Unit,
    onToggleIncludeUnverified: (Boolean) -> Unit,
    onTogglePinLock: () -> Unit,
    onImportPackClicked: () -> Unit,
    onReplayIntro: () -> Unit,
    statusMessage: String? = null
) {
    val pal = LocalKathirmunaiPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = pal.headerText
        )

        // Profile Header Card
        GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = BrandColors.DeepNavy,
                        border = BorderStroke(1.5.dp, BrandColors.DawnGold),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            KathirmunaiLogo(size = 38.dp)
                        }
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.settings_profile_name),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = pal.cardText
                        )
                        Text(
                            text = stringResource(R.string.settings_profile_sub),
                            style = MaterialTheme.typography.labelSmall,
                            color = pal.cardSubText
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricTile("${bankStats.totalQuestions}", stringResource(R.string.home_stat_bank), Modifier.weight(1f))
                    MetricTile("$syllabusDone/$syllabusTotal", stringResource(R.string.home_stat_syllabus), Modifier.weight(1f))
                    MetricTile("${bankStats.attemptCount}", stringResource(R.string.stats_attempts), Modifier.weight(1f))
                }
            }
        }

        // Unverified OCR Question Toggle (Persisted!)
        GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = stringResource(R.string.practice_include_review),
                        style = MaterialTheme.typography.titleSmall,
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
                    onCheckedChange = onToggleIncludeUnverified,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = pal.primaryBtnContent,
                        checkedTrackColor = pal.primaryBtnContainer,
                        uncheckedThumbColor = pal.cardText,
                        uncheckedTrackColor = pal.disabledBtnContainer
                    )
                )
            }
        }

        // Language Picker
        GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_language_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = pal.cardText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SegmentedChoice(
                        label = stringResource(R.string.lang_tamil),
                        selected = currentLanguage == AppLanguage.TAMIL,
                        onClick = { onSelectLanguage(AppLanguage.TAMIL) },
                        modifier = Modifier.weight(1f)
                    )
                    SegmentedChoice(
                        label = stringResource(R.string.lang_english),
                        selected = currentLanguage == AppLanguage.ENGLISH,
                        onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = stringResource(R.string.settings_language_desc),
                    style = MaterialTheme.typography.labelSmall,
                    color = pal.cardSubText
                )
            }
        }

        // Theme Mode Picker
        GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_theme_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = pal.cardText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SegmentedChoice(
                        label = stringResource(R.string.theme_system),
                        selected = themeMode == ThemeMode.SYSTEM,
                        onClick = { onSelectTheme(ThemeMode.SYSTEM) },
                        modifier = Modifier.weight(1f)
                    )
                    SegmentedChoice(
                        label = stringResource(R.string.theme_light),
                        selected = themeMode == ThemeMode.LIGHT,
                        onClick = { onSelectTheme(ThemeMode.LIGHT) },
                        modifier = Modifier.weight(1f)
                    )
                    SegmentedChoice(
                        label = stringResource(R.string.theme_dark),
                        selected = themeMode == ThemeMode.DARK,
                        onClick = { onSelectTheme(ThemeMode.DARK) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Grouped Toggle & Action Rows
        GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(KathirmunaiIcons.Speaker, null, tint = pal.cardText, modifier = Modifier.size(20.dp))
                        Text(
                            text = stringResource(R.string.settings_voice_title),
                            style = MaterialTheme.typography.bodyMedium,
                            color = pal.cardText
                        )
                    }
                    Switch(
                        checked = voiceEnabled,
                        onCheckedChange = onToggleVoice,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = pal.primaryBtnContent,
                            checkedTrackColor = pal.primaryBtnContainer,
                            uncheckedThumbColor = pal.cardText,
                            uncheckedTrackColor = pal.disabledBtnContainer
                        )
                    )
                }

                SettingsRow(
                    icon = KathirmunaiIcons.Lock,
                    title = stringResource(R.string.settings_pin_title),
                    subtitle = if (pinLockEnabled) stringResource(R.string.settings_pin_on)
                    else stringResource(R.string.settings_pin_off),
                    onClick = onTogglePinLock
                )

                SettingsRow(
                    icon = KathirmunaiIcons.Document,
                    title = stringResource(R.string.settings_import_pack),
                    subtitle = if (isTamil) "SHA-256 சரிபார்ப்புடன் இறக்குமதி" else "Verified with SHA-256 manifest check",
                    onClick = onImportPackClicked
                )

                SettingsRow(
                    icon = KathirmunaiIcons.Replay,
                    title = stringResource(R.string.settings_replay_intro),
                    subtitle = "5.5s Canvas intro",
                    onClick = onReplayIntro
                )
            }
        }

        if (statusMessage != null) {
            GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.labelMedium,
                    color = pal.cardText,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Encrypted DB Status
        GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.bank_status_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = pal.cardText
                )
                Text(
                    text = stringResource(
                        R.string.bank_counts_line,
                        bankStats.verifiedCount,
                        bankStats.needsReviewCount,
                        bankStats.totalQuestions
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = pal.cardSubText
                )
                Text(
                    text = stringResource(R.string.bank_packs_count, bankStats.importedPacks),
                    style = MaterialTheme.typography.labelSmall,
                    color = pal.cardSubText
                )
            }
        }

        // Privacy & Security Card
        GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(KathirmunaiIcons.Shield, null, tint = BrandColors.AmberRing, modifier = Modifier.size(18.dp))
                    Text(
                        text = stringResource(R.string.settings_privacy_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = pal.cardText
                    )
                }
                Text(
                    text = stringResource(R.string.settings_privacy_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = pal.cardSubText
                )
                Text(
                    text = stringResource(R.string.settings_version_label),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = pal.cardText
                )
            }
        }

        Spacer(modifier = Modifier.height(92.dp))
    }
}

@Composable
private fun MetricTile(title: String, label: String, modifier: Modifier = Modifier) {
    val pal = LocalKathirmunaiPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = pal.secondaryBtnContainer,
        border = BorderStroke(1.dp, pal.outline.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = pal.secondaryBtnContent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = pal.cardSubText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SegmentedChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalKathirmunaiPalette.current
    Surface(
        shape = CircleShape,
        color = if (selected) pal.chipSelectedContainer else pal.chipUnselectedContainer,
        border = BorderStroke(1.dp, pal.outline),
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) pal.chipSelectedContent else pal.chipUnselectedContent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val pal = LocalKathirmunaiPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = pal.cardText, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = pal.cardText, fontWeight = FontWeight.Medium)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = pal.cardSubText)
        }
        Icon(imageVector = KathirmunaiIcons.ChevronRight, contentDescription = null, tint = pal.cardSubText, modifier = Modifier.size(18.dp))
    }
}
