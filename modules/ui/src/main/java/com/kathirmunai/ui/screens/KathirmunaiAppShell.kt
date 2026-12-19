package com.kathirmunai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kathirmunai.data.repo.QuestionBankStats
import com.kathirmunai.ui.R
import com.kathirmunai.ui.components.KathirmunaiIcons
import com.kathirmunai.ui.components.KathirmunaiLogo
import com.kathirmunai.ui.navigation.KathirmunaiDestination
import com.kathirmunai.ui.state.AppLanguage
import com.kathirmunai.ui.theme.BrandColors
import com.kathirmunai.ui.theme.KathirmunaiSpacing

@Composable
fun KathirmunaiAppShell(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onReplayIntro: () -> Unit,
    bankStats: QuestionBankStats = QuestionBankStats(),
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: KathirmunaiDestination.HOME.route

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                KathirmunaiDestination.entries.forEach { dest ->
                    val selected = currentRoute == dest.route
                    val label = stringResource(id = dest.labelRes)
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = dest.icon,
                                contentDescription = label,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = BrandColors.DeepNavy,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = BrandColors.DawnGold,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = KathirmunaiDestination.HOME.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(KathirmunaiDestination.HOME.route) {
                HomeScreen(
                    currentLanguage = currentLanguage,
                    onToggleLanguage = {
                        val next = if (currentLanguage == AppLanguage.TAMIL) AppLanguage.ENGLISH else AppLanguage.TAMIL
                        onSelectLanguage(next)
                    }
                )
            }
            composable(KathirmunaiDestination.PRACTICE.route) {
                PhasePlaceholderScreen(
                    icon = KathirmunaiIcons.Practice,
                    title = stringResource(id = R.string.practice_title),
                    description = if (bankStats.verifiedCount == 0) {
                        stringResource(id = R.string.bank_empty_practice_desc)
                    } else {
                        stringResource(id = R.string.bank_verified_count, bankStats.verifiedCount)
                    },
                    badge = stringResource(id = R.string.bank_empty_badge)
                )
            }
            composable(KathirmunaiDestination.MOCK_TESTS.route) {
                PhasePlaceholderScreen(
                    icon = KathirmunaiIcons.MockTests,
                    title = stringResource(id = R.string.mock_tests_title),
                    description = if (bankStats.verifiedCount == 0) {
                        stringResource(id = R.string.bank_empty_mock_desc)
                    } else {
                        stringResource(id = R.string.bank_verified_count, bankStats.verifiedCount)
                    },
                    badge = stringResource(id = R.string.bank_empty_badge)
                )
            }
            composable(KathirmunaiDestination.AI_TUTOR.route) {
                PhasePlaceholderScreen(
                    icon = KathirmunaiIcons.AiTutor,
                    title = stringResource(id = R.string.ai_tutor_title),
                    description = stringResource(id = R.string.ai_tutor_desc),
                    badge = stringResource(id = R.string.badge_phase_3)
                )
            }
            composable(KathirmunaiDestination.SETTINGS.route) {
                SettingsScreen(
                    currentLanguage = currentLanguage,
                    onSelectLanguage = onSelectLanguage,
                    onReplayIntro = onReplayIntro,
                    bankStats = bankStats
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(
    currentLanguage: AppLanguage,
    onToggleLanguage: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = KathirmunaiSpacing.lg, vertical = KathirmunaiSpacing.lg)
    ) {
        // Brand Hero Banner
        Surface(
            shape = MaterialTheme.shapes.large,
            color = BrandColors.DeepNavy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(KathirmunaiSpacing.xl)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KathirmunaiLogo(
                            size = 52.dp,
                            contentDescriptionText = stringResource(id = R.string.intro_logo_desc),
                            sunColor = BrandColors.DawnGold,
                            foregroundColor = BrandColors.OffWhite,
                            cutoutColor = BrandColors.DeepNavy
                        )
                        Spacer(modifier = Modifier.width(KathirmunaiSpacing.md))
                        Column {
                            Text(
                                text = stringResource(id = R.string.brand_name),
                                style = MaterialTheme.typography.headlineMedium,
                                color = BrandColors.OffWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(id = R.string.brand_tagline),
                                style = MaterialTheme.typography.bodyMedium,
                                color = BrandColors.DawnGoldBright
                            )
                        }
                    }

                    // Quick bilingual toggle pill
                    Surface(
                        shape = CircleShape,
                        color = BrandColors.NavyContainer,
                        border = BorderStroke(1.dp, BrandColors.DawnGold.copy(alpha = 0.6f)),
                        modifier = Modifier.clickable(onClick = onToggleLanguage)
                    ) {
                        Text(
                            text = if (currentLanguage == AppLanguage.TAMIL) {
                                stringResource(id = R.string.lang_english)
                            } else {
                                stringResource(id = R.string.lang_tamil)
                            },
                            color = BrandColors.OffWhite,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(KathirmunaiSpacing.lg))

                Text(
                    text = stringResource(id = R.string.home_welcome),
                    style = MaterialTheme.typography.titleLarge,
                    color = BrandColors.OffWhite
                )
                Spacer(modifier = Modifier.height(KathirmunaiSpacing.xs))
                Text(
                    text = stringResource(id = R.string.home_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = BrandColors.SlateLight
                )

                Spacer(modifier = Modifier.height(KathirmunaiSpacing.md))

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = BrandColors.DawnGold.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = KathirmunaiIcons.Shield,
                            contentDescription = null,
                            tint = BrandColors.DawnGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(id = R.string.home_offline_badge),
                            color = BrandColors.DawnGoldBright,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(KathirmunaiSpacing.xl))

        Text(
            text = stringResource(id = R.string.home_roadmap_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(KathirmunaiSpacing.md))

        RoadmapCard(
            icon = KathirmunaiIcons.Practice,
            title = stringResource(id = R.string.home_card_phase2_title),
            description = stringResource(id = R.string.home_card_phase2_desc),
            phaseBadge = stringResource(id = R.string.badge_phase_2)
        )
        Spacer(modifier = Modifier.height(KathirmunaiSpacing.md))
        RoadmapCard(
            icon = KathirmunaiIcons.AiTutor,
            title = stringResource(id = R.string.home_card_phase3_title),
            description = stringResource(id = R.string.home_card_phase3_desc),
            phaseBadge = stringResource(id = R.string.badge_phase_3)
        )
        Spacer(modifier = Modifier.height(KathirmunaiSpacing.md))
        RoadmapCard(
            icon = KathirmunaiIcons.Globe,
            title = stringResource(id = R.string.home_card_phase4_title),
            description = stringResource(id = R.string.home_card_phase4_desc),
            phaseBadge = stringResource(id = R.string.badge_phase_4)
        )
    }
}

@Composable
private fun RoadmapCard(
    icon: ImageVector,
    title: String,
    description: String,
    phaseBadge: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(KathirmunaiSpacing.lg),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(KathirmunaiSpacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(KathirmunaiSpacing.xs))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(KathirmunaiSpacing.sm))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = phaseBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PhasePlaceholderScreen(
    icon: ImageVector,
    title: String,
    description: String,
    badge: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(KathirmunaiSpacing.xl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(modifier = Modifier.height(KathirmunaiSpacing.lg))
        Surface(
            shape = CircleShape,
            color = BrandColors.DawnGold
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelMedium,
                color = BrandColors.DeepNavy,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
        Spacer(modifier = Modifier.height(KathirmunaiSpacing.md))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(KathirmunaiSpacing.sm))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SettingsScreen(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onReplayIntro: () -> Unit,
    bankStats: QuestionBankStats
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = KathirmunaiSpacing.lg, vertical = KathirmunaiSpacing.lg)
    ) {
        Text(
            text = stringResource(id = R.string.settings_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(KathirmunaiSpacing.lg))

        // Language selector card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(KathirmunaiSpacing.lg)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = KathirmunaiIcons.Globe,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(KathirmunaiSpacing.sm))
                    Text(
                        text = stringResource(id = R.string.settings_language_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(KathirmunaiSpacing.xs))
                Text(
                    text = stringResource(id = R.string.settings_language_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(KathirmunaiSpacing.md))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(KathirmunaiSpacing.md)
                ) {
                    LanguageOptionChip(
                        label = stringResource(id = R.string.lang_tamil),
                        selected = currentLanguage == AppLanguage.TAMIL,
                        onClick = { onSelectLanguage(AppLanguage.TAMIL) },
                        modifier = Modifier.weight(1f)
                    )
                    LanguageOptionChip(
                        label = stringResource(id = R.string.lang_english),
                        selected = currentLanguage == AppLanguage.ENGLISH,
                        onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(KathirmunaiSpacing.lg))

        // Replay intro card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onReplayIntro),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.padding(KathirmunaiSpacing.lg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = KathirmunaiIcons.Replay,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(KathirmunaiSpacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.settings_replay_intro),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(id = R.string.settings_replay_intro_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(KathirmunaiSpacing.lg))

        // Encrypted Question Bank status card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(KathirmunaiSpacing.lg)) {
                Text(
                    text = stringResource(id = R.string.bank_status_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(id = R.string.bank_status_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(KathirmunaiSpacing.sm))
                Text(
                    text = stringResource(id = R.string.bank_packs_count, bankStats.importedPacks),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(id = R.string.bank_verified_count, bankStats.verifiedCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(id = R.string.bank_review_count, bankStats.needsReviewCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(KathirmunaiSpacing.lg))

        // Privacy card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(KathirmunaiSpacing.lg)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = KathirmunaiIcons.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(KathirmunaiSpacing.sm))
                    Text(
                        text = stringResource(id = R.string.settings_privacy_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(modifier = Modifier.height(KathirmunaiSpacing.xs))
                Text(
                    text = stringResource(id = R.string.settings_privacy_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        Spacer(modifier = Modifier.height(KathirmunaiSpacing.xl))

        Text(
            text = stringResource(id = R.string.settings_version_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
private fun LanguageOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) BrandColors.DeepNavy else MaterialTheme.colorScheme.surfaceVariant,
        border = if (selected) BorderStroke(2.dp, BrandColors.DawnGold) else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = KathirmunaiIcons.Check,
                    contentDescription = null,
                    tint = BrandColors.DawnGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) BrandColors.OffWhite else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
