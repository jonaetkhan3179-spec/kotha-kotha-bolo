package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.AppConfig
import com.example.model.BlockedLink
import com.example.model.ChatMessage
import com.example.model.CoinPackage
import com.example.model.Friendship
import com.example.model.GiftItem
import com.example.model.GiftTransaction
import com.example.model.PaymentMethod
import com.example.model.PaymentRequest
import com.example.model.PublicProfile
import com.example.model.SubscribePackage
import com.example.model.UserNotification
import com.example.model.UserPrivate
import com.example.model.WithdrawMethod
import com.example.model.WithdrawRequest
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class KothaRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.handleStreamError(uid: String, path: String, op: OperationType = OperationType.LIST): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    fun observeCurrentUser(uid: String): Flow<UserPrivate?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserPrivate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamError(uid, path, OperationType.GET)
        )
    }

    fun observeOnlineProfiles(uid: String): Flow<List<PublicProfile>> = flow {
        val path = "public_profiles"
        emitAll(
            db.collection("public_profiles")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId != uid && it.online }
                        .sortedWith(
                            compareByDescending<PublicProfile> { it.verified }
                                .thenByDescending { it.topTalker }
                                .thenByDescending { it.freeNow }
                        )
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeFriendships(uid: String): Flow<List<Friendship>> = flow {
        val path = "friendships"
        emitAll(
            db.collection("friendships")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Friendship::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.lastMessageAt?.seconds ?: it.updatedAt?.seconds ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeMessages(friendshipId: String, uid: String): Flow<List<ChatMessage>> = flow {
        val path = "friendships/$friendshipId/messages"
        emitAll(
            db.collection("friendships").document(friendshipId)
                .collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeMyBlockedLinks(uid: String): Flow<List<BlockedLink>> = flow {
        val path = "blocked_links"
        emitAll(
            db.collection("blocked_links")
                .whereEqualTo("blockerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(BlockedLink::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeBlockedByLinks(uid: String): Flow<List<BlockedLink>> = flow {
        val path = "blocked_links"
        emitAll(
            db.collection("blocked_links")
                .whereEqualTo("blockedId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(BlockedLink::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeMyReportsCount(uid: String): Flow<Int> = flow {
        val path = "reports"
        emitAll(
            db.collection("reports")
                .whereEqualTo("reportedUserId", uid)
                .snapshots()
                .map { snap -> snap.size() }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeMyWithdrawRequests(uid: String): Flow<List<WithdrawRequest>> = flow {
        val path = "withdraw_requests"
        emitAll(
            db.collection("withdraw_requests")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeMyPaymentRequests(uid: String): Flow<List<PaymentRequest>> = flow {
        val path = "payment_requests"
        emitAll(
            db.collection("payment_requests")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeMyNotifications(uid: String): Flow<List<UserNotification>> = flow {
        val path = "notifications"
        emitAll(
            db.collection("notifications")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeAppConfig(uid: String): Flow<AppConfig> = flow {
        val path = "app_config/global"
        emitAll(
            db.collection("app_config").document("global")
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) AppConfig()
                    else snap.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: AppConfig()
                }
                .handleStreamError(uid, path, OperationType.GET)
        )
    }

    suspend fun ensureAdminPanelUrlUpdated(targetUrl: String): Result<Unit> {
        val cleanTarget = targetUrl.trim()
        if (cleanTarget.isBlank()) return Result.success(Unit)
        return try {
            val docRef = db.collection("app_config").document("global")
            val snap = docRef.get().await()
            val existingUrl = snap.getString("adminPanelUrl").orEmpty().trim()
            if (!snap.exists() || existingUrl.isBlank() || existingUrl.contains("gen-lang-client-0470171997.web.app", ignoreCase = true)) {
                val payload = mutableMapOf<String, Any>(
                    "adminPanelUrl" to cleanTarget,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!snap.exists()) {
                    payload["maintenanceMode"] = false
                }
                docRef.set(payload, SetOptions.merge()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "app_config/global")
            Result.failure(e)
        }
    }

    fun observeUnclaimedGifts(uid: String): Flow<List<GiftTransaction>> = flow {
        val path = "gift_transactions"
        emitAll(
            db.collection("gift_transactions")
                .whereEqualTo("receiverId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GiftTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { !it.claimedByReceiver }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        return try {
            db.collection("notifications").document(notifId)
                .update("read", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notifId")
            Result.failure(e)
        }
    }

    suspend fun claimGiftEarnings(gift: GiftTransaction): Result<Unit> {
        val uid = requireUserId()
        return try {
            db.collection("gift_transactions").document(gift.id)
                .update("claimedByReceiver", true)
                .await()
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "withdrawBalanceTaka" to FieldValue.increment(gift.receiverTaka),
                        "totalGiftsReceived" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            db.collection("public_profiles").document(uid)
                .update(
                    mapOf(
                        "totalGiftsReceived" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "gift_transactions/${gift.id}")
            Result.failure(e)
        }
    }

    suspend fun createInitialUserProfile(
        displayName: String,
        email: String,
        avatarUrl: String,
        gender: String,
        age: Int,
        dateOfBirth: String,
        phoneNumber: String,
        initialAppLanguage: String
    ): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            require(age in 18..110) { "Age must be 18 or older" }
            val cleanName = displayName.trim().take(60).ifBlank { "BaatKiya User" }
            val today = currentDateString()
            val batch = db.batch()
            val userRef = db.collection("users").document(uid)
            val publicRef = db.collection("public_profiles").document(uid)
            docPath = userRef.path

            val userMap = mapOf(
                "userId" to uid,
                "email" to email.trim().take(160),
                "phoneNumber" to phoneNumber.trim().take(30),
                "displayName" to cleanName,
                "gender" to gender,
                "age" to age.toLong(),
                "dateOfBirth" to dateOfBirth.take(30),
                "country" to "Bangladesh",
                "avatarUrl" to avatarUrl.take(500),
                "aboutMe" to "Hi! Let's talk and make friends on BaatKiya - Video Chat.",
                "preferredGender" to "ALL",
                "preferredLanguage" to "Everyone",
                "ownLanguage" to "Bangla",
                "audioEnabled" to true,
                "videoEnabled" to true,
                "freeNow" to true,
                "settingsCompleted" to false,
                "appLanguage" to (if (initialAppLanguage == "BN") "BN" else "EN"),
                "autoTranslationEnabled" to true,
                "notificationsEnabled" to true,
                "darkMode" to false,
                "showStatsPublicly" to false,
                "coinBalance" to 0L,
                "coinExpiresAtMs" to 0L,
                "freeVideoCallsLeft" to 2L,
                "freeAudioCallsLeft" to 2L,
                "dailyBonusVideoLeft" to 1L,
                "dailyBonusAudioLeft" to 1L,
                "lastBonusDate" to today,
                "streakDays" to 1L,
                "subscriptionActive" to false,
                "subscriptionPlanDays" to 0L,
                "subscriptionEndDateMs" to 0L,
                "subscriptionCancelled" to false,
                "verified" to false,
                "verificationStatus" to "NONE",
                "verificationRejectReason" to "",
                "topTalker" to false,
                "withdrawBalanceTaka" to 0L,
                "lockedWithdrawBalanceTaka" to 0L,
                "totalTalkMinutes" to 0L,
                "totalGiftsReceived" to 0L,
                "reportCount" to 0L,
                "banLevel" to 0L,
                "bannedUntilMs" to 0L,
                "warningMessage" to "",
                "blockedUids" to emptyList<String>(),
                "friendedUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val publicMap = mapOf(
                "userId" to uid,
                "displayName" to cleanName,
                "age" to age.toLong(),
                "gender" to gender,
                "country" to "Bangladesh",
                "avatarUrl" to avatarUrl.take(500),
                "aboutMe" to "Hi! Let's talk and make friends on BaatKiya - Video Chat.",
                "ownLanguage" to "Bangla",
                "preferredGender" to "ALL",
                "audioEnabled" to true,
                "videoEnabled" to true,
                "online" to true,
                "freeNow" to true,
                "verified" to false,
                "topTalker" to false,
                "showStatsPublicly" to false,
                "totalTalkMinutes" to 0L,
                "totalGiftsReceived" to 0L,
                "lastOnlineAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(userRef, userMap)
            batch.set(publicRef, publicMap)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncDailyBonusAndExpiries(user: UserPrivate): Result<Long> {
        val uid = requireUserId()
        return try {
            val nowMs = System.currentTimeMillis()
            val today = currentDateString()
            val yesterday = yesterdayDateString()
            val updates = mutableMapOf<String, Any>()
            var bonusCoinsAdded = 0L

            if (user.lastBonusDate != today) {
                val newStreak = if (user.lastBonusDate == yesterday) user.streakDays + 1L else 1L
                bonusCoinsAdded = when {
                    newStreak == 3L -> 10L
                    newStreak == 7L -> 30L
                    newStreak > 7L && newStreak % 7L == 0L -> 30L
                    else -> 0L
                }
                updates["lastBonusDate"] = today
                updates["streakDays"] = newStreak
                updates["dailyBonusVideoLeft"] = 1L
                updates["dailyBonusAudioLeft"] = 1L
                if (bonusCoinsAdded > 0L) {
                    val currentCoins = if (user.coinExpiresAtMs in 1..nowMs) 0L else user.coinBalance
                    updates["coinBalance"] = currentCoins + bonusCoinsAdded
                    updates["coinExpiresAtMs"] = nowMs + 7L * 24L * 3600L * 1000L
                }
            }
            if (user.coinExpiresAtMs in 1..nowMs && user.coinBalance > 0L && "coinBalance" !in updates) {
                updates["coinBalance"] = 0L
                updates["coinExpiresAtMs"] = 0L
            }
            if (user.subscriptionActive && user.subscriptionEndDateMs <= nowMs) {
                updates["subscriptionActive"] = false
                updates["subscriptionPlanDays"] = 0L
            }

            if (updates.isNotEmpty()) {
                updates["updatedAt"] = FieldValue.serverTimestamp()
                db.collection("users").document(uid).update(updates).await()
            }
            db.collection("public_profiles").document(uid).update(
                mapOf(
                    "online" to true,
                    "lastOnlineAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(bonusCoinsAdded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateAppLanguageOnly(appLanguage: String): Result<Unit> {
        val uid = requireUserId()
        return try {
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "appLanguage" to (if (appLanguage == "BN") "BN" else "EN"),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateSettings(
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
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "preferredGender" to preferredGender,
                    "preferredLanguage" to preferredLanguage,
                    "ownLanguage" to ownLanguage,
                    "audioEnabled" to audioEnabled,
                    "videoEnabled" to videoEnabled,
                    "freeNow" to freeNow,
                    "settingsCompleted" to true,
                    "darkMode" to darkMode,
                    "notificationsEnabled" to notificationsEnabled,
                    "appLanguage" to (if (appLanguage == "BN") "BN" else "EN"),
                    "autoTranslationEnabled" to autoTranslationEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("public_profiles").document(uid),
                mapOf(
                    "preferredGender" to preferredGender,
                    "ownLanguage" to ownLanguage,
                    "audioEnabled" to audioEnabled,
                    "videoEnabled" to videoEnabled,
                    "freeNow" to freeNow,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun toggleTheme(darkMode: Boolean): Result<Unit> {
        val uid = requireUserId()
        return try {
            db.collection("users").document(uid)
                .update(mapOf("darkMode" to darkMode, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        aboutMe: String,
        avatarUrl: String,
        phoneNumber: String,
        showStatsPublicly: Boolean,
        userVerified: Boolean
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            val userUpdates = mutableMapOf<String, Any>(
                "aboutMe" to aboutMe.trim().take(200),
                "avatarUrl" to avatarUrl.take(500),
                "phoneNumber" to phoneNumber.trim().take(30),
                "showStatsPublicly" to showStatsPublicly,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val publicUpdates = mutableMapOf<String, Any>(
                "aboutMe" to aboutMe.trim().take(200),
                "avatarUrl" to avatarUrl.take(500),
                "showStatsPublicly" to showStatsPublicly,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!userVerified && displayName.isNotBlank()) {
                userUpdates["displayName"] = displayName.trim().take(60)
                publicUpdates["displayName"] = displayName.trim().take(60)
            }
            val batch = db.batch()
            batch.update(db.collection("users").document(uid), userUpdates)
            batch.update(db.collection("public_profiles").document(uid), publicUpdates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun consumeFreeTrialCall(user: UserPrivate, isVideo: Boolean): Result<Unit> {
        val uid = requireUserId()
        if (user.isSubscriptionValidNow()) return Result.success(Unit)
        return try {
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (isVideo) {
                if (user.dailyBonusVideoLeft > 0) {
                    updates["dailyBonusVideoLeft"] = (user.dailyBonusVideoLeft - 1L).coerceAtLeast(0L)
                } else if (user.freeVideoCallsLeft > 0) {
                    updates["freeVideoCallsLeft"] = (user.freeVideoCallsLeft - 1L).coerceAtLeast(0L)
                }
            } else {
                if (user.dailyBonusAudioLeft > 0) {
                    updates["dailyBonusAudioLeft"] = (user.dailyBonusAudioLeft - 1L).coerceAtLeast(0L)
                } else if (user.freeAudioCallsLeft > 0) {
                    updates["freeAudioCallsLeft"] = (user.freeAudioCallsLeft - 1L).coerceAtLeast(0L)
                }
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun addTalkMinutes(minutes: Long): Result<Unit> {
        if (minutes <= 0) return Result.success(Unit)
        val uid = requireUserId()
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf("totalTalkMinutes" to FieldValue.increment(minutes), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                db.collection("public_profiles").document(uid),
                mapOf("totalTalkMinutes" to FieldValue.increment(minutes), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun purchaseCoinPackageInstant(
        user: UserPrivate,
        pkg: CoinPackage,
        finalPriceTaka: Int,
        method: PaymentMethod,
        channel: String,
        discountApplied: Boolean
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            val nowMs = System.currentTimeMillis()
            val baseBalance = if (user.coinExpiresAtMs in 1..nowMs) 0L else user.coinBalance
            val newExpiryMs = maxOf(
                user.coinExpiresAtMs,
                nowMs + pkg.validityDays.toLong() * 24L * 3600L * 1000L
            )
            val txRef = db.collection("transactions").document()
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "coinBalance" to (baseBalance + pkg.coins.toLong()),
                    "coinExpiresAtMs" to newExpiryMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "userName" to user.displayName,
                    "kind" to "COIN",
                    "packageName" to "${pkg.coins} Coins (${pkg.validityDays}d)",
                    "amountTaka" to finalPriceTaka.toLong(),
                    "coinsAdded" to pkg.coins.toLong(),
                    "validityDays" to pkg.validityDays.toLong(),
                    "paymentMethod" to method.code,
                    "paymentChannel" to channel,
                    "trxId" to "",
                    "senderNumber" to "",
                    "discountApplied" to discountApplied,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "transactions")
            Result.failure(e)
        }
    }

    suspend fun purchaseSubscribePackageInstant(
        user: UserPrivate,
        pkg: SubscribePackage,
        finalPriceTaka: Int,
        method: PaymentMethod,
        channel: String,
        discountApplied: Boolean
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            val nowMs = System.currentTimeMillis()
            val baseEndMs = if (user.isSubscriptionValidNow(nowMs)) user.subscriptionEndDateMs else nowMs
            val newEndMs = baseEndMs + pkg.days.toLong() * 24L * 3600L * 1000L
            val txRef = db.collection("transactions").document()
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "subscriptionActive" to true,
                    "subscriptionPlanDays" to pkg.days.toLong(),
                    "subscriptionEndDateMs" to newEndMs,
                    "subscriptionCancelled" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "userName" to user.displayName,
                    "kind" to "SUBSCRIBE",
                    "packageName" to "${pkg.days} Days VIP",
                    "amountTaka" to finalPriceTaka.toLong(),
                    "coinsAdded" to 0L,
                    "validityDays" to pkg.days.toLong(),
                    "paymentMethod" to method.code,
                    "paymentChannel" to channel,
                    "trxId" to "",
                    "senderNumber" to "",
                    "discountApplied" to discountApplied,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "transactions")
            Result.failure(e)
        }
    }

    suspend fun submitPersonalPaymentRequest(
        user: UserPrivate,
        kind: String,
        packageId: String,
        packageName: String,
        amountTaka: Int,
        coinsAdded: Int,
        validityDays: Int,
        method: PaymentMethod,
        paymentChannel: String = if (method.isCardTransfer) "CARD" else "PERSONAL",
        trxId: String,
        senderNumber: String,
        discountApplied: Boolean
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            db.collection("payment_requests").document().set(
                mapOf(
                    "userId" to uid,
                    "userName" to user.displayName.take(60),
                    "kind" to kind,
                    "packageId" to packageId,
                    "packageName" to packageName.take(80),
                    "amountTaka" to amountTaka.toLong(),
                    "coinsAdded" to coinsAdded.toLong(),
                    "validityDays" to validityDays.toLong(),
                    "paymentMethod" to method.code,
                    "paymentChannel" to paymentChannel,
                    "trxId" to trxId.trim().take(80),
                    "senderNumber" to senderNumber.trim().take(40),
                    "discountApplied" to discountApplied,
                    "status" to "PENDING",
                    "rejectReason" to "",
                    "reviewedBy" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "payment_requests")
            Result.failure(e)
        }
    }

    suspend fun cancelSubscription(): Result<Unit> {
        val uid = requireUserId()
        return try {
            db.collection("users").document(uid)
                .update(mapOf("subscriptionCancelled" to true, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun sendGift(
        sender: UserPrivate,
        receiverId: String,
        receiverName: String,
        gift: GiftItem
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            require(sender.coinBalance >= gift.coinCost) { "Not enough coins" }
            val receiverTaka = (gift.coinCost * 40L) / 100L
            val ownerTaka = gift.coinCost - receiverTaka
            val giftRef = db.collection("gift_transactions").document()
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "coinBalance" to (sender.coinBalance - gift.coinCost.toLong()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                giftRef,
                mapOf(
                    "senderId" to uid,
                    "senderName" to sender.displayName,
                    "receiverId" to receiverId,
                    "receiverName" to receiverName.take(60),
                    "giftName" to gift.name,
                    "coinCost" to gift.coinCost.toLong(),
                    "receiverTaka" to receiverTaka,
                    "ownerTaka" to ownerTaka,
                    "claimedByReceiver" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "gift_transactions")
            Result.failure(e)
        }
    }

    suspend fun ensureFriendshipAccepted(
        currentUser: UserPrivate,
        peer: PublicProfile
    ): Result<String> {
        val uid = requireUserId()
        val (idA, idB) = if (uid < peer.userId) uid to peer.userId else peer.userId to uid
        val friendshipId = "${idA}_${idB}"
        return try {
            val docRef = db.collection("friendships").document(friendshipId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val isCurrentA = uid == idA
                docRef.set(
                    mapOf(
                        "memberUids" to listOf(idA, idB),
                        "userAId" to idA,
                        "userBId" to idB,
                        "userAName" to if (isCurrentA) currentUser.displayName else peer.displayName,
                        "userBName" to if (isCurrentA) peer.displayName else currentUser.displayName,
                        "userAAvatar" to if (isCurrentA) currentUser.avatarUrl else peer.avatarUrl,
                        "userBAvatar" to if (isCurrentA) peer.avatarUrl else currentUser.avatarUrl,
                        "userAVerified" to if (isCurrentA) currentUser.verified else peer.verified,
                        "userBVerified" to if (isCurrentA) peer.verified else currentUser.verified,
                        "userAFreeMsgCount" to 0L,
                        "userBFreeMsgCount" to 0L,
                        "status" to "ACCEPTED",
                        "lastMessage" to "",
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "status" to "ACCEPTED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (peer.userId !in currentUser.friendedUids) {
                db.collection("users").document(uid).update(
                    mapOf(
                        "friendedUids" to (currentUser.friendedUids + peer.userId).distinct().take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(friendshipId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "friendships/$friendshipId")
            Result.failure(e)
        }
    }

    suspend fun sendChatMessage(
        friendship: Friendship,
        messageType: String,
        text: String,
        translatedText: String,
        sourceLanguage: String,
        audioDurationSec: Long = 0L,
        photoUri: String = "",
        privatePhoto: Boolean = false,
        incrementFreeCount: Boolean,
        senderIdOverride: String? = null
    ): Result<Unit> {
        val uid = requireUserId()
        val actualSender = senderIdOverride ?: uid
        return try {
            val msgRef = db.collection("friendships").document(friendship.id)
                .collection("messages").document()
            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "senderId" to actualSender,
                    "memberUids" to friendship.memberUids,
                    "messageType" to messageType,
                    "text" to text.take(2000),
                    "translatedText" to translatedText.take(2000),
                    "sourceLanguage" to sourceLanguage.take(40),
                    "audioDurationSec" to audioDurationSec,
                    "photoUri" to photoUri.take(1000),
                    "privatePhoto" to privatePhoto,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            val preview = when (messageType) {
                "VOICE" -> "Voice (${audioDurationSec}s)"
                "PHOTO" -> if (privatePhoto) "Private Photo" else "Photo"
                else -> text.take(80)
            }
            val friendshipUpdates = mutableMapOf<String, Any>(
                "lastMessage" to preview,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (incrementFreeCount) {
                val field = if (friendship.userAId == uid) "userAFreeMsgCount" else "userBFreeMsgCount"
                friendshipUpdates[field] = FieldValue.increment(1L)
            }
            batch.update(db.collection("friendships").document(friendship.id), friendshipUpdates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "friendships/${friendship.id}/messages")
            Result.failure(e)
        }
    }

    suspend fun blockUser(
        currentUser: UserPrivate,
        targetUid: String,
        targetName: String = "",
        targetAvatar: String = "",
        targetCountry: String = "",
        friendshipId: String? = null
    ): Result<Unit> {
        val uid = requireUserId()
        if (targetUid == uid) return Result.success(Unit)
        return try {
            val batch = db.batch()
            val newBlocked = (currentUser.blockedUids + targetUid).distinct().take(200)
            batch.update(
                db.collection("users").document(uid),
                mapOf("blockedUids" to newBlocked, "updatedAt" to FieldValue.serverTimestamp())
            )
            if (!targetUid.startsWith("ai_partner_")) {
                val safeLinkId = "${uid}_${targetUid}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                batch.set(
                    db.collection("blocked_links").document(safeLinkId),
                    mapOf(
                        "blockerId" to uid,
                        "blockedId" to targetUid,
                        "blockedName" to targetName.ifBlank { targetUid.take(12) }.take(60),
                        "blockedAvatar" to targetAvatar.take(500),
                        "blockedCountry" to targetCountry.take(60),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (!friendshipId.isNullOrBlank()) {
                batch.update(
                    db.collection("friendships").document(friendshipId),
                    mapOf("status" to "BLOCKED", "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun unblockUser(currentUser: UserPrivate, targetUid: String): Result<Unit> {
        val uid = requireUserId()
        return try {
            val batch = db.batch()
            val remaining = currentUser.blockedUids.filterNot { it == targetUid }
            batch.update(
                db.collection("users").document(uid),
                mapOf("blockedUids" to remaining, "updatedAt" to FieldValue.serverTimestamp())
            )
            val safeLinkId = "${uid}_${targetUid}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            batch.delete(db.collection("blocked_links").document(safeLinkId))
            val (idA, idB) = if (uid < targetUid) uid to targetUid else targetUid to uid
            val friendshipId = "${idA}_${idB}"
            val fSnap = db.collection("friendships").document(friendshipId).get().await()
            if (fSnap.exists() && fSnap.getString("status") == "BLOCKED") {
                batch.update(
                    db.collection("friendships").document(friendshipId),
                    mapOf("status" to "ACCEPTED", "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "blocked_links/${uid}_$targetUid")
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        reportedUserId: String,
        reportedUserName: String,
        reason: String,
        source: String,
        reportedChatExcerpt: String
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            db.collection("reports").document().set(
                mapOf(
                    "reporterId" to uid,
                    "reportedUserId" to reportedUserId,
                    "reportedUserName" to reportedUserName.take(60),
                    "reason" to reason.take(120),
                    "source" to source,
                    "reportedChatExcerpt" to reportedChatExcerpt.take(2000),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reports")
            Result.failure(e)
        }
    }

    suspend fun submitVerification(
        user: UserPrivate,
        docType: String,
        docFullName: String,
        nidLast4: String,
        docBitmap: Bitmap,
        selfieBitmap: Bitmap,
        aiAssessment: String
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            val docBase64 = bitmapToDataUrl(docBitmap, maxDim = 720, quality = 60)
            val selfieBase64 = bitmapToDataUrl(selfieBitmap, maxDim = 640, quality = 60)
            val batch = db.batch()
            batch.set(
                db.collection("verifications").document(),
                mapOf(
                    "userId" to uid,
                    "userName" to user.displayName.take(60),
                    "profileAvatar" to user.avatarUrl.take(500),
                    "age" to user.age,
                    "docType" to docType,
                    "docFullName" to docFullName.trim().take(80),
                    "nidLast4" to nidLast4.trim().take(4),
                    "docSummary" to "$docType • ${docFullName.trim()} • ****${nidLast4.trim()}".take(500),
                    "docPhotoBase64" to docBase64,
                    "selfiePhotoBase64" to selfieBase64,
                    "selfieCaptured" to true,
                    "aiAssessment" to aiAssessment.take(1000),
                    "status" to "PENDING",
                    "rejectReason" to "",
                    "reviewedBy" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "verificationStatus" to "PENDING",
                    "verificationRejectReason" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "verifications")
            Result.failure(e)
        }
    }

    suspend fun requestWithdraw(
        user: UserPrivate,
        amountTaka: Long,
        feePercent: Double,
        feeTaka: Long,
        netAmountTaka: Long,
        method: WithdrawMethod,
        accountDetail: String
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            require(user.verified) { "Account verification required" }
            require(amountTaka >= 1000L) { "Minimum withdraw is 1000 Taka" }
            require(user.withdrawBalanceTaka >= amountTaka) { "Insufficient withdraw balance" }
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "withdrawBalanceTaka" to (user.withdrawBalanceTaka - amountTaka),
                    "lockedWithdrawBalanceTaka" to (user.lockedWithdrawBalanceTaka + amountTaka),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("withdraw_requests").document(),
                mapOf(
                    "userId" to uid,
                    "userName" to user.displayName.take(60),
                    "amountTaka" to amountTaka,
                    "feePercent" to feePercent,
                    "feeTaka" to feeTaka,
                    "netAmountTaka" to netAmountTaka,
                    "method" to method.code,
                    "accountDetail" to accountDetail.trim().take(120),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "withdraw_requests")
            Result.failure(e)
        }
    }

    private fun bitmapToDataUrl(bmp: Bitmap, maxDim: Int, quality: Int): String {
        val w = bmp.width
        val h = bmp.height
        val scaled = if (w > maxDim || h > maxDim) {
            val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
            Bitmap.createScaledBitmap(
                bmp,
                (w * ratio).toInt().coerceAtLeast(1),
                (h * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bmp
        }
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        val bytes = baos.toByteArray()
        return "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun currentDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Calendar.getInstance().time)
    }

    private fun yesterdayDateString(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(cal.time)
    }
}
