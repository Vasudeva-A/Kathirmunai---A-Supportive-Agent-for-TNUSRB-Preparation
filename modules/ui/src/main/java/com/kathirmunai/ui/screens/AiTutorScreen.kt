package com.kathirmunai.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kathirmunai.ai.ChatMessage
import com.kathirmunai.ai.LocalModelSlot
import com.kathirmunai.ai.OfflineRagEngine
import com.kathirmunai.ai.RagDocument
import com.kathirmunai.ui.R
import com.kathirmunai.ui.components.GlassCard
import com.kathirmunai.ui.components.KathirmunaiIcons
import com.kathirmunai.ui.theme.BrandColors
import com.kathirmunai.ui.theme.LocalIsDarkTheme
import com.kathirmunai.voice.OfflineSttController

@Composable
internal fun AiTutorScreenContent(
    isTamil: Boolean,
    ragDocuments: List<RagDocument>,
    linkedModel: LocalModelSlot?,
    voiceEnabled: Boolean,
    onSpeakText: (String) -> Unit,
    onImportNoteClicked: () -> Unit,
    onLinkGgufClicked: () -> Unit,
    onOpenVisualStudio: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val cardText = if (isDark) BrandColors.OffWhite else BrandColors.DeepPine
    val subText = if (isDark) BrandColors.SlateLight else BrandColors.Slate

    var input by remember { mutableStateOf("") }
    var listening by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf<String?>(null) }

    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                id = "welcome",
                isUser = false,
                text = if (isTamil) {
                    "வணக்கம்! நான் உங்கள் இணையமில்லா AI ஆய்வுத் துணைவன். தமிழ் அல்லது ஆங்கிலத்தில் வினா, இலக்கணம், பாடத்திட்டம் குறித்து கேட்கலாம் — அல்லது உங்கள் .txt/.md குறிப்பை இறக்குமதி செய்யலாம்."
                } else {
                    "Hello! I am your 100% offline AI study tutor. Ask anything about your TNUSRB SI syllabus, questions, or imported .txt/.md notes — zero internet calls."
                },
                citations = listOf("offline_rag_bm25")
            )
        )
    }

    val sttController = remember(context) {
        OfflineSttController(
            context = context,
            onResult = { spoken ->
                input = spoken
                voiceStatus = null
            },
            onError = { err ->
                voiceStatus = err
            },
            onListeningChanged = { active ->
                listening = active
            }
        )
    }

    DisposableEffect(sttController) {
        onDispose { sttController.stop() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            sttController.startListening(isTamil = isTamil)
        } else {
            voiceStatus = if (isTamil) "மைக்ரோஃபோன் அனுமதி மறுக்கப்பட்டது" else "Microphone permission denied"
        }
    }

    fun sendQuery(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        messages += ChatMessage(id = "u-${System.nanoTime()}", isUser = true, text = trimmed)
        val reply = OfflineRagEngine.answerQuery(trimmed, ragDocuments, isTamil = isTamil)
        messages += reply
        input = ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.ai_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = BrandColors.PureWhite
        )
        Text(
            text = stringResource(R.string.ai_subtitle),
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xDDFFFFFF)
        )

        // Status & Quick Tools Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionChip(KathirmunaiIcons.Document, stringResource(R.string.ai_import_note), onImportNoteClicked)
            ActionChip(KathirmunaiIcons.AiTutor, stringResource(R.string.ai_import_gguf), onLinkGgufClicked)
            ActionChip(KathirmunaiIcons.Poster, stringResource(R.string.ai_visual_studio), onOpenVisualStudio)
        }

        GlassCard(strong = false, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(
                    text = stringResource(R.string.ai_notes_count, ragDocuments.size),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = cardText
                )
                Text(
                    text = if (linkedModel == null) {
                        stringResource(R.string.ai_model_none)
                    } else {
                        val mb = "%.1f MB".format(linkedModel.sizeBytes / (1024.0 * 1024.0))
                        stringResource(R.string.ai_model_linked, linkedModel.fileName, mb)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = subText
                )
            }
        }

        // Chat Transcript
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            messages.forEach { msg ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (msg.isUser) BrandColors.DeepPine else {
                            if (isDark) BrandColors.GlassDarkStrong else BrandColors.GlassLightStrong
                        },
                        border = BorderStroke(1.dp, if (msg.isUser) Color.Transparent else Color(0x88FFFFFF)),
                        modifier = Modifier.fillMaxWidth(0.90f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (msg.isUser) BrandColors.PureWhite else cardText
                            )
                            if (!msg.isUser && msg.citations.isNotEmpty()) {
                                Text(
                                    text = msg.citations.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandColors.DawnGoldDark
                                )
                            }
                            if (!msg.isUser && voiceEnabled) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onSpeakText(msg.text) }
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = KathirmunaiIcons.Speaker,
                                        contentDescription = stringResource(R.string.practice_speak),
                                        tint = cardText.copy(alpha = 0.7f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.practice_speak),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cardText.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (listening || voiceStatus != null) {
            Text(
                text = if (listening) stringResource(R.string.ai_voice_listening) else (voiceStatus ?: ""),
                style = MaterialTheme.typography.labelSmall,
                color = BrandColors.DawnGoldBright
            )
        }

        // Input Composer Bar
        GlassCard(cornerRadius = 28.dp, strong = true, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (listening) BrandColors.DangerRed else BrandColors.DawnGold,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable {
                            if (listening) {
                                sttController.stop()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    sttController.startListening(isTamil = isTamil)
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = KathirmunaiIcons.Mic,
                            contentDescription = "Voice Input",
                            tint = if (listening) BrandColors.PureWhite else BrandColors.DeepNavy,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.ai_input_hint),
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = cardText,
                        unfocusedTextColor = cardText
                    ),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { sendQuery(input) },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandColors.DeepPine)
                ) {
                    Text(stringResource(R.string.ai_send), fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(modifier = Modifier.height(86.dp))
    }
}

@Composable
private fun ActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color(0x33FFFFFF),
        border = BorderStroke(1.dp, Color(0x55FFFFFF)),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = BrandColors.PureWhite, modifier = Modifier.size(16.dp))
            Text(text = label, color = BrandColors.PureWhite, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}
