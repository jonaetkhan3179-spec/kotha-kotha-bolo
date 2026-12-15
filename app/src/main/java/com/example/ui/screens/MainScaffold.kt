package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.core.AppLang
import com.example.core.FirestoreAppUpdateInfo
import com.example.core.LanguagePreferences
import com.example.core.UpdateVersionComparator
import com.example.core.signOut
import com.example.core.stringsFor
import com.example.model.Friendship
import com.example.model.PublicProfile
import com.example.model.UserPrivate
import com.example.ui.theme.KothaPink
import com.example.ui.theme.KothaPurple
import com.example.ui.theme.KothaTheme
import com.example.viewmodel.KothaViewModel
import com.example.viewmodel.UiState
import com.google.firebase.auth.FirebaseUser

private enum class MainTab {
    HOME, CHAT, SUBSCRIBE, SETTINGS
}

private sealed interface SubScreen {
    data class ChatDetail(val friendshipId: String) : SubScreen
    data class PublicProfileView(val profile: PublicProfile) : SubScreen
    data object MyProfile : SubScreen
    data object EditProfile : SubScreen
    data object Verify : SubScreen
    data object Withdraw : SubScreen
    data object BlockList : SubScreen
}

@Composable
fun MainAppContent(
    firebaseUser: FirebaseUser,
    viewModel: KothaViewModel,
    currentLang: AppLang,
    onLanguageChange: (AppLang) -> Unit,
    checkingUpdates: Boolean = false,
    onCheckUpdates: (showNoUpdateMessage: (String) -> Unit) -> Unit = {},
    onRemoteUpdateFound: (FirestoreAppUpdateInfo) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val userState by viewModel.userState.collectAsStateWithLifecycle()
    val onlineProfiles by viewModel.onlineProfiles.collectAsStateWithLifecycle()
    val friendships by viewModel.friendships.collectAsStateWithLifecycle()
    val myBlockedLinks by viewModel.myBlockedLinks.collectAsStateWithLifecycle()
    val allBlockedPeerIds by viewModel.allBlockedPeerIds.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val reportsCount by viewModel.myReportsCount.collectAsStateWithLifecycle()
    val myWithdraws by viewModel.myWithdraws.collectAsStateWithLifecycle()
    val myPaymentRequests by viewModel.myPaymentRequests.collectAsStateWithLifecycle()
    val myNotifications by viewModel.myNotifications.collectAsStateWithLifecycle()
    val activeCall by viewModel.activeCall.collectAsStateWithLifecycle()
    val translatedCache by viewModel.translatedCache.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var subScreen by remember { mutableStateOf<SubScreen?>(null) }

    val currentUser: UserPrivate? = (userState as? UiState.Success)?.data
    val darkTheme = currentUser?.darkMode ?: false
    val strings = remember(currentLang) { stringsFor(currentLang) }

    LaunchedEffect(currentUser?.userId) {
        if (currentUser != null) {
            LanguagePreferences.initializeFromCloudIfUnset(context, currentUser.appLanguage)
            viewModel.onUserLoaded(currentUser, strings)
        }
    }

    LaunchedEffect(
        appConfig.latestVersionCode,
        appConfig.latestVersionName,
        appConfig.apkUrl,
        appConfig.apkDownloadUrl,
        appConfig.forceUpdate,
        appConfig.updateMessage,
        appConfig.updateNotes
    ) {
        val hasNewer = UpdateVersionComparator.isRemoteNewer(
            remoteTag = appConfig.latestVersionName,
            remoteName = appConfig.latestVersionName,
            localVersionCode = BuildConfig.VERSION_CODE,
            localVersionName = BuildConfig.VERSION_NAME,
            remoteVersionCode = appConfig.latestVersionCode.toInt()
        )
        if (hasNewer) {
            onRemoteUpdateFound(
                FirestoreAppUpdateInfo(
                    latestVersionCode = appConfig.latestVersionCode.toInt(),
                    latestVersionName = appConfig.latestVersionName,
                    apkUrl = appConfig.apkUrl,
                    apkDownloadUrl = appConfig.apkDownloadUrl,
                    forceUpdate = appConfig.forceUpdate,
                    updateMessage = appConfig.updateMessage,
                    updateNotes = appConfig.updateNotes
                )
            )
        }
    }

    KothaTheme(darkTheme = darkTheme) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (currentUser != null && subScreen == null && activeCall == null && !appConfig.maintenanceMode && !currentUser.isBannedNow() && reportsCount < 3) {
                    BoxWithConstraints {
                        if (maxWidth < 600.dp) {
                            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                MainTab.entries.forEach { tab ->
                                    val (label, icon, tag) = when (tab) {
                                        MainTab.HOME -> Triple(strings.navHome, Icons.Filled.Home, "nav_home")
                                        MainTab.CHAT -> Triple(strings.navChat, Icons.AutoMirrored.Filled.Chat, "nav_chat")
                                        MainTab.SUBSCRIBE -> Triple(strings.navSubscribe, Icons.Filled.WorkspacePremium, "nav_subscribe")
                                        MainTab.SETTINGS -> Triple(strings.navSettings, Icons.Filled.Settings, "nav_settings")
                                    }
                                    NavigationBarItem(
                                        selected = currentTab == tab,
                                        onClick = { currentTab = tab },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = { Text(label, maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = KothaPink,
                                            selectedTextColor = KothaPink,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        ),
                                        modifier = Modifier.testTag(tag)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (val state = userState) {
                    UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = KothaPink)
                        }
                    }

                    is UiState.Error -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(16.dp))
                            BigPinkButton(
                                text = strings.logout,
                                onClick = {
                                    viewModel.setOnlinePresence(false)
                                    signOut(credentialManager, scope)
                                }
                            )
                        }
                    }

                    is UiState.Success -> {
                        val user = state.data
                        if (user == null) {
                            OnboardingScreen(
                                firebaseUser = firebaseUser,
                                strings = strings,
                                busy = busy,
                                onSubmit = { name, email, avatar, gender, age, dob, phone ->
                                    viewModel.completeOnboarding(
                                        displayName = name,
                                        email = email,
                                        avatarUrl = avatar,
                                        gender = gender,
                                        age = age,
                                        dateOfBirth = dob,
                                        phoneNumber = phone,
                                        initialAppLanguage = currentLang.code,
                                        strings = strings,
                                        onDone = {}
                                    )
                                }
                            )
                        } else if (appConfig.maintenanceMode) {
                            MaintenanceGate(
                                message = appConfig.maintenanceMessage.ifBlank { strings.defaultMaintenanceMessage },
                                logoutLabel = strings.logout,
                                onLogout = {
                                    viewModel.setOnlinePresence(false)
                                    signOut(credentialManager, scope)
                                }
                            )
                        } else if (user.isBannedNow() || reportsCount >= 3) {
                            BannedGate(
                                title = strings.accountRestrictedTitle,
                                warning = user.warningMessage.ifBlank { strings.defaultBannedMessage },
                                logoutLabel = strings.logout,
                                onLogout = {
                                    viewModel.setOnlinePresence(false)
                                    signOut(credentialManager, scope)
                                }
                            )
                        } else {
                            val call = activeCall
                            if (call != null) {
                                CallScreen(
                                    user = user,
                                    callState = call,
                                    strings = strings,
                                    onNext = { viewModel.nextRandomCall(user) },
                                    onRequestFriend = { viewModel.requestFriendInCall(strings) },
                                    onEndCall = { viewModel.endCallAndShowFriendPrompt(byFreeExhaustion = false) },
                                    onRespondFriendPrompt = { accept ->
                                        viewModel.respondToFriendPrompt(user, accept, strings) { friendshipId ->
                                            currentTab = MainTab.CHAT
                                            subScreen = SubScreen.ChatDetail(friendshipId)
                                        }
                                    },
                                    onToggleMic = { viewModel.toggleMicMute() },
                                    onToggleCam = { viewModel.toggleCameraOff() },
                                    onUpdateBeauty = { viewModel.updateBeautyFilter(it) },
                                    onUpdateVoice = { viewModel.updateVoiceFilter(it) },
                                    onSendGift = { gift -> viewModel.sendGiftInCall(user, gift, strings) },
                                    onReport = { reason ->
                                        viewModel.reportUser(
                                            reportedUserId = call.peer.userId,
                                            reportedUserName = call.peer.displayName,
                                            reason = reason,
                                            source = "CALL",
                                            strings = strings
                                        )
                                    },
                                    onBlock = {
                                        viewModel.blockUser(
                                            user = user,
                                            targetUid = call.peer.userId,
                                            targetName = call.peer.displayName,
                                            targetAvatar = call.peer.avatarUrl,
                                            targetCountry = call.peer.country,
                                            strings = strings
                                        ) {
                                            viewModel.dismissCallCompletely()
                                        }
                                    },
                                    onFilterLockedMessage = {
                                        viewModel.showMessage(strings.filterLockedSubscribeMsg)
                                    }
                                )
                            } else {
                                when (val sub = subScreen) {
                                    is SubScreen.ChatDetail -> {
                                        val friendship: Friendship? = friendships.firstOrNull { it.id == sub.friendshipId }
                                        if (friendship == null) {
                                            LaunchedEffect(Unit) { subScreen = null }
                                        } else {
                                            val messages by viewModel.observeMessages(friendship.id)
                                                .collectAsStateWithLifecycle(initialValue = emptyList())
                                            val peerId = friendship.peerIdFor(user.userId)
                                            val peerName = friendship.peerNameFor(user.userId)
                                            val peerAvatar = friendship.peerAvatarFor(user.userId)
                                            val peerProfile = onlineProfiles.firstOrNull { it.userId == peerId } ?: PublicProfile(
                                                userId = peerId,
                                                displayName = peerName,
                                                avatarUrl = peerAvatar,
                                                verified = friendship.peerVerifiedFor(user.userId),
                                                online = true
                                            )
                                            ChatDetailScreen(
                                                user = user,
                                                friendship = friendship,
                                                messages = messages,
                                                translatedCache = translatedCache,
                                                strings = strings,
                                                onBack = { subScreen = null },
                                                onRequestTranslation = { msgId, text ->
                                                    viewModel.translateIfNeeded(
                                                        cacheKey = msgId,
                                                        text = text,
                                                        targetLanguage = user.ownLanguage,
                                                        autoEnabled = user.autoTranslationEnabled
                                                    )
                                                },
                                                onSendText = { txt ->
                                                    viewModel.sendTextOrVoiceOrPhotoMessage(
                                                        user = user,
                                                        friendship = friendship,
                                                        messageType = "TEXT",
                                                        text = txt,
                                                        strings = strings
                                                    )
                                                },
                                                onSendVoice = { txt, dur ->
                                                    viewModel.sendTextOrVoiceOrPhotoMessage(
                                                        user = user,
                                                        friendship = friendship,
                                                        messageType = "VOICE",
                                                        text = txt,
                                                        audioDurationSec = dur,
                                                        strings = strings
                                                    )
                                                },
                                                onSendPhoto = { uri, isPrivate ->
                                                    viewModel.sendTextOrVoiceOrPhotoMessage(
                                                        user = user,
                                                        friendship = friendship,
                                                        messageType = "PHOTO",
                                                        text = if (isPrivate) strings.privatePhotoBadge else strings.voiceNote,
                                                        photoUri = uri,
                                                        privatePhoto = isPrivate,
                                                        strings = strings
                                                    )
                                                },
                                                onStartAudioCall = {
                                                    viewModel.startDirectCallWithFriend(user, peerProfile, isVideo = false, strings = strings)
                                                },
                                                onStartVideoCall = {
                                                    viewModel.startDirectCallWithFriend(user, peerProfile, isVideo = true, strings = strings)
                                                },
                                                onReport = { reason, excerpt ->
                                                    viewModel.reportUser(
                                                        reportedUserId = peerId,
                                                        reportedUserName = peerName,
                                                        reason = reason,
                                                        source = "CHAT",
                                                        strings = strings,
                                                        chatExcerpt = excerpt
                                                    )
                                                },
                                                onBlock = {
                                                    viewModel.blockUser(
                                                        user = user,
                                                        targetUid = peerId,
                                                        targetName = peerName,
                                                        targetAvatar = peerAvatar,
                                                        targetCountry = peerProfile.country,
                                                        friendshipId = friendship.id,
                                                        strings = strings
                                                    ) {
                                                        subScreen = null
                                                    }
                                                },
                                                onShowMessage = { viewModel.showMessage(it) }
                                            )
                                        }
                                    }

                                    is SubScreen.PublicProfileView -> {
                                        PublicProfileScreen(
                                            currentUser = user,
                                            profile = sub.profile,
                                            translatedCache = translatedCache,
                                            strings = strings,
                                            onBack = { subScreen = null },
                                            onRequestTranslation = { key, text ->
                                                viewModel.translateIfNeeded(
                                                    cacheKey = key,
                                                    text = text,
                                                    targetLanguage = user.ownLanguage,
                                                    autoEnabled = user.autoTranslationEnabled
                                                )
                                            },
                                            onAddFriend = {
                                                viewModel.addFriendFromProfile(user, sub.profile, strings) { fId ->
                                                    currentTab = MainTab.CHAT
                                                    subScreen = SubScreen.ChatDetail(fId)
                                                }
                                            },
                                            onReport = { reason ->
                                                viewModel.reportUser(
                                                    reportedUserId = sub.profile.userId,
                                                    reportedUserName = sub.profile.displayName,
                                                    reason = reason,
                                                    source = "PROFILE",
                                                    strings = strings
                                                )
                                            },
                                            onBlock = {
                                                viewModel.blockUser(
                                                    user = user,
                                                    targetUid = sub.profile.userId,
                                                    targetName = sub.profile.displayName,
                                                    targetAvatar = sub.profile.avatarUrl,
                                                    targetCountry = sub.profile.country,
                                                    strings = strings
                                                ) {
                                                    subScreen = null
                                                }
                                            }
                                        )
                                    }

                                    SubScreen.MyProfile -> {
                                        MyProfileScreen(
                                            user = user,
                                            myWithdraws = myWithdraws,
                                            strings = strings,
                                            onBack = { subScreen = null },
                                            onOpenEditProfile = { subScreen = SubScreen.EditProfile },
                                            onOpenVerify = { subScreen = SubScreen.Verify },
                                            onOpenWithdraw = {
                                                when {
                                                    !user.effectiveVerified() -> {
                                                        viewModel.showMessage(strings.verifyBeforeWithdrawTitle)
                                                        subScreen = SubScreen.Verify
                                                    }
                                                    user.withdrawBalanceTaka < 1000L -> {
                                                        viewModel.showMessage(strings.minWithdrawRequiredMsg)
                                                    }
                                                    else -> subScreen = SubScreen.Withdraw
                                                }
                                            },
                                            onOpenSettings = {
                                                subScreen = null
                                                currentTab = MainTab.SETTINGS
                                            },
                                            onToggleShowStats = { show ->
                                                viewModel.saveProfile(
                                                    currentUser = user,
                                                    displayName = user.displayName,
                                                    aboutMe = user.aboutMe,
                                                    avatarUrl = user.avatarUrl,
                                                    phoneNumber = user.phoneNumber,
                                                    showStatsPublicly = show,
                                                    strings = strings,
                                                    onSuccess = {}
                                                )
                                            }
                                        )
                                    }

                                    SubScreen.EditProfile -> {
                                        EditProfileScreen(
                                            user = user,
                                            busy = busy,
                                            strings = strings,
                                            onBack = { subScreen = SubScreen.MyProfile },
                                            onSave = { name, about, avatar, phone ->
                                                viewModel.saveProfile(
                                                    currentUser = user,
                                                    displayName = name,
                                                    aboutMe = about,
                                                    avatarUrl = avatar,
                                                    phoneNumber = phone,
                                                    showStatsPublicly = user.showStatsPublicly,
                                                    strings = strings,
                                                    onSuccess = { subScreen = SubScreen.MyProfile }
                                                )
                                            }
                                        )
                                    }

                                    SubScreen.Verify -> {
                                        VerifyScreen(
                                            user = user,
                                            busy = busy,
                                            strings = strings,
                                            onBack = { subScreen = SubScreen.MyProfile },
                                            onSubmitVerification = { docType, docFullName, nidLast4, docBmp, selfieBmp ->
                                                viewModel.submitVerification(
                                                    user = user,
                                                    docType = docType,
                                                    docFullName = docFullName,
                                                    nidLast4 = nidLast4,
                                                    docBitmap = docBmp,
                                                    selfieBitmap = selfieBmp,
                                                    strings = strings,
                                                    onDone = { subScreen = SubScreen.MyProfile }
                                                )
                                            },
                                            onShowMessage = { viewModel.showMessage(it) }
                                        )
                                    }

                                    SubScreen.Withdraw -> {
                                        WithdrawScreen(
                                            user = user,
                                            appConfig = appConfig,
                                            myWithdraws = myWithdraws,
                                            busy = busy,
                                            strings = strings,
                                            onBack = { subScreen = SubScreen.MyProfile },
                                            onOpenVerify = { subScreen = SubScreen.Verify },
                                            onSubmitWithdraw = { amt, method, acct ->
                                                viewModel.submitWithdraw(user, appConfig, amt, method, acct, strings)
                                            }
                                        )
                                    }

                                    SubScreen.BlockList -> {
                                        BlockListScreen(
                                            blockedLinks = myBlockedLinks,
                                            strings = strings,
                                            onBack = { subScreen = null },
                                            onUnblock = { link ->
                                                viewModel.unblockUser(user, link.blockedId, strings)
                                            }
                                        )
                                    }

                                    null -> {
                                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                            val isExpanded = maxWidth >= 600.dp
                                            Row(modifier = Modifier.fillMaxSize()) {
                                                if (isExpanded) {
                                                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                                                        MainTab.entries.forEach { tab ->
                                                            val (label, icon) = when (tab) {
                                                                MainTab.HOME -> strings.navHome to Icons.Filled.Home
                                                                MainTab.CHAT -> strings.navChat to Icons.AutoMirrored.Filled.Chat
                                                                MainTab.SUBSCRIBE -> strings.navSubscribe to Icons.Filled.WorkspacePremium
                                                                MainTab.SETTINGS -> strings.navSettings to Icons.Filled.Settings
                                                            }
                                                            NavigationRailItem(
                                                                selected = currentTab == tab,
                                                                onClick = { currentTab = tab },
                                                                icon = { Icon(icon, contentDescription = label) },
                                                                label = { Text(label) }
                                                            )
                                                        }
                                                    }
                                                }

                                                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                                    if (reportsCount in 1..2) {
                                                        Surface(
                                                            color = MaterialTheme.colorScheme.errorContainer,
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                            ) {
                                                                Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                                                Text(
                                                                    text = strings.safetyWarningFormat(reportsCount),
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    color = MaterialTheme.colorScheme.error
                                                                )
                                                            }
                                                        }
                                                    }

                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxWidth()
                                                            .widthIn(max = 720.dp)
                                                            .align(Alignment.CenterHorizontally)
                                                    ) {
                                                        val visibleOnline = onlineProfiles.filter {
                                                            it.userId !in allBlockedPeerIds && it.userId !in user.blockedUids
                                                        }
                                                        when (currentTab) {
                                                            MainTab.HOME -> {
                                                                HomeScreen(
                                                                    user = user,
                                                                    strings = strings,
                                                                    onlineUsers = visibleOnline,
                                                                    notifications = myNotifications,
                                                                    appConfig = appConfig,
                                                                    onToggleTheme = { viewModel.toggleTheme(!user.darkMode) },
                                                                    onOpenMyProfile = { subScreen = SubScreen.MyProfile },
                                                                    onOpenPublicProfile = { profile -> subScreen = SubScreen.PublicProfileView(profile) },
                                                                    onStartRandomVideo = {
                                                                        viewModel.startRandomMatchCall(user, reportsCount, appConfig, strings)
                                                                    },
                                                                    onOpenSubscribe = { currentTab = MainTab.SUBSCRIBE },
                                                                    onDismissNotification = { notifId -> viewModel.markNotificationRead(notifId) }
                                                                )
                                                            }

                                                            MainTab.CHAT -> {
                                                                ChatListScreen(
                                                                    user = user,
                                                                    friendships = friendships,
                                                                    onlineProfiles = visibleOnline,
                                                                    allBlockedPeerIds = allBlockedPeerIds,
                                                                    strings = strings,
                                                                    onOpenChat = { f -> subScreen = SubScreen.ChatDetail(f.id) },
                                                                    onBlockPeer = { f ->
                                                                        val peerId = f.peerIdFor(user.userId)
                                                                        val peerCountry = onlineProfiles.firstOrNull { it.userId == peerId }?.country.orEmpty()
                                                                        viewModel.blockUser(
                                                                            user = user,
                                                                            targetUid = peerId,
                                                                            targetName = f.peerNameFor(user.userId),
                                                                            targetAvatar = f.peerAvatarFor(user.userId),
                                                                            targetCountry = peerCountry,
                                                                            friendshipId = f.id,
                                                                            strings = strings
                                                                        )
                                                                    },
                                                                    onReportPeer = { f, reason ->
                                                                        viewModel.reportUser(
                                                                            reportedUserId = f.peerIdFor(user.userId),
                                                                            reportedUserName = f.peerNameFor(user.userId),
                                                                            reason = reason,
                                                                            source = "CHAT_LIST",
                                                                            strings = strings
                                                                        )
                                                                    }
                                                                )
                                                            }

                                                            MainTab.SUBSCRIBE -> {
                                                                SubscribeScreen(
                                                                    user = user,
                                                                    appConfig = appConfig,
                                                                    myPaymentRequests = myPaymentRequests,
                                                                    strings = strings,
                                                                    busy = busy,
                                                                    onSubmitPersonalPayment = { kind, pkgId, pkgName, amt, coins, days, method, trxId, senderNum, screenshotBmp, onDone ->
                                                                        viewModel.submitPersonalPaymentRequest(
                                                                            user = user,
                                                                            kind = kind,
                                                                            packageId = pkgId,
                                                                            packageName = pkgName,
                                                                            amountTaka = amt,
                                                                            coinsAdded = coins,
                                                                            validityDays = days,
                                                                            method = method,
                                                                            trxId = trxId,
                                                                            senderNumber = senderNum,
                                                                            screenshotBitmap = screenshotBmp,
                                                                            strings = strings,
                                                                            onDone = onDone
                                                                        )
                                                                    },
                                                                    onCancelSubscription = { viewModel.cancelSubscription(strings) },
                                                                    onShowMessage = { msg -> viewModel.showMessage(msg) }
                                                                )
                                                            }

                                                            MainTab.SETTINGS -> {
                                                                SettingsScreen(
                                                                    user = user,
                                                                    appConfig = appConfig,
                                                                    currentLang = currentLang,
                                                                    strings = strings,
                                                                    busy = busy,
                                                                    onLanguageSelected = { newLang ->
                                                                        onLanguageChange(newLang)
                                                                        viewModel.switchAppLanguageImmediate(newLang.code)
                                                                    },
                                                                    onSaveSettings = { prefGender, prefLang, ownLang, audio, video, free, dark, notif, appLang, autoTrans ->
                                                                        viewModel.saveSettings(
                                                                            preferredGender = prefGender,
                                                                            preferredLanguage = prefLang,
                                                                            ownLanguage = ownLang,
                                                                            audioEnabled = audio,
                                                                            videoEnabled = video,
                                                                            freeNow = free,
                                                                            darkMode = dark,
                                                                            notificationsEnabled = notif,
                                                                            appLanguage = appLang,
                                                                            autoTranslationEnabled = autoTrans,
                                                                            strings = strings
                                                                        )
                                                                    },
                                                                    onOpenEditProfile = { subScreen = SubScreen.EditProfile },
                                                                    onOpenBlockList = { subScreen = SubScreen.BlockList },
                                                                    checkingUpdates = checkingUpdates,
                                                                    onCheckUpdates = {
                                                                        onCheckUpdates { noUpdateMsg ->
                                                                            viewModel.showMessage(noUpdateMsg)
                                                                        }
                                                                    },
                                                                    onShowMessage = { msg -> viewModel.showMessage(msg) },
                                                                    onLogout = {
                                                                        viewModel.setOnlinePresence(false)
                                                                        signOut(credentialManager, scope)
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
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MaintenanceGate(message: String, logoutLabel: String, onLogout: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Build,
            contentDescription = null,
            tint = KothaPurple,
            modifier = Modifier.size(64.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        BigPinkButton(text = logoutLabel, onClick = onLogout)
    }
}

@Composable
private fun BannedGate(title: String, warning: String, logoutLabel: String, onLogout: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.GppBad,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
                Text(
                    text = warning,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                BigPinkButton(text = logoutLabel, onClick = onLogout)
            }
        }
    }
}
