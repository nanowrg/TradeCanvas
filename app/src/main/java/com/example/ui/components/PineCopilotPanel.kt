package com.example.ui.components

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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.remember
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
import com.example.data.local.PineScriptEntity
import com.example.data.repository.GeminiChatTurn
import com.example.data.repository.GeminiRole
import com.example.data.repository.PineCopilotEngine
import com.example.i18n.LocalStrings
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalDegenColors
import com.example.ui.theme.WarnOrange

data class PineCopilotUiState(
    val hasActiveGeminiKey: Boolean = false,
    val activeScriptId: String? = null,
    val messages: List<GeminiChatTurn> = emptyList(),
    val generatedCode: String? = null,
    val pendingErrors: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val showSaveDraftOption: Boolean = false,
    val draftWithErrorIds: Set<String> = emptySet()
)

data class PineCopilotCallbacks(
    val onOpenCopilot: (scriptId: String, title: String, currentCode: String) -> Unit = { _, _, _ -> },
    val onCloseCopilot: (scriptId: String, title: String, currentCode: String) -> Unit = { _, _, _ -> },
    val onSyncManualCode: (scriptId: String, title: String, code: String) -> Unit = { _, _, _ -> },
    val onSendPrompt: (scriptId: String, title: String, currentCode: String, prompt: String) -> Unit = { _, _, _, _ -> },
    val onRequestAutoFix: (scriptId: String, title: String, currentCode: String, explicitErrors: List<String>) -> Unit = { _, _, _, _ -> },
    val onPublishScript: (
        scriptId: String,
        title: String,
        code: String,
        existing: PineScriptEntity?,
        onSuccessOpenPreview: (PineScriptEntity) -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    val onSaveDraftWithErrors: (
        scriptId: String,
        title: String,
        code: String,
        existing: PineScriptEntity?,
        onSaved: () -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    val onClearSession: (scriptId: String) -> Unit = {}
)

@Composable
fun PineCopilotPanel(
    scriptTitle: String,
    currentEditorCode: String,
    copilotState: PineCopilotUiState,
    onSendPrompt: (String) -> Unit,
    onPublish: () -> Unit,
    onFixErrors: () -> Unit,
    onSaveDraftWithErrors: () -> Unit,
    onClearChat: () -> Unit,
    onSwitchToManualEditor: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    var draftPrompt by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    val messages = copilotState.messages
    val pendingErrors = copilotState.pendingErrors
    val isLoading = copilotState.isLoading
    val errorMessage = copilotState.errorMessage
    val canPublish = !isLoading &&
        (currentEditorCode.isNotBlank() || !copilotState.generatedCode.isNullOrBlank())

    LaunchedEffect(messages.size, isLoading) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val quickPrompts = listOf(
        strings.copilotQuickEma,
        strings.copilotQuickRsi,
        strings.copilotQuickStrategy,
        strings.copilotQuickBreakout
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
        color = palette.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.2.dp, geminiBorderBrush, RoundedCornerShape(16.dp))
            .testTag("pine_copilot_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Header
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
                            contentDescription = strings.copilotTitle,
                            tint = palette.accent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.copilotTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = scriptTitle.ifBlank { "Pine v6" },
                            style = MaterialTheme.typography.labelSmall,
                            color = InfoBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onSwitchToManualEditor,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("copilot_manual_edit_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = strings.copilotEditManualBtn,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (messages.isNotEmpty() || pendingErrors.isNotEmpty()) {
                        IconButton(
                            onClick = onClearChat,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("copilot_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = strings.aiAnalystClearDesc,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_pine_copilot_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = palette.border.copy(alpha = 0.6f))

            // Conversation list
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (messages.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.copilotEmptyHint,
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
                                        .testTag("copilot_quick_prompt_$idx")
                                        .heightIn(min = 34.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(palette.card)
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
                            .testTag("copilot_messages_list")
                    ) {
                        items(messages, key = { it.id }) { turn ->
                            val isUser = turn.role == GeminiRole.USER
                            val extractedCode = remember(turn.text, isUser) {
                                if (!isUser) PineCopilotEngine.extractPineCode(turn.text) else null
                            }
                            val displayText = remember(turn.text, isUser) {
                                if (isUser) {
                                    turn.text
                                } else {
                                    val stripped = turn.text
                                        .replace(Regex("```[\\s\\S]*?```"), "")
                                        .trim()
                                    stripped.ifBlank { turn.text.trim() }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                            ) {
                                Column(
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
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isUser) {
                                        Text(
                                            text = displayText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textPrimary,
                                            maxLines = 5,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        SelectionContainer {
                                            Text(
                                                text = displayText,
                                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                                color = palette.textPrimary
                                            )
                                        }
                                        if (!extractedCode.isNullOrBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(palette.accentDim)
                                                    .border(1.dp, palette.accent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                                                    .testTag("copilot_code_ready_badge")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = strings.copilotCodeReadyBadge,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = palette.accent,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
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
                        .padding(vertical = 2.dp)
                        .testTag("copilot_thinking_row")
                ) {
                    CircularProgressIndicator(
                        color = palette.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = strings.copilotThinkingMsg,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }

            // Validation / compiler error panel underneath conversation
            if (pendingErrors.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.bear.copy(alpha = 0.12f))
                        .border(1.dp, palette.bear.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .padding(8.dp)
                        .testTag("copilot_error_panel"),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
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
                                text = strings.copilotErrorsTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.bear,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Button(
                            onClick = onFixErrors,
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.bear,
                                contentColor = palette.onAccent
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 34.dp)
                                .testTag("copilot_fix_errors_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = strings.copilotFixErrorsBtn,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    pendingErrors.take(4).forEach { errLine ->
                        Text(
                            text = errLine,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp
                            ),
                            color = palette.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Quota exceeded / Network error warning + Save as Draft recovery button
            if (!errorMessage.isNullOrBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(WarnOrange.copy(alpha = 0.14f))
                        .border(1.dp, WarnOrange.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .padding(8.dp)
                        .testTag("copilot_error_banner"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = WarnOrange,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (copilotState.showSaveDraftOption) {
                        OutlinedButton(
                            onClick = onSaveDraftWithErrors,
                            enabled = !isLoading,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("copilot_save_draft_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.copilotSaveDraftBtn,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Bottom composer bar: prompt input + Send + primary Publicar button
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
                            text = strings.copilotPromptHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                        .testTag("copilot_prompt_input")
                )

                val canSend = draftPrompt.isNotBlank() && !isLoading
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (canSend) palette.card else palette.bgVoid)
                        .border(
                            1.dp,
                            if (canSend) palette.accent else palette.border,
                            CircleShape
                        )
                        .clickable(enabled = canSend) { submitDraft() }
                        .testTag("copilot_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = strings.copilotSendDesc,
                        tint = if (canSend) palette.accent else palette.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Button(
                    onClick = onPublish,
                    enabled = canPublish,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("copilot_publish_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Publish,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = strings.copilotPublishBtn,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
