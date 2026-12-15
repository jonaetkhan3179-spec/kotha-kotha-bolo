package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.core.UiStrings
import com.example.model.AppConfig
import com.example.model.BlockedLink
import com.example.model.PublicProfile
import com.example.model.UserPrivate
import com.example.model.WithdrawMethod
import com.example.model.WithdrawRequest
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.KothaPink
import com.example.ui.theme.KothaPurple
import com.example.ui.theme.VerifiedBlue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicProfileScreen(
    currentUser: UserPrivate,
    profile: PublicProfile,
    translatedCache: Map<String, String>,
    strings: UiStrings,
    onBack: () -> Unit,
    onRequestTranslation: (String, String) -> Unit,
    onAddFriend: () -> Unit,
    onReport: (String) -> Unit,
    onBlock: () -> Unit
) {
    BackHandler(onBack = onBack)

    var showFullPhoto by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    val cacheKey = "about_${profile.userId}"
    LaunchedEffect(profile.userId, currentUser.autoTranslationEnabled, currentUser.ownLanguage) {
        if (currentUser.autoTranslationEnabled && profile.aboutMe.isNotBlank() && profile.ownLanguage != currentUser.ownLanguage) {
            onRequestTranslation(cacheKey, profile.aboutMe)
        }
    }
    val translatedAbout = if (currentUser.autoTranslationEnabled) {
        translatedCache[cacheKey] ?: profile.aboutMe
    } else {
        profile.aboutMe
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text(strings.publicProfile, fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                UserAvatar(
                    avatarUrl = profile.avatarUrl,
                    size = 132.dp,
                    verified = profile.effectiveVerified(),
                    online = profile.online,
                    contentDescription = profile.displayName,
                    onClick = { showFullPhoto = true }
                )
            }

            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    VerifiedNameRow(
                        name = "${profile.displayName}, ${profile.age}",
                        verified = profile.effectiveVerified(),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "${profile.country} • ${strings.speaksFormat(strings.languageDisplayName(profile.ownLanguage))}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(strings.aboutMeLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = KothaPurple)
                        Text(
                            text = translatedAbout.ifBlank { strings.noBioYet },
                            style = MaterialTheme.typography.bodyLarge
                        )
                        if (currentUser.autoTranslationEnabled && translatedAbout != profile.aboutMe && profile.aboutMe.isNotBlank()) {
                            Text(
                                text = "${strings.originalPrefix} ${profile.aboutMe}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (profile.showStatsPublicly) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(strings.talkTimeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(strings.minsShortFormat(profile.totalTalkMinutes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(strings.giftsReceivedLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${profile.totalGiftsReceived}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                BigPinkButton(
                    text = strings.addFriend,
                    icon = Icons.Filled.PersonAdd,
                    testTag = "public_profile_add_friend",
                    onClick = onAddFriend
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { showReportDialog = true },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.report, color = MaterialTheme.colorScheme.error)
                    }
                    OutlinedButton(
                        onClick = onBlock,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.block, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (showFullPhoto) {
        Dialog(
            onDismissRequest = { showFullPhoto = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable { showFullPhoto = false },
                contentAlignment = Alignment.Center
            ) {
                if (profile.avatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = profile.avatarUrl,
                        contentDescription = profile.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(R.drawable.img_default_avatar),
                        contentDescription = profile.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                IconButton(
                    onClick = { showFullPhoto = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.25f))
                ) {
                    Icon(Icons.Filled.Close, contentDescription = strings.closeLabel, tint = Color.White)
                }
            }
        }
    }

    if (showReportDialog) {
        ReportDialog(
            targetName = profile.displayName,
            strings = strings,
            onDismiss = { showReportDialog = false },
            onSubmit = { reason ->
                showReportDialog = false
                onReport(reason)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyProfileScreen(
    user: UserPrivate,
    myWithdraws: List<WithdrawRequest>,
    strings: UiStrings,
    onBack: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenVerify: () -> Unit,
    onOpenWithdraw: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleShowStats: (Boolean) -> Unit
) {
    BackHandler(onBack = onBack)
    val isSub = user.isSubscriptionValidNow()
    val subEndText = if (isSub) {
        SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(user.subscriptionEndDateMs))
    } else {
        strings.freePlanLabel
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text(strings.myProfile, fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
                }
            },
            actions = {
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = strings.settingsTitle)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        UserAvatar(avatarUrl = user.avatarUrl, size = 76.dp, verified = user.effectiveVerified(), online = true)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            VerifiedNameRow(name = "${user.displayName}, ${user.age}", verified = user.effectiveVerified())
                            Text("${user.country} • ${strings.languageDisplayName(user.ownLanguage)}", style = MaterialTheme.typography.bodySmall)
                            Text(user.aboutMe.ifBlank { strings.noBioYet }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (user.isVerificationPending()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(strings.verifyPendingCardTitle, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(strings.verifyPendingCardBody, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            } else if (user.isVerificationRejected()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(strings.verifyRejectedTitle, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                            if (user.verificationRejectReason.isNotBlank()) {
                                Text(user.verificationRejectReason, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        ListItem(
                            headlineContent = { Text(strings.emailPrivateLabel) },
                            supportingContent = { Text(user.email.ifBlank { strings.notSetLabel }) }
                        )
                        ListItem(
                            headlineContent = { Text(strings.phoneWithdrawLabel) },
                            supportingContent = { Text(user.phoneNumber.ifBlank { strings.notSetOptionalLabel }) }
                        )
                        ListItem(
                            headlineContent = { Text(strings.coinBalanceLabel) },
                            supportingContent = { Text("${user.coinBalance} ${strings.coinsLabel}", color = GoldCoin, fontWeight = FontWeight.Bold) }
                        )
                        ListItem(
                            headlineContent = { Text(strings.subscribeStatusLabel) },
                            supportingContent = { Text(if (isSub) strings.vipActiveUntilFormat(subEndText) else strings.freeUserBadge) }
                        )
                        ListItem(
                            headlineContent = { Text(strings.withdrawBalance) },
                            supportingContent = {
                                Text(strings.availablePendingFormat(user.withdrawBalanceTaka, user.lockedWithdrawBalanceTaka))
                            }
                        )
                        ListItem(
                            headlineContent = { Text(strings.talkTimeGiftCountLabel) },
                            supportingContent = { Text(strings.minsGiftsFormat(user.totalTalkMinutes, user.totalGiftsReceived)) }
                        )
                        ListItem(
                            headlineContent = { Text(strings.showStatsPubliclyLabel) },
                            supportingContent = { Text(strings.showStatsPubliclyDesc) },
                            trailingContent = {
                                Switch(checked = user.showStatsPublicly, onCheckedChange = onToggleShowStats)
                            }
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenVerify,
                        enabled = !user.effectiveVerified(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (user.effectiveVerified()) VerifiedBlue else KothaPurple
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("my_profile_verify_btn")
                    ) {
                        Icon(Icons.Filled.Verified, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                user.effectiveVerified() -> strings.verifiedBadge
                                user.isVerificationPending() -> strings.pendingShort
                                else -> strings.verifyNow
                            }
                        )
                    }

                    Button(
                        onClick = onOpenWithdraw,
                        colors = ButtonDefaults.buttonColors(containerColor = KothaPink),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("my_profile_withdraw_btn")
                    ) {
                        Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.withdrawAction)
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onOpenEditProfile,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("my_profile_edit_btn")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.editProfile, fontWeight = FontWeight.Bold)
                }
            }

            if (myWithdraws.isNotEmpty()) {
                item {
                    Text(strings.withdrawHistoryTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(myWithdraws.take(5), key = { it.id }) { req ->
                    WithdrawHistoryRow(req = req, strings = strings)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    user: UserPrivate,
    busy: Boolean,
    strings: UiStrings,
    onBack: () -> Unit,
    onSave: (displayName: String, aboutMe: String, avatarUrl: String, phoneNumber: String) -> Unit
) {
    BackHandler(onBack = onBack)

    var displayName by remember(user.userId) { mutableStateOf(user.displayName) }
    var aboutMe by remember(user.userId) { mutableStateOf(user.aboutMe) }
    var avatarUrl by remember(user.userId) { mutableStateOf(user.avatarUrl) }
    var phoneNumber by remember(user.userId) { mutableStateOf(user.phoneNumber) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            avatarUrl = uri.toString()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text(strings.editProfile, fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                UserAvatar(
                    avatarUrl = avatarUrl,
                    size = 112.dp,
                    verified = user.effectiveVerified(),
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        Icon(Icons.Filled.Photo, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.changePhotoLabel)
                    }
                    if (avatarUrl.isNotBlank()) {
                        OutlinedButton(onClick = { avatarUrl = "" }) {
                            Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.deletePhotoLabel, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(60) },
                    enabled = !user.effectiveVerified(),
                    label = { Text(strings.nameLabel) },
                    supportingText = {
                        if (user.effectiveVerified()) {
                            Text(strings.verifiedNameLockedHint)
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                OutlinedTextField(
                    value = aboutMe,
                    onValueChange = { aboutMe = it.take(200) },
                    label = { Text(strings.aboutMeInputLabel) },
                    supportingText = { Text(strings.aboutMeRuleHint) },
                    minLines = 3,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_about_input")
                )
            }

            item {
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it.take(30) },
                    label = { Text(strings.phoneInputLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                BigPinkButton(
                    text = strings.saveProfileLabel,
                    loading = busy,
                    testTag = "edit_profile_save_btn",
                    onClick = { onSave(displayName, aboutMe, avatarUrl, phoneNumber) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerifyScreen(
    user: UserPrivate,
    busy: Boolean,
    strings: UiStrings,
    onBack: () -> Unit,
    onSubmitVerification: (
        docType: String,
        docFullName: String,
        nidLast4: String,
        docBitmap: Bitmap?,
        selfieBitmap: Bitmap?
    ) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var docType by remember { mutableStateOf("NID") }
    var docFullName by remember { mutableStateOf("") }
    var nidLast4 by remember { mutableStateOf("") }
    var docBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selfieBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val camPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPerm = granted
        if (!granted) onShowMessage(strings.cameraPermissionSelfieMsg)
    }

    val docPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            docBitmap = decodeScaledBitmap(context, uri)
            validationError = null
        }
    }

    val docTypeLabel = if (docType == "NID") strings.docTypeNid else strings.docTypeBirthCert

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text(strings.verifyTitle, fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (user.effectiveVerified()) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = VerifiedBlue.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Filled.Verified, contentDescription = strings.verifiedBadge, tint = VerifiedBlue, modifier = Modifier.size(36.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = strings.verifiedBadge,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = VerifiedBlue
                                )
                                Text(
                                    text = strings.verifiedNameLockedHint,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            } else if (user.isVerificationPending()) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.verifyPendingCardTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.verifyPendingCardBody,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            } else {
                if (user.isVerificationRejected()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(strings.verifyRejectedTitle, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                if (user.verificationRejectReason.isNotBlank()) {
                                    Text(user.verificationRejectReason, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(strings.verifyRulesTitle, fontWeight = FontWeight.Bold)
                            Text(strings.verifyRule1, style = MaterialTheme.typography.bodySmall)
                            Text(strings.verifyRule2, style = MaterialTheme.typography.bodySmall)
                            Text(strings.verifyRule3Format(user.displayName), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                item {
                    Text(strings.verifyStepDocType, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = docType == "NID",
                            onClick = { docType = "NID" },
                            label = { Text(strings.docTypeNid) }
                        )
                        FilterChip(
                            selected = docType == "BIRTH_CERT",
                            onClick = { docType = "BIRTH_CERT" },
                            label = { Text(strings.docTypeBirthCert) }
                        )
                    }
                }

                item {
                    OutlinedButton(
                        onClick = {
                            docPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("verify_pick_doc_btn")
                    ) {
                        Icon(Icons.Filled.Badge, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (docBitmap == null) strings.selectDocPhotoFormat(docTypeLabel)
                            else strings.selectedDocPhotoFormat(docTypeLabel)
                        )
                    }
                }

                // TWO SEPARATE REQUIRED FIELDS (Full Name on Document + Last 4 Digits of NID)
                item {
                    OutlinedTextField(
                        value = docFullName,
                        onValueChange = {
                            docFullName = it.take(80)
                            validationError = null
                        },
                        label = { Text(strings.fullNameOnDocLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("verify_doc_full_name")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = nidLast4,
                        onValueChange = { input ->
                            nidLast4 = input.filter { ch -> ch.isDigit() }.take(4)
                            validationError = null
                        },
                        label = { Text(strings.nidLast4Label) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("verify_nid_last4")
                    )
                }

                item {
                    Text(strings.verifyStepLiveSelfie, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (!hasCameraPerm) {
                        OutlinedButton(
                            onClick = { camPermLauncher.launch(Manifest.permission.CAMERA) },
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.grantCameraForSelfie)
                        }
                    } else {
                        if (selfieBitmap == null) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(2.dp, KothaPink),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(240.dp)
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        val previewView = PreviewView(ctx)
                                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                        cameraProviderFuture.addListener({
                                            try {
                                                val provider = cameraProviderFuture.get()
                                                val preview = Preview.Builder().build().also {
                                                    it.surfaceProvider = previewView.surfaceProvider
                                                }
                                                val capture = ImageCapture.Builder().build()
                                                imageCapture = capture
                                                provider.unbindAll()
                                                provider.bindToLifecycle(
                                                    lifecycleOwner,
                                                    CameraSelector.DEFAULT_FRONT_CAMERA,
                                                    preview,
                                                    capture
                                                )
                                            } catch (_: Exception) {
                                            }
                                        }, ContextCompat.getMainExecutor(ctx))
                                        previewView
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    val capture = imageCapture
                                    if (capture == null) {
                                        onShowMessage(strings.cameraInitMsg)
                                        return@Button
                                    }
                                    capture.takePicture(
                                        ContextCompat.getMainExecutor(context),
                                        object : ImageCapture.OnImageCapturedCallback() {
                                            override fun onCaptureSuccess(image: ImageProxy) {
                                                val bmp = imageProxyToScaledBitmap(image)
                                                image.close()
                                                selfieBitmap = bmp
                                                validationError = null
                                            }

                                            override fun onError(exception: ImageCaptureException) {
                                                onShowMessage(strings.actionFailedMsg)
                                            }
                                        }
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = KothaPurple),
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("verify_capture_selfie_btn")
                            ) {
                                Icon(Icons.Filled.CameraAlt, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.takeLiveSelfie)
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                Image(
                                    bitmap = selfieBitmap!!.asImageBitmap(),
                                    contentDescription = strings.takeLiveSelfie,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(160.dp)
                                        .clip(CircleShape)
                                )
                                TextButton(onClick = { selfieBitmap = null }) {
                                    Text(strings.retakeLiveSelfie)
                                }
                            }
                        }
                    }
                }

                if (validationError != null) {
                    item {
                        Text(
                            text = validationError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                item {
                    BigPinkButton(
                        text = strings.submitVerification,
                        loading = busy,
                        testTag = "verify_submit_btn",
                        onClick = {
                            if (docFullName.trim().isBlank() ||
                                nidLast4.trim().length != 4 ||
                                docBitmap == null ||
                                selfieBitmap == null
                            ) {
                                validationError = strings.pleaseFillAllFields
                                onShowMessage(strings.pleaseFillAllFields)
                            } else {
                                validationError = null
                                onSubmitVerification(docType, docFullName.trim(), nidLast4.trim(), docBitmap, selfieBitmap)
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WithdrawScreen(
    user: UserPrivate,
    appConfig: AppConfig,
    myWithdraws: List<WithdrawRequest>,
    busy: Boolean,
    strings: UiStrings,
    onBack: () -> Unit,
    onOpenVerify: () -> Unit,
    onSubmitWithdraw: (amountTaka: Long, method: WithdrawMethod, accountDetail: String) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedMethod by remember { mutableStateOf(WithdrawMethod.BKASH) }
    var methodDropdownExpanded by remember { mutableStateOf(false) }
    var amountInput by remember(user.withdrawBalanceTaka) {
        mutableStateOf(if (user.withdrawBalanceTaka >= 1000L) "1000" else user.withdrawBalanceTaka.toString())
    }
    var accountDetail by remember(user.phoneNumber) { mutableStateOf(user.phoneNumber) }

    val parsedAmount = amountInput.toLongOrNull() ?: 0L
    val feePercent = appConfig.feePercentFor(selectedMethod)
    val feeTaka = ((parsedAmount.toDouble() * feePercent) / 100.0).roundToLong().coerceAtLeast(0L)
    val netTaka = (parsedAmount - feeTaka).coerceAtLeast(0L)
    val feePercentFormatted = if (feePercent % 1.0 == 0.0) feePercent.toInt().toString() else feePercent.toString()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text(strings.withdrawBalance, fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.availableWithdrawBalanceLabel, style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "${user.withdrawBalanceTaka} ${strings.takaUnit}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = KothaPink
                        )
                        Text(
                            text = strings.lockedMinWithdrawFormat(user.lockedWithdrawBalanceTaka),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (!user.effectiveVerified()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Text(
                                    text = strings.verifyBeforeWithdrawTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            BigPinkButton(
                                text = strings.verifyNow,
                                onClick = onOpenVerify
                            )
                        }
                    }
                }
            } else if (user.withdrawBalanceTaka < 1000L) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text(
                                text = strings.minWithdrawRequiredMsg,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            } else {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // DROPDOWN FIRST (8 Methods: 7 Domestic + Payoneer Foreign)
                        Text(strings.selectPayoutMethodLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Box {
                            OutlinedButton(
                                onClick = { methodDropdownExpanded = true },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("withdraw_method_dropdown")
                            ) {
                                Text(
                                    text = strings.withdrawMethodDisplay(selectedMethod),
                                    modifier = Modifier.weight(1f),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                            }
                            DropdownMenu(
                                expanded = methodDropdownExpanded,
                                onDismissRequest = { methodDropdownExpanded = false }
                            ) {
                                WithdrawMethod.entries.forEach { method ->
                                    DropdownMenuItem(
                                        text = { Text(strings.withdrawMethodDisplay(method)) },
                                        onClick = {
                                            selectedMethod = method
                                            accountDetail = if (method.isForeign) "" else user.phoneNumber
                                            methodDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { amountInput = it.filter { ch -> ch.isDigit() }.take(7) },
                            label = { Text(strings.amountInputLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("withdraw_amount_input")
                        )

                        OutlinedTextField(
                            value = accountDetail,
                            onValueChange = { accountDetail = it.take(120) },
                            label = {
                                Text(
                                    if (selectedMethod.isForeign) strings.payoneerEmailLabel
                                    else strings.methodNumberLabelFormat(strings.paymentMethodShort(selectedMethod.code))
                                )
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (selectedMethod.isForeign) KeyboardType.Email else KeyboardType.Phone
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("withdraw_account_input")
                        )

                        if (parsedAmount >= 1000L) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = strings.withdrawSummaryFormat(parsedAmount, feePercentFormatted, feeTaka, netTaka),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }

                        BigPinkButton(
                            text = strings.withdrawAction,
                            loading = busy,
                            testTag = "submit_withdraw_btn",
                            onClick = {
                                onSubmitWithdraw(parsedAmount, selectedMethod, accountDetail)
                            }
                        )
                    }
                }
            }

            if (myWithdraws.isNotEmpty()) {
                item {
                    Text(strings.withdrawHistoryTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(myWithdraws, key = { it.id }) { req ->
                    WithdrawHistoryRow(req = req, strings = strings)
                }
            }
        }
    }
}

@Composable
private fun WithdrawHistoryRow(req: WithdrawRequest, strings: UiStrings) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${req.amountTaka} ${strings.takaUnit} • ${strings.withdrawMethodShort(req.method)}",
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = req.accountDetail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (req.netAmountTaka > 0L) {
                    val pct = if (req.feePercent % 1.0 == 0.0) req.feePercent.toInt().toString() else req.feePercent.toString()
                    Text(
                        text = strings.withdrawSummaryFormat(req.amountTaka, pct, req.feeTaka, req.netAmountTaka),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            PillBadge(
                text = strings.withdrawStatusDisplay(req.status),
                containerColor = when (req.status) {
                    "MONEY_SENT" -> Color(0xFFD1FAE5)
                    "REJECTED" -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.secondaryContainer
                },
                contentColor = when (req.status) {
                    "MONEY_SENT" -> Color(0xFF065F46)
                    "REJECTED" -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.secondary
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockListScreen(
    blockedLinks: List<BlockedLink>,
    strings: UiStrings,
    onBack: () -> Unit,
    onUnblock: (BlockedLink) -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text(strings.blockList, fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (blockedLinks.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.blockListEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(blockedLinks, key = { it.id }) { item ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            UserAvatar(avatarUrl = item.blockedAvatar, size = 48.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.blockedName.ifBlank { item.blockedId },
                                    fontWeight = FontWeight.Bold
                                )
                                if (item.blockedCountry.isNotBlank()) {
                                    Text(
                                        text = item.blockedCountry,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { onUnblock(item) },
                                modifier = Modifier.testTag("unblock_btn_${item.blockedId}")
                            ) {
                                Text(strings.unblockLabel)
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        val stream = context.contentResolver.openInputStream(uri) ?: return null
        val original = BitmapFactory.decodeStream(stream)
        stream.close()
        original?.let { scaleDownBitmap(it, 1024) }
    } catch (_: Exception) {
        null
    }
}

private fun imageProxyToScaledBitmap(image: ImageProxy): Bitmap {
    val raw = image.toBitmap()
    val rot = image.imageInfo.rotationDegrees
    val rotated = if (rot != 0) {
        val m = Matrix().apply { postRotate(rot.toFloat()) }
        Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
    } else {
        raw
    }
    return scaleDownBitmap(rotated, 900)
}

private fun scaleDownBitmap(src: Bitmap, maxDim: Int): Bitmap {
    val w = src.width
    val h = src.height
    if (w <= maxDim && h <= maxDim) return src
    val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
    return Bitmap.createScaledBitmap(src, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
}
