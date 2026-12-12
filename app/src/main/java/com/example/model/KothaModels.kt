package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object KothaConstants {
    val ELEVEN_LANGUAGES = listOf(
        "Bangla",
        "English",
        "Hindi",
        "Urdu",
        "Arabic",
        "Tamil",
        "Telugu",
        "Portuguese (Brazil)",
        "Thai (Thailand)",
        "Nepali (Nepal)",
        "Filipino / Tagalog (Philippines)"
    )

    val LANGUAGE_FILTER_OPTIONS = listOf("Sobai") + ELEVEN_LANGUAGES

    val REPORT_REASONS = listOf(
        "Bad words",
        "Bad photo",
        "Fake ID"
    )
}

enum class VoiceFilterType(val label: String) {
    OFF("Original (OFF)"),
    BOY_TO_GIRL("Boy to Girl"),
    GIRL_TO_BOY("Girl to Boy"),
    SWEET("Sweet"),
    HEAVY("Heavy"),
    CARTOON("Cartoon")
}

data class BeautyFilterSettings(
    val enabled: Boolean = false,
    val skinSmooth: Float = 0.6f,
    val brightness: Float = 0.4f,
    val slimFace: Float = 0.25f,
    val bigEyes: Float = 0.2f
)

data class CoinPackage(
    val id: String,
    val title: String,
    val defaultPriceTaka: Int,
    val coins: Int,
    val validityDays: Int
) {
    companion object {
        val DEFAULTS = listOf(
            CoinPackage("coin_80", "Starter Pack", 80, 100, 7),
            CoinPackage("coin_100", "Popular Pack", 100, 130, 10),
            CoinPackage("coin_200", "Plus Pack", 200, 250, 15),
            CoinPackage("coin_350", "Value Pack", 350, 420, 20),
            CoinPackage("coin_500", "Super Pack", 500, 600, 30),
            CoinPackage("coin_1000", "Mega Pack", 1000, 1300, 60)
        )
    }
}

data class SubscribePackage(
    val id: String,
    val days: Int,
    val defaultPriceTaka: Int,
    val badge: String
) {
    companion object {
        val DEFAULTS = listOf(
            SubscribePackage("sub_3", 3, 500, "3 Days"),
            SubscribePackage("sub_7", 7, 1000, "7 Days"),
            SubscribePackage("sub_15", 15, 2000, "15 Days"),
            SubscribePackage("sub_30", 30, 3000, "30 Days")
        )
    }
}

data class GiftItem(
    val id: String,
    val name: String,
    val emoji: String,
    val coinCost: Int
) {
    companion object {
        val ALL = listOf(
            GiftItem("rose", "Rose", "\uD83C\uDF39", 5),
            GiftItem("butterfly", "Butterfly", "\uD83E\uDD8B", 10),
            GiftItem("heart", "Heart", "\u2764\uFE0F", 20),
            GiftItem("chocolate", "Chocolate", "\uD83C\uDF6B", 50),
            GiftItem("crown", "Crown", "\uD83D\uDC51", 100),
            GiftItem("head_crown", "Head Crown", "\uD83D\uDC78", 200),
            GiftItem("fire", "Fire", "\uD83D\uDD25", 400),
            GiftItem("diamond", "Diamond", "\uD83D\uDC8E", 500)
        )
    }
}

enum class PaymentMethod(val code: String, val label: String) {
    BKASH("BKASH", "bKash"),
    NAGAD("NAGAD", "Nagad"),
    ROCKET("ROCKET", "Rocket"),
    GOOGLE_PLAY("GOOGLE_PLAY", "Google Play Payment")
}

enum class WithdrawMethod(val code: String, val label: String, val isForeign: Boolean) {
    BKASH("BKASH", "bKash (Domestic)", false),
    NAGAD("NAGAD", "Nagad (Domestic)", false),
    ROCKET("ROCKET", "Rocket (Domestic)", false),
    PAYONEER("PAYONEER", "Payoneer (Foreign)", true)
}

@Keep
@IgnoreExtraProperties
data class UserPrivate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val displayName: String = "",
    val gender: String = "MALE",
    val age: Long = 18L,
    val dateOfBirth: String = "",
    val country: String = "Bangladesh",
    val avatarUrl: String = "",
    val aboutMe: String = "",
    val preferredGender: String = "ALL",
    val preferredLanguage: String = "Sobai",
    val ownLanguage: String = "Bangla",
    val audioEnabled: Boolean = true,
    val videoEnabled: Boolean = true,
    val freeNow: Boolean = true,
    val settingsCompleted: Boolean = false,
    val appLanguage: String = "EN",
    val autoTranslationEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val darkMode: Boolean = false,
    val showStatsPublicly: Boolean = false,
    val coinBalance: Long = 0L,
    val coinExpiresAtMs: Long = 0L,
    val freeVideoCallsLeft: Long = 2L,
    val freeAudioCallsLeft: Long = 2L,
    val dailyBonusVideoLeft: Long = 1L,
    val dailyBonusAudioLeft: Long = 1L,
    val lastBonusDate: String = "",
    val streakDays: Long = 1L,
    val subscriptionActive: Boolean = false,
    val subscriptionPlanDays: Long = 0L,
    val subscriptionEndDateMs: Long = 0L,
    val subscriptionCancelled: Boolean = false,
    val verified: Boolean = false,
    val verificationStatus: String = "NONE",
    val topTalker: Boolean = false,
    val withdrawBalanceTaka: Long = 0L,
    val lockedWithdrawBalanceTaka: Long = 0L,
    val totalTalkMinutes: Long = 0L,
    val totalGiftsReceived: Long = 0L,
    val reportCount: Long = 0L,
    val banLevel: Long = 0L,
    val bannedUntilMs: Long = 0L,
    val warningMessage: String = "",
    val blockedUids: List<String> = emptyList(),
    val friendedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun totalVideoCallsAvailable(): Long = freeVideoCallsLeft + dailyBonusVideoLeft
    fun totalAudioCallsAvailable(): Long = freeAudioCallsLeft + dailyBonusAudioLeft
    fun isSubscriptionValidNow(nowMs: Long = System.currentTimeMillis()): Boolean =
        subscriptionActive && subscriptionEndDateMs > nowMs
    fun isTopTalkerDiscountEligible(): Boolean = verified && topTalker
    fun isBannedNow(nowMs: Long = System.currentTimeMillis()): Boolean =
        banLevel >= 3 || (bannedUntilMs > nowMs)
}

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val age: Long = 18L,
    val gender: String = "MALE",
    val country: String = "Bangladesh",
    val avatarUrl: String = "",
    val aboutMe: String = "",
    val ownLanguage: String = "Bangla",
    val preferredGender: String = "ALL",
    val audioEnabled: Boolean = true,
    val videoEnabled: Boolean = true,
    val online: Boolean = true,
    val freeNow: Boolean = true,
    val verified: Boolean = false,
    val topTalker: Boolean = false,
    val showStatsPublicly: Boolean = false,
    val totalTalkMinutes: Long = 0L,
    val totalGiftsReceived: Long = 0L,
    @ServerTimestamp val lastOnlineAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminRole(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val role: String = "MODERATOR",
    val adminPhone: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Friendship(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val userAId: String = "",
    val userBId: String = "",
    val userAName: String = "",
    val userBName: String = "",
    val userAAvatar: String = "",
    val userBAvatar: String = "",
    val userAVerified: Boolean = false,
    val userBVerified: Boolean = false,
    val userAFreeMsgCount: Long = 0L,
    val userBFreeMsgCount: Long = 0L,
    val status: String = "ACCEPTED",
    val lastMessage: String = "",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun peerIdFor(myUid: String): String = if (userAId == myUid) userBId else userAId
    fun peerNameFor(myUid: String): String = if (userAId == myUid) userBName else userAName
    fun peerAvatarFor(myUid: String): String = if (userAId == myUid) userBAvatar else userAAvatar
    fun peerVerifiedFor(myUid: String): Boolean = if (userAId == myUid) userBVerified else userAVerified
    fun myFreeMsgCount(myUid: String): Long = if (userAId == myUid) userAFreeMsgCount else userBFreeMsgCount
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val memberUids: List<String> = emptyList(),
    val messageType: String = "TEXT",
    val text: String = "",
    val translatedText: String = "",
    val sourceLanguage: String = "Bangla",
    val audioDurationSec: Long = 0L,
    val photoUri: String = "",
    val privatePhoto: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReportItem(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reportedUserId: String = "",
    val reportedUserName: String = "",
    val reason: String = "",
    val source: String = "CHAT",
    val reportedChatExcerpt: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VerificationRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val age: Long = 18L,
    val docType: String = "NID",
    val docSummary: String = "",
    val selfieCaptured: Boolean = true,
    val aiAssessment: String = "",
    val status: String = "PENDING",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val amountTaka: Long = 1000L,
    val method: String = "BKASH",
    val accountDetail: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PurchaseTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val kind: String = "COIN",
    val packageName: String = "",
    val amountTaka: Long = 0L,
    val coinsAdded: Long = 0L,
    val validityDays: Long = 0L,
    val paymentMethod: String = "BKASH",
    val discountApplied: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GiftTransaction(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val receiverId: String = "",
    val receiverName: String = "",
    val giftName: String = "",
    val coinCost: Long = 0L,
    val receiverTaka: Long = 0L,
    val ownerTaka: Long = 0L,
    val claimedByReceiver: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "Server kaj cholche, 1 ghonta por aso",
    val noticeBanner: String = "",
    val coinPackagePrices: List<Long> = CoinPackage.DEFAULTS.map { it.defaultPriceTaka.toLong() },
    val subscribePackagePrices: List<Long> = SubscribePackage.DEFAULTS.map { it.defaultPriceTaka.toLong() },
    val topTalkerUids: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)
