package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ContentValidator
import com.example.core.UiStrings
import com.example.data.AiRepository
import com.example.data.DuplicateTrxIdException
import com.example.data.KothaRepository
import com.example.model.AppConfig
import com.example.model.BeautyFilterSettings
import com.example.model.BlockedLink
import com.example.model.CoinPackage
import com.example.model.Friendship
import com.example.model.GiftItem
import com.example.model.KothaConstants
import com.example.model.PaymentMethod
import com.example.model.PaymentRequest
import com.example.model.PublicProfile
import com.example.model.SubscribePackage
import com.example.model.UserNotification
import com.example.model.UserPrivate
import com.example.model.VoiceFilterType
import com.example.model.WithdrawMethod
import com.example.model.WithdrawRequest
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ActiveCallState(
    val peer: PublicProfile,
    val isVideoCall: Boolean,
    val isAiPartner: Boolean,
    val elapsedSeconds: Int = 0,
    val isFreeTrial: Boolean = true,
    val maxSeconds: Int? = 20,
    val beautyFilter: BeautyFilterSettings = BeautyFilterSettings(),
    val voiceFilter: VoiceFilterType = VoiceFilterType.OFF,
    val micMuted: Boolean = false,
    val cameraOff: Boolean = false,
    val friendRequestedByMe: Boolean = false,
    val peerAcceptedFriend: Boolean = false,
    val activeGiftAnimation: GiftItem? = null,
    val showPostCallFriendPrompt: Boolean = false,
    val callEndedByFreeExhaustion: Boolean = false
)

class KothaViewModel(
    private val repo: KothaRepository,
    private val aiRepo: AiRepository,
    val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "BaatKiyaVM"
        const val STOP_MS = 5000L
    }

    private fun unwrapFirestoreError(error: Throwable, fallbackMsg: String): UiState.Error {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        val root = fsErr ?: error
        Log.w(TAG, fallbackMsg, root)
        return UiState.Error(root.localizedMessage ?: fallbackMsg)
    }

    val userState: StateFlow<UiState<UserPrivate?>> = repo.observeCurrentUser(currentUserId)
        .map<UserPrivate?, UiState<UserPrivate?>> { UiState.Success(it) }
        .catch { e -> emit(unwrapFirestoreError(e, "Failed to load profile")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), UiState.Loading)

    val onlineProfiles: StateFlow<List<PublicProfile>> = repo.observeOnlineProfiles(currentUserId)
        .catch { e ->
            unwrapFirestoreError(e, "Failed to load online users")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val friendships: StateFlow<List<Friendship>> = repo.observeFriendships(currentUserId)
        .catch { e ->
            unwrapFirestoreError(e, "Failed to load chat list")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val myBlockedLinks: StateFlow<List<BlockedLink>> = repo.observeMyBlockedLinks(currentUserId)
        .catch { e ->
            unwrapFirestoreError(e, "Failed to load block list")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    private val blockedByLinks: StateFlow<List<BlockedLink>> = repo.observeBlockedByLinks(currentUserId)
        .catch { e ->
            unwrapFirestoreError(e, "Failed to load reverse block list")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val allBlockedPeerIds: StateFlow<Set<String>> = combine(myBlockedLinks, blockedByLinks) { mine, theirs ->
        (mine.map { it.blockedId } + theirs.map { it.blockerId }).toSet()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptySet())

    val appConfig: StateFlow<AppConfig> = repo.observeAppConfig(currentUserId)
        .catch { e ->
            unwrapFirestoreError(e, "Failed to load config")
            emit(AppConfig())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), AppConfig())

    val myReportsCount: StateFlow<Int> = repo.observeMyReportsCount(currentUserId)
        .catch { e ->
            unwrapFirestoreError(e, "Failed to load report count")
            emit(0)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), 0)

    val myWithdraws: StateFlow<List<WithdrawRequest>> = repo.observeMyWithdrawRequests(currentUserId)
        .catch { e ->
            unwrapFirestoreError(e, "Failed to load withdraw requests")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val myPaymentRequests: StateFlow<List<PaymentRequest>> = repo.observeMyPaymentRequests(currentUserId)
        .catch { e ->
            unwrapFirestoreError(e, "Failed to load payment requests")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    val myNotifications: StateFlow<List<UserNotification>> = repo.observeMyNotifications(currentUserId)
        .catch { e ->
            unwrapFirestoreError(e, "Failed to load notifications")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    private val _activeCall = MutableStateFlow<ActiveCallState?>(null)
    val activeCall: StateFlow<ActiveCallState?> = _activeCall.asStateFlow()

    private val _translatedCache = MutableStateFlow<Map<String, String>>(emptyMap())
    val translatedCache: StateFlow<Map<String, String>> = _translatedCache.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private var timerJob: Job? = null
    private var bonusSyncedForDay = false
    private val aiCallLanguageHistory = mutableListOf<String>()

    init {
        viewModelScope.launch {
            repo.observeUnclaimedGifts(currentUserId)
                .catch { e -> unwrapFirestoreError(e, "Unclaimed gifts error") }
                .collect { gifts ->
                    gifts.forEach { gift ->
                        repo.claimGiftEarnings(gift)
                    }
                }
        }
    }

    fun onUserLoaded(user: UserPrivate, strings: UiStrings) {
        if (!bonusSyncedForDay) {
            bonusSyncedForDay = true
            viewModelScope.launch {
                val res = repo.syncDailyBonusAndExpiries(user)
                val bonusCoins = res.getOrDefault(0L)
                if (bonusCoins > 0L) {
                    _snackbarEvents.tryEmit(strings.streakBonusFormat(bonusCoins))
                }
                if (user.email.equals(KothaConstants.ADMIN_EMAIL, ignoreCase = true)) {
                    repo.ensureAdminPanelUrlUpdated(com.example.BuildConfig.ADMIN_PANEL_URL)
                }
            }
        }
    }

    fun setOnlinePresence(online: Boolean) {
        viewModelScope.launch {
            repo.setOnlinePresence(currentUserId, online)
        }
    }

    fun showMessage(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            repo.markNotificationRead(notifId)
        }
    }

    fun completeOnboarding(
        displayName: String,
        email: String,
        avatarUrl: String,
        gender: String,
        age: Int,
        dateOfBirth: String,
        phoneNumber: String,
        initialAppLanguage: String,
        strings: UiStrings,
        onDone: () -> Unit
    ) {
        if (age < 18) {
            _snackbarEvents.tryEmit(strings.underAgeTitle)
            return
        }
        viewModelScope.launch {
            _busy.value = true
            val res = repo.createInitialUserProfile(
                displayName = displayName,
                email = email,
                avatarUrl = avatarUrl,
                gender = gender,
                age = age,
                dateOfBirth = dateOfBirth,
                phoneNumber = phoneNumber,
                initialAppLanguage = initialAppLanguage
            )
            _busy.value = false
            res.onSuccess { onDone() }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: strings.actionFailedMsg) }
        }
    }

    fun toggleTheme(darkMode: Boolean) {
        viewModelScope.launch {
            repo.toggleTheme(darkMode)
        }
    }

    fun switchAppLanguageImmediate(appLanguage: String) {
        viewModelScope.launch {
            repo.updateAppLanguageOnly(appLanguage)
        }
    }

    fun saveSettings(
        preferredGender: String,
        preferredLanguage: String,
        ownLanguage: String,
        audioEnabled: Boolean,
        videoEnabled: Boolean,
        freeNow: Boolean,
        darkMode: Boolean,
        notificationsEnabled: Boolean,
        appLanguage: String,
        autoTranslationEnabled: Boolean,
        strings: UiStrings
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repo.updateSettings(
                preferredGender = preferredGender,
                preferredLanguage = preferredLanguage,
                ownLanguage = ownLanguage,
                audioEnabled = audioEnabled,
                videoEnabled = videoEnabled,
                freeNow = freeNow,
                darkMode = darkMode,
                notificationsEnabled = notificationsEnabled,
                appLanguage = appLanguage,
                autoTranslationEnabled = autoTranslationEnabled
            )
            _busy.value = false
            res.onSuccess { _snackbarEvents.tryEmit(strings.settingsSavedMsg) }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: strings.settingsSaveFailedMsg) }
        }
    }

    fun saveProfile(
        currentUser: UserPrivate,
        displayName: String,
        aboutMe: String,
        avatarUrl: String,
        phoneNumber: String,
        showStatsPublicly: Boolean,
        strings: UiStrings,
        onSuccess: () -> Unit
    ) {
        val err = ContentValidator.validateAboutMeError(aboutMe)
        if (err != null) {
            _snackbarEvents.tryEmit(strings.aboutMeErrorText(err))
            return
        }
        if (currentUser.effectiveVerified() && displayName.trim() != currentUser.displayName.trim()) {
            _snackbarEvents.tryEmit(strings.verifiedNameChangeError)
            return
        }
        viewModelScope.launch {
            _busy.value = true
            val res = repo.updateProfile(
                displayName = displayName,
                aboutMe = aboutMe,
                avatarUrl = avatarUrl,
                phoneNumber = phoneNumber,
                showStatsPublicly = showStatsPublicly,
                userVerified = currentUser.effectiveVerified()
            )
            _busy.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit(strings.profileUpdatedMsg)
                onSuccess()
            }.onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: strings.actionFailedMsg)
            }
        }
    }

    private fun isLanguageMatch(filterPref: String, candidateLang: String): Boolean =
        filterPref == "Everyone" || filterPref == "Sobai" || candidateLang == filterPref

    fun startRandomMatchCall(user: UserPrivate, reportsCount: Int, config: AppConfig, strings: UiStrings) {
        if (config.maintenanceMode) {
            _snackbarEvents.tryEmit(config.maintenanceMessage.ifBlank { strings.defaultMaintenanceMessage })
            return
        }
        if (user.isBannedNow() || reportsCount >= 3) {
            _snackbarEvents.tryEmit(strings.defaultBannedMessage)
            return
        }
        if (!user.settingsCompleted) {
            _snackbarEvents.tryEmit(strings.completeSettingsFirst)
            return
        }
        val wantVideo = user.videoEnabled || !user.audioEnabled
        val isSub = user.isSubscriptionValidNow()
        if (!isSub) {
            val left = if (wantVideo) user.totalVideoCallsAvailable() else user.totalAudioCallsAvailable()
            if (left <= 0L) {
                _snackbarEvents.tryEmit(strings.freeCallsExhaustedMsg)
                return
            }
        }

        viewModelScope.launch {
            _busy.value = true
            if (!isSub) {
                repo.consumeFreeTrialCall(user, wantVideo)
            }
            val blocked = user.blockedUids.toSet() + allBlockedPeerIds.value
            val candidates = onlineProfiles.value.filter { candidate ->
                candidate.userId !in blocked &&
                    candidate.freeNow &&
                    (user.preferredGender == "ALL" || candidate.gender == user.preferredGender) &&
                    isLanguageMatch(user.preferredLanguage, candidate.ownLanguage) &&
                    ((wantVideo && candidate.videoEnabled) || (!wantVideo && candidate.audioEnabled))
            }
            val ranked = aiRepo.rankMatchesWithAi(user, candidates, aiCallLanguageHistory)
            _busy.value = false

            val chosen = ranked.firstOrNull()
            if (chosen != null) {
                beginCallWithPeer(chosen, wantVideo, isAiPartner = false, isSubscriber = isSub)
            } else {
                val aiPeer = buildAiPracticePartner(user, blocked)
                beginCallWithPeer(aiPeer, wantVideo, isAiPartner = true, isSubscriber = isSub)
            }
        }
    }

    fun startDirectCallWithFriend(user: UserPrivate, peer: PublicProfile, isVideo: Boolean, strings: UiStrings) {
        if (peer.userId in allBlockedPeerIds.value || peer.userId in user.blockedUids) {
            _snackbarEvents.tryEmit(strings.conversationBlockedMsg)
            return
        }
        if (user.isBannedNow() || myReportsCount.value >= 3) {
            _snackbarEvents.tryEmit(strings.accountRestrictedTitle)
            return
        }
        val isSub = user.isSubscriptionValidNow()
        if (!isSub) {
            val left = if (isVideo) user.totalVideoCallsAvailable() else user.totalAudioCallsAvailable()
            if (left <= 0L) {
                _snackbarEvents.tryEmit(strings.freeCallsExhaustedMsg)
                return
            }
            viewModelScope.launch { repo.consumeFreeTrialCall(user, isVideo) }
        }
        beginCallWithPeer(
            peer = peer,
            isVideo = isVideo,
            isAiPartner = peer.userId.startsWith("ai_partner_"),
            isSubscriber = isSub
        )
    }

    private fun beginCallWithPeer(
        peer: PublicProfile,
        isVideo: Boolean,
        isAiPartner: Boolean,
        isSubscriber: Boolean
    ) {
        timerJob?.cancel()
        _activeCall.value = ActiveCallState(
            peer = peer,
            isVideoCall = isVideo,
            isAiPartner = isAiPartner,
            elapsedSeconds = 0,
            isFreeTrial = !isSubscriber,
            maxSeconds = if (isSubscriber) null else 20
        )
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _activeCall.value ?: break
                if (current.showPostCallFriendPrompt) break
                val nextSec = current.elapsedSeconds + 1
                if (current.maxSeconds != null && nextSec >= current.maxSeconds) {
                    _activeCall.value = current.copy(
                        elapsedSeconds = nextSec,
                        showPostCallFriendPrompt = true,
                        callEndedByFreeExhaustion = true
                    )
                    if (nextSec >= 15) aiCallLanguageHistory.add(current.peer.ownLanguage)
                    break
                } else {
                    _activeCall.value = current.copy(elapsedSeconds = nextSec)
                }
            }
        }
    }

    fun nextRandomCall(user: UserPrivate) {
        val current = _activeCall.value ?: return
        if (current.elapsedSeconds >= 10) {
            aiCallLanguageHistory.add(current.peer.ownLanguage)
        }
        val isSub = user.isSubscriptionValidNow()
        if (!isSub) {
            val left = if (current.isVideoCall) user.totalVideoCallsAvailable() else user.totalAudioCallsAvailable()
            if (left <= 0L) {
                endCallAndShowFriendPrompt(byFreeExhaustion = true)
                return
            }
        }
        viewModelScope.launch {
            if (!isSub) repo.consumeFreeTrialCall(user, current.isVideoCall)
            val blocked = user.blockedUids.toSet() + allBlockedPeerIds.value
            val candidates = onlineProfiles.value.filter { c ->
                c.userId != current.peer.userId &&
                    c.userId !in blocked &&
                    c.freeNow &&
                    (user.preferredGender == "ALL" || c.gender == user.preferredGender) &&
                    isLanguageMatch(user.preferredLanguage, c.ownLanguage)
            }
            val nextPeer = aiRepo.rankMatchesWithAi(user, candidates, aiCallLanguageHistory).firstOrNull()
                ?: buildAiPracticePartner(user, blocked, excludeId = current.peer.userId)
            beginCallWithPeer(
                peer = nextPeer,
                isVideo = current.isVideoCall,
                isAiPartner = nextPeer.userId.startsWith("ai_partner_"),
                isSubscriber = isSub
            )
        }
    }

    fun requestFriendInCall(strings: UiStrings) {
        val current = _activeCall.value ?: return
        _activeCall.value = current.copy(
            friendRequestedByMe = true,
            peerAcceptedFriend = current.isAiPartner
        )
        if (current.isAiPartner) {
            _snackbarEvents.tryEmit(strings.friendRequestAcceptedAiFormat(current.peer.displayName))
        } else {
            _snackbarEvents.tryEmit(strings.friendRequestSentMsg)
        }
    }

    fun endCallAndShowFriendPrompt(byFreeExhaustion: Boolean = false) {
        timerJob?.cancel()
        val current = _activeCall.value ?: return
        val talkedMins = (current.elapsedSeconds / 60L).coerceAtLeast(if (current.elapsedSeconds >= 15) 1L else 0L)
        if (talkedMins > 0L) {
            viewModelScope.launch { repo.addTalkMinutes(talkedMins) }
        }
        _activeCall.value = current.copy(
            showPostCallFriendPrompt = true,
            callEndedByFreeExhaustion = byFreeExhaustion
        )
    }

    fun respondToFriendPrompt(
        user: UserPrivate,
        accept: Boolean,
        strings: UiStrings,
        onFriendOpened: (String) -> Unit
    ) {
        val current = _activeCall.value ?: return
        _activeCall.value = null
        timerJob?.cancel()
        if (!accept) {
            viewModelScope.launch {
                repo.blockUser(
                    currentUser = user,
                    targetUid = current.peer.userId,
                    targetName = current.peer.displayName,
                    targetAvatar = current.peer.avatarUrl,
                    targetCountry = current.peer.country
                )
            }
            return
        }
        if (current.isAiPartner || current.peerAcceptedFriend) {
            viewModelScope.launch {
                val res = repo.ensureFriendshipAccepted(user, current.peer)
                res.onSuccess { friendshipId ->
                    _snackbarEvents.tryEmit(strings.nowFriendsFormat(current.peer.displayName))
                    onFriendOpened(friendshipId)
                }
            }
        } else {
            _snackbarEvents.tryEmit(strings.waitingFriendAcceptFormat(current.peer.displayName))
        }
    }

    fun dismissCallCompletely() {
        timerJob?.cancel()
        _activeCall.value = null
    }

    fun toggleMicMute() {
        _activeCall.value = _activeCall.value?.let { it.copy(micMuted = !it.micMuted) }
    }

    fun toggleCameraOff() {
        _activeCall.value = _activeCall.value?.let { it.copy(cameraOff = !it.cameraOff) }
    }

    fun updateBeautyFilter(settings: BeautyFilterSettings) {
        _activeCall.value = _activeCall.value?.copy(beautyFilter = settings)
    }

    fun updateVoiceFilter(filter: VoiceFilterType) {
        _activeCall.value = _activeCall.value?.copy(voiceFilter = filter)
    }

    fun sendGiftInCall(user: UserPrivate, gift: GiftItem, strings: UiStrings) {
        val current = _activeCall.value ?: return
        if (user.coinBalance < gift.coinCost) {
            _snackbarEvents.tryEmit(strings.notEnoughCoinsMsg)
            return
        }
        viewModelScope.launch {
            val res = repo.sendGift(user, current.peer.userId, current.peer.displayName, gift)
            res.onSuccess {
                _activeCall.value = _activeCall.value?.copy(activeGiftAnimation = gift)
                delay(2600L)
                _activeCall.value = _activeCall.value?.copy(activeGiftAnimation = null)
            }.onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: strings.actionFailedMsg)
            }
        }
    }

    fun observeMessages(friendshipId: String) = repo.observeMessages(friendshipId, currentUserId)
        .catch { e ->
            unwrapFirestoreError(e, "Failed to load messages")
            emit(emptyList())
        }

    fun translateIfNeeded(cacheKey: String, text: String, targetLanguage: String, autoEnabled: Boolean) {
        if (!autoEnabled || text.isBlank() || _translatedCache.value.containsKey(cacheKey)) return
        viewModelScope.launch {
            val res = aiRepo.translateText(text, targetLanguage)
            res.onSuccess { translated ->
                _translatedCache.value = _translatedCache.value + (cacheKey to translated)
            }
        }
    }

    fun sendTextOrVoiceOrPhotoMessage(
        user: UserPrivate,
        friendship: Friendship,
        messageType: String,
        text: String,
        audioDurationSec: Long = 0L,
        photoUri: String = "",
        privatePhoto: Boolean = false,
        strings: UiStrings
    ) {
        val peerId = friendship.peerIdFor(currentUserId)
        if (friendship.status == "BLOCKED" || peerId in allBlockedPeerIds.value || peerId in user.blockedUids) {
            _snackbarEvents.tryEmit(strings.conversationBlockedMsg)
            return
        }
        val isSub = user.isSubscriptionValidNow()
        val usedFree = friendship.myFreeMsgCount(currentUserId)
        if (!isSub && usedFree >= 10L) {
            _snackbarEvents.tryEmit(strings.freeChatLimitReached)
            return
        }
        val peerName = friendship.peerNameFor(currentUserId)
        val peerLang = onlineProfiles.value.firstOrNull { it.userId == peerId }?.ownLanguage
            ?: inferPartnerLanguage(peerId)

        viewModelScope.launch {
            val translated = if (user.autoTranslationEnabled && text.isNotBlank()) {
                aiRepo.translateText(text, peerLang).getOrDefault(text)
            } else {
                text
            }
            val res = repo.sendChatMessage(
                friendship = friendship,
                messageType = messageType,
                text = text,
                translatedText = translated,
                sourceLanguage = user.ownLanguage,
                audioDurationSec = audioDurationSec,
                photoUri = photoUri,
                privatePhoto = privatePhoto,
                incrementFreeCount = !isSub
            )
            res.onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: strings.actionFailedMsg)
            }
            if (res.isSuccess && peerId.startsWith("ai_partner_")) {
                val promptInput = when (messageType) {
                    "VOICE" -> "Voice message: $text"
                    "PHOTO" -> "Sent you a photo!"
                    else -> text
                }
                val reply = aiRepo.generatePracticePartnerReply(
                    partnerName = peerName,
                    partnerLanguage = peerLang,
                    partnerCountry = inferPartnerCountry(peerId),
                    userMessage = promptInput
                ).getOrNull()
                if (!reply.isNullOrBlank()) {
                    val replyTranslated = if (user.autoTranslationEnabled) {
                        aiRepo.translateText(reply, user.ownLanguage).getOrDefault(reply)
                    } else {
                        reply
                    }
                    repo.sendChatMessage(
                        friendship = friendship,
                        messageType = "TEXT",
                        text = reply,
                        translatedText = replyTranslated,
                        sourceLanguage = peerLang,
                        incrementFreeCount = false,
                        senderIdOverride = peerId
                    )
                }
            }
        }
    }

    fun addFriendFromProfile(user: UserPrivate, peer: PublicProfile, strings: UiStrings, onDone: (String) -> Unit) {
        if (peer.userId in allBlockedPeerIds.value || peer.userId in user.blockedUids) {
            _snackbarEvents.tryEmit(strings.conversationBlockedMsg)
            return
        }
        viewModelScope.launch {
            val res = repo.ensureFriendshipAccepted(user, peer)
            res.onSuccess { id ->
                _snackbarEvents.tryEmit(strings.addedFriendFormat(peer.displayName))
                onDone(id)
            }.onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: strings.actionFailedMsg)
            }
        }
    }

    fun blockUser(
        user: UserPrivate,
        targetUid: String,
        targetName: String = "",
        targetAvatar: String = "",
        targetCountry: String = "",
        friendshipId: String? = null,
        strings: UiStrings,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repo.blockUser(user, targetUid, targetName, targetAvatar, targetCountry, friendshipId)
            res.onSuccess {
                _snackbarEvents.tryEmit(strings.userBlockedMsg)
                onDone()
            }.onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: strings.actionFailedMsg)
            }
        }
    }

    fun unblockUser(user: UserPrivate, targetUid: String, strings: UiStrings) {
        viewModelScope.launch {
            val res = repo.unblockUser(user, targetUid)
            res.onSuccess {
                _snackbarEvents.tryEmit(strings.userUnblockedMsg)
            }.onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: strings.actionFailedMsg)
            }
        }
    }

    fun reportUser(
        reportedUserId: String,
        reportedUserName: String,
        reason: String,
        source: String,
        strings: UiStrings,
        chatExcerpt: String = ""
    ) {
        viewModelScope.launch {
            val res = repo.submitReport(reportedUserId, reportedUserName, reason, source, chatExcerpt)
            res.onSuccess {
                _snackbarEvents.tryEmit(strings.reportSubmittedMsg)
            }.onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: strings.actionFailedMsg)
            }
        }
    }

    fun submitPersonalPaymentRequest(
        user: UserPrivate,
        kind: String,
        packageId: String,
        packageName: String,
        amountTaka: Int,
        coinsAdded: Int,
        validityDays: Int,
        method: PaymentMethod,
        trxId: String,
        senderNumber: String,
        screenshotBitmap: Bitmap?,
        strings: UiStrings,
        onDone: () -> Unit = {}
    ) {
        if (screenshotBitmap == null) {
            _snackbarEvents.tryEmit(strings.missingPaymentScreenshotError)
            return
        }
        if (!method.isCardTransfer && !method.isBankTransfer && !ContentValidator.isValidSenderNumber(senderNumber)) {
            _snackbarEvents.tryEmit(strings.fillPaymentFieldsError)
            return
        }
        val normalizedTrx = ContentValidator.validateTrxId(method, trxId)
        if (normalizedTrx == null) {
            viewModelScope.launch {
                _busy.value = true
                val attempts = repo.recordFakeOrDuplicateTrxAttempt().getOrDefault(0)
                _busy.value = false
                _snackbarEvents.tryEmit(
                    if (attempts >= 3) strings.fakeTrxBlockedError else strings.invalidTrxIdError
                )
            }
            return
        }
        val trxKey = ContentValidator.normalizeTrxKey(method, normalizedTrx)
        viewModelScope.launch {
            _busy.value = true
            if (repo.isTrxIdUsed(trxKey)) {
                val attempts = repo.recordFakeOrDuplicateTrxAttempt().getOrDefault(0)
                _busy.value = false
                _snackbarEvents.tryEmit(
                    if (attempts >= 3) strings.fakeTrxBlockedError else strings.duplicateTrxIdError
                )
                return@launch
            }
            val res = repo.submitPersonalPaymentRequest(
                user = user,
                kind = kind,
                packageId = packageId,
                packageName = packageName,
                amountTaka = amountTaka,
                coinsAdded = coinsAdded,
                validityDays = validityDays,
                method = method,
                paymentChannel = method.channelCode(),
                trxId = normalizedTrx,
                trxKey = trxKey,
                senderNumber = senderNumber,
                screenshotBitmap = screenshotBitmap,
                discountApplied = user.isTopTalkerDiscountEligible()
            )
            _busy.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit(strings.paymentPendingStatus)
                onDone()
            }.onFailure { err ->
                if (err is DuplicateTrxIdException) {
                    val attempts = repo.recordFakeOrDuplicateTrxAttempt().getOrDefault(0)
                    _snackbarEvents.tryEmit(
                        if (attempts >= 3) strings.fakeTrxBlockedError else strings.duplicateTrxIdError
                    )
                } else {
                    _snackbarEvents.tryEmit(err.localizedMessage ?: strings.actionFailedMsg)
                }
            }
        }
    }

    fun cancelSubscription(strings: UiStrings) {
        viewModelScope.launch {
            repo.cancelSubscription()
                .onSuccess { _snackbarEvents.tryEmit(strings.subscriptionCancelledMsg) }
        }
    }

    fun submitVerification(
        user: UserPrivate,
        docType: String,
        docFullName: String,
        nidLast4: String,
        docBitmap: Bitmap?,
        selfieBitmap: Bitmap?,
        strings: UiStrings,
        onDone: () -> Unit
    ) {
        if (docFullName.trim().isBlank() || !nidLast4.trim().matches(Regex("^[0-9]{4}$")) || docBitmap == null || selfieBitmap == null) {
            _snackbarEvents.tryEmit(strings.pleaseFillAllFields)
            return
        }
        viewModelScope.launch {
            _busy.value = true
            val aiNote = aiRepo.analyzeVerification(
                profileName = user.displayName,
                profileAge = user.age,
                docType = docType,
                docBitmap = docBitmap,
                selfieBitmap = selfieBitmap
            ).getOrElse { "Submitted for Admin/Moderator review." }
            val res = repo.submitVerification(
                user = user,
                docType = docType,
                docFullName = docFullName.trim(),
                nidLast4 = nidLast4.trim(),
                docBitmap = docBitmap,
                selfieBitmap = selfieBitmap,
                aiAssessment = aiNote
            )
            _busy.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit(strings.verificationSubmittedMsg)
                onDone()
            }.onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: strings.actionFailedMsg)
            }
        }
    }

    fun submitWithdraw(
        user: UserPrivate,
        config: AppConfig,
        amountTaka: Long,
        method: WithdrawMethod,
        accountDetail: String,
        strings: UiStrings
    ) {
        if (!user.effectiveVerified()) {
            _snackbarEvents.tryEmit(strings.verifyBeforeWithdrawTitle)
            return
        }
        if (user.withdrawBalanceTaka < 1000L || amountTaka < 1000L) {
            _snackbarEvents.tryEmit(strings.minWithdrawRequiredMsg)
            return
        }
        if (user.withdrawBalanceTaka < amountTaka) {
            _snackbarEvents.tryEmit(strings.insufficientWithdrawBalanceMsg)
            return
        }
        if (accountDetail.trim().length < 3) {
            _snackbarEvents.tryEmit(strings.enterValidAccountMsg)
            return
        }
        val feePercent = config.feePercentFor(method)
        val feeTaka = ((amountTaka.toDouble() * feePercent) / 100.0).roundToLong().coerceAtLeast(0L)
        val netTaka = (amountTaka - feeTaka).coerceAtLeast(0L)

        viewModelScope.launch {
            _busy.value = true
            val res = repo.requestWithdraw(user, amountTaka, feePercent, feeTaka, netTaka, method, accountDetail)
            _busy.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit(strings.withdrawPendingSuccessMsg)
            }.onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: strings.actionFailedMsg)
            }
        }
    }

    private fun buildAiPracticePartner(
        user: UserPrivate,
        blocked: Set<String>,
        excludeId: String? = null
    ): PublicProfile {
        val pool = listOf(
            PublicProfile(
                userId = "ai_partner_ananya",
                displayName = "Ananya (AI Partner)",
                age = 22,
                gender = "FEMALE",
                country = "Bangladesh",
                aboutMe = "Love music, books, and practicing languages on BaatKiya!",
                ownLanguage = "Bangla",
                online = true,
                freeNow = true,
                verified = true
            ),
            PublicProfile(
                userId = "ai_partner_aarav",
                displayName = "Aarav (AI Partner)",
                age = 24,
                gender = "MALE",
                country = "India",
                aboutMe = "Cricket fan from Mumbai, happy to chat!",
                ownLanguage = "Hindi",
                online = true,
                freeNow = true,
                verified = true
            ),
            PublicProfile(
                userId = "ai_partner_layla",
                displayName = "Layla (AI Partner)",
                age = 23,
                gender = "FEMALE",
                country = "UAE",
                aboutMe = "Coffee lover learning Bangla and English.",
                ownLanguage = "Arabic",
                online = true,
                freeNow = true,
                verified = true
            ),
            PublicProfile(
                userId = "ai_partner_lucas",
                displayName = "Lucas (AI Partner)",
                age = 25,
                gender = "MALE",
                country = "Brazil",
                aboutMe = "Football and travel enthusiast from Sao Paulo!",
                ownLanguage = "Portuguese (Brazil)",
                online = true,
                freeNow = true,
                verified = false
            )
        ).filter { c ->
            c.userId != excludeId &&
                c.userId !in blocked &&
                (user.preferredGender == "ALL" || c.gender == user.preferredGender) &&
                isLanguageMatch(user.preferredLanguage, c.ownLanguage)
        }
        return pool.firstOrNull() ?: PublicProfile(
            userId = "ai_partner_sara",
            displayName = "Sara (AI Partner)",
            age = 22,
            gender = if (user.preferredGender == "MALE") "MALE" else "FEMALE",
            country = "Global",
            aboutMe = "Ready to talk in ${if (user.preferredLanguage == "Everyone" || user.preferredLanguage == "Sobai") user.ownLanguage else user.preferredLanguage}!",
            ownLanguage = if (user.preferredLanguage == "Everyone" || user.preferredLanguage == "Sobai") KothaConstants.ELEVEN_LANGUAGES.first() else user.preferredLanguage,
            online = true,
            freeNow = true,
            verified = true
        )
    }

    private fun inferPartnerLanguage(peerId: String): String = when (peerId) {
        "ai_partner_ananya" -> "Bangla"
        "ai_partner_aarav" -> "Hindi"
        "ai_partner_layla" -> "Arabic"
        "ai_partner_lucas" -> "Portuguese (Brazil)"
        else -> "English"
    }

    private fun inferPartnerCountry(peerId: String): String = when (peerId) {
        "ai_partner_ananya" -> "Bangladesh"
        "ai_partner_aarav" -> "India"
        "ai_partner_layla" -> "UAE"
        "ai_partner_lucas" -> "Brazil"
        else -> "Global"
    }
}
