package com.kathirmunai.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Environment
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.kathirmunai.ui.R
import com.kathirmunai.ui.components.GlassBackdrop
import com.kathirmunai.ui.components.GlassCard
import com.kathirmunai.ui.components.KathirmunaiLogo
import com.kathirmunai.ui.theme.BrandColors
import com.kathirmunai.ui.theme.LocalIsDarkTheme
import com.kathirmunai.ui.theme.LocalKathirmunaiPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private enum class PosterThemePreset(
    val labelTa: String,
    val labelEn: String,
    val topColor: Color,
    val bottomColor: Color,
    val accentColor: Color,
    val textColor: Color
) {
    DEEP_NAVY(
        labelTa = "கடல் நீலம்",
        labelEn = "Deep Navy",
        topColor = Color(0xFF0D2B45),
        bottomColor = Color(0xFF071A2B),
        accentColor = Color(0xFFF4B942),
        textColor = Color(0xFFF7F9FC)
    ),
    SAGE_PINE(
        labelTa = "பைன் பச்சை",
        labelEn = "Sage Pine",
        topColor = Color(0xFF1E4042),
        bottomColor = Color(0xFF0D2527),
        accentColor = Color(0xFFFFD466),
        textColor = Color(0xFFF4FAF9)
    ),
    DAWN_GOLD(
        labelTa = "விடியல் பொன்",
        labelEn = "Dawn Gold",
        topColor = Color(0xFFFEF3C7),
        bottomColor = Color(0xFFFDE68A),
        accentColor = Color(0xFF0D2B45),
        textColor = Color(0xFF0D2B45)
    )
}

/**
 * Phase 5: 100% Offline Study Visual Generator.
 * Renders crisp 1080x1350 revision flashcards, formula posters, and mind-map notes
 * using pure Android Canvas + Bitmap with Variant A ("Nib of Dawn") branding.
 * Saves strictly inside app-private storage (zero storage permissions).
 */
@Composable
fun StudyVisualStudioScreen(
    isTamil: Boolean,
    initialTitle: String = "",
    initialPoints: String = "",
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current

    var cardTitle by remember(initialTitle) {
        mutableStateOf(
            initialTitle.ifBlank {
                if (isTamil) "தமிழ் இலக்கணம் — விகாரப் புணர்ச்சி" else "TNUSRB SI — Key Revision Notes"
            }
        )
    }
    var cardBody by remember(initialPoints) {
        mutableStateOf(
            initialPoints.ifBlank {
                if (isTamil) {
                    "• தோன்றல் விகாரம்: புதிதாக ஓர் எழுத்துத் தோன்றும்\n• திரிதல் விகாரம்: ஓர் எழுத்து வேறோர் எழுத்தாக மாறும்\n• கெடுதல் விகாரம்: ஓர் எழுத்து கெட்டுப் போகும்"
                } else {
                    "• Part 1: Tamil Eligibility (100 Qs, 40 qualifying)\n• Part 2: GK (80 Qs) + Psychology (60 Qs)\n• Daily focus: Samacheer 6–10 + PYQ review"
                }
            }
        )
    }
    var cardFooter by remember {
        mutableStateOf(if (isTamil) "கதிர்முனை • வெற்றிக்கான முதல் கதிர்." else "Kathirmunai • Offline Study Card")
    }
    var selectedPreset by remember { mutableStateOf(PosterThemePreset.DEEP_NAVY) }
    var savedPath by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    val pal = LocalKathirmunaiPalette.current
    val primaryText = pal.cardText
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = pal.outline,
        unfocusedBorderColor = pal.outline.copy(alpha = 0.7f),
        focusedTextColor = primaryText,
        unfocusedTextColor = primaryText
    )

    GlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.poster_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = BrandColors.PureWhite
                    )
                    Text(
                        text = if (isTamil) "இணையமின்றி PNG அட்டை உருவாக்கு" else "Pure Compose/Canvas • 0 MB model",
                        style = MaterialTheme.typography.labelMedium,
                        color = BrandColors.SlateLight
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = pal.navInactiveContainer,
                    border = BorderStroke(1.dp, pal.outline),
                    modifier = Modifier.clickable(onClick = onClose)
                ) {
                    Text(
                        text = if (isTamil) "மூடு" else "Close",
                        color = pal.navInactiveContent,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            // Live Preview Card
            Surface(
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.5.dp, selectedPreset.accentColor.copy(alpha = 0.65f)),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp)
                        .padding(0.dp)
                ) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(selectedPreset.topColor, selectedPreset.bottomColor)
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(selectedPreset.accentColor.copy(alpha = 0.22f), Color.Transparent),
                                center = androidx.compose.ui.geometry.Offset(size.width * 0.85f, size.height * 0.14f),
                                radius = size.width * 0.6f
                            ),
                            radius = size.width * 0.6f,
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.85f, size.height * 0.14f)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KathirmunaiLogo(
                                size = 34.dp,
                                sunColor = selectedPreset.accentColor,
                                foregroundColor = selectedPreset.textColor,
                                cutoutColor = selectedPreset.topColor
                            )
                            Text(
                                text = "TNUSRB SI • OFFLINE NOTE",
                                color = selectedPreset.accentColor,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = cardTitle,
                                color = selectedPreset.textColor,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 3
                            )
                            Text(
                                text = cardBody,
                                color = selectedPreset.textColor.copy(alpha = 0.90f),
                                style = MaterialTheme.typography.bodyMedium,
                                lineHeight = 22.sp,
                                maxLines = 7
                            )
                        }
                        Text(
                            text = cardFooter,
                            color = selectedPreset.accentColor,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Theme Presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PosterThemePreset.entries.forEach { preset ->
                    val selected = preset == selectedPreset
                    Surface(
                        shape = CircleShape,
                        color = if (selected) pal.chipSelectedContainer else pal.chipUnselectedContainer,
                        border = BorderStroke(1.dp, pal.outline),
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .clickable { selectedPreset = preset }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                        ) {
                            Text(
                                text = if (isTamil) preset.labelTa else preset.labelEn,
                                color = if (selected) pal.chipSelectedContent else pal.chipUnselectedContent,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Editors
            GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = cardTitle,
                        onValueChange = { cardTitle = it.take(120) },
                        label = { Text(if (isTamil) "தலைப்பு" else "Card title") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = cardBody,
                        onValueChange = { cardBody = it.take(650) },
                        label = { Text(if (isTamil) "முக்கிய குறிப்புகள்" else "Key points / formula") },
                        minLines = 3,
                        maxLines = 6,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = cardFooter,
                        onValueChange = { cardFooter = it.take(80) },
                        label = { Text(if (isTamil) "அடிக்குறிப்பு" else "Footer caption") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (saving) return@Button
                            saving = true
                            scope.launch {
                                val path = withContext(Dispatchers.IO) {
                                    renderAndSavePoster(
                                        context = context,
                                        title = cardTitle,
                                        body = cardBody,
                                        footer = cardFooter,
                                        preset = selectedPreset,
                                        isTamil = isTamil
                                    )
                                }
                                savedPath = path
                                saving = false
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = pal.primaryBtnContainer,
                            contentColor = pal.primaryBtnContent
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(
                            text = if (saving) {
                                if (isTamil) "சேமிக்கிறது…" else "Rendering…"
                            } else {
                                stringResource(R.string.poster_save)
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (savedPath != null) {
                        Text(
                            text = stringResource(R.string.poster_saved, savedPath ?: ""),
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandColors.SuccessGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private fun renderAndSavePoster(
    context: Context,
    title: String,
    body: String,
    footer: String,
    preset: PosterThemePreset,
    isTamil: Boolean
): String {
    val width = 1080
    val height = 1350
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            preset.topColor.toArgb(),
            preset.bottomColor.toArgb(),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    // Subtle accent border frame
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
        color = preset.accentColor.copy(alpha = 0.5f).toArgb()
    }
    canvas.drawRoundRect(RectF(42f, 42f, width - 42f, height - 42f), 48f, 48f, borderPaint)

    // Mini sun + nib mark (Variant A)
    val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = preset.accentColor.toArgb()
    }
    val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = preset.textColor.toArgb()
    }
    canvas.drawArc(RectF(88f, 108f, 168f, 188f), 180f, 180f, true, sunPaint)
    val nib = Path().apply {
        moveTo(128f, 76f)
        lineTo(148f, 118f)
        lineTo(138f, 148f)
        lineTo(118f, 148f)
        lineTo(108f, 118f)
        close()
    }
    canvas.drawPath(nib, fgPaint)

    val fontRes = if (isTamil) R.font.noto_sans_tamil else R.font.noto_sans
    val typeface = try {
        ResourcesCompat.getFont(context, fontRes) ?: Typeface.DEFAULT
    } catch (_: Exception) {
        Typeface.DEFAULT
    }

    val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = preset.accentColor.toArgb()
        textSize = 32f
        this.typeface = Typeface.create(typeface, Typeface.BOLD)
    }
    canvas.drawText("TNUSRB SI • OFFLINE STUDY CARD", 192f, 138f, badgePaint)

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = preset.textColor.toArgb()
        textSize = 62f
        this.typeface = Typeface.create(typeface, Typeface.BOLD)
    }
    val titleLayout = StaticLayout.Builder.obtain(title, 0, title.length, titlePaint, width - 176)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setLineSpacing(10f, 1.0f)
        .build()
    canvas.save()
    canvas.translate(88f, 260f)
    titleLayout.draw(canvas)
    canvas.restore()

    val dividerY = 260f + titleLayout.height + 40f
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = preset.accentColor.toArgb()
        strokeWidth = 6f
    }
    canvas.drawLine(88f, dividerY, 340f, dividerY, dividerPaint)

    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = preset.textColor.copy(alpha = 0.92f).toArgb()
        textSize = 42f
        this.typeface = typeface
    }
    val bodyLayout = StaticLayout.Builder.obtain(body, 0, body.length, bodyPaint, width - 176)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setLineSpacing(18f, 1.0f)
        .build()
    canvas.save()
    canvas.translate(88f, dividerY + 48f)
    bodyLayout.draw(canvas)
    canvas.restore()

    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = preset.accentColor.toArgb()
        textSize = 32f
        this.typeface = Typeface.create(typeface, Typeface.BOLD)
    }
    canvas.drawText(footer, 88f, height - 96f, footerPaint)

    val outDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        ?: File(context.filesDir, "posters")
    if (!outDir.exists()) outDir.mkdirs()
    val outFile = File(outDir, "kathirmunai_card_${System.currentTimeMillis()}.png")
    FileOutputStream(outFile).use { stream ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
    }
    bitmap.recycle()
    return outFile.name
}
