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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kathirmunai.ui.components.GlassBackdrop
import com.kathirmunai.ui.components.GlassCard
import com.kathirmunai.ui.components.KathirmunaiLogo
import com.kathirmunai.ui.theme.BrandColors
import com.kathirmunai.ui.theme.LocalKathirmunaiPalette

/**
 * Clean frosted 4-digit PIN lock / setup screen (zero hardcoded PINs).
 */
@Composable
fun PinLockScreen(
    title: String,
    subtitle: String,
    errorMessage: String? = null,
    cancelLabel: String = "Cancel",
    onPinComplete: (String) -> Unit,
    onCancel: (() -> Unit)? = null
) {
    var entered by remember { mutableStateOf("") }
    val pal = LocalKathirmunaiPalette.current

    GlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            KathirmunaiLogo(size = 76.dp)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = BrandColors.PureWhite,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = BrandColors.SlateLight
            )
            Spacer(modifier = Modifier.height(24.dp))

            // 4 PIN dots
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                repeat(4) { i ->
                    val filled = i < entered.length
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(if (filled) BrandColors.DawnGold else Color(0x44FFFFFF))
                    )
                }
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = errorMessage,
                    color = Color(0xFFFFB4AB),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            GlassCard(strong = false, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("C", "0", "⌫")
                    )
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            row.forEach { key ->
                                Surface(
                                    shape = CircleShape,
                                    color = pal.keypadContainer,
                                    border = BorderStroke(1.dp, pal.outline),
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clickable {
                                            when (key) {
                                                "C" -> entered = ""
                                                "⌫" -> if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                                else -> if (entered.length < 4) {
                                                    entered += key
                                                    if (entered.length == 4) {
                                                        val pin = entered
                                                        entered = ""
                                                        onPinComplete(pin)
                                                    }
                                                }
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = key,
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = pal.keypadContent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (onCancel != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = cancelLabel,
                    color = BrandColors.OffWhite,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onCancel)
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }
        }
    }
}
