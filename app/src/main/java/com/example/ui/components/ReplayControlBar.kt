package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.pine.PineTechnicalLib
import com.example.i18n.LocalStrings
import com.example.ui.theme.LocalDegenColors
import com.example.viewmodel.ReplayState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ReplayControlBar(
    replay: ReplayState,
    onStepForward: () -> Unit,
    onTogglePlay: () -> Unit,
    onCycleSpeed: () -> Unit,
    onExitReplay: () -> Unit,
    modifier: Modifier = Modifier,
    onStepBackward: () -> Unit = {},
    onJumpToBar: (Int) -> Unit = {},
    currentBarTimeMs: Long? = null,
    currentBarClose: Double? = null,
    minTick: Double = 0.01,
    onRePickCut: () -> Unit = {}
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val minBar = 30.coerceAtMost((replay.totalBars - 1).coerceAtLeast(0))
    val maxBar = (replay.totalBars - 1).coerceAtLeast(minBar)
    val dateFormatter = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }
    val formattedTime = remember(currentBarTimeMs) {
        currentBarTimeMs?.let { dateFormatter.format(Date(it)) }
    }
    val formattedClose = remember(currentBarClose, minTick) {
        currentBarClose?.let { PineTechnicalLib.formatPrice(it, minTick) }
    }

    Surface(
        color = palette.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 6.dp,
        modifier = modifier
            .widthIn(max = 520.dp)
            .border(1.dp, palette.accent.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${strings.replayBarLabel} ${replay.cursorIndex + 1}/${replay.totalBars}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent
                )
                if (formattedTime != null || formattedClose != null) {
                    Text(
                        text = listOfNotNull(formattedTime, formattedClose).joinToString("  ·  "),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = palette.textSecondary,
                        modifier = Modifier.testTag("replay_current_timestamp")
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                val canStepBack = replay.cursorIndex > minBar
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .testTag("replay_step_back_button")
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.card)
                        .clickable(enabled = canStepBack) { onStepBackward() }
                        .padding(horizontal = 8.dp, vertical = 9.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = strings.replayStepBack,
                        tint = if (canStepBack) palette.textPrimary else palette.textMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier
                        .testTag("replay_play_pause_button")
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.accent)
                ) {
                    Icon(
                        imageVector = if (replay.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (replay.isPlaying) strings.replayPause else strings.replayPlay,
                        tint = palette.onAccent
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .testTag("replay_step_forward_button")
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.card)
                        .clickable { onStepForward() }
                        .padding(horizontal = 8.dp, vertical = 9.dp)
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = strings.replayStep, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(2.dp))
                    Text(strings.replayStep, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                }

                Text(
                    text = "${replay.speedMultiplier}x",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textSecondary,
                    modifier = Modifier
                        .testTag("replay_speed_button")
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.card)
                        .clickable { onCycleSpeed() }
                        .padding(horizontal = 9.dp, vertical = 9.dp)
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .testTag("replay_repick_button")
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.card)
                        .clickable { onRePickCut() }
                        .padding(horizontal = 8.dp, vertical = 9.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCut,
                        contentDescription = strings.replayRepickDesc,
                        tint = palette.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                IconButton(
                    onClick = onExitReplay,
                    modifier = Modifier
                        .testTag("replay_exit_button")
                        .minimumInteractiveComponentSize()
                        .size(38.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = strings.replayExit, tint = palette.bear)
                }
            }

            if (maxBar > minBar) {
                Slider(
                    value = replay.cursorIndex.coerceIn(minBar, maxBar).toFloat(),
                    onValueChange = { raw ->
                        val target = raw.roundToInt().coerceIn(minBar, maxBar)
                        if (target != replay.cursorIndex) {
                            onJumpToBar(target)
                        }
                    },
                    valueRange = minBar.toFloat()..maxBar.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent,
                        activeTrackColor = palette.accent,
                        inactiveTrackColor = palette.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .testTag("replay_scrubber_slider")
                )
            }
        }
    }
}
