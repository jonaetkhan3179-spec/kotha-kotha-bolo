package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.core.ApkShareAndUpdateHelper
import com.example.core.ApkSignatureMismatchException
import com.example.core.AppReleaseInfo
import com.example.core.UiStrings
import com.example.ui.theme.KothaPink
import com.example.ui.theme.KothaPurple
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun UpdateAvailableDialog(
    release: AppReleaseInfo,
    strings: UiStrings,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isDownloading by remember(release.tagName) { mutableStateOf(false) }
    var progress by remember(release.tagName) { mutableStateOf<Float?>(null) }
    var errorMsg by remember(release.tagName) { mutableStateOf<String?>(null) }
    var downloadedApk by remember(release.tagName) { mutableStateOf<File?>(null) }
    var awaitingInstallPermission by remember(release.tagName) { mutableStateOf(false) }

    val installOrRequestPermission: (File) -> Unit = { apkFile ->
        if (ApkShareAndUpdateHelper.needsInstallUnknownSourcesPermission(context)) {
            awaitingInstallPermission = true
        } else {
            awaitingInstallPermission = false
            ApkShareAndUpdateHelper.launchApkInstaller(context, apkFile)
                .onFailure { err ->
                    errorMsg = if (err is ApkSignatureMismatchException) {
                        strings.updateSignatureConflictMsg
                    } else {
                        err.localizedMessage ?: strings.updateDownloadFailedMsg
                    }
                }
        }
    }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val apk = downloadedApk
        if (apk != null && !ApkShareAndUpdateHelper.needsInstallUnknownSourcesPermission(context)) {
            awaitingInstallPermission = false
            ApkShareAndUpdateHelper.launchApkInstaller(context, apk)
                .onFailure { err ->
                    errorMsg = if (err is ApkSignatureMismatchException) {
                        strings.updateSignatureConflictMsg
                    } else {
                        err.localizedMessage ?: strings.updateDownloadFailedMsg
                    }
                }
        }
    }

    val versionTag = release.tagName.ifBlank {
        if (release.versionCode > 0) "v1.0.${release.versionCode}" else release.releaseName
    }
    val canDismiss = !release.forceUpdate && !isDownloading

    Dialog(
        onDismissRequest = {
            if (canDismiss) onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = canDismiss,
            dismissOnClickOutside = false
        )
    ) {
        if (release.forceUpdate) {
            BackHandler(enabled = true) { /* Mandatory update cannot be bypassed */ }
        }

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("fullscreen_update_dialog"),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                KothaPurple.copy(alpha = 0.18f),
                                MaterialTheme.colorScheme.background,
                                KothaPink.copy(alpha = 0.14f)
                            )
                        )
                    )
                    .safeDrawingPadding()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = KothaPink.copy(alpha = 0.14f),
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.SystemUpdate,
                                    contentDescription = strings.updateAvailableTitle,
                                    tint = KothaPink,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }

                        Text(
                            text = strings.updateFullscreenHeadlineFormat(versionTag),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "→",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = KothaPink
                                )
                                Text(
                                    text = versionTag,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = KothaPurple
                                )
                            }
                        }

                        Text(
                            text = release.releaseNotes.trim().take(280).ifBlank { strings.defaultUpdateMessage },
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = strings.updateAvailableBodyFormat(
                                versionTag,
                                BuildConfig.VERSION_NAME
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (release.forceUpdate) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = strings.forceUpdateRequiredMsg,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        if (isDownloading) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = buildString {
                                        append(strings.downloadingUpdateMsg)
                                        val pct = progress?.let { (it * 100).toInt() }
                                        if (pct != null) append(" $pct%")
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = KothaPurple
                                )
                                val p = progress
                                if (p != null) {
                                    LinearProgressIndicator(
                                        progress = { p },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp),
                                        color = KothaPink
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp),
                                        color = KothaPink
                                    )
                                }
                            }
                        }

                        if (awaitingInstallPermission) {
                            Text(
                                text = strings.allowInstallUnknownAppsMsg,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (!errorMsg.isNullOrBlank()) {
                            Text(
                                text = errorMsg!!,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.error
                            )
                            OutlinedButton(
                                onClick = {
                                    val fallbackUrl = release.downloadUrl.ifBlank { release.htmlUrl }
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text(strings.openDownloadInBrowserLabel)
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        Button(
                            enabled = !isDownloading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KothaPink,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("update_now_button"),
                            onClick = {
                                errorMsg = null
                                val targetUrl = release.downloadUrl.trim()
                                if (ApkShareAndUpdateHelper.isPlayStoreOrExternalPageUrl(targetUrl)) {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }.onFailure { err ->
                                        errorMsg = err.localizedMessage ?: strings.updateDownloadFailedMsg
                                    }
                                    return@Button
                                }

                                val existing = downloadedApk
                                if (existing != null && existing.exists()) {
                                    if (ApkShareAndUpdateHelper.needsInstallUnknownSourcesPermission(context)) {
                                        awaitingInstallPermission = true
                                        unknownSourcesLauncher.launch(
                                            ApkShareAndUpdateHelper.createUnknownSourcesSettingsIntent(context)
                                        )
                                    } else {
                                        installOrRequestPermission(existing)
                                    }
                                    return@Button
                                }

                                isDownloading = true
                                progress = null
                                scope.launch {
                                    val res = ApkShareAndUpdateHelper.downloadUpdateApk(
                                        context = context,
                                        downloadUrl = targetUrl,
                                        expectedSizeBytes = release.assetSizeBytes,
                                        onProgress = { progress = it }
                                    )
                                    isDownloading = false
                                    res.onSuccess { apkFile ->
                                        downloadedApk = apkFile
                                        if (ApkShareAndUpdateHelper.needsInstallUnknownSourcesPermission(context)) {
                                            awaitingInstallPermission = true
                                            unknownSourcesLauncher.launch(
                                                ApkShareAndUpdateHelper.createUnknownSourcesSettingsIntent(context)
                                            )
                                        } else {
                                            installOrRequestPermission(apkFile)
                                        }
                                    }.onFailure { err ->
                                        errorMsg = err.localizedMessage ?: strings.updateDownloadFailedMsg
                                    }
                                }
                            }
                        ) {
                            Text(strings.updateNowLabel, fontWeight = FontWeight.Bold)
                        }

                        if (!release.forceUpdate) {
                            TextButton(
                                enabled = !isDownloading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("update_later_button"),
                                onClick = onDismiss
                            ) {
                                Text(strings.updateLaterLabel)
                            }
                        }
                    }
                }
            }
        }
    }
}
