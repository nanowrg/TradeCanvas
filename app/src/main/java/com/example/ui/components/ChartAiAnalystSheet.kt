package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.ChartContextSummary
import com.example.data.repository.GeminiChatTurn
import com.example.data.repository.GeminiRole
import com.example.i18n.LocalStrings
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.LocalDegenColors

@Composable
fun ChartAiAnalystSheet(
    contextSummary: ChartContextSummary,
    messages: List<GeminiChatTurn>,
    isLoading: Boolean,
    errorMessage: String?,
    onSendPrompt: (String) -> Unit,
    onRetry: () -> Unit,
    onClearChat: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onDismiss() }
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    var draftPrompt by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, isLoading) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val quickPrompts = listOf(
        strings.aiQuickPromptTrend,
        strings.aiQuickPromptLevels,
        strings.aiQuickPromptIndicators,
        strings.aiQuickPromptRisk
    )

    val geminiBorderBrush = Brush.horizontalGradient(
        colors = listOf(
            palette.accent.copy(alpha = 0.72f),
            InfoBlue.copy(alpha = 0.72f),
            palette.accent.copy(alpha = 0.55f)
        )
    )

    val submitDraft: () -> Unit = {
        val cleaned = draftPrompt.trim()
        if (cleaned.isNotEmpty() && !isLoading) {
            onSendPrompt(cleaned)
            draftPrompt = ""
        }
    }

    Surface(
        color = palette.surface.copy(alpha = 0.88f),
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 8.dp,
        shadowElevation = 10.dp,
        modifier = modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .imePadding()
            .border(1.2.dp, geminiBorderBrush, RoundedCornerShape(18.dp))
            .testTag("chart_ai_analyst_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // Compact Gemini header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(palette.accent.copy(alpha = 0.25f), InfoBlue.copy(alpha = 0.25f))
                                )
                            )
                            .border(1.dp, InfoBlue.copy(alpha = 0.55f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = strings.aiAnalystTitle,
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.aiAnalystTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${contextSummary.symbolLabel} · ${contextSummary.timeframeLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = InfoBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (messages.isNotEmpty()) {
                        IconButton(
                            onClick = onClearChat,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("ai_analyst_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = strings.aiAnalystClearDesc,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_ai_analyst_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Read-only context chips strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ContextPill("${contextSummary.candleCount} ${strings.aiContextCandlesLabel}")
                ContextPill("${contextSummary.activeIndicatorCount} ${strings.aiContextIndicatorsLabel}")
                ContextPill("${contextSummary.drawingCount} ${strings.aiContextDrawingsLabel}")
                if (contextSummary.activeCustomScriptCount > 0) {
                    ContextPill("${contextSummary.activeCustomScriptCount} ${strings.aiContextScriptsLabel}")
                }
            }

            HorizontalDivider(color = palette.border.copy(alpha = 0.6f))

            // Conversation list (leaves upper chart unobstructed)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 124.dp, max = 220.dp)
                    .padding(vertical = 6.dp)
            ) {
                if (messages.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.aiAnalystEmptyHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickPrompts.forEachIndexed { idx, promptLabel ->
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .testTag("ai_quick_prompt_$idx")
                                        .heightIn(min = 34.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(palette.card.copy(alpha = 0.85f))
                                        .border(1.dp, InfoBlue.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                        .clickable(enabled = !isLoading) { onSendPrompt(promptLabel) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = promptLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_analyst_messages_list")
                    ) {
                        items(messages, key = { it.id }) { turn ->
                            val isUser = turn.role == GeminiRole.USER
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                            ) {
                                Box(
                                    modifier = Modifier
                                        .widthIn(max = 360.dp)
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = 14.dp,
                                                topEnd = 14.dp,
                                                bottomStart = if (isUser) 14.dp else 4.dp,
                                                bottomEnd = if (isUser) 4.dp else 14.dp
                                            )
                                        )
                                        .background(
                                            if (isUser) palette.accentDim.copy(alpha = 0.92f)
                                            else palette.bgVoid.copy(alpha = 0.85f)
                                        )
                                        .border(
                                            1.dp,
                                            if (isUser) palette.accent.copy(alpha = 0.55f) else palette.border,
                                            RoundedCornerShape(
                                                topStart = 14.dp,
                                                topEnd = 14.dp,
                                                bottomStart = if (isUser) 14.dp else 4.dp,
                                                bottomEnd = if (isUser) 4.dp else 14.dp
                                            )
                                        )
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    if (isUser) {
                                        Text(
                                            text = turn.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textPrimary
                                        )
                                    } else {
                                        SelectionContainer {
                                            Text(
                                                text = turn.text,
                                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                                color = palette.textPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("ai_analyst_thinking_row")
                ) {
                    CircularProgressIndicator(
                        color = palette.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = strings.aiAnalystThinking,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.bear.copy(alpha = 0.14f))
                        .border(1.dp, palette.bear.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("ai_analyst_error_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = palette.bear,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.bear,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = onRetry,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("ai_analyst_retry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = strings.aiAnalystRetryBtn,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Prompt input row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = draftPrompt,
                    onValueChange = { draftPrompt = it },
                    placeholder = {
                        Text(
                            text = strings.aiAnalystPromptHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submitDraft() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        focusedContainerColor = palette.bgVoid.copy(alpha = 0.72f),
                        unfocusedContainerColor = palette.bgVoid.copy(alpha = 0.62f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    textStyle = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_analyst_prompt_input")
                )

                val canSend = draftPrompt.isNotBlank() && !isLoading
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (canSend) palette.accent else palette.card)
                        .border(
                            1.dp,
                            if (canSend) palette.accent else palette.border,
                            CircleShape
                        )
                        .clickable(enabled = canSend) { submitDraft() }
                        .testTag("ai_analyst_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = strings.aiAnalystSendDesc,
                        tint = if (canSend) palette.onAccent else palette.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ContextPill(label: String) {
    val palette = LocalDegenColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(palette.bgVoid.copy(alpha = 0.75f))
            .border(1.dp, palette.border.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = palette.textSecondary
        )
    }
}
