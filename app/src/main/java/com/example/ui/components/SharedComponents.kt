package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FormatUtils
import com.example.ui.ErrorDialogState
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueLight
import java.util.Locale

/**
 * Smooth layered organic cobalt wave for the top header of the Home screen.
 */
@Composable
fun TopWaveHeader(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(RoyalBlue)
                .windowInsetsPadding(WindowInsets.statusBars)
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
        ) {
            val w = size.width
            val h = size.height

            // Soft back wave
            val backPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.90f)
                cubicTo(w * 0.72f, h * 0.60f, w * 0.45f, h * 1.15f, w * 0.16f, h * 0.62f)
                cubicTo(w * 0.08f, h * 0.48f, w * 0.03f, h * 0.50f, 0f, h * 0.42f)
                close()
            }
            drawPath(path = backPath, color = RoyalBlueLight.copy(alpha = 0.75f))

            // Crisp front royal blue wave
            val frontPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.78f)
                cubicTo(w * 0.78f, h * 0.96f, w * 0.52f, h * 0.25f, w * 0.26f, h * 0.52f)
                cubicTo(w * 0.14f, h * 0.64f, w * 0.05f, h * 0.36f, 0f, h * 0.30f)
                close()
            }
            drawPath(path = frontPath, color = RoyalBlue)
        }
    }
}

/**
 * Smooth layered organic cobalt wave for the bottom footer of the Home screen.
 */
@Composable
fun BottomWaveFooter(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
        ) {
            val w = size.width
            val h = size.height

            // Soft back wave
            val backPath = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.18f)
                cubicTo(w * 0.24f, h * 0.48f, w * 0.52f, h * 0.04f, w * 0.80f, h * 0.38f)
                cubicTo(w * 0.90f, h * 0.50f, w * 0.96f, h * 0.42f, w, h * 0.34f)
                lineTo(w, h)
                close()
            }
            drawPath(path = backPath, color = RoyalBlueLight.copy(alpha = 0.75f))

            // Crisp front royal blue wave
            val frontPath = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.40f)
                cubicTo(w * 0.28f, h * 0.10f, w * 0.56f, h * 0.88f, w * 0.84f, h * 0.48f)
                cubicTo(w * 0.93f, h * 0.36f, w * 0.97f, h * 0.40f, w, h * 0.38f)
                lineTo(w, h)
                close()
            }
            drawPath(path = frontPath, color = RoyalBlue)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(RoyalBlue)
                .windowInsetsPadding(WindowInsets.navigationBars)
        )
    }
}

/**
 * Elevated clean white card matching the reference's crisp soft shadow & subtle hairline border.
 */
@Composable
fun ElevatedWhiteCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            content = content
        )
    }
}

@Composable
fun TitleUnderlineAccent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(56.dp)
            .height(2.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
    )
}

@Composable
fun SectionLabel(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun HardwareStatusLine(
    isScanning: Boolean,
    codecCount: Int,
    modifier: Modifier = Modifier
) {
    val label = when {
        isScanning -> stringResource(R.string.home_hw_checking)
        codecCount > 0 -> stringResource(R.string.home_hw_ready_format, codecCount)
        else -> stringResource(R.string.home_hw_none)
    }
    val dotColor = when {
        isScanning -> MaterialTheme.colorScheme.secondary
        codecCount > 0 -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.error
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isScanning) {
            CircularProgressIndicator(
                modifier = Modifier.size(12.dp),
                strokeWidth = 1.6.dp,
                color = dotColor
            )
        } else {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (codecCount == 0 && !isScanning) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Full-pill selection chip matching the reference's solid Midnight Navy active pill vs clean gray text.
 */
@Composable
fun NavyPillColors() = FilterChipDefaults.filterChipColors(
    containerColor = Color.Transparent,
    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    selectedContainerColor = MaterialTheme.colorScheme.primary,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    disabledContainerColor = Color.Transparent,
    disabledLabelColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
)

@Composable
fun BitrateInputDialog(
    currentBitrateBps: Int,
    minBitrateBps: Long,
    maxBitrateBps: Long,
    onDismiss: () -> Unit,
    onApply: (Int) -> Unit
) {
    var useMbps by remember { mutableStateOf(currentBitrateBps >= 1_000_000) }
    var textValue by remember {
        mutableStateOf(
            if (currentBitrateBps >= 1_000_000) {
                String.format(Locale.US, "%.2f", currentBitrateBps / 1_000_000.0)
            } else {
                (currentBitrateBps / 1000).toString()
            }
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    val invalidMsg = stringResource(R.string.config_bitrate_dialog_invalid)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.config_bitrate_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !useMbps,
                        onClick = {
                            if (useMbps) {
                                val parsed = textValue.trim().replace(',', '.').toDoubleOrNull()
                                if (parsed != null) {
                                    textValue = (parsed * 1000.0).toInt().toString()
                                }
                                useMbps = false
                                validationError = null
                            }
                        },
                        shape = CircleShape,
                        border = null,
                        label = { Text(stringResource(R.string.config_bitrate_dialog_unit_kbps)) },
                        colors = NavyPillColors(),
                        modifier = Modifier.testTag("bitrate_unit_kbps_chip")
                    )
                    FilterChip(
                        selected = useMbps,
                        onClick = {
                            if (!useMbps) {
                                val parsed = textValue.trim().replace(',', '.').toDoubleOrNull()
                                if (parsed != null) {
                                    textValue = String.format(Locale.US, "%.2f", parsed / 1000.0)
                                }
                                useMbps = true
                                validationError = null
                            }
                        },
                        shape = CircleShape,
                        border = null,
                        label = { Text(stringResource(R.string.config_bitrate_dialog_unit_mbps)) },
                        colors = NavyPillColors(),
                        modifier = Modifier.testTag("bitrate_unit_mbps_chip")
                    )
                }

                OutlinedTextField(
                    value = textValue,
                    onValueChange = {
                        textValue = it
                        validationError = null
                    },
                    singleLine = true,
                    isError = validationError != null,
                    suffix = {
                        Text(
                            text = if (useMbps) "Mbps" else "kbps",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (useMbps) KeyboardType.Decimal else KeyboardType.Number
                    ),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bitrate_exact_input")
                )

                Text(
                    text = stringResource(
                        R.string.config_bitrate_dialog_range,
                        FormatUtils.formatBitrate(minBitrateBps),
                        FormatUtils.formatBitrate(maxBitrateBps)
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val num = textValue.trim().replace(',', '.').toDoubleOrNull()
                    if (num == null || num <= 0.0) {
                        validationError = invalidMsg
                        return@Button
                    }
                    val bps = if (useMbps) (num * 1_000_000.0).toLong() else (num * 1_000.0).toLong()
                    if (bps < minBitrateBps || bps > maxBitrateBps) {
                        validationError = invalidMsg
                        return@Button
                    }
                    onApply(bps.toInt())
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("bitrate_dialog_apply_button")
            ) {
                Text(stringResource(R.string.action_apply))
            }
        }
    )
}

@Composable
fun HardwareErrorDialog(
    error: ErrorDialogState,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = error.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        },
        text = {
            Text(
                text = error.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("error_dialog_ok_button")
            ) {
                Text(stringResource(R.string.action_ok))
            }
        }
    )
}
