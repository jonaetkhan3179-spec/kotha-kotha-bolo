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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                    verified = profile.verified,
                    online = profile.online,
                    contentDescription = "Tap to view photo full screen",
                    onClick = { showFullPhoto = true }
                )
            }

            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    VerifiedNameRow(
                        name = "${profile.displayName}, ${profile.age}",
                        verified = profile.verified,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "${profile.country} • Speaks ${profile.ownLanguage}",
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
                        Text("About Me", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = KothaPurple)
                        Text(
                            text = translatedAbout.ifBlank { "No bio yet." },
                            style = MaterialTheme.typography.bodyLarge
                        )
                        if (currentUser.autoTranslationEnabled && translatedAbout != profile.aboutMe && profile.aboutMe.isNotBlank()) {
                            Text(
                                text = "Original: ${profile.aboutMe}",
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
                                Text("Talk Time", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${profile.totalTalkMinutes} mins", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Gifts Received", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        contentDescription = "Full profile photo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(R.drawable.img_default_avatar),
                        contentDescription = "Default profile photo",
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
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                }
            }
        }
    }

    if (showReportDialog) {
        ReportDialog(
            targetName = profile.displayName,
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
        "Free Plan"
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
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                        UserAvatar(avatarUrl = user.avatarUrl, size = 76.dp, verified = user.verified, online = true)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            VerifiedNameRow(name = "${user.displayName}, ${user.age}", verified = user.verified)
                            Text("${user.country} • ${user.ownLanguage}", style = MaterialTheme.typography.bodySmall)
                            Text(user.aboutMe.ifBlank { "No bio yet" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Owner-Only Private Info Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        ListItem(
                            headlineContent = { Text("Email (Private)") },
                            supportingContent = { Text(user.email.ifBlank { "Not set" }) }
                        )
                        ListItem(
                            headlineContent = { Text("Phone Number (For Withdraw)") },
                            supportingContent = { Text(user.phoneNumber.ifBlank { "Not set (optional)" }) }
                        )
                        ListItem(
                            headlineContent = { Text("Coin Balance") },
                            supportingContent = { Text("${user.coinBalance} Coins", color = GoldCoin, fontWeight = FontWeight.Bold) }
                        )
                        ListItem(
                            headlineContent = { Text("Subscribe Status & End Date") },
                            supportingContent = { Text(if (isSub) "VIP Active until $subEndText" else "Free User") }
                        )
                        ListItem(
                            headlineContent = { Text("Withdraw Balance") },
                            supportingContent = {
                                Text("Available: ${user.withdrawBalanceTaka} Tk • Pending: ${user.lockedWithdrawBalanceTaka} Tk")
                            }
                        )
                        ListItem(
                            headlineContent = { Text("Talk Time & Gift Count") },
                            supportingContent = { Text("${user.totalTalkMinutes} mins • ${user.totalGiftsReceived} gifts") }
                        )
                        ListItem(
                            headlineContent = { Text("Show Talk Time & Gift Count on Public Profile") },
                            supportingContent = { Text("Default OFF for your privacy") },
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
                        enabled = !user.verified && user.verificationStatus != "PENDING",
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (user.verified) VerifiedBlue else KothaPurple
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("my_profile_verify_btn")
                    ) {
                        Icon(Icons.Filled.Verified, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                user.verified -> strings.verifiedBadge
                                user.verificationStatus == "PENDING" -> "Pending"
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
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                    verified = user.verified,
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
                        Text("Change Photo")
                    }
                    if (avatarUrl.isNotBlank()) {
                        OutlinedButton(onClick = { avatarUrl = "" }) {
                            Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(6.dp))
                            Text("Delete Photo", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(60) },
                    enabled = !user.verified,
                    label = { Text("Name") },
                    supportingText = {
                        if (user.verified) {
                            Text("Verified user cannot change Name to different name from NID")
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
                    label = { Text("About Me (max 200 chars)") },
                    supportingText = { Text("No bad words, no phone numbers, and no social links.") },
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
                    label = { Text("Phone Number (bKash / Nagad / Rocket)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                BigPinkButton(
                    text = "Save Profile",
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
    onSubmitVerification: (docType: String, docSummary: String, docBitmap: Bitmap?, selfieBitmap: Bitmap) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var docType by remember { mutableStateOf("NID") }
    var docNumberOrNote by remember { mutableStateOf("") }
    var docBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selfieBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val camPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPerm = granted
        if (!granted) onShowMessage("Camera permission required for Live Selfie verification")
    }

    val docPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            docBitmap = decodeScaledBitmap(context, uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("Identity Verification", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Rules for Verification", fontWeight = FontWeight.Bold)
                        Text("1. Upload NID or Birth Certificate.", style = MaterialTheme.typography.bodySmall)
                        Text("2. Live Selfie ONLY from front camera (no gallery selfie).", style = MaterialTheme.typography.bodySmall)
                        Text("3. Must match Profile Name (${user.displayName}) & 18+.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            item {
                Text("1. Document Type", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = docType == "NID",
                        onClick = { docType = "NID" },
                        label = { Text("NID") }
                    )
                    FilterChip(
                        selected = docType == "BIRTH_CERT",
                        onClick = { docType = "BIRTH_CERT" },
                        label = { Text("Birth Certificate") }
                    )
                }
            }

            item {
                OutlinedButton(
                    onClick = {
                        docPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Filled.Badge, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (docBitmap == null) "Select $docType Photo" else "$docType Photo Selected ✓")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = docNumberOrNote,
                    onValueChange = { docNumberOrNote = it.take(100) },
                    label = { Text("Full Name on Document & Last 4 Digits (Optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Text("2. Live Selfie (Camera Only)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (!hasCameraPerm) {
                    OutlinedButton(
                        onClick = { camPermLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Grant Camera Permission for Live Selfie")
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
                                    onShowMessage("Camera initializing, please wait a second")
                                    return@Button
                                }
                                capture.takePicture(
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            val bmp = imageProxyToScaledBitmap(image)
                                            image.close()
                                            selfieBitmap = bmp
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            onShowMessage("Capture failed: ${exception.message}")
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
                            Text("Take Live Selfie")
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Image(
                                bitmap = selfieBitmap!!.asImageBitmap(),
                                contentDescription = "Captured live selfie",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(160.dp)
                                    .clip(CircleShape)
                            )
                            TextButtonRow(onRetake = { selfieBitmap = null })
                        }
                    }
                }
            }

            item {
                BigPinkButton(
                    text = "Submit Verification",
                    loading = busy,
                    enabled = selfieBitmap != null && docBitmap != null,
                    testTag = "verify_submit_btn",
                    onClick = {
                        val selfie = selfieBitmap ?: return@BigPinkButton
                        val summary = "$docType • ${user.displayName} • ${docNumberOrNote.ifBlank { "Document uploaded" }}"
                        onSubmitVerification(docType, summary, docBitmap, selfie)
                    }
                )
            }
        }
    }
}

@Composable
private fun TextButtonRow(onRetake: () -> Unit) {
    androidx.compose.material3.TextButton(onClick = onRetake) {
        Text("Retake Live Selfie")
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WithdrawScreen(
    user: UserPrivate,
    myWithdraws: List<WithdrawRequest>,
    busy: Boolean,
    strings: UiStrings,
    onBack: () -> Unit,
    onOpenVerify: () -> Unit,
    onSubmitWithdraw: (amountTaka: Long, method: WithdrawMethod, accountDetail: String) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedMethod by remember { mutableStateOf(WithdrawMethod.BKASH) }
    var amountInput by remember { mutableStateOf("1000") }
    var accountDetail by remember(user.phoneNumber) { mutableStateOf(user.phoneNumber) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text(strings.withdrawBalance, fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                        Text("Available Withdraw Balance", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "${user.withdrawBalanceTaka} Taka",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = KothaPink
                        )
                        Text(
                            text = "Locked (Pending): ${user.lockedWithdrawBalanceTaka} Taka • Minimum Withdraw: 1000 Taka",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (!user.verified) {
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
                                    text = "Taka tulte hole age Verify koro",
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
            } else {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Select Payout Method", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WithdrawMethod.entries.forEach { method ->
                                FilterChip(
                                    selected = selectedMethod == method,
                                    onClick = {
                                        selectedMethod = method
                                        accountDetail = if (method.isForeign) "" else user.phoneNumber
                                    },
                                    label = { Text(method.label) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { amountInput = it.filter { ch -> ch.isDigit() }.take(7) },
                            label = { Text("Amount (Taka, min 1000)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = accountDetail,
                            onValueChange = { accountDetail = it.take(120) },
                            label = {
                                Text(
                                    if (selectedMethod.isForeign) "Payoneer Email (Foreign Payout)"
                                    else "${selectedMethod.code} Phone Number"
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        BigPinkButton(
                            text = strings.withdrawAction,
                            loading = busy,
                            testTag = "submit_withdraw_btn",
                            onClick = {
                                val amt = amountInput.toLongOrNull() ?: 0L
                                onSubmitWithdraw(amt, selectedMethod, accountDetail)
                            }
                        )
                    }
                }
            }

            if (myWithdraws.isNotEmpty()) {
                item {
                    Text("Withdraw History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(myWithdraws, key = { it.id }) { req ->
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
                            Column {
                                Text("${req.amountTaka} Taka • ${req.method}", fontWeight = FontWeight.Bold)
                                Text(req.accountDetail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            PillBadge(
                                text = req.status,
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
            }
        }
    }
}

private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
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
