package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ConversionResult
import com.example.data.FormatUtils
import com.example.ui.components.ElevatedWhiteCard
import com.example.ui.theme.DividerLine
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SoftCanvas
import java.util.Locale

@Composable
fun ResultScreen(
    result: ConversionResult,
    onPlayVideo: () -> Unit,
    onShareVideo: () -> Unit,
    onConvertAnother: () -> Unit,
    modifier: Modifier = Modifier
) {
    val src = result.sourceMetadata
    val savingsPct = if (src.fileSizeBytes > 0L) {
        FormatUtils.formatSavingsPercent(src.fileSizeBytes, result.outputSizeBytes)
    } else null

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SoftCanvas),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Solid Royal Blue Header Banner (Panel 3 signature!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(RoyalBlue)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(bottom = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onConvertAnother,
                        modifier = Modifier.testTag("result_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back_home),
                            tint = PureWhite
                        )
                    }
                    Text(
                        text = stringResource(R.string.result_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                    Spacer(Modifier.size(48.dp))
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${FormatUtils.formatBytes(src.fileSizeBytes)}  →  ${FormatUtils.formatBytes(result.outputSizeBytes)}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.result_saved_path),
                    style = MaterialTheme.typography.bodySmall,
                    color = PureWhite.copy(alpha = 0.82f)
                )
            }
        }

        // Scrollable elevated white ticket-style cards (Panel 3 signature!)
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Card 1: Size Delta Ticket Card (dashed connector + blue savings metric + navy pill Play button)
            ElevatedWhiteCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = FormatUtils.formatBytes(src.fileSizeBytes),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "ORIGINAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DashedConnector(modifier = Modifier.weight(1f).padding(horizontal = 12.dp))

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = FormatUtils.formatBytes(result.outputSizeBytes),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "SAVED",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = DividerLine)
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = result.outputFileName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (savingsPct != null) {
                            Text(
                                text = savingsPct,
                                style = MaterialTheme.typography.titleLarge,
                                color = RoyalBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Button(
                            onClick = onPlayVideo,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("play_video_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.result_play),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Card 2: Specs Comparison Ticket Card
            ElevatedWhiteCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "${src.displayWidth}×${src.displayHeight}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${FormatUtils.formatFps(src.fpsExact)} fps · ${src.videoCodecLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DashedConnector(modifier = Modifier.weight(1f).padding(horizontal = 10.dp))

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${result.outputWidth}×${result.outputHeight}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${result.outputFps} fps · ${result.outputCodecLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = DividerLine)
                Spacer(Modifier.height(12.dp))

                SpecRow(
                    label = stringResource(R.string.result_bitrate),
                    value = "${FormatUtils.formatBitrateCompact(src.totalBitrateBps.takeIf { it > 0L } ?: src.videoBitrateBps)} → ${FormatUtils.formatBitrateCompact(result.outputBitrateBps)}"
                )
                SpecRow(
                    label = stringResource(R.string.result_time),
                    value = "${FormatUtils.formatElapsedSeconds(result.elapsedMs)} · ${String.format(Locale.US, "%.1f× real-time", result.averageSpeedMultiplier)}"
                )
                SpecRow(
                    label = "Hardware Encoder",
                    value = result.encoderComponentName
                )
            }

            // Secondary Actions
            OutlinedButton(
                onClick = onShareVideo,
                shape = CircleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("share_video_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.result_share),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            TextButton(
                onClick = onConvertAnother,
                modifier = Modifier.testTag("convert_another_button")
            ) {
                Text(
                    text = stringResource(R.string.result_convert_another),
                    style = MaterialTheme.typography.labelLarge,
                    color = RoyalBlue
                )
            }
        }
    }
}

@Composable
private fun DashedConnector(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(2.dp)
        ) {
            drawLine(
                color = SlateMuted,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 3f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            )
        }
        Icon(
            imageVector = Icons.Rounded.Bolt,
            contentDescription = null,
            tint = RoyalBlue,
            modifier = Modifier.size(16.dp)
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(2.dp)
        ) {
            drawLine(
                color = SlateMuted,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 3f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            )
        }
    }
}

@Composable
private fun SpecRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
