package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.UiStrings
import com.example.model.KothaConstants
import com.example.model.UserPrivate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    user: UserPrivate,
    strings: UiStrings,
    busy: Boolean,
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
    onLogout: () -> Unit,
    onOpenHiddenAdminRoute: () -> Unit
) {
    val context = LocalContext.current

    var preferredGender by remember(user.userId) { mutableStateOf(user.preferredGender) }
    var preferredLanguage by remember(user.userId) { mutableStateOf(user.preferredLanguage) }
    var ownLanguage by remember(user.userId) { mutableStateOf(user.ownLanguage) }
    var audioEnabled by remember(user.userId) { mutableStateOf(user.audioEnabled) }
    var videoEnabled by remember(user.userId) { mutableStateOf(user.videoEnabled) }
    var freeNow by remember(user.userId) { mutableStateOf(user.freeNow) }
    var darkMode by remember(user.userId) { mutableStateOf(user.darkMode) }
    var notificationsEnabled by remember(user.userId) { mutableStateOf(user.notificationsEnabled) }
    var appLanguage by remember(user.userId) { mutableStateOf(user.appLanguage) }
    var autoTranslationEnabled by remember(user.userId) { mutableStateOf(user.autoTranslationEnabled) }

    var showPrefLangMenu by remember { mutableStateOf(false) }
    var showOwnLangMenu by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var adminTapCount by remember { mutableIntStateOf(0) }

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

        // Required Call Match Settings Card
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

                    // Language Filter (11 Languages OR Sobai)
                    Text(strings.languageFilterTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Box {
                        OutlinedButton(
                            onClick = { showPrefLangMenu = true },
                            modifier = Modifier.fillMaxWidth().testTag("settings_language_filter_btn")
                        ) {
                            Text("Filter: $preferredLanguage")
                        }
                        DropdownMenu(expanded = showPrefLangMenu, onDismissRequest = { showPrefLangMenu = false }) {
                            KothaConstants.LANGUAGE_FILTER_OPTIONS.forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text(lang) },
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
                            Text("My Language: $ownLanguage")
                        }
                        DropdownMenu(expanded = showOwnLangMenu, onDismissRequest = { showOwnLangMenu = false }) {
                            KothaConstants.ELEVEN_LANGUAGES.forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text(lang) },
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
                                appLanguage,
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
                        supportingContent = { Text("Top translated, bottom original") },
                        trailingContent = { Switch(checked = autoTranslationEnabled, onCheckedChange = { autoTranslationEnabled = it }) }
                    )
                    ListItem(
                        headlineContent = { Text(strings.changeLanguage) },
                        supportingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppLang.entries.forEach { l ->
                                    FilterChip(
                                        selected = appLanguage == l.code,
                                        onClick = { appLanguage = l.code },
                                        label = { Text(l.label) }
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
                        leadingContent = { Icon(Icons.Filled.Share, contentDescription = null) },
                        headlineContent = { Text(strings.shareWithFriend) },
                        supportingContent = { Text("WhatsApp / Facebook / Messenger") },
                        modifier = Modifier.clickable {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Talk to new friends in your language on Kotha - Kotha Bolo! https://kotha.app"
                                )
                            }
                            context.startActivity(Intent.createChooser(sendIntent, strings.shareWithFriend))
                        }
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

        // Hidden /admin gesture on version footer (no Admin button visible to normal users)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        adminTapCount++
                        if (adminTapCount >= 5) {
                            adminTapCount = 0
                            onOpenHiddenAdminRoute()
                        }
                    }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Kotha - Kotha Bolo • v1.0 (18+)",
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
            text = {
                Text(
                    "1. Complete Settings before pressing Start Video Now.\n" +
                        "2. Both users must click YES on 'Friend Banabe?' to start Friend Chat.\n" +
                        "3. Verify with NID or Birth Certificate + Live Selfie to unlock Withdraw."
                )
            },
            confirmButton = { TextButton(onClick = { showHelpDialog = false }) { Text("OK") } }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(strings.privacyPolicy) },
            text = {
                Text(
                    "• 18+ Only platform.\n" +
                        "• Phone, Email, Coin, Subscribe & Withdraw balance are strictly private to you.\n" +
                        "• Video calls silently block screenshots & screen recording.\n" +
                        "• Admins can view ONLY reported chat excerpts, never private chats.\n" +
                        "• Video file sending in chat is disabled for user safety."
                )
            },
            confirmButton = { TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") } }
        )
    }
}
