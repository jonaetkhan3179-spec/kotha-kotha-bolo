package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.core.UiStrings
import com.example.core.findActivity
import com.example.model.ChatMessage
import com.example.model.Friendship
import com.example.model.PublicProfile
import com.example.model.UserPrivate
import com.example.ui.theme.KothaPink
import com.example.ui.theme.KothaPurple
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ChatListScreen(
    user: UserPrivate,
    friendships: List<Friendship>,
    onlineProfiles: List<PublicProfile>,
    allBlockedPeerIds: Set<String>,
    strings: UiStrings,
    onOpenChat: (Friendship) -> Unit,
    onBlockPeer: (Friendship) -> Unit,
    onReportPeer: (Friendship, String) -> Unit
) {
    val activeFriends = friendships.filter { f ->
        val peerId = f.peerIdFor(user.userId)
        f.status == "ACCEPTED" && peerId !in allBlockedPeerIds && peerId !in user.blockedUids
    }
    var reportTarget by remember { mutableStateOf<Friendship?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = strings.chatListTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))

        if (activeFriends.isEmpty()) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.noFriendsYet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp)
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(activeFriends, key = { it.id }) { friendship ->
                    val peerId = friendship.peerIdFor(user.userId)
                    val peerProfile = onlineProfiles.firstOrNull { it.userId == peerId }
                    val isOnline = peerProfile?.online ?: false
                    val timeLabel = friendship.lastMessageAt?.toDate()?.let {
                        SimpleDateFormat("hh:mm a", Locale.US).format(it)
                    } ?: strings.onlineLabel
                    var menuOpen by remember(friendship.id) { mutableStateOf(false) }

                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_item_${friendship.id}")
                            .clickable { onOpenChat(friendship) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UserAvatar(
                                avatarUrl = friendship.peerAvatarFor(user.userId),
                                size = 54.dp,
                                verified = friendship.peerVerifiedFor(user.userId),
                                online = isOnline
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                VerifiedNameRow(
                                    name = friendship.peerNameFor(user.userId),
                                    verified = friendship.peerVerifiedFor(user.userId)
                                )
                                Text(
                                    text = friendship.lastMessage.ifBlank { strings.tapToStartChatting },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = timeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Box {
                                IconButton(
                                    onClick = { menuOpen = true },
                                    modifier = Modifier.testTag("chat_list_menu_${friendship.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MoreVert,
                                        contentDescription = strings.block
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false }
                                ) {
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.Flag,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        text = { Text(strings.report) },
                                        onClick = {
                                            menuOpen = false
                                            reportTarget = friendship
                                        }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.Block,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        text = { Text(strings.block, color = MaterialTheme.colorScheme.error) },
                                        onClick = {
                                            menuOpen = false
                                            onBlockPeer(friendship)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    reportTarget?.let { targetFriendship ->
        ReportDialog(
            targetName = targetFriendship.peerNameFor(user.userId),
            strings = strings,
            onDismiss = { reportTarget = null },
            onSubmit = { reason ->
                reportTarget = null
                onReportPeer(targetFriendship, reason)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailScreen(
    user: UserPrivate,
    friendship: Friendship,
    messages: List<ChatMessage>,
    translatedCache: Map<String, String>,
    strings: UiStrings,
    onBack: () -> Unit,
    onRequestTranslation: (String, String) -> Unit,
    onSendText: (String) -> Unit,
    onSendVoice: (String, Long) -> Unit,
    onSendPhoto: (String, Boolean) -> Unit,
    onStartAudioCall: () -> Unit,
    onStartVideoCall: () -> Unit,
    onReport: (String, String) -> Unit,
    onBlock: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val peerName = friendship.peerNameFor(user.userId)
    val peerAvatar = friendship.peerAvatarFor(user.userId)
    val peerVerified = friendship.peerVerifiedFor(user.userId)

    var textInput by remember { mutableStateOf("") }
    var privatePhotoMode by remember { mutableStateOf(false) }
    var viewingPhoto by remember { mutableStateOf<ChatMessage?>(null) }
    var showReportDialog by remember { mutableStateOf(false) }

    var isRecording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableLongStateOf(0L) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }

    var hasAudioPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val audioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPerm = granted
        if (!granted) onShowMessage(strings.micPermissionVoiceMsg)
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordSeconds = 0L
            while (isRecording) {
                delay(1000L)
                recordSeconds++
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                recorder?.release()
            } catch (_: Exception) {
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onSendPhoto(uri.toString(), privatePhotoMode)
        }
    }

    val isSub = user.isSubscriptionValidNow()
    val freeUsed = friendship.myFreeMsgCount(user.userId)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        TopAppBar(
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UserAvatar(avatarUrl = peerAvatar, size = 38.dp, verified = peerVerified)
                    VerifiedNameRow(name = peerName, verified = peerVerified)
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
                }
            },
            actions = {
                IconButton(onClick = onStartAudioCall, modifier = Modifier.testTag("chat_audio_call_btn")) {
                    Icon(Icons.Filled.Call, contentDescription = strings.audioCall, tint = KothaPurple)
                }
                IconButton(onClick = onStartVideoCall, modifier = Modifier.testTag("chat_video_call_btn")) {
                    Icon(Icons.Filled.Videocam, contentDescription = strings.videoCall, tint = KothaPink)
                }
                IconButton(onClick = { showReportDialog = true }, modifier = Modifier.testTag("chat_report_btn")) {
                    Icon(Icons.Filled.Flag, contentDescription = strings.report, tint = MaterialTheme.colorScheme.error)
                }
                IconButton(onClick = onBlock, modifier = Modifier.testTag("chat_block_btn")) {
                    Icon(Icons.Filled.Block, contentDescription = strings.block, tint = MaterialTheme.colorScheme.error)
                }
            }
        )

        if (!isSub) {
            Surface(
                color = if (freeUsed >= 10L) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (freeUsed >= 10L) {
                        strings.freeChatLimitReached
                    } else {
                        strings.freeChatCounterFormat(freeUsed)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (freeUsed >= 10L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == user.userId
                LaunchedEffect(msg.id, user.autoTranslationEnabled, user.ownLanguage) {
                    if (!isMine && user.autoTranslationEnabled && msg.text.isNotBlank() && msg.translatedText.isBlank()) {
                        onRequestTranslation(msg.id, msg.text)
                    }
                }
                val translatedDisplay = when {
                    !user.autoTranslationEnabled -> msg.text
                    isMine -> msg.text
                    msg.translatedText.isNotBlank() && msg.sourceLanguage != user.ownLanguage -> msg.translatedText
                    else -> translatedCache[msg.id] ?: msg.text
                }

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isMine) KothaPink else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.widthIn(max = 290.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            when (msg.messageType) {
                                "PHOTO" -> {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 210.dp, height = 160.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { viewingPhoto = msg }
                                    ) {
                                        AsyncImage(
                                            model = msg.photoUri,
                                            contentDescription = strings.privatePhotoBadge,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (msg.privatePhoto) {
                                            Surface(
                                                color = Color.Black.copy(alpha = 0.65f),
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Filled.Lock, contentDescription = strings.privatePhotoBadge, tint = Color.White, modifier = Modifier.size(14.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(strings.privatePhotoBadge, color = Color.White, style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                                "VOICE" -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                if (msg.photoUri.isNotBlank()) {
                                                    try {
                                                        val mp = MediaPlayer().apply {
                                                            setDataSource(msg.photoUri)
                                                            prepare()
                                                            start()
                                                        }
                                                        mp.setOnCompletionListener { it.release() }
                                                    } catch (_: Exception) {
                                                        onShowMessage(strings.voicePlaybackUnavailable)
                                                    }
                                                } else {
                                                    onShowMessage(strings.voiceClipFormat(msg.audioDurationSec))
                                                }
                                            },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(if (isMine) Color.White.copy(alpha = 0.25f) else KothaPurple.copy(alpha = 0.2f))
                                        ) {
                                            Icon(
                                                Icons.Filled.PlayArrow,
                                                contentDescription = strings.voiceNote,
                                                tint = if (isMine) Color.White else KothaPurple
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = translatedDisplay,
                                                color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                text = "${strings.voiceClipFormat(msg.audioDurationSec)} • ${strings.originalPrefix} ${msg.text}",
                                                color = if (isMine) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                }
                                else -> {
                                    Text(
                                        text = translatedDisplay,
                                        color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (!isMine && user.autoTranslationEnabled && translatedDisplay != msg.text) {
                                        Text(
                                            text = msg.text,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = privatePhotoMode,
                    onClick = { privatePhotoMode = !privatePhotoMode },
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = {
                        Text(
                            text = "${strings.privatePhotoLabel}: ${if (privatePhotoMode) strings.onLabel else strings.offLabel}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("chat_photo_picker_btn")
                ) {
                    Icon(Icons.Filled.Photo, contentDescription = strings.privatePhotoBadge, tint = KothaPurple)
                }

                IconButton(
                    onClick = {
                        if (!hasAudioPerm) {
                            audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            return@IconButton
                        }
                        if (!isRecording) {
                            try {
                                val outFile = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
                                @Suppress("DEPRECATION")
                                val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
                                mr.apply {
                                    setAudioSource(MediaRecorder.AudioSource.MIC)
                                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                                    setOutputFile(outFile.absolutePath)
                                    prepare()
                                    start()
                                }
                                recorder = mr
                                isRecording = true
                            } catch (_: Exception) {
                                onSendVoice("${strings.voiceNote} (${strings.languageDisplayName(user.ownLanguage)})", 3L)
                            }
                        } else {
                            try {
                                recorder?.stop()
                                recorder?.release()
                            } catch (_: Exception) {
                            }
                            recorder = null
                            isRecording = false
                            val dur = recordSeconds.coerceAtLeast(1L)
                            onSendVoice(strings.voiceClipFormat(dur), dur)
                        }
                    },
                    modifier = Modifier.testTag("chat_voice_btn")
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = strings.voiceNote,
                        tint = if (isRecording) MaterialTheme.colorScheme.error else KothaPink
                    )
                }

                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    placeholder = {
                        Text(if (isRecording) strings.recordingFormat(recordSeconds) else strings.typeMessageHint)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )

                IconButton(
                    onClick = {
                        val trimmed = textInput.trim()
                        if (trimmed.isNotEmpty()) {
                            onSendText(trimmed)
                            textInput = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(KothaPink)
                        .testTag("chat_send_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.sentBtn, tint = Color.White)
                }
            }
        }
    }

    if (viewingPhoto != null) {
        val photoMsg = viewingPhoto!!
        Dialog(
            onDismissRequest = { viewingPhoto = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            DisposableEffect(photoMsg.privatePhoto) {
                if (photoMsg.privatePhoto) {
                    activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
                onDispose {
                    if (photoMsg.privatePhoto) {
                        activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AsyncImage(
                    model = photoMsg.photoUri,
                    contentDescription = strings.privatePhotoBadge,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (photoMsg.privatePhoto) {
                        PillBadge(
                            text = strings.privatePhotoViewerBadge,
                            containerColor = KothaPink,
                            contentColor = Color.White
                        )
                    } else {
                        IconButton(
                            onClick = { onShowMessage(strings.photoSavedToGallery) },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f))
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = strings.saveLabel, tint = Color.White)
                        }
                    }
                    IconButton(
                        onClick = { viewingPhoto = null },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f))
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = strings.closeLabel, tint = Color.White)
                    }
                }
            }
        }
    }

    if (showReportDialog) {
        val excerpt = messages.takeLast(8).joinToString("\n") { "${it.senderId.take(6)}: ${it.text}" }
        ReportDialog(
            targetName = peerName,
            strings = strings,
            onDismiss = { showReportDialog = false },
            onSubmit = { reason ->
                showReportDialog = false
                onReport(reason, excerpt)
            }
        )
    }
}
