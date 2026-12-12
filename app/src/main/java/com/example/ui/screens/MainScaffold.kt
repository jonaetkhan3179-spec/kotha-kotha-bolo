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
import com.example.core.AppLang
import com.example.core.signOut
import com.example.core.stringsFor
import com.example.model.Friendship
import com.example.model.PublicProfile
import com.example.model.UserPrivate
import com.example.ui.theme.KothaPink
import com.example.ui.theme.KothaPurple
import com.example.ui.theme.KothaTheme
import com.example.viewmodel.AdminViewModel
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
    data object Admin : SubScreen
}

@Composable
fun MainAppContent(
    firebaseUser: FirebaseUser,
    viewModel: KothaViewModel,
    adminViewModel: AdminViewModel,
    initialAdminRoute: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val userState by viewModel.userState.collectAsStateWithLifecycle()
    val onlineProfiles by viewModel.onlineProfiles.collectAsStateWithLifecycle()
    val friendships by viewModel.friendships.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val reportsCount by viewModel.myReportsCount.collectAsStateWithLifecycle()
    val myWithdraws by viewModel.myWithdraws.collectAsStateWithLifecycle()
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
    var subScreen by remember(initialAdminRoute) {
        mutableStateOf<SubScreen?>(if (initialAdminRoute) SubScreen.Admin else null)
    }

    val currentUser: UserPrivate? = (userState as? UiState.Success)?.data
    val darkTheme = currentUser?.darkMode ?: false
    val lang = if (currentUser?.appLanguage == "BN") AppLang.BN else AppLang.EN
    val strings = remember(lang) { stringsFor(lang) }

    LaunchedEffect(currentUser?.userId) {
        if (currentUser != null) {
            viewModel.onUserLoaded(currentUser)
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
                                text = "Logout",
                                onClick = { signOut(credentialManager, scope) }
                            )
                        }
                    }

                    is UiState.Success -> {
                        val user = state.data
                        if (subScreen == SubScreen.Admin) {
                            AdminScreen(
                                adminViewModel = adminViewModel,
                                appConfig = appConfig,
                                onBack = { subScreen = null },
                                onShowMessage = { viewModel.showMessage(it) }
                            )
                        } else if (user == null) {
                            OnboardingScreen(
                                firebaseUser = firebaseUser,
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
                                        onDone = {}
                                    )
                                }
                            )
                        } else if (appConfig.maintenanceMode) {
                            MaintenanceGate(
                                message = appConfig.maintenanceMessage.ifBlank { "Server kaj cholche, 1 ghonta por aso" },
                                onOpenAdmin = { subScreen = SubScreen.Admin }
                            )
                        } else if (user.isBannedNow() || reportsCount >= 3) {
                            BannedGate(
                                warning = user.warningMessage.ifBlank {
                                    "Your account has received $reportsCount safety reports and is temporarily banned for 1 day."
                                },
                                onLogout = { signOut(credentialManager, scope) }
                            )
                        } else {
                            // Full-screen Active Call Overlay
                            val call = activeCall
                            if (call != null) {
                                CallScreen(
                                    user = user,
                                    callState = call,
                                    strings = strings,
                                    onNext = { viewModel.nextRandomCall(user) },
                                    onRequestFriend = { viewModel.requestFriendInCall() },
                                    onEndCall = { viewModel.endCallAndShowFriendPrompt() },
                                    onRespondFriendPrompt = { accept ->
                                        viewModel.respondToFriendPrompt(user, accept) { friendshipId ->
                                            currentTab = MainTab.CHAT
                                            subScreen = SubScreen.ChatDetail(friendshipId)
                                        }
                                    },
                                    onToggleMic = { viewModel.toggleMicMute() },
                                    onToggleCam = { viewModel.toggleCameraOff() },
                                    onUpdateBeauty = { viewModel.updateBeautyFilter(it) },
                                    onUpdateVoice = { viewModel.updateVoiceFilter(it) },
                                    onSendGift = { gift -> viewModel.sendGiftInCall(user, gift) },
                                    onReport = { reason ->
                                        viewModel.reportUser(
                                            reportedUserId = call.peer.userId,
                                            reportedUserName = call.peer.displayName,
                                            reason = reason,
                                            source = "CALL"
                                        )
                                    },
                                    onBlock = {
                                        viewModel.blockUser(user, call.peer.userId) {
                                            viewModel.dismissCallCompletely()
                                        }
                                    },
                                    onFilterLockedMessage = {
                                        viewModel.showMessage("Filter use korte Subscribe Nao")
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
                                            val peerProfile = onlineProfiles.firstOrNull { it.userId == peerId } ?: PublicProfile(
                                                userId = peerId,
                                                displayName = friendship.peerNameFor(user.userId),
                                                avatarUrl = friendship.peerAvatarFor(user.userId),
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
                                                        text = txt
                                                    )
                                                },
                                                onSendVoice = { txt, dur ->
                                                    viewModel.sendTextOrVoiceOrPhotoMessage(
                                                        user = user,
                                                        friendship = friendship,
                                                        messageType = "VOICE",
                                                        text = txt,
                                                        audioDurationSec = dur
                                                    )
                                                },
                                                onSendPhoto = { uri, isPrivate ->
                                                    viewModel.sendTextOrVoiceOrPhotoMessage(
                                                        user = user,
                                                        friendship = friendship,
                                                        messageType = "PHOTO",
                                                        text = if (isPrivate) "Private Photo" else "Photo",
                                                        photoUri = uri,
                                                        privatePhoto = isPrivate
                                                    )
                                                },
                                                onStartAudioCall = {
                                                    viewModel.startDirectCallWithFriend(user, peerProfile, isVideo = false)
                                                },
                                                onStartVideoCall = {
                                                    viewModel.startDirectCallWithFriend(user, peerProfile, isVideo = true)
                                                },
                                                onReport = { reason, excerpt ->
                                                    viewModel.reportUser(
                                                        reportedUserId = peerId,
                                                        reportedUserName = friendship.peerNameFor(user.userId),
                                                        reason = reason,
                                                        source = "CHAT",
                                                        chatExcerpt = excerpt
                                                    )
                                                },
                                                onBlock = {
                                                    viewModel.blockUser(user, peerId, friendship.id) {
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
                                                viewModel.addFriendFromProfile(user, sub.profile) { fId ->
                                                    currentTab = MainTab.CHAT
                                                    subScreen = SubScreen.ChatDetail(fId)
                                                }
                                            },
                                            onReport = { reason ->
                                                viewModel.reportUser(
                                                    reportedUserId = sub.profile.userId,
                                                    reportedUserName = sub.profile.displayName,
                                                    reason = reason,
                                                    source = "PROFILE"
                                                )
                                            },
                                            onBlock = {
                                                viewModel.blockUser(user, sub.profile.userId) {
                                                    subScreen = null
                                                }
                                            }
                                        )
                                    }

                                    SubScreen.MyProfile -> {
                                        MyProfileScreen(
                                            user = user,
                                            strings = strings,
                                            onBack = { subScreen = null },
                                            onOpenEditProfile = { subScreen = SubScreen.EditProfile },
                                            onOpenVerify = { subScreen = SubScreen.Verify },
                                            onOpenWithdraw = { subScreen = SubScreen.Withdraw },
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
                                            onSubmitVerification = { docType, docSummary, docBmp, selfieBmp ->
                                                viewModel.submitVerification(
                                                    user = user,
                                                    docType = docType,
                                                    docSummary = docSummary,
                                                    docBitmap = docBmp,
                                                    selfieBitmap = selfieBmp,
                                                    onDone = { subScreen = SubScreen.MyProfile }
                                                )
                                            },
                                            onShowMessage = { viewModel.showMessage(it) }
                                        )
                                    }

                                    SubScreen.Withdraw -> {
                                        WithdrawScreen(
                                            user = user,
                                            myWithdraws = myWithdraws,
                                            busy = busy,
                                            strings = strings,
                                            onBack = { subScreen = SubScreen.MyProfile },
                                            onOpenVerify = { subScreen = SubScreen.Verify },
                                            onSubmitWithdraw = { amt, method, acct ->
                                                viewModel.submitWithdraw(user, amt, method, acct)
                                            }
                                        )
                                    }

                                    SubScreen.Admin -> Unit

                                    null -> {
                                        // Main 4-Tab Adaptive Shell (NavigationRail on Expanded screens, NavigationBar on Compact)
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
                                                    // 1st / 2nd Report Safety Warning Banner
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
                                                                    text = "Safety Warning ($reportsCount/3): Please follow community rules to avoid automatic 1-day ban.",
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
                                                        when (currentTab) {
                                                            MainTab.HOME -> {
                                                                HomeScreen(
                                                                    user = user,
                                                                    strings = strings,
                                                                    onlineUsers = onlineProfiles.filter { it.userId !in user.blockedUids },
                                                                    appConfig = appConfig,
                                                                    onToggleTheme = { viewModel.toggleTheme(!user.darkMode) },
                                                                    onOpenMyProfile = { subScreen = SubScreen.MyProfile },
                                                                    onOpenPublicProfile = { profile -> subScreen = SubScreen.PublicProfileView(profile) },
                                                                    onStartRandomVideo = {
                                                                        viewModel.startRandomMatchCall(user, reportsCount, appConfig)
                                                                    },
                                                                    onOpenSubscribe = { currentTab = MainTab.SUBSCRIBE }
                                                                )
                                                            }

                                                            MainTab.CHAT -> {
                                                                ChatListScreen(
                                                                    user = user,
                                                                    friendships = friendships,
                                                                    onlineProfiles = onlineProfiles,
                                                                    strings = strings,
                                                                    onOpenChat = { f -> subScreen = SubScreen.ChatDetail(f.id) }
                                                                )
                                                            }

                                                            MainTab.SUBSCRIBE -> {
                                                                SubscribeScreen(
                                                                    user = user,
                                                                    appConfig = appConfig,
                                                                    strings = strings,
                                                                    busy = busy,
                                                                    onBuyCoins = { pkg, price, method ->
                                                                        viewModel.buyCoins(user, pkg, price, method)
                                                                    },
                                                                    onBuySubscribe = { pkg, price, method ->
                                                                        viewModel.buySubscription(user, pkg, price, method)
                                                                    },
                                                                    onCancelSubscription = { viewModel.cancelSubscription() }
                                                                )
                                                            }

                                                            MainTab.SETTINGS -> {
                                                                SettingsScreen(
                                                                    user = user,
                                                                    strings = strings,
                                                                    busy = busy,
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
                                                                            autoTranslationEnabled = autoTrans
                                                                        )
                                                                    },
                                                                    onOpenEditProfile = { subScreen = SubScreen.EditProfile },
                                                                    onLogout = { signOut(credentialManager, scope) },
                                                                    onOpenHiddenAdminRoute = { subScreen = SubScreen.Admin }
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
private fun MaintenanceGate(message: String, onOpenAdmin: () -> Unit) {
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
            contentDescription = "Maintenance",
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
        androidx.compose.material3.TextButton(onClick = onOpenAdmin) {
            Text("Admin Access", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BannedGate(warning: String, onLogout: () -> Unit) {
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
                    contentDescription = "Account Suspended",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = "Account Restricted",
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
                BigPinkButton(text = "Logout", onClick = onLogout)
            }
        }
    }
}
