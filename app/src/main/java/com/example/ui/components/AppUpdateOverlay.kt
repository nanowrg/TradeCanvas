package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.data.update.AppReleaseInfo
import com.example.data.update.AppUpdateParser
import com.example.data.update.AppUpdateState
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.theme.LocalDegenColors

/**
 * Compact internal floating notification shown when a newer GitHub Release is available
 * or actively downloading/ready to install.
 */
@Composable
fun AppUpdateBanner(
    updateState: AppUpdateState,
    dismissedTag: String?,
    onOpenDetails: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDegenColors.current
    val isEs = LocalStrings.current.language == AppLanguage.ES

    val release: AppReleaseInfo? = when (updateState) {
        is AppUpdateState.UpdateAvailable -> updateState.release
        is AppUpdateState.Downloading -> updateState.release
        is AppUpdateState.ReadyToInstall -> updateState.release
        is AppUpdateState.NeedsInstallPermission -> updateState.release
        else -> null
    }
    val visible = release != null && dismissedTag != release.tagName

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier
    ) {
        if (release != null) {
            val label = when (updateState) {
                is AppUpdateState.Downloading -> {
                    val pct = updateState.progressPercent
                    if (pct != null) {
                        if (isEs) "Descargando v${release.versionName} · $pct%" else "Downloading v${release.versionName} · $pct%"
                    } else {
                        if (isEs) "Descargando v${release.versionName}…" else "Downloading v${release.versionName}…"
                    }
                }
                is AppUpdateState.ReadyToInstall ->
                    if (isEs) "v${release.versionName} lista para instalar" else "v${release.versionName} ready to install"
                is AppUpdateState.NeedsInstallPermission ->
                    if (isEs) "Permite instalar v${release.versionName}" else "Allow install for v${release.versionName}"
                else ->
                    if (isEs) "Actualización v${release.versionName}" else "Update v${release.versionName}"
            }
            val icon = when (updateState) {
                is AppUpdateState.ReadyToInstall -> Icons.Rounded.InstallMobile
                is AppUpdateState.NeedsInstallPermission -> Icons.Rounded.Security
                is AppUpdateState.Downloading -> Icons.Rounded.Download
                else -> Icons.Rounded.SystemUpdate
            }

            Surface(
                shape = CircleShape,
                color = palette.surface.copy(alpha = 0.96f),
                tonalElevation = 6.dp,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .border(1.dp, palette.accent.copy(alpha = 0.7f), CircleShape)
                    .testTag("app_update_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { onOpenDetails() }
                        .padding(start = 14.dp, end = 2.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 220.dp)
                    )
                    if (updateState !is AppUpdateState.Downloading) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("app_update_banner_dismiss")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = if (isEs) "Ocultar aviso" else "Dismiss notice",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Spacer(Modifier.width(12.dp))
                    }
                }
            }
        }
    }
}

/**
 * Modal dialog presenting release notes, download progress, permission prompt,
 * and native APK install trigger (with optional GitHub Release fallback link).
 */
@Composable
fun AppUpdateDialog(
    updateState: AppUpdateState,
    onStartDownload: (AppReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallApk: (AppReleaseInfo, java.io.File) -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onOpenInGitHub: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalDegenColors.current
    val isEs = LocalStrings.current.language == AppLanguage.ES

    val release: AppReleaseInfo = when (updateState) {
        is AppUpdateState.UpdateAvailable -> updateState.release
        is AppUpdateState.Downloading -> updateState.release
        is AppUpdateState.ReadyToInstall -> updateState.release
        is AppUpdateState.NeedsInstallPermission -> updateState.release
        is AppUpdateState.Error -> updateState.release ?: return
        else -> return
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surface)
                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                .padding(18.dp)
                .testTag("app_update_dialog")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.accentDim)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEs) "Nueva versión disponible" else "New version available",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    val sizeText = AppUpdateParser.formatBytesMb(release.apkSizeBytes)
                    val versionMeta = buildString {
                        append("v${BuildConfig.VERSION_NAME} → v${release.versionName}")
                        if (sizeText.isNotBlank()) append(" · $sizeText")
                    }
                    Text(
                        text = versionMeta,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary
                    )
                }
            }

            if (release.changelog.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 180.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.card)
                        .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(
                        text = release.changelog,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }

            when (updateState) {
                is AppUpdateState.Downloading -> {
                    Spacer(Modifier.height(14.dp))
                    val pct = updateState.progressPercent
                    if (pct != null) {
                        LinearProgressIndicator(
                            progress = { (pct / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = palette.accent,
                            trackColor = palette.card
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = palette.accent,
                            trackColor = palette.card
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    val dlText = AppUpdateParser.formatBytesMb(updateState.downloadedBytes)
                    val totalText = AppUpdateParser.formatBytesMb(updateState.totalBytes)
                    val meta = when {
                        pct != null && totalText.isNotBlank() -> "$pct% · $dlText / $totalText"
                        dlText.isNotBlank() -> dlText
                        else -> if (isEs) "Descargando APK…" else "Downloading APK…"
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }

                is AppUpdateState.NeedsInstallPermission -> {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (isEs) {
                            "El APK ya se descargó. Activa \"Instalar apps desconocidas\" para TradeCanvas y vuelve aquí para completar la actualización."
                        } else {
                            "The APK is downloaded. Enable \"Install unknown apps\" for TradeCanvas and return here to finish updating."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }

                is AppUpdateState.Error -> {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = updateState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.bear
                    )
                }

                else -> Unit
            }

            Spacer(Modifier.height(16.dp))

            when (updateState) {
                is AppUpdateState.Downloading -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onCancelDownload,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("update_cancel_btn")
                        ) {
                            Text(if (isEs) "Cancelar" else "Cancel", color = palette.textSecondary)
                        }
                    }
                }

                is AppUpdateState.NeedsInstallPermission -> {
                    Button(
                        onClick = onOpenPermissionSettings,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("update_permission_btn")
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isEs) "Permitir instalación" else "Allow installation")
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(
                            onClick = { onOpenInGitHub(release.htmlUrl) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("GitHub", color = palette.textSecondary)
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("update_dismiss_btn")
                        ) {
                            Text(if (isEs) "Más tarde" else "Later", color = palette.textSecondary)
                        }
                    }
                }

                is AppUpdateState.ReadyToInstall -> {
                    Button(
                        onClick = { onInstallApk(updateState.release, updateState.apkFile) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("update_install_btn")
                    ) {
                        Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isEs) "Instalar ahora" else "Install now")
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(
                            onClick = { onOpenInGitHub(release.htmlUrl) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("GitHub", color = palette.textSecondary)
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("update_dismiss_btn")
                        ) {
                            Text(if (isEs) "Más tarde" else "Later", color = palette.textSecondary)
                        }
                    }
                }

                else -> {
                    Button(
                        onClick = { onStartDownload(release) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("update_download_btn")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isEs) "Descargar e instalar" else "Download & install")
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = { onOpenInGitHub(release.htmlUrl) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("GitHub")
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("update_dismiss_btn")
                        ) {
                            Text(if (isEs) "Más tarde" else "Later", color = palette.textSecondary)
                        }
                    }
                }
            }
        }
    }
}
