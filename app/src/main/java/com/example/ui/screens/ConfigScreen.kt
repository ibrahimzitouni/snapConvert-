package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BitrateModeOption
import com.example.data.FormatUtils
import com.example.data.HardwareCodecInfo
import com.example.data.HdrHandlingOption
import com.example.data.ResolutionPreset
import com.example.ui.ConversionConfig
import com.example.ui.components.BitrateInputDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioCard
import com.example.ui.components.minimalChipColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConfigScreen(
    config: ConversionConfig,
    availableCodecs: List<HardwareCodecInfo>,
    onBack: () -> Unit,
    onChangeVideo: () -> Unit,
    onSelectCodec: (HardwareCodecInfo) -> Unit,
    onSelectResolution: (ResolutionPreset) -> Unit,
    onTargetFpsChange: (Int) -> Unit,
    onTargetBitrateChange: (Int) -> Unit,
    onBitratePercentSelected: (Float) -> Unit,
    onBitrateModeChange: (BitrateModeOption) -> Unit,
    onRemoveAudioChange: (Boolean) -> Unit,
    onHdrHandlingChange: (HdrHandlingOption) -> Unit,
    onStartConversion: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showBitrateDialog by remember { mutableStateOf(false) }
    val metadata = config.metadata
    val estimatedBytes = config.estimatedOutputBytes
    val savingsText = if (metadata.fileSizeBytes > 0L) {
        FormatUtils.formatSavingsPercent(metadata.fileSizeBytes, estimatedBytes)
    } else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
        ) {
            // Minimal top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("config_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back_home),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                TextButton(
                    onClick = onChangeVideo,
                    modifier = Modifier.testTag("change_video_button")
                ) {
                    Text(
                        text = stringResource(R.string.config_change_video),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Scrollable configuration workspace
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Source Video Summary
                StudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            if (metadata.thumbnail != null) {
                                Image(
                                    bitmap = metadata.thumbnail.asImageBitmap(),
                                    contentDescription = stringResource(R.string.cd_video_thumbnail),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Movie,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = metadata.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append("${metadata.displayWidth}×${metadata.displayHeight}")
                                    append(" · ${FormatUtils.formatFps(metadata.fpsExact)} fps")
                                    append(" · ${FormatUtils.formatDuration(metadata.durationMs)}")
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = buildString {
                                    if (metadata.fileSizeBytes > 0L) {
                                        append(FormatUtils.formatBytes(metadata.fileSizeBytes))
                                        append(" · ")
                                    }
                                    append(FormatUtils.formatBitrate(metadata.videoBitrateBps))
                                    append(" · ${metadata.videoCodecLabel}")
                                    if (metadata.isHdr) append(" · ${metadata.hdrLabel}")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 2. Output Codec Selector (clean hairline-divided list)
                StudioCard {
                    SectionHeader(
                        title = stringResource(R.string.config_section_codec),
                        badgeText = "Hardware only"
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        availableCodecs.forEach { codec ->
                            val selected = codec.componentName == config.selectedCodec.componentName
                            Surface(
                                onClick = { onSelectCodec(codec) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("codec_option_${codec.codecFamily.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = buildString {
                                                append(codec.displayName)
                                                if (codec.supports10BitHdr) append("  ·  10-bit")
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = codec.componentName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Resolution Selector
                StudioCard {
                    SectionHeader(
                        title = stringResource(R.string.config_section_resolution),
                        badgeText = "${config.alignedDimensions.width}×${config.alignedDimensions.height}"
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        ResolutionPreset.entries.forEach { preset ->
                            val isHigherThanSource = preset.shortSidePx != null &&
                                preset.shortSidePx > metadata.shortSidePx
                            val isSelected = preset == config.selectedResolution
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectResolution(preset) },
                                enabled = !isHigherThanSource,
                                label = {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                colors = minimalChipColors(),
                                modifier = Modifier.testTag("resolution_chip_${preset.name.lowercase()}")
                            )
                        }
                    }
                }

                // 4. Frame Rate Control (1 FPS to Original FPS)
                StudioCard {
                    val maxFps = metadata.fpsRounded.coerceAtLeast(1)
                    SectionHeader(
                        title = stringResource(R.string.config_section_fps),
                        badgeText = "${config.targetFps} fps",
                        badgeColor = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(
                            R.string.config_fps_summary,
                            FormatUtils.formatFps(metadata.fpsExact),
                            config.targetFps
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onTargetFpsChange(config.targetFps - 1) },
                            enabled = config.targetFps > 1,
                            modifier = Modifier.testTag("fps_decrease_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = stringResource(R.string.cd_decrease_fps),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Slider(
                            value = config.targetFps.toFloat(),
                            onValueChange = { onTargetFpsChange(it.toInt().coerceIn(1, maxFps)) },
                            valueRange = 1f..maxFps.toFloat().coerceAtLeast(1.01f),
                            steps = if (maxFps > 2) maxFps - 2 else 0,
                            enabled = maxFps > 1,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                activeTickColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f),
                                inactiveTickColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("fps_slider")
                        )

                        IconButton(
                            onClick = { onTargetFpsChange(config.targetFps + 1) },
                            enabled = config.targetFps < maxFps,
                            modifier = Modifier.testTag("fps_increase_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_increase_fps),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    val presets = remember(maxFps) {
                        listOf(1, 5, 15, 24, 30, 60).filter { it < maxFps }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        presets.forEach { fpsPreset ->
                            FilterChip(
                                selected = config.targetFps == fpsPreset,
                                onClick = { onTargetFpsChange(fpsPreset) },
                                label = { Text("$fpsPreset", style = MaterialTheme.typography.labelMedium) },
                                colors = minimalChipColors(),
                                modifier = Modifier.testTag("fps_preset_$fpsPreset")
                            )
                        }
                        FilterChip(
                            selected = config.targetFps == maxFps,
                            onClick = { onTargetFpsChange(maxFps) },
                            label = {
                                Text(
                                    text = stringResource(R.string.config_original),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            colors = minimalChipColors(),
                            modifier = Modifier.testTag("fps_preset_original")
                        )
                    }
                }

                // 5. Video Bitrate Control
                StudioCard {
                    SectionHeader(
                        title = stringResource(R.string.config_section_bitrate),
                        badgeText = "Orig: ${FormatUtils.formatBitrate(metadata.videoBitrateBps)}"
                    )
                    Spacer(Modifier.height(10.dp))

                    // Clean tap-to-edit bitrate readout
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showBitrateDialog = true }
                            .testTag("target_bitrate_edit_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.config_bitrate_target_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = FormatUtils.formatBitrate(config.targetVideoBitrateBps.toLong()),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Edit",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.cd_edit_bitrate),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    val sliderFraction = FormatUtils.bitrateToSlider(
                        bitrateBps = config.targetVideoBitrateBps.toLong(),
                        minBps = config.minSelectableBitrateBps,
                        maxBps = config.maxSelectableBitrateBps
                    )
                    Slider(
                        value = sliderFraction,
                        onValueChange = { fraction ->
                            val newBps = FormatUtils.sliderToBitrate(
                                fraction = fraction,
                                minBps = config.minSelectableBitrateBps,
                                maxBps = config.maxSelectableBitrateBps
                            )
                            onTargetBitrateChange(newBps)
                        },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bitrate_slider")
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val pctOptions = listOf(
                            0.10f to "10%",
                            0.25f to "25%",
                            0.50f to "50%",
                            0.75f to "75%",
                            1.00f to stringResource(R.string.config_match_original)
                        )
                        pctOptions.forEach { (pct, label) ->
                            val targetForPct = (metadata.videoBitrateBps * pct).toLong()
                            val isClose = kotlin.math.abs(config.targetVideoBitrateBps - targetForPct) <
                                (metadata.videoBitrateBps * 0.02).coerceAtLeast(15_000.0)
                            FilterChip(
                                selected = isClose,
                                onClick = { onBitratePercentSelected(pct) },
                                label = { Text(label, style = MaterialTheme.typography.bodySmall) },
                                colors = minimalChipColors(),
                                modifier = Modifier.testTag("bitrate_pct_${(pct * 100).toInt()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.config_est_size_label),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "~${FormatUtils.formatBytes(estimatedBytes)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (savingsText != null) {
                                Text(
                                    text = savingsText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 6. Options
                StudioCard {
                    SectionHeader(title = stringResource(R.string.config_section_options))
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.config_bitrate_mode),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = config.bitrateMode == BitrateModeOption.VBR,
                                onClick = { onBitrateModeChange(BitrateModeOption.VBR) },
                                label = { Text(stringResource(R.string.config_bitrate_vbr)) },
                                colors = minimalChipColors(),
                                modifier = Modifier.testTag("mode_vbr_chip")
                            )
                            FilterChip(
                                selected = config.bitrateMode == BitrateModeOption.CBR,
                                onClick = { onBitrateModeChange(BitrateModeOption.CBR) },
                                enabled = config.selectedCodec.supportsCbr,
                                label = { Text(stringResource(R.string.config_bitrate_cbr)) },
                                colors = minimalChipColors(),
                                modifier = Modifier.testTag("mode_cbr_chip")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.config_audio_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (metadata.hasAudio) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = !config.removeAudio,
                                    onClick = { onRemoveAudioChange(false) },
                                    label = { Text(stringResource(R.string.config_audio_keep)) },
                                    colors = minimalChipColors(),
                                    modifier = Modifier.testTag("audio_keep_chip")
                                )
                                FilterChip(
                                    selected = config.removeAudio,
                                    onClick = { onRemoveAudioChange(true) },
                                    label = { Text(stringResource(R.string.config_audio_remove)) },
                                    colors = minimalChipColors(),
                                    modifier = Modifier.testTag("audio_remove_chip")
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.config_audio_none),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (metadata.isHdr) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.config_hdr_label),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = config.effectiveHdrHandling == HdrHandlingOption.TONE_MAP_TO_SDR,
                                    onClick = { onHdrHandlingChange(HdrHandlingOption.TONE_MAP_TO_SDR) },
                                    label = { Text(stringResource(R.string.config_hdr_tonemap)) },
                                    colors = minimalChipColors(),
                                    modifier = Modifier.testTag("hdr_tonemap_chip")
                                )
                                FilterChip(
                                    selected = config.effectiveHdrHandling == HdrHandlingOption.KEEP_HDR,
                                    onClick = { onHdrHandlingChange(HdrHandlingOption.KEEP_HDR) },
                                    enabled = config.selectedCodec.supports10BitHdr,
                                    label = { Text(stringResource(R.string.config_hdr_keep)) },
                                    colors = minimalChipColors(),
                                    modifier = Modifier.testTag("hdr_keep_chip")
                                )
                            }
                        }
                        if (!config.selectedCodec.supports10BitHdr) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.config_hdr_tonemap_forced),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
            }

            // Sticky minimal bottom CTA
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${config.selectedCodec.codecFamily.shortLabel} · ${config.alignedDimensions.width}×${config.alignedDimensions.height} · ${config.targetFps} fps",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "~${FormatUtils.formatBytes(estimatedBytes)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = onStartConversion,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(vertical = 15.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_conversion_button")
                    ) {
                        Text(
                            text = "Convert Video",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }

    if (showBitrateDialog) {
        BitrateInputDialog(
            currentBitrateBps = config.targetVideoBitrateBps,
            minBitrateBps = config.minSelectableBitrateBps,
            maxBitrateBps = config.selectedCodec.maxBitrateBps.toLong(),
            onDismiss = { showBitrateDialog = false },
            onApply = { newBps ->
                showBitrateDialog = false
                onTargetBitrateChange(newBps)
            }
        )
    }
}
