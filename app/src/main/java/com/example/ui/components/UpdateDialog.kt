package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.core.ApkShareAndUpdateHelper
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
                .onFailure { errorMsg = it.localizedMessage ?: strings.updateDownloadFailedMsg }
        }
    }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val apk = downloadedApk
        if (apk != null && !ApkShareAndUpdateHelper.needsInstallUnknownSourcesPermission(context)) {
            awaitingInstallPermission = false
            ApkShareAndUpdateHelper.launchApkInstaller(context, apk)
                .onFailure { errorMsg = it.localizedMessage ?: strings.updateDownloadFailedMsg }
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (!isDownloading) onDismiss()
        },
        icon = {
            Icon(
                imageVector = Icons.Filled.SystemUpdate,
                contentDescription = null,
                tint = KothaPurple
            )
        },
        title = {
            Text(
                text = strings.updateAvailableTitle,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.updateAvailableBodyFormat(
                        release.tagName.ifBlank { release.releaseName },
                        BuildConfig.VERSION_NAME
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
                if (release.releaseNotes.isNotBlank() && !isDownloading) {
                    Text(
                        text = release.releaseNotes.trim().take(280),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isDownloading) {
                    Text(
                        text = buildString {
                            append(strings.downloadingUpdateMsg)
                            val pct = progress?.let { (it * 100).toInt() }
                            if (pct != null) append(" $pct%")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val p = progress
                    if (p != null) {
                        LinearProgressIndicator(
                            progress = { p },
                            modifier = Modifier.fillMaxWidth(),
                            color = KothaPink
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = KothaPink
                        )
                    }
                }
                if (awaitingInstallPermission) {
                    Text(
                        text = strings.allowInstallUnknownAppsMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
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
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.openDownloadInBrowserLabel)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isDownloading,
                colors = ButtonDefaults.buttonColors(containerColor = KothaPink),
                modifier = Modifier.testTag("update_now_button"),
                onClick = {
                    errorMsg = null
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
                            downloadUrl = release.downloadUrl,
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
        },
        dismissButton = {
            TextButton(
                enabled = !isDownloading,
                modifier = Modifier.testTag("update_later_button"),
                onClick = onDismiss
            ) {
                Text(strings.updateLaterLabel)
            }
        }
    )
}
