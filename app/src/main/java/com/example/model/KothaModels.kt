package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

object KothaConstants {
    const val APP_NAME = "BaatKiya - Video Chat"
    const val ADMIN_EMAIL = "jonaetkhan3179@gmail.com"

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

    val LANGUAGE_FILTER_OPTIONS = listOf("Everyone") + ELEVEN_LANGUAGES

    val REPORT_REASONS = listOf(
        "Bad words",
        "Bad photo",
        "Fake ID"
    )
}

enum class VoiceFilterType {
    OFF,
    BOY_TO_GIRL,
    GIRL_TO_BOY,
    SWEET,
    HEAVY,
    CARTOON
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
    val titleKey: String,
    val defaultPriceTaka: Int,
    val coins: Int,
    val validityDays: Int
) {
    companion object {
        val DEFAULTS = listOf(
            CoinPackage("coin_80", "starter", 80, 100, 7),
            CoinPackage("coin_100", "popular", 100, 130, 10),
            CoinPackage("coin_200", "plus", 200, 250, 15),
            CoinPackage("coin_350", "value", 350, 420, 20),
            CoinPackage("coin_500", "super", 500, 600, 30),
            CoinPackage("coin_1000", "mega", 1000, 1300, 60)
        )
    }
}

data class SubscribePackage(
    val id: String,
    val days: Int,
    val defaultPriceTaka: Int
) {
    companion object {
        val DEFAULTS = listOf(
            SubscribePackage("sub_3", 3, 500),
            SubscribePackage("sub_7", 7, 1000),
            SubscribePackage("sub_15", 15, 2000),
            SubscribePackage("sub_30", 30, 3000)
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

enum class PaymentMethod(
    val code: String,
    val isBankTransfer: Boolean = false,
    val isCardTransfer: Boolean = false
) {
    BKASH("BKASH"),
    NAGAD("NAGAD"),
    ROCKET("ROCKET"),
    UPAY("UPAY"),
    MCASH("MCASH"),
    TAP("TAP"),
    BANK("BANK", isBankTransfer = true),
    VISA("VISA", isCardTransfer = true),
    MASTERCARD("MASTERCARD", isCardTransfer = true);

    fun channelCode(): String = when {
        isCardTransfer -> "CARD"
        isBankTransfer -> "BANK"
        else -> "PERSONAL"
    }
}

enum class WithdrawMethod(
    val code: String,
    val isForeign: Boolean,
    val defaultFeePercent: Double
) {
    BKASH("BKASH", false, 4.0),
    NAGAD("NAGAD", false, 3.0),
    ROCKET("ROCKET", false, 3.5),
    BANK("BANK", false, 2.5),
    MCASH("MCASH", false, 4.5),
    UPAY("UPAY", false, 5.0),
    TAP("TAP", false, 5.0),
    PAYONEER("PAYONEER", true, 7.0)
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
    val preferredLanguage: String = "Everyone",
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
    @get:PropertyName("isVerified")
    val isVerified: Boolean = false,
    val verificationStatus: String = "NONE",
    val verifiedAt: Timestamp? = null,
    val verificationRejectReason: String = "",
    val topTalker: Boolean = false,
    val withdrawBalanceTaka: Long = 0L,
    val lockedWithdrawBalanceTaka: Long = 0L,
    val totalTalkMinutes: Long = 0L,
    val totalGiftsReceived: Long = 0L,
    val reportCount: Long = 0L,
    val banLevel: Long = 0L,
    val bannedUntilMs: Long = 0L,
    val warningMessage: String = "",
    val fakeTrxAttempts: Long = 0L,
    val blockedUids: List<String> = emptyList(),
    val friendedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveVerified(): Boolean =
        verified ||
            isVerified ||
            verificationStatus.equals("APPROVED", ignoreCase = true) ||
            verificationStatus.equals("VERIFIED", ignoreCase = true)

    fun isVerificationPending(): Boolean =
        !effectiveVerified() && verificationStatus.equals("PENDING", ignoreCase = true)

    fun isVerificationRejected(): Boolean =
        !effectiveVerified() && verificationStatus.equals("REJECTED", ignoreCase = true)

    fun totalVideoCallsAvailable(): Long = freeVideoCallsLeft + dailyBonusVideoLeft
    fun totalAudioCallsAvailable(): Long = freeAudioCallsLeft + dailyBonusAudioLeft
    fun isSubscriptionValidNow(nowMs: Long = System.currentTimeMillis()): Boolean =
        subscriptionActive && subscriptionEndDateMs > nowMs
    fun isTopTalkerDiscountEligible(): Boolean = effectiveVerified() && topTalker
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
    @get:PropertyName("isVerified")
    val isVerified: Boolean = false,
    val topTalker: Boolean = false,
    val showStatsPublicly: Boolean = false,
    val totalTalkMinutes: Long = 0L,
    val totalGiftsReceived: Long = 0L,
    @ServerTimestamp val lastOnlineAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveVerified(): Boolean = verified || isVerified
}

@Keep
@IgnoreExtraProperties
data class BlockedLink(
    @DocumentId val id: String = "",
    val blockerId: String = "",
    val blockedId: String = "",
    val blockedName: String = "",
    val blockedAvatar: String = "",
    val blockedCountry: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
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
data class WithdrawRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val amountTaka: Long = 1000L,
    val feePercent: Double = 0.0,
    val feeTaka: Long = 0L,
    val netAmountTaka: Long = 0L,
    val method: String = "BKASH",
    val accountDetail: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val kind: String = "COIN",
    val packageId: String = "",
    val packageName: String = "",
    val amountTaka: Long = 0L,
    val coinsAdded: Long = 0L,
    val validityDays: Long = 0L,
    val paymentMethod: String = "BKASH",
    val paymentChannel: String = "PERSONAL",
    val trxId: String = "",
    val senderNumber: String = "",
    val screenshotPhotoURL: String = "",
    val screenshotPhotoBase64: String = "",
    val discountApplied: Boolean = false,
    val status: String = "PENDING",
    val rejectReason: String = "",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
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
data class UserNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "",
    val title: String = "",
    val message: String = "",
    val reason: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "",
    val noticeBanner: String = "",
    val adminPanelUrl: String = "https://jonaetkhan3179-spec.github.io/kotha-kotha-bolo/admin-website/",
    val coinPackagePrices: List<Long> = CoinPackage.DEFAULTS.map { it.defaultPriceTaka.toLong() },
    val subscribePackagePrices: List<Long> = SubscribePackage.DEFAULTS.map { it.defaultPriceTaka.toLong() },
    val topTalkerUids: List<String> = emptyList(),
    val bkashMerchant: String = "",
    val bkashPersonal: String = "",
    val bkashFeePercent: Double = 4.0,
    val nagadMerchant: String = "",
    val nagadPersonal: String = "",
    val nagadFeePercent: Double = 3.0,
    val rocketMerchant: String = "",
    val rocketPersonal: String = "",
    val rocketFeePercent: Double = 3.5,
    val bankAccount: String = "",
    val bankFeePercent: Double = 2.5,
    val mcashNumber: String = "",
    val mcashFeePercent: Double = 4.5,
    val upayNumber: String = "",
    val upayFeePercent: Double = 5.0,
    val tapNumber: String = "",
    val tapFeePercent: Double = 5.0,
    val payoneerEmail: String = "",
    val payoneerFeePercent: Double = 7.0,
    val visaCardNumber: String = "",
    val mastercardNumber: String = "",
    val cardHolderName: String = "",
    val cardBankName: String = "",
    val cardSwiftCode: String = "",
    val latestVersionCode: Long = 0L,
    val latestVersionName: String = "",
    val apkDownloadUrl: String = "",
    val apkUrl: String = "",
    val forceUpdate: Boolean = false,
    val updateMessage: String = "",
    val updateNotes: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveApkUrl(): String = apkUrl.ifBlank { apkDownloadUrl }.trim()

    fun effectiveUpdateMessage(): String = updateMessage.ifBlank { updateNotes }.trim()

    fun feePercentFor(method: WithdrawMethod): Double = when (method) {
        WithdrawMethod.BKASH -> bkashFeePercent
        WithdrawMethod.NAGAD -> nagadFeePercent
        WithdrawMethod.ROCKET -> rocketFeePercent
        WithdrawMethod.BANK -> bankFeePercent
        WithdrawMethod.MCASH -> mcashFeePercent
        WithdrawMethod.UPAY -> upayFeePercent
        WithdrawMethod.TAP -> tapFeePercent
        WithdrawMethod.PAYONEER -> payoneerFeePercent
    }.coerceIn(0.0, 50.0)

    fun merchantNumberFor(method: PaymentMethod): String = when (method) {
        PaymentMethod.BKASH -> bkashMerchant
        PaymentMethod.NAGAD -> nagadMerchant
        PaymentMethod.ROCKET -> rocketMerchant
        else -> ""
    }.trim()

    fun personalNumberFor(method: PaymentMethod): String = when (method) {
        PaymentMethod.BKASH -> bkashPersonal.ifBlank { bkashMerchant }
        PaymentMethod.NAGAD -> nagadPersonal.ifBlank { nagadMerchant }
        PaymentMethod.ROCKET -> rocketPersonal.ifBlank { rocketMerchant }
        PaymentMethod.BANK -> bankAccount
        PaymentMethod.MCASH -> mcashNumber
        PaymentMethod.UPAY -> upayNumber
        PaymentMethod.TAP -> tapNumber
        PaymentMethod.VISA -> visaCardNumber
        PaymentMethod.MASTERCARD -> mastercardNumber
    }.trim()

    fun cardNumberFor(method: PaymentMethod): String = when (method) {
        PaymentMethod.VISA -> visaCardNumber
        PaymentMethod.MASTERCARD -> mastercardNumber
        else -> ""
    }.trim()
}
