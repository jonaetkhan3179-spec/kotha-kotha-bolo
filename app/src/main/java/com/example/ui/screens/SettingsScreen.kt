package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.core.ApkShareAndUpdateHelper
import com.example.core.AppLang
import com.example.core.UiStrings
import com.example.model.AppConfig
import com.example.model.KothaConstants
import com.example.model.UserPrivate
import com.example.ui.theme.KothaPink
import com.example.ui.theme.KothaPurple
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    user: UserPrivate,
    appConfig: AppConfig,
    currentLang: AppLang,
    strings: UiStrings,
    busy: Boolean,
    onLanguageSelected: (AppLang) -> Unit,
    onSaveSettings: (
        preferredGender: String,
        preferredLanguage: String,
        ownLanguage: String,
        audioEnabled: Boolean,
        videoEnabled: Boolean,
        freeNow: Boolean,
        darkMode: Boolean,
        notificationsEnabled: Boolean,
        appLanguage: String,
        autoTranslationEnabled: Boolean
    ) -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenBlockList: () -> Unit,
    checkingUpdates: Boolean = false,
    onCheckUpdates: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sharingApk by remember { mutableStateOf(false) }
    val isMainAdmin = user.email.equals(KothaConstants.ADMIN_EMAIL, ignoreCase = true)

    var preferredGender by remember(user.userId) { mutableStateOf(user.preferredGender) }
    var preferredLanguage by remember(user.userId) { mutableStateOf(user.preferredLanguage) }
    var ownLanguage by remember(user.userId) { mutableStateOf(user.ownLanguage) }
    var audioEnabled by remember(user.userId) { mutableStateOf(user.audioEnabled) }
    var videoEnabled by remember(user.userId) { mutableStateOf(user.videoEnabled) }
    var freeNow by remember(user.userId) { mutableStateOf(user.freeNow) }
    var darkMode by remember(user.userId) { mutableStateOf(user.darkMode) }
    var notificationsEnabled by remember(user.userId) { mutableStateOf(user.notificationsEnabled) }
    var autoTranslationEnabled by remember(user.userId) { mutableStateOf(user.autoTranslationEnabled) }

    var showPrefLangMenu by remember { mutableStateOf(false) }
    var showOwnLangMenu by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val websiteUrl = appConfig.adminPanelUrl
        .trim()
        .takeIf { it.isNotBlank() && !it.contains("gen-lang-client-0470171997.web.app", ignoreCase = true) }
        ?: BuildConfig.ADMIN_PANEL_URL

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            if (!user.settingsCompleted) {
                Text(
                    text = strings.completeSettingsFirst,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Call Preferences Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(strings.whoToTalkTo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("MALE" to strings.male, "FEMALE" to strings.female, "ALL" to strings.all).forEach { (code, label) ->
                            FilterChip(
                                selected = preferredGender == code,
                                onClick = { preferredGender = code },
                                label = { Text(label) }
                            )
                        }
                    }

                    Text(strings.callPreferences, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.audioCall)
                        Switch(checked = audioEnabled, onCheckedChange = { audioEnabled = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.videoCall)
                        Switch(checked = videoEnabled, onCheckedChange = { videoEnabled = it })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.areYouFreeNow, fontWeight = FontWeight.Bold)
                            Text(strings.freeNowDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = freeNow, onCheckedChange = { freeNow = it })
                    }

                    Text(strings.languageFilterTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Box {
                        OutlinedButton(
                            onClick = { showPrefLangMenu = true },
                            modifier = Modifier.fillMaxWidth().testTag("settings_language_filter_btn")
                        ) {
                            Text("${strings.filterPrefix} ${strings.languageDisplayName(preferredLanguage)}")
                        }
                        DropdownMenu(expanded = showPrefLangMenu, onDismissRequest = { showPrefLangMenu = false }) {
                            KothaConstants.LANGUAGE_FILTER_OPTIONS.forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text(strings.languageDisplayName(lang)) },
                                    onClick = {
                                        preferredLanguage = lang
                                        showPrefLangMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Text(strings.yourSpokenLanguage, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Box {
                        OutlinedButton(
                            onClick = { showOwnLangMenu = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${strings.myLanguagePrefix} ${strings.languageDisplayName(ownLanguage)}")
                        }
                        DropdownMenu(expanded = showOwnLangMenu, onDismissRequest = { showOwnLangMenu = false }) {
                            KothaConstants.ELEVEN_LANGUAGES.forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text(strings.languageDisplayName(lang)) },
                                    onClick = {
                                        ownLanguage = lang
                                        showOwnLangMenu = false
                                    }
                                )
                            }
                        }
                    }

                    BigPinkButton(
                        text = strings.saveSettings,
                        loading = busy,
                        testTag = "save_settings_button",
                        onClick = {
                            onSaveSettings(
                                preferredGender,
                                preferredLanguage,
                                ownLanguage,
                                audioEnabled,
                                videoEnabled,
                                freeNow,
                                darkMode,
                                notificationsEnabled,
                                currentLang.code,
                                autoTranslationEnabled
                            )
                        }
                    )
                }
            }
        }

        // Extra Settings Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    ListItem(
                        headlineContent = { Text(strings.darkMode) },
                        trailingContent = { Switch(checked = darkMode, onCheckedChange = { darkMode = it }) }
                    )
                    ListItem(
                        headlineContent = { Text(strings.notifications) },
                        trailingContent = { Switch(checked = notificationsEnabled, onCheckedChange = { notificationsEnabled = it }) }
                    )
                    ListItem(
                        headlineContent = { Text(strings.autoTranslation) },
                        supportingContent = { Text(strings.autoTranslationDesc) },
                        trailingContent = { Switch(checked = autoTranslationEnabled, onCheckedChange = { autoTranslationEnabled = it }) }
                    )
                    ListItem(
                        headlineContent = { Text(strings.changeLanguage) },
                        supportingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppLang.entries.forEach { l ->
                                    FilterChip(
                                        selected = currentLang == l,
                                        onClick = { onLanguageSelected(l) },
                                        label = { Text(l.label) },
                                        modifier = Modifier.testTag("settings_lang_${l.code}")
                                    )
                                }
                            }
                        }
                    )
                    ListItem(
                        leadingContent = { Icon(Icons.Filled.Edit, contentDescription = null) },
                        headlineContent = { Text(strings.editProfile) },
                        modifier = Modifier.clickable(onClick = onOpenEditProfile)
                    )
                    ListItem(
                        leadingContent = { Icon(Icons.Filled.Block, contentDescription = null) },
                        headlineContent = { Text(strings.blockList) },
                        supportingContent = { Text(strings.blockListDesc) },
                        modifier = Modifier
                            .testTag("settings_block_list_btn")
                            .clickable(onClick = onOpenBlockList)
                    )
                    ListItem(
                        leadingContent = { Icon(Icons.Filled.Share, contentDescription = null) },
                        headlineContent = { Text(strings.shareWithFriend) },
                        supportingContent = {
                            Text(if (sharingApk) strings.preparingApkShareMsg else strings.shareAppsDesc)
                        },
                        trailingContent = if (sharingApk) {
                            { CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = KothaPink) }
                        } else null,
                        modifier = Modifier
                            .testTag("settings_share_apk_btn")
                            .clickable(enabled = !sharingApk) {
                                sharingApk = true
                                scope.launch {
                                    ApkShareAndUpdateHelper.prepareAndShareApk(
                                        context = context,
                                        chooserTitle = strings.shareWithFriend
                                    ).onFailure {
                                        onShowMessage(strings.shareApkFailedMsg)
                                    }
                                    sharingApk = false
                                }
                            }
                    )
                    ListItem(
                        leadingContent = { Icon(Icons.Filled.SystemUpdate, contentDescription = null) },
                        headlineContent = { Text(strings.checkUpdatesLabel) },
                        supportingContent = {
                            Text(
                                if (checkingUpdates) "v${BuildConfig.VERSION_NAME} • ${strings.checkingUpdatesMsg}"
                                else "v${BuildConfig.VERSION_NAME}"
                            )
                        },
                        trailingContent = if (checkingUpdates) {
                            { CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = KothaPink) }
                        } else null,
                        modifier = Modifier
                            .testTag("settings_check_updates_btn")
                            .clickable(enabled = !checkingUpdates, onClick = onCheckUpdates)
                    )
                    ListItem(
                        leadingContent = { Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null) },
                        headlineContent = { Text(strings.help) },
                        modifier = Modifier.clickable { showHelpDialog = true }
                    )
                    ListItem(
                        leadingContent = { Icon(Icons.Filled.PrivacyTip, contentDescription = null) },
                        headlineContent = { Text(strings.privacyPolicy) },
                        modifier = Modifier.clickable { showPrivacyDialog = true }
                    )
                    ListItem(
                        leadingContent = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        headlineContent = { Text(strings.logout, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) },
                        modifier = Modifier
                            .testTag("settings_logout_button")
                            .clickable(onClick = onLogout)
                    )
                }
            }
        }

        // Separate Admin Panel button at bottom of Settings: ONLY visible for jonaetkhan3179@gmail.com
        if (isMainAdmin) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = KothaPurple)
                            Text(strings.adminPanelButton, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(strings.adminPanelDesc, style = MaterialTheme.typography.bodySmall)
                        Button(
                            onClick = {
                                val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(websiteUrl))
                                context.startActivity(browserIntent)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = KothaPurple),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.fillMaxWidth().testTag("settings_admin_panel_btn")
                        ) {
                            Icon(Icons.Filled.OpenInBrowser, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.adminPanelButton, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "BaatKiya - Video Chat • v${BuildConfig.VERSION_NAME} (18+)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text(strings.help) },
            text = { Text(strings.helpBody) },
            confirmButton = { TextButton(onClick = { showHelpDialog = false }) { Text(strings.okLabel) } }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(strings.privacyPolicy) },
            text = { Text(strings.privacyBody) },
            confirmButton = { TextButton(onClick = { showPrivacyDialog = false }) { Text(strings.closeLabel) } }
        )
    }
}
