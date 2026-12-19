package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import com.example.ui.components.ElevatedWhiteCard
import com.example.ui.components.NavyPillColors
import com.example.ui.components.SectionLabel
import com.example.ui.components.TitleUnderlineAccent
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SlateMuted
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConfigScreen(
    config: ConversionConfig,
    availableCodecs: List<HardwareCodecInfo>,
    onBack: () -> Unit,
    onChangeVideo: () -> Unit,
    onBrowseRawFiles: () -> Unit = onChangeVideo,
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
    var showChangeVideoMenu by remember { mutableStateOf(false) }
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
                .widthIn(max = 560.dp)
        ) {
            // Minimal top bar with back arrow & change video icon (Panel 2 style)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("config_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back_home),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Box {
                    IconButton(
                        onClick = { showChangeVideoMenu = true },
                        modifier = Modifier.testTag("change_video_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = stringResource(R.string.config_change_video),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    DropdownMenu(
                        expanded = showChangeVideoMenu,
                        onDismissRequest = { showChangeVideoMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.home_upload_title)) },
                            onClick = {
                                showChangeVideoMenu = false
                                onChangeVideo()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.home_browse_files)) },
                            onClick = {
                                showChangeVideoMenu = false
                                onBrowseRawFiles()
                            }
                        )
                    }
                }
            }


            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // 2-line Midnight Navy Title + short underline (Panel 2 signature)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Configure\nYour Export",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TitleUnderlineAccent()
                }

                // Compact source video summary (thumbnail, filename, duration)
                ElevatedWhiteCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp))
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
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = metadata.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(FormatUtils.formatDuration(metadata.durationMs))
                                    if (metadata.fileSizeBytes > 0L) {
                                        append(" · ")
                                        append(FormatUtils.formatBytes(metadata.fileSizeBytes))
                                    }
                                    if (metadata.isHdr) {
                                        append(" · ")
                                        append(metadata.hdrLabel)
                                    }
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Icon-labeled Codec selector row (inspired by Flight / Train / Hotel)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    availableCodecs.forEach { codec ->
                        val selected = codec.componentName == config.selectedCodec.componentName
                        val tint = if (selected) MaterialTheme.colorScheme.primary else SlateMuted
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectCodec(codec) }
                                .padding(horizontal = 4.dp, vertical = 10.dp)
                                .testTag("codec_option_${codec.codecFamily.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Rounded.Memory else Icons.Rounded.Movie,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = codec.codecFamily.shortLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = tint
                            )
                        }
                    }
                }

                // Full-pill Navy Resolution Chips (inspired by Roundtrip / One Way / Multi-City)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ResolutionPreset.entries.forEach { preset ->
                        val isHigherThanSource = preset.shortSidePx != null &&
                            preset.shortSidePx > metadata.shortSidePx
                        val isSelected = preset == config.selectedResolution
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectResolution(preset) },
                            enabled = !isHigherThanSource,
                            shape = CircleShape,
                            border = null,
                            label = {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            },
                            colors = NavyPillColors(),
                            modifier = Modifier.testTag("resolution_chip_${preset.name.lowercase()}")
                        )
                    }
                }

                // Iconic solid Royal Blue Summary Card (inspired by From / To / Departure / Return card!)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = RoyalBlue,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            BlueCardField(
                                label = "Source",
                                value = "${metadata.displayWidth}×${metadata.displayHeight}",
                                subValue = "${FormatUtils.formatFps(metadata.fpsExact)} fps · ${metadata.videoCodecLabel}",
                                modifier = Modifier.weight(1f)
                            )
                            BlueCardField(
                                label = "Output",
                                value = "${config.alignedDimensions.width}×${config.alignedDimensions.height}",
                                subValue = "${config.targetFps} fps · ${config.selectedCodec.codecFamily.shortLabel}",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            BlueCardField(
                                label = "Original Bitrate",
                                value = FormatUtils.formatBitrate(metadata.videoBitrateBps),
                                subValue = if (metadata.fileSizeBytes > 0L) FormatUtils.formatBytes(metadata.fileSizeBytes) else FormatUtils.formatDuration(metadata.durationMs),
                                modifier = Modifier.weight(1f)
                            )
                            BlueCardField(
                                label = "Target Bitrate",
                                value = FormatUtils.formatBitrate(config.targetVideoBitrateBps.toLong()),
                                subValue = "Tap to edit",
                                showEditIcon = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showBitrateDialog = true }
                                    .testTag("target_bitrate_edit_card")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            BlueCardField(
                                label = "Est. Size",
                                value = "~${FormatUtils.formatBytes(estimatedBytes)}",
                                subValue = savingsText,
                                modifier = Modifier.weight(1f)
                            )
                            BlueCardField(
                                label = "Hardware Encoder",
                                value = if (config.selectedCodec.isQualcomm) "Qualcomm HW" else "Hardware HW",
                                subValue = config.selectedCodec.componentName,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Frame Rate Control card
                ElevatedWhiteCard {
                    val maxFps = metadata.fpsRounded.coerceAtLeast(1)
                    SectionLabel(
                        title = stringResource(R.string.config_section_fps),
                        trailing = "${config.targetFps} fps"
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
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = config.targetFps.toFloat(),
                            onValueChange = { onTargetFpsChange(it.roundToInt().coerceIn(1, maxFps)) },
                            valueRange = 1f..maxFps.toFloat().coerceAtLeast(1.01f),
                            enabled = maxFps > 1,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = RoyalBlue,
                                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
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
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    val presets = remember(maxFps) {
                        listOf(1, 5, 15, 24, 30, 60).filter { it < maxFps }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        presets.forEach { fpsPreset ->
                            FilterChip(
                                selected = config.targetFps == fpsPreset,
                                onClick = { onTargetFpsChange(fpsPreset) },
                                shape = CircleShape,
                                border = null,
                                label = { Text("$fpsPreset fps") },
                                colors = NavyPillColors(),
                                modifier = Modifier.testTag("fps_preset_$fpsPreset")
                            )
                        }
                        FilterChip(
                            selected = config.targetFps == maxFps,
                            onClick = { onTargetFpsChange(maxFps) },
                            shape = CircleShape,
                            border = null,
                            label = { Text(stringResource(R.string.config_original)) },
                            colors = NavyPillColors(),
                            modifier = Modifier.testTag("fps_preset_original")
                        )
                    }
                }

                // Bitrate Slider & % Chips card
                ElevatedWhiteCard {
                    SectionLabel(
                        title = stringResource(R.string.config_section_bitrate),
                        trailing = FormatUtils.formatBitrate(config.targetVideoBitrateBps.toLong())
                    )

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
                            activeTrackColor = RoyalBlue,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bitrate_slider")
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                shape = CircleShape,
                                border = null,
                                label = { Text(label) },
                                colors = NavyPillColors(),
                                modifier = Modifier.testTag("bitrate_pct_${(pct * 100).toInt()}")
                            )
                        }
                    }
                }

                // Compact Options Card
                ElevatedWhiteCard {
                    SectionLabel(title = stringResource(R.string.config_section_options))
                    Spacer(Modifier.height(8.dp))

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
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilterChip(
                                selected = config.bitrateMode == BitrateModeOption.VBR,
                                onClick = { onBitrateModeChange(BitrateModeOption.VBR) },
                                shape = CircleShape,
                                border = null,
                                label = { Text(stringResource(R.string.config_bitrate_vbr)) },
                                colors = NavyPillColors(),
                                modifier = Modifier.testTag("mode_vbr_chip")
                            )
                            FilterChip(
                                selected = config.bitrateMode == BitrateModeOption.CBR,
                                onClick = { onBitrateModeChange(BitrateModeOption.CBR) },
                                enabled = config.selectedCodec.supportsCbr,
                                shape = CircleShape,
                                border = null,
                                label = { Text(stringResource(R.string.config_bitrate_cbr)) },
                                colors = NavyPillColors(),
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
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                FilterChip(
                                    selected = !config.removeAudio,
                                    onClick = { onRemoveAudioChange(false) },
                                    shape = CircleShape,
                                    border = null,
                                    label = { Text(stringResource(R.string.config_audio_keep)) },
                                    colors = NavyPillColors(),
                                    modifier = Modifier.testTag("audio_keep_chip")
                                )
                                FilterChip(
                                    selected = config.removeAudio,
                                    onClick = { onRemoveAudioChange(true) },
                                    shape = CircleShape,
                                    border = null,
                                    label = { Text(stringResource(R.string.config_audio_remove)) },
                                    colors = NavyPillColors(),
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
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                FilterChip(
                                    selected = config.effectiveHdrHandling == HdrHandlingOption.TONE_MAP_TO_SDR,
                                    onClick = { onHdrHandlingChange(HdrHandlingOption.TONE_MAP_TO_SDR) },
                                    shape = CircleShape,
                                    border = null,
                                    label = { Text(stringResource(R.string.config_hdr_tonemap)) },
                                    colors = NavyPillColors(),
                                    modifier = Modifier.testTag("hdr_tonemap_chip")
                                )
                                FilterChip(
                                    selected = config.effectiveHdrHandling == HdrHandlingOption.KEEP_HDR,
                                    onClick = { onHdrHandlingChange(HdrHandlingOption.KEEP_HDR) },
                                    enabled = config.selectedCodec.supports10BitHdr,
                                    shape = CircleShape,
                                    border = null,
                                    label = { Text(stringResource(R.string.config_hdr_keep)) },
                                    colors = NavyPillColors(),
                                    modifier = Modifier.testTag("hdr_keep_chip")
                                )
                            }
                        }
                        if (!config.selectedCodec.supports10BitHdr) {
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

            // Full-pill Midnight Navy CTA button anchored at bottom (Panel 2 signature)
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 24.dp, vertical = 14.dp)
                ) {
                    Button(
                        onClick = onStartConversion,
                        shape = CircleShape,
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
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = RoyalBlue,
                            modifier = Modifier.size(20.dp)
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
            maxBitrateBps = config.maxSelectableBitrateBps,
            onDismiss = { showBitrateDialog = false },
            onApply = { newBps ->
                showBitrateDialog = false
                onTargetBitrateChange(newBps)
            }
        )
    }
}

@Composable
private fun BlueCardField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    subValue: String? = null,
    showEditIcon: Boolean = false
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite.copy(alpha = 0.78f),
                maxLines = 1
            )
            if (showEditIcon) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.cd_edit_bitrate),
                    tint = PureWhite.copy(alpha = 0.85f),
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = PureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!subValue.isNullOrBlank()) {
            Text(
                text = subValue,
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(3.dp))
        HorizontalDivider(color = PureWhite.copy(alpha = 0.42f), thickness = 1.dp)
    }
}
