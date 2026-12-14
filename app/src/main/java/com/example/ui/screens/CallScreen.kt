package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.UiStrings
import com.example.core.findActivity
import com.example.model.BeautyFilterSettings
import com.example.model.GiftItem
import com.example.model.UserPrivate
import com.example.model.VoiceFilterType
import com.example.ui.theme.KothaPink
import com.example.ui.theme.KothaPurple
import com.example.viewmodel.ActiveCallState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CallScreen(
    user: UserPrivate,
    callState: ActiveCallState,
    strings: UiStrings,
    onNext: () -> Unit,
    onRequestFriend: () -> Unit,
    onEndCall: () -> Unit,
    onRespondFriendPrompt: (Boolean) -> Unit,
    onToggleMic: () -> Unit,
    onToggleCam: () -> Unit,
    onUpdateBeauty: (BeautyFilterSettings) -> Unit,
    onUpdateVoice: (VoiceFilterType) -> Unit,
    onSendGift: (GiftItem) -> Unit,
    onReport: (String) -> Unit,
    onBlock: () -> Unit,
    onFilterLockedMessage: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Silent screenshot & screen-record blocking during calls
    DisposableEffect(activity) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    BackHandler {
        onEndCall()
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        hasCameraPermission = perms[Manifest.permission.CAMERA] == true || hasCameraPermission
        hasAudioPermission = perms[Manifest.permission.RECORD_AUDIO] == true || hasAudioPermission
    }

    LaunchedEffect(Unit) {
        val needed = buildList {
            if (!hasCameraPermission && callState.isVideoCall) add(Manifest.permission.CAMERA)
            if (!hasAudioPermission) add(Manifest.permission.RECORD_AUDIO)
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    var showFilterSheet by remember { mutableStateOf(false) }
    var showGiftSheet by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    val timerText = remember(callState.elapsedSeconds, callState.maxSeconds) {
        val max = callState.maxSeconds
        if (max != null) {
            val rem = (max - callState.elapsedSeconds).coerceAtLeast(0)
            "00:%02d".format(rem)
        } else {
            val mins = callState.elapsedSeconds / 60
            val secs = callState.elapsedSeconds % 60
            "%02d:%02d".format(mins, secs)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1F0C33), Color(0xFF33113A), Color(0xFF14091E))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            UserAvatar(
                avatarUrl = callState.peer.avatarUrl,
                size = 156.dp,
                verified = callState.peer.effectiveVerified(),
                online = true
            )
            Spacer(Modifier.height(16.dp))
            VerifiedNameRow(
                name = "${callState.peer.displayName}, ${callState.peer.age}",
                verified = callState.peer.effectiveVerified(),
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "${callState.peer.country} • ${strings.languageDisplayName(callState.peer.ownLanguage)}",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.8f)
            )
            if (callState.isAiPartner) {
                Spacer(Modifier.height(8.dp))
                PillBadge(
                    text = strings.aiPracticeBadge,
                    containerColor = KothaPurple.copy(alpha = 0.55f),
                    contentColor = Color.White
                )
            }
            if (callState.beautyFilter.enabled || callState.voiceFilter != VoiceFilterType.OFF) {
                Spacer(Modifier.height(8.dp))
                val bStatus = if (callState.beautyFilter.enabled) strings.onLabel else strings.offLabel
                PillBadge(
                    text = "${strings.beautyFilterTitle}: $bStatus • ${strings.voiceFilterTitle}: ${strings.voiceFilterDisplay(callState.voiceFilter)}",
                    containerColor = KothaPink.copy(alpha = 0.45f),
                    contentColor = Color.White
                )
            }
        }

        // Top Call Bar: Timer + Small compact corner Report & Block buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (callState.isFreeTrial) KothaPink else KothaPurple
            ) {
                Text(
                    text = if (callState.isFreeTrial) strings.trialTimerFormat(timerText) else strings.vipTimerFormat(timerText),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { showReportDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("call_report_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Flag,
                            contentDescription = strings.report,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onBlock,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("call_block_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Block,
                            contentDescription = strings.block,
                            tint = Color(0xFFFF6B6B),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Self CameraX PIP Preview
        if (callState.isVideoCall && hasCameraPermission && !callState.cameraOff) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(2.dp, KothaPink),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 68.dp, end = 16.dp)
                    .size(width = 104.dp, height = 144.dp)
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
                                provider.unbindAll()
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_FRONT_CAMERA,
                                    preview
                                )
                            } catch (_: Exception) {
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Gift Animation Overlay
        AnimatedVisibility(
            visible = callState.activeGiftAnimation != null,
            enter = scaleIn(animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val gift = callState.activeGiftAnimation
            if (gift != null) {
                val scale by animateFloatAsState(1.1f, label = "giftScale")
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = KothaPink.copy(alpha = 0.92f),
                    shadowElevation = 12.dp,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = gift.emoji, fontSize = (56 * scale).sp)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = strings.sentGiftFormat(gift.name),
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${gift.coinCost} ${strings.coinsLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // Bottom Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onNext,
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KothaPurple),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("call_next_button")
                ) {
                    Icon(Icons.Filled.SkipNext, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.nextMatch, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onRequestFriend,
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (callState.friendRequestedByMe) Color(0xFF10B981) else KothaPink
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("call_friend_button")
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (callState.friendRequestedByMe) strings.sentBtn else strings.friendBtn, fontWeight = FontWeight.Bold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleMic,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Icon(
                        imageVector = if (callState.micMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                        contentDescription = strings.audioCall,
                        tint = Color.White
                    )
                }

                IconButton(
                    onClick = onToggleCam,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Icon(
                        imageVector = if (callState.cameraOff) Icons.Filled.VideocamOff else Icons.Filled.Videocam,
                        contentDescription = strings.videoCall,
                        tint = Color.White
                    )
                }

                IconButton(
                    onClick = {
                        if (user.isSubscriptionValidNow()) {
                            showFilterSheet = true
                        } else {
                            onFilterLockedMessage()
                        }
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(KothaPurple.copy(alpha = 0.7f))
                        .testTag("call_filter_button")
                ) {
                    Icon(Icons.Filled.FaceRetouchingNatural, contentDescription = strings.beautyVoiceFilter, tint = Color.White)
                }

                IconButton(
                    onClick = { showGiftSheet = true },
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(KothaPink.copy(alpha = 0.85f))
                        .testTag("call_gift_button")
                ) {
                    Icon(Icons.Filled.CardGiftcard, contentDescription = strings.sendGift, tint = Color.White)
                }

                IconButton(
                    onClick = onEndCall,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                        .testTag("call_end_button")
                ) {
                    Icon(Icons.Filled.CallEnd, contentDescription = strings.closeLabel, tint = Color.White)
                }
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.beautyFilterTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Switch(
                        checked = callState.beautyFilter.enabled,
                        onCheckedChange = { onUpdateBeauty(callState.beautyFilter.copy(enabled = it)) }
                    )
                }
                if (callState.beautyFilter.enabled) {
                    Text(strings.skinSmoothFormat((callState.beautyFilter.skinSmooth * 100).toInt()))
                    Slider(
                        value = callState.beautyFilter.skinSmooth,
                        onValueChange = { onUpdateBeauty(callState.beautyFilter.copy(skinSmooth = it)) }
                    )
                    Text(strings.slimFaceFormat((callState.beautyFilter.slimFace * 100).toInt()))
                    Slider(
                        value = callState.beautyFilter.slimFace,
                        onValueChange = { onUpdateBeauty(callState.beautyFilter.copy(slimFace = it)) }
                    )
                    Text(strings.bigEyesFormat((callState.beautyFilter.bigEyes * 100).toInt()))
                    Slider(
                        value = callState.beautyFilter.bigEyes,
                        onValueChange = { onUpdateBeauty(callState.beautyFilter.copy(bigEyes = it)) }
                    )
                }

                Text(strings.voiceFilterTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VoiceFilterType.entries.forEach { vf ->
                        FilterChip(
                            selected = callState.voiceFilter == vf,
                            onClick = { onUpdateVoice(vf) },
                            label = { Text(strings.voiceFilterDisplay(vf)) }
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showGiftSheet) {
        ModalBottomSheet(onDismissRequest = { showGiftSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.sendGift, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    PillBadge(
                        text = "${user.coinBalance} ${strings.coinsLabel}",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GiftItem.ALL.forEach { gift ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .width(84.dp)
                                .clickable {
                                    showGiftSheet = false
                                    onSendGift(gift)
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(gift.emoji, fontSize = 28.sp)
                                Text(gift.name, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text("${gift.coinCost}c", style = MaterialTheme.typography.labelSmall, color = KothaPink)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (callState.showPostCallFriendPrompt) {
        AlertDialog(
            onDismissRequest = {},
            title = {
                Text(
                    text = strings.friendBanabe,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (callState.callEndedByFreeExhaustion) {
                        Text(
                            text = strings.freeCallsExhaustedMsg,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = strings.friendPromptBodyFormat(callState.peer.displayName)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onRespondFriendPrompt(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = KothaPink),
                    modifier = Modifier.testTag("friend_prompt_yes")
                ) {
                    Text(strings.yes)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { onRespondFriendPrompt(false) },
                    modifier = Modifier.testTag("friend_prompt_no")
                ) {
                    Text(strings.no)
                }
            }
        )
    }

    if (showReportDialog) {
        ReportDialog(
            targetName = callState.peer.displayName,
            strings = strings,
            onDismiss = { showReportDialog = false },
            onSubmit = { reason ->
                showReportDialog = false
                onReport(reason)
            }
        )
    }
}
