package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.repository.TelegramTestResult
import com.example.data.security.TelegramConfigState
import com.example.i18n.LocalStrings
import com.example.ui.theme.LocalDegenColors

@Composable
fun TelegramIntegrationCard(
    config: TelegramConfigState,
    isTesting: Boolean,
    testResult: TelegramTestResult?,
    onSaveConfig: (rawToken: String?, rawChatId: String, enabled: Boolean) -> Boolean,
    onSetEnabled: (Boolean) -> Unit,
    onClearConfig: () -> Unit,
    onTestConnection: (draftToken: String?, draftChatId: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current

    var tokenDraft by remember { mutableStateOf("") }
    var chatIdDraft by remember(config.chatId) { mutableStateOf(config.chatId) }
    var revealToken by remember { mutableStateOf(false) }

    val tgBrandColor = Color(0xFF229ED9)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("telegram_integration_card")
            .clip(RoundedCornerShape(10.dp))
            .background(palette.card)
            .border(
                1.dp,
                if (config.isConfigured) palette.bull.copy(alpha = 0.45f) else palette.border,
                RoundedCornerShape(10.dp)
            )
            .padding(12.dp)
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
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = strings.telegramSectionTitle,
                    tint = tgBrandColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = strings.telegramSectionTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (config.isConfigured) palette.bull.copy(alpha = 0.16f) else palette.bgVoid)
                    .border(
                        1.dp,
                        if (config.isConfigured) palette.bull.copy(alpha = 0.55f) else palette.border,
                        RoundedCornerShape(6.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (config.isConfigured) strings.telegramStatusActive else strings.telegramStatusInactive,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (config.isConfigured) palette.bull else palette.textSecondary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("telegram_status_badge")
                )
            }
        }

        if (config.hasToken && config.maskedToken.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${strings.telegramBotTokenLabel}: ${config.maskedToken}",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = strings.telegramEnabledLabel,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textPrimary
            )
            Switch(
                checked = config.enabled,
                onCheckedChange = { onSetEnabled(it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onAccent,
                    checkedTrackColor = palette.accent
                ),
                modifier = Modifier.testTag("telegram_enabled_switch")
            )
        }

        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = tokenDraft,
            onValueChange = { tokenDraft = it },
            label = { Text(strings.telegramBotTokenLabel, style = MaterialTheme.typography.labelSmall) },
            placeholder = {
                Text(
                    text = if (config.hasToken && config.maskedToken.isNotBlank()) config.maskedToken else strings.telegramBotTokenHint,
                    color = palette.textMuted
                )
            },
            singleLine = true,
            visualTransformation = if (revealToken) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = { revealToken = !revealToken }) {
                    Icon(
                        imageVector = if (revealToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = strings.telegramBotTokenLabel,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = tgBrandColor,
                unfocusedBorderColor = palette.border,
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("telegram_bot_token_input")
        )

        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = chatIdDraft,
            onValueChange = { chatIdDraft = it },
            label = { Text(strings.telegramChatIdLabel, style = MaterialTheme.typography.labelSmall) },
            placeholder = { Text(strings.telegramChatIdHint, color = palette.textMuted) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = tgBrandColor,
                unfocusedBorderColor = palette.border,
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("telegram_chat_id_input")
        )

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    val saved = onSaveConfig(tokenDraft.takeIf { it.isNotBlank() }, chatIdDraft, true)
                    if (saved) {
                        tokenDraft = ""
                        revealToken = false
                    }
                },
                enabled = (tokenDraft.isNotBlank() || config.hasToken) && chatIdDraft.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                modifier = Modifier
                    .weight(1f)
                    .testTag("telegram_save_button")
            ) {
                Text(strings.telegramSaveBtn, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = {
                    onTestConnection(tokenDraft.takeIf { it.isNotBlank() }, chatIdDraft.takeIf { it.isNotBlank() })
                },
                enabled = !isTesting && (tokenDraft.isNotBlank() || config.hasToken) && (chatIdDraft.isNotBlank() || config.chatId.isNotBlank()),
                modifier = Modifier
                    .weight(1f)
                    .testTag("telegram_test_button")
            ) {
                if (isTesting) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 1.6.dp, color = tgBrandColor)
                    Spacer(Modifier.width(6.dp))
                }
                Text(strings.telegramTestBtn, style = MaterialTheme.typography.labelSmall, color = tgBrandColor, fontWeight = FontWeight.Bold)
            }

            if (config.hasToken || config.chatId.isNotBlank()) {
                IconButton(
                    onClick = {
                        tokenDraft = ""
                        chatIdDraft = ""
                        revealToken = false
                        onClearConfig()
                    },
                    modifier = Modifier.testTag("telegram_clear_button")
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = strings.telegramClearBtn, tint = palette.bear, modifier = Modifier.size(18.dp))
                }
            }
        }

        if (testResult != null) {
            Spacer(Modifier.height(6.dp))
            val statusColor = if (testResult.ok) palette.bull else palette.bear
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("telegram_test_result_banner")
                    .clip(RoundedCornerShape(8.dp))
                    .background(statusColor.copy(alpha = 0.14f))
                    .border(1.dp, statusColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = testResult.message,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
