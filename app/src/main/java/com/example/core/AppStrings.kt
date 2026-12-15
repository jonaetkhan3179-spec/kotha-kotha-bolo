package com.example.core

import com.example.model.PaymentMethod
import com.example.model.UserNotification
import com.example.model.VoiceFilterType
import com.example.model.WithdrawMethod

enum class AppLang(val code: String, val label: String) {
    EN("EN", "English"),
    BN("BN", "বাংলা")
}

interface UiStrings {
    val appTitle: String
    val openingTaglineTitle: String
    val openingTaglineSubtitle: String
    val continueWithGoogle: String
    val googleSignInFailed: String
    val loadingText: String
    val navHome: String
    val navChat: String
    val navSubscribe: String
    val navSettings: String
    val backLabel: String
    val closeLabel: String
    val okLabel: String
    val cancelLabel: String
    val saveLabel: String
    val onlineNow: String
    val startVideoNow: String
    val completeSettingsFirst: String
    val subscriberBadge: String
    val freeUserBadge: String
    val videoLeftPrefix: String
    val unlimitedLabel: String
    val leftSuffix: String
    val coinsLabel: String
    val streakFormat: (Int) -> String
    val dailyBonusLabel: String
    val filterSummaryFormat: (String, String) -> String
    val noOnlineUsersTitle: String
    val noOnlineUsersSubtitle: String
    val freeStatus: String
    val busyStatus: String
    val notificationsInboxTitle: String
    val dismissLabel: String
    val safetyWarningFormat: (Int) -> String
    val accountRestrictedTitle: String
    val defaultBannedMessage: String
    val defaultMaintenanceMessage: String
    val onboardingTitle: String
    val onboardingSubtitle: String
    val genderRequiredLabel: String
    val dobAgeLabelFormat: (Int) -> String
    val yearLabel: String
    val monthLabel: String
    val dayLabel: String
    val underAgeTitle: String
    val underAgeSubtitle: String
    val phoneOptionalLabel: String
    val phoneOptionalHelper: String
    val startButtonLabel: String
    val settingsTitle: String
    val whoToTalkTo: String
    val male: String
    val female: String
    val all: String
    val callPreferences: String
    val audioCall: String
    val videoCall: String
    val areYouFreeNow: String
    val freeNowDesc: String
    val languageFilterTitle: String
    val yourSpokenLanguage: String
    val filterPrefix: String
    val myLanguagePrefix: String
    val darkMode: String
    val notifications: String
    val changeLanguage: String
    val autoTranslation: String
    val autoTranslationDesc: String
    val shareWithFriend: String
    val shareAppsDesc: String
    val preparingApkShareMsg: String
    val shareApkFailedMsg: String
    val editProfile: String
    val blockList: String
    val blockListDesc: String
    val blockListEmpty: String
    val unblockLabel: String
    val userUnblockedMsg: String
    val adminPanelButton: String
    val adminPanelDesc: String
    val help: String
    val helpBody: String
    val privacyPolicy: String
    val privacyBody: String
    val logout: String
    val saveSettings: String
    val settingsSavedMsg: String
    val settingsSaveFailedMsg: String
    val chatListTitle: String
    val noFriendsYet: String
    val tapToStartChatting: String
    val onlineLabel: String
    val freeChatLimitReached: String
    val freeChatCounterFormat: (Long) -> String
    val conversationBlockedMsg: String
    val typeMessageHint: String
    val recordingFormat: (Long) -> String
    val privatePhotoLabel: String
    val privatePhotoBadge: String
    val privatePhotoViewerBadge: String
    val photoSavedToGallery: String
    val voiceNote: String
    val voiceClipFormat: (Long) -> String
    val voicePlaybackUnavailable: String
    val micPermissionVoiceMsg: String
    val onLabel: String
    val offLabel: String
    val subscribeBannerTitle: String
    val coinPackagesTitle: String
    val coinPackagesSubtitle: String
    val subscribePackagesTitle: String
    val subscribeBenefits: List<String>
    val topTalkerDiscountBanner: String
    val activeVipFormat: (Long) -> String
    val cancelledUntilFormat: (String) -> String
    val validUntilFormat: (String) -> String
    val daysVipFormat: (Int) -> String
    val validityDaysFormat: (Int) -> String
    val zeroFeeLabel: String
    val selectPaymentMethodTitle: String
    val buyNowLabel: String
    val merchantChannelTitle: String
    val merchantChannelDesc: String
    val personalChannelTitle: String
    val personalChannelDesc: String
    val adminAccountNumberLabel: String
    val paymentNumberMissingMsg: String
    val trxIdLabel: String
    val senderNumberLabel: String
    val cardBankNameLabel: String
    val cardNumberLabel: String
    val cardHolderNameLabel: String
    val cardSwiftCodeLabel: String
    val amountToSendLabel: String
    val copyLabel: String
    val copiedMsg: String
    val cardTransferInstructionTitle: String
    val cardTransferInstructionBody: String
    val cardTrxRefIdLabel: String
    val cardSenderOptionalLabel: String
    val fillCardTrxIdError: String
    val cardDetailsMissingMsg: String
    val bankInstructionTitle: String
    val bankInstructionBody: String
    val selectPaymentScreenshotLabel: String
    val selectBankReceiptLabel: String
    val paymentScreenshotSelectedLabel: String
    val missingPaymentScreenshotError: String
    val invalidTrxIdError: String
    val duplicateTrxIdError: String
    val fakeTrxBlockedError: String
    val confirmAndPayLabel: String
    val submitPaymentRequestLabel: String
    val fillPaymentFieldsError: String
    val paymentPendingStatus: String
    val paymentPendingBadge: String
    val paymentRejectedBadge: String
    val paymentRequestsTitle: String
    val coinAddedSuccessFormat: (Int, Int) -> String
    val vipActiveSuccessFormat: (Int) -> String
    val subscriptionCancelledMsg: String
    val myProfile: String
    val publicProfile: String
    val emailPrivateLabel: String
    val phoneWithdrawLabel: String
    val notSetLabel: String
    val notSetOptionalLabel: String
    val coinBalanceLabel: String
    val subscribeStatusLabel: String
    val vipActiveUntilFormat: (String) -> String
    val freePlanLabel: String
    val withdrawBalance: String
    val availablePendingFormat: (Long, Long) -> String
    val talkTimeGiftCountLabel: String
    val minsGiftsFormat: (Long, Long) -> String
    val showStatsPubliclyLabel: String
    val showStatsPubliclyDesc: String
    val aboutMeLabel: String
    val noBioYet: String
    val speaksFormat: (String) -> String
    val originalPrefix: String
    val talkTimeLabel: String
    val giftsReceivedLabel: String
    val minsShortFormat: (Long) -> String
    val changePhotoLabel: String
    val deletePhotoLabel: String
    val nameLabel: String
    val verifiedNameLockedHint: String
    val verifiedNameChangeError: String
    val aboutMeInputLabel: String
    val aboutMeRuleHint: String
    val phoneInputLabel: String
    val saveProfileLabel: String
    val profileUpdatedMsg: String
    val verifyNow: String
    val verifiedBadge: String
    val pendingShort: String
    val verifyTitle: String
    val verifyPendingCardTitle: String
    val verifyPendingCardBody: String
    val verifyRejectedTitle: String
    val verifyRulesTitle: String
    val verifyRule1: String
    val verifyRule2: String
    val verifyRule3Format: (String) -> String
    val verifyStepDocType: String
    val docTypeNid: String
    val docTypeBirthCert: String
    val selectDocPhotoFormat: (String) -> String
    val selectedDocPhotoFormat: (String) -> String
    val fullNameOnDocLabel: String
    val nidLast4Label: String
    val verifyStepLiveSelfie: String
    val grantCameraForSelfie: String
    val cameraPermissionSelfieMsg: String
    val cameraInitMsg: String
    val takeLiveSelfie: String
    val retakeLiveSelfie: String
    val submitVerification: String
    val pleaseFillAllFields: String
    val verificationSubmittedMsg: String
    val withdrawAction: String
    val availableWithdrawBalanceLabel: String
    val takaUnit: String
    val lockedMinWithdrawFormat: (Long) -> String
    val minWithdrawRequiredMsg: String
    val verifyBeforeWithdrawTitle: String
    val selectPayoutMethodLabel: String
    val amountInputLabel: String
    val payoneerEmailLabel: String
    val methodNumberLabelFormat: (String) -> String
    val withdrawSummaryFormat: (Long, String, Long, Long) -> String
    val enterValidAccountMsg: String
    val insufficientWithdrawBalanceMsg: String
    val withdrawPendingSuccessMsg: String
    val withdrawHistoryTitle: String
    val addFriend: String
    val report: String
    val block: String
    val reportTitleFormat: (String) -> String
    val reportEvidenceNotice: String
    val submitReportLabel: String
    val reportSubmittedMsg: String
    val userBlockedMsg: String
    val friendBanabe: String
    val friendPromptBodyFormat: (String) -> String
    val yes: String
    val no: String
    val nextMatch: String
    val friendBtn: String
    val sentBtn: String
    val beautyVoiceFilter: String
    val beautyFilterTitle: String
    val skinSmoothFormat: (Int) -> String
    val slimFaceFormat: (Int) -> String
    val bigEyesFormat: (Int) -> String
    val voiceFilterTitle: String
    val filterLockedSubscribeMsg: String
    val sendGift: String
    val sentGiftFormat: (String) -> String
    val notEnoughCoinsMsg: String
    val aiPracticeBadge: String
    val trialTimerFormat: (String) -> String
    val vipTimerFormat: (String) -> String
    val freeCallsExhaustedMsg: String
    val friendRequestAcceptedAiFormat: (String) -> String
    val friendRequestSentMsg: String
    val nowFriendsFormat: (String) -> String
    val waitingFriendAcceptFormat: (String) -> String
    val addedFriendFormat: (String) -> String
    val streakBonusFormat: (Long) -> String
    val actionFailedMsg: String
    val checkUpdatesLabel: String
    val checkingUpdatesMsg: String
    val alreadyLatestVersionMsg: String
    val updateAvailableTitle: String
    val updateFullscreenHeadlineFormat: (String) -> String
    val defaultUpdateMessage: String
    val forceUpdateRequiredMsg: String
    val updateAvailableBodyFormat: (String, String) -> String
    val updateNowLabel: String
    val updateLaterLabel: String
    val downloadingUpdateMsg: String
    val allowInstallUnknownAppsMsg: String
    val updateDownloadFailedMsg: String
    val updateSignatureConflictMsg: String
    val openDownloadInBrowserLabel: String
    val appLang: AppLang

    fun languageDisplayName(code: String): String = when (code) {
        "Everyone", "Sobai" -> if (appLang == AppLang.BN) "সবাই" else "Everyone"
        "Bangla" -> if (appLang == AppLang.BN) "বাংলা" else "Bangla"
        "English" -> if (appLang == AppLang.BN) "ইংরেজি" else "English"
        "Hindi" -> if (appLang == AppLang.BN) "হিন্দি" else "Hindi"
        "Urdu" -> if (appLang == AppLang.BN) "উর্দু" else "Urdu"
        "Arabic" -> if (appLang == AppLang.BN) "আরবি" else "Arabic"
        "Tamil" -> if (appLang == AppLang.BN) "তামিল" else "Tamil"
        "Telugu" -> if (appLang == AppLang.BN) "তেলুগু" else "Telugu"
        "Portuguese (Brazil)" -> if (appLang == AppLang.BN) "পর্তুগিজ (ব্রাজিল)" else "Portuguese (Brazil)"
        "Thai (Thailand)" -> if (appLang == AppLang.BN) "থাই (থাইল্যান্ড)" else "Thai (Thailand)"
        "Nepali (Nepal)" -> if (appLang == AppLang.BN) "নেপালি (নেপাল)" else "Nepali (Nepal)"
        "Filipino / Tagalog (Philippines)" -> if (appLang == AppLang.BN) "ফিলিপিনো / তাগালগ" else "Filipino / Tagalog"
        else -> code
    }

    fun genderDisplayName(code: String): String = when (code) {
        "MALE" -> male
        "FEMALE" -> female
        else -> all
    }

    fun reportReasonDisplay(code: String): String = when (code) {
        "Bad words" -> if (appLang == AppLang.BN) "খারাপ ভাষা" else "Bad words"
        "Bad photo" -> if (appLang == AppLang.BN) "খারাপ ছবি" else "Bad photo"
        "Fake ID" -> if (appLang == AppLang.BN) "ভুয়া আইডি" else "Fake ID"
        else -> code
    }

    fun voiceFilterDisplay(filter: VoiceFilterType): String = when (filter) {
        VoiceFilterType.OFF -> if (appLang == AppLang.BN) "আসল কণ্ঠ (বন্ধ)" else "Original (OFF)"
        VoiceFilterType.BOY_TO_GIRL -> if (appLang == AppLang.BN) "ছেলে থেকে মেয়ে" else "Boy to Girl"
        VoiceFilterType.GIRL_TO_BOY -> if (appLang == AppLang.BN) "মেয়ে থেকে ছেলে" else "Girl to Boy"
        VoiceFilterType.SWEET -> if (appLang == AppLang.BN) "মিষ্টি কণ্ঠ" else "Sweet"
        VoiceFilterType.HEAVY -> if (appLang == AppLang.BN) "ভারী কণ্ঠ" else "Heavy"
        VoiceFilterType.CARTOON -> if (appLang == AppLang.BN) "কার্টুন" else "Cartoon"
    }

    fun trxFormatHint(method: PaymentMethod): String = when (method) {
        PaymentMethod.BKASH,
        PaymentMethod.NAGAD,
        PaymentMethod.UPAY,
        PaymentMethod.MCASH,
        PaymentMethod.TAP -> if (appLang == AppLang.BN) "১০ অক্ষরের ইংরেজি অক্ষর ও সংখ্যা (যেমন: 9AB12CD34E)" else "10-character letters & numbers (e.g. 9AB12CD34E)"
        PaymentMethod.ROCKET -> if (appLang == AppLang.BN) "শুধুমাত্র সংখ্যা (৬-২০টি)" else "Numbers only (6-20 digits)"
        PaymentMethod.BANK,
        PaymentMethod.VISA,
        PaymentMethod.MASTERCARD -> if (appLang == AppLang.BN) "সঠিক ট্রানজেকশন / রেফারেন্স আইডি লিখুন" else "Enter valid TrxID / Reference ID"
    }

    fun paymentMethodDisplay(method: PaymentMethod): String = when (method) {
        PaymentMethod.BKASH -> if (appLang == AppLang.BN) "বিকাশ" else "bKash"
        PaymentMethod.NAGAD -> if (appLang == AppLang.BN) "নগদ" else "Nagad"
        PaymentMethod.ROCKET -> if (appLang == AppLang.BN) "রকেট" else "Rocket"
        PaymentMethod.BANK -> if (appLang == AppLang.BN) "ব্যাংক অ্যাকাউন্ট" else "Bank Account"
        PaymentMethod.MCASH -> if (appLang == AppLang.BN) "এমক্যাশ" else "mCash"
        PaymentMethod.UPAY -> if (appLang == AppLang.BN) "উপায়" else "Upay"
        PaymentMethod.TAP -> if (appLang == AppLang.BN) "ট্যাপ" else "Tap"
        PaymentMethod.VISA -> if (appLang == AppLang.BN) "ভিসা কার্ড" else "Visa Card"
        PaymentMethod.MASTERCARD -> if (appLang == AppLang.BN) "মাস্টারকার্ড" else "Master Card"
    }

    fun withdrawMethodDisplay(method: WithdrawMethod): String = when (method) {
        WithdrawMethod.BKASH -> if (appLang == AppLang.BN) "বিকাশ (দেশি)" else "bKash (Domestic)"
        WithdrawMethod.NAGAD -> if (appLang == AppLang.BN) "নগদ (দেশি)" else "Nagad (Domestic)"
        WithdrawMethod.ROCKET -> if (appLang == AppLang.BN) "রকেট (দেশি)" else "Rocket (Domestic)"
        WithdrawMethod.BANK -> if (appLang == AppLang.BN) "ব্যাংক ট্রান্সফার (দেশি)" else "Bank Transfer (Domestic)"
        WithdrawMethod.MCASH -> if (appLang == AppLang.BN) "এমক্যাশ (দেশি)" else "mCash (Domestic)"
        WithdrawMethod.UPAY -> if (appLang == AppLang.BN) "উপায় (দেশি)" else "Upay (Domestic)"
        WithdrawMethod.TAP -> if (appLang == AppLang.BN) "ট্যাপ (দেশি)" else "Tap (Domestic)"
        WithdrawMethod.PAYONEER -> if (appLang == AppLang.BN) "পেওনিয়ার (বিদেশি)" else "Payoneer (Foreign)"
    }

    fun withdrawMethodShort(code: String): String {
        val m = WithdrawMethod.entries.firstOrNull { it.code == code }
        return if (m != null) paymentMethodShort(code) else code
    }

    fun paymentMethodShort(code: String): String = when (code) {
        "BKASH" -> if (appLang == AppLang.BN) "বিকাশ" else "bKash"
        "NAGAD" -> if (appLang == AppLang.BN) "নগদ" else "Nagad"
        "ROCKET" -> if (appLang == AppLang.BN) "রকেট" else "Rocket"
        "BANK" -> if (appLang == AppLang.BN) "ব্যাংক" else "Bank"
        "MCASH" -> if (appLang == AppLang.BN) "এমক্যাশ" else "mCash"
        "UPAY" -> if (appLang == AppLang.BN) "উপায়" else "Upay"
        "TAP" -> if (appLang == AppLang.BN) "ট্যাপ" else "Tap"
        "PAYONEER" -> if (appLang == AppLang.BN) "পেওনিয়ার" else "Payoneer"
        "VISA" -> if (appLang == AppLang.BN) "ভিসা কার্ড" else "Visa Card"
        "MASTERCARD" -> if (appLang == AppLang.BN) "মাস্টারকার্ড" else "Mastercard"
        else -> code
    }

    fun withdrawStatusDisplay(status: String): String = when (status) {
        "PENDING" -> if (appLang == AppLang.BN) "পেন্ডিং" else "Pending"
        "APPROVED" -> if (appLang == AppLang.BN) "অনুমোদিত" else "Approved"
        "MONEY_SENT" -> if (appLang == AppLang.BN) "টাকা পাঠানো হয়েছে" else "Money Sent"
        "REJECTED" -> if (appLang == AppLang.BN) "বাতিল" else "Rejected"
        else -> status
    }

    fun paymentReqStatusDisplay(status: String): String = when (status) {
        "PENDING" -> paymentPendingBadge
        "APPROVED" -> if (appLang == AppLang.BN) "অনুমোদিত" else "Approved"
        "REJECTED" -> paymentRejectedBadge
        else -> status
    }

    fun aboutMeErrorText(err: AboutMeValidationError): String = when (err) {
        AboutMeValidationError.TOO_LONG ->
            if (appLang == AppLang.BN) "পরিচিতি সর্বোচ্চ ২০০ অক্ষরের মধ্যে হতে হবে"
            else "About Me must be 200 characters or fewer"
        AboutMeValidationError.BAD_WORDS ->
            if (appLang == AppLang.BN) "পরিচিতিতে কোনো অশালীন বা খারাপ শব্দ লেখা যাবে না"
            else "About Me cannot contain bad or offensive words"
        AboutMeValidationError.PHONE_NUMBER ->
            if (appLang == AppLang.BN) "পরিচিতিতে কোনো ফোন নম্বর দেওয়া যাবে না"
            else "About Me cannot contain phone numbers"
        AboutMeValidationError.SOCIAL_LINK ->
            if (appLang == AppLang.BN) "পরিচিতিতে সোশ্যাল মিডিয়া লিংক বা আইডি দেওয়া যাবে না"
            else "About Me cannot contain social media links or handles"
    }

    fun localizeNotificationTitle(notif: UserNotification): String = when (notif.type) {
        "VERIFICATION_APPROVED" -> if (appLang == AppLang.BN) "ভেরিফিকেশন অনুমোদিত" else "Verification Approved"
        "VERIFICATION_REJECTED" -> if (appLang == AppLang.BN) "ভেরিফিকেশন বাতিল" else "Verification Rejected"
        "PAYMENT_APPROVED" -> if (appLang == AppLang.BN) "পেমেন্ট অনুমোদিত" else "Payment Approved"
        "PAYMENT_REJECTED" -> if (appLang == AppLang.BN) "পেমেন্ট বাতিল" else "Payment Rejected"
        "WITHDRAW_SENT" -> if (appLang == AppLang.BN) "টাকা পাঠানো হয়েছে" else "Withdraw Sent"
        "WITHDRAW_REJECTED" -> if (appLang == AppLang.BN) "উইথড্র বাতিল" else "Withdraw Rejected"
        else -> notif.title
    }

    fun localizeNotificationMessage(notif: UserNotification): String = when (notif.type) {
        "VERIFICATION_APPROVED" ->
            if (appLang == AppLang.BN) "আপনার ভেরিফিকেশন অনুমোদিত হয়েছে"
            else "Your verification is approved"
        "VERIFICATION_REJECTED" ->
            if (appLang == AppLang.BN) "আপনার ভেরিফিকেশন বাতিল হয়েছে। কারণ: ${notif.reason.ifBlank { "তথ্য সঠিক নয়" }}"
            else "Your verification was rejected. Reason: ${notif.reason.ifBlank { "Details did not match" }}"
        "PAYMENT_APPROVED" ->
            if (appLang == AppLang.BN) "আপনার পেমেন্ট অনুমোদিত হয়েছে এবং প্যাকেজ অ্যাকাউন্টে যোগ হয়েছে।"
            else "Your payment was approved and your package has been added."
        "PAYMENT_REJECTED" ->
            if (appLang == AppLang.BN) "আপনার পেমেন্ট অনুরোধ বাতিল হয়েছে। কারণ: ${notif.reason.ifBlank { "সঠিক তথ্য দিন" }}"
            else "Your payment request was rejected. Reason: ${notif.reason.ifBlank { "Invalid payment details" }}"
        "WITHDRAW_SENT" ->
            if (appLang == AppLang.BN) "আপনার উইথড্র টাকা সফলভাবে পাঠানো হয়েছে।"
            else "Your withdrawal payment has been sent."
        "WITHDRAW_REJECTED" ->
            if (appLang == AppLang.BN) "আপনার উইথড্র বাতিল হয়েছে এবং টাকা ব্যালেন্সে ফেরত দেওয়া হয়েছে।"
            else "Your withdrawal was rejected and funds were returned to your balance."
        else -> notif.message
    }
}

fun stringsFor(lang: AppLang): UiStrings = when (lang) {
    AppLang.EN -> EnglishUiStrings
    AppLang.BN -> BanglaUiStrings
}
