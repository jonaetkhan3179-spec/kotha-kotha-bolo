package com.example

import com.example.core.AboutMeValidationError
import com.example.core.ApkShareAndUpdateHelper
import com.example.core.AppLang
import com.example.core.ContentValidator
import com.example.core.FirestoreAppUpdateInfo
import com.example.core.UpdateVersionComparator
import com.example.core.stringsFor
import com.example.model.AppConfig
import com.example.model.KothaConstants
import com.example.model.PaymentMethod
import com.example.model.UserPrivate
import com.example.model.WithdrawMethod
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun appBranding_andConstants_matchBaatKiyaSpec() {
        assertEquals("BaatKiya - Video Chat", KothaConstants.APP_NAME)
        assertEquals("jonaetkhan3179@gmail.com", KothaConstants.ADMIN_EMAIL)
        assertEquals(11, KothaConstants.ELEVEN_LANGUAGES.size)
        assertEquals(
            "https://jonaetkhan3179-spec.github.io/kotha-kotha-bolo/admin-website/",
            BuildConfig.ADMIN_PANEL_URL
        )
        assertEquals(
            "https://jonaetkhan3179-spec.github.io/kotha-kotha-bolo/admin-website/",
            AppConfig().adminPanelUrl
        )
    }

    @Test
    fun languageStrings_enAndBn_areCompleteAndDistinct() {
        val en = stringsFor(AppLang.EN)
        val bn = stringsFor(AppLang.BN)

        assertEquals("BaatKiya - Video Chat", en.appTitle)
        assertEquals(en.pleaseFillAllFields, "Please fill all fields")
        assertNotEquals(en.verifyTitle, bn.verifyTitle)
        assertNotEquals(en.settingsTitle, bn.settingsTitle)
        assertNotEquals(en.chatListTitle, bn.chatListTitle)
        assertNotEquals(en.blockList, bn.blockList)
        assertNotEquals(en.withdrawAction, bn.withdrawAction)
        assertNotEquals(en.adminPanelButton, bn.adminPanelButton)

        // Ensure all 8 withdraw methods & all 8 payment methods localize in EN and BN
        for (wm in WithdrawMethod.entries) {
            assertTrue(en.withdrawMethodDisplay(wm).isNotBlank())
            assertTrue(bn.withdrawMethodDisplay(wm).isNotBlank())
            assertNotEquals(en.withdrawMethodDisplay(wm), bn.withdrawMethodDisplay(wm))
        }
        for (pm in PaymentMethod.entries) {
            assertTrue(en.paymentMethodDisplay(pm).isNotBlank())
            assertTrue(bn.paymentMethodDisplay(pm).isNotBlank())
            assertTrue(en.paymentMethodShort(pm.code).isNotBlank())
            assertTrue(bn.paymentMethodShort(pm.code).isNotBlank())
        }
        assertTrue(en.cardTransferInstructionBody.contains("Visa Direct"))
        assertTrue(bn.cardTransferInstructionBody.isNotBlank())
        assertNotEquals(en.cardTransferInstructionBody, bn.cardTransferInstructionBody)
    }

    @Test
    fun appConfig_defaultsHaveNoHardcodedPaymentNumbers_andFeesMatch8Methods() {
        val cfg = AppConfig()
        assertEquals("", cfg.bkashMerchant)
        assertEquals("", cfg.bkashPersonal)
        assertEquals("", cfg.nagadMerchant)
        assertEquals("", cfg.nagadPersonal)
        assertEquals("", cfg.rocketMerchant)
        assertEquals("", cfg.rocketPersonal)
        assertEquals("", cfg.bankAccount)
        assertEquals("", cfg.mcashNumber)
        assertEquals("", cfg.upayNumber)
        assertEquals("", cfg.tapNumber)
        assertEquals("", cfg.payoneerEmail)
        assertEquals("", cfg.visaCardNumber)
        assertEquals("", cfg.mastercardNumber)
        assertEquals("", cfg.cardHolderName)
        assertEquals("", cfg.cardBankName)
        assertEquals("", cfg.cardSwiftCode)

        assertEquals(8, WithdrawMethod.entries.size)
        assertEquals(9, PaymentMethod.entries.size)
        assertEquals(4.0, cfg.feePercentFor(WithdrawMethod.BKASH), 0.01)
        assertEquals(7.0, cfg.feePercentFor(WithdrawMethod.PAYONEER), 0.01)

        assertEquals("PERSONAL", PaymentMethod.BKASH.channelCode())
        assertEquals("PERSONAL", PaymentMethod.NAGAD.channelCode())
        assertEquals("PERSONAL", PaymentMethod.ROCKET.channelCode())
        assertEquals("PERSONAL", PaymentMethod.UPAY.channelCode())
        assertEquals("PERSONAL", PaymentMethod.MCASH.channelCode())
        assertEquals("PERSONAL", PaymentMethod.TAP.channelCode())
        assertTrue(PaymentMethod.BANK.isBankTransfer)
        assertTrue(PaymentMethod.VISA.isCardTransfer)
        assertTrue(PaymentMethod.MASTERCARD.isCardTransfer)
        assertEquals("BANK", PaymentMethod.BANK.channelCode())
        assertEquals("CARD", PaymentMethod.VISA.channelCode())
        assertEquals("CARD", PaymentMethod.MASTERCARD.channelCode())
    }

    @Test
    fun userPrivate_andContentValidator_enforceRules() {
        val user = UserPrivate(verified = true, topTalker = true)
        assertTrue(user.effectiveVerified())
        assertTrue(UserPrivate(isVerified = true).effectiveVerified())
        assertTrue(UserPrivate(verificationStatus = "verified").effectiveVerified())
        assertTrue(UserPrivate(verificationStatus = "APPROVED").effectiveVerified())
        assertTrue(UserPrivate(verificationStatus = "PENDING").isVerificationPending())
        assertFalse(UserPrivate(verified = true, verificationStatus = "PENDING").isVerificationPending())
        assertTrue(UserPrivate(verificationStatus = "rejected").isVerificationRejected())
        assertTrue(user.isTopTalkerDiscountEligible())
        assertFalse(UserPrivate(verified = false, topTalker = true).isTopTalkerDiscountEligible())

        assertNull(ContentValidator.validateAboutMeError("Happy to learn Bangla and English!"))
        assertEquals(AboutMeValidationError.PHONE_NUMBER, ContentValidator.validateAboutMeError("Call me 01712345678"))
        assertEquals(AboutMeValidationError.SOCIAL_LINK, ContentValidator.validateAboutMeError("Follow https://t.me/test"))
        assertEquals(AboutMeValidationError.BAD_WORDS, ContentValidator.validateAboutMeError("you scam"))

        // TrxID validation per method
        assertEquals("AB12CD34EF", ContentValidator.validateTrxId(PaymentMethod.BKASH, " ab12cd34ef "))
        assertNull(ContentValidator.validateTrxId(PaymentMethod.BKASH, "SHORT1"))
        assertNull(ContentValidator.validateTrxId(PaymentMethod.NAGAD, "123456789!"))
        assertEquals("1234567890", ContentValidator.validateTrxId(PaymentMethod.ROCKET, "1234567890"))
        assertNull(ContentValidator.validateTrxId(PaymentMethod.ROCKET, "ABC1234567"))
        assertEquals("WISE-REF-998811", ContentValidator.validateTrxId(PaymentMethod.VISA, "wise-ref-998811"))
        assertEquals("BANK-998877", ContentValidator.validateTrxId(PaymentMethod.BANK, "bank-998877"))
        assertEquals("BKASH_AB12CD34EF", ContentValidator.normalizeTrxKey(PaymentMethod.BKASH, "ab12cd34ef"))
        assertTrue(ContentValidator.isValidSenderNumber("01711223344"))
        assertFalse(ContentValidator.isValidSenderNumber("1234"))
    }

    @Test
    fun paymentWarnings_maintenanceAndPrivacyStrings_matchRequirements() {
        val en = stringsFor(AppLang.EN)
        val bn = stringsFor(AppLang.BN)

        assertEquals("Sothik TrxID din", en.invalidTrxIdError)
        assertEquals("Sothik TrxID din", bn.invalidTrxIdError)
        assertEquals("Ei TrxID age bebohar kora hoyeche", en.duplicateTrxIdError)
        assertEquals("Ei TrxID age bebohar kora hoyeche", bn.duplicateTrxIdError)
        assertEquals("Vua TrxID dewar karone apni 1 diner jonno block", en.fakeTrxBlockedError)
        assertEquals("Vua TrxID dewar karone apni 1 diner jonno block", bn.fakeTrxBlockedError)
        assertEquals("Server kaj cholche, 1 ghonta por aso", en.defaultMaintenanceMessage)
        assertEquals("Server kaj cholche, 1 ghonta por aso", bn.defaultMaintenanceMessage)
        assertTrue(en.privacyBody.contains("Vua TrxID dile 1 diner jonno block hoben"))
        assertTrue(bn.privacyBody.contains("Vua TrxID dile 1 diner jonno block hoben"))
    }

    @Test
    fun apkShareAndGitHubReleaseUpdater_matchRequirements() {
        assertEquals("jonaetkhan3179-spec/kotha-kotha-bolo", BuildConfig.GITHUB_REPO)
        assertEquals(
            "BaatKiya App Download Kore Chatting Shuru Koro!",
            ApkShareAndUpdateHelper.SHARE_TEXT
        )

        val en = stringsFor(AppLang.EN)
        val bn = stringsFor(AppLang.BN)
        assertEquals("New Update Available", en.updateAvailableTitle)
        assertEquals("You are on latest version", en.alreadyLatestVersionMsg)
        assertEquals("আপডেট চেক করুন", bn.checkUpdatesLabel)
        assertEquals("নতুন আপডেট এসেছে v1.0.1012", bn.updateFullscreenHeadlineFormat("1.0.1012"))
        assertEquals("New Update Available v1.0.1012", en.updateFullscreenHeadlineFormat("v1.0.1012"))
        assertEquals("Update Now", en.updateNowLabel)
        assertEquals("Later", en.updateLaterLabel)
        assertEquals("Update Now", bn.updateNowLabel)
        assertEquals("Later", bn.updateLaterLabel)
        assertTrue(en.openDownloadInBrowserLabel.isNotBlank())
        assertTrue(bn.openDownloadInBrowserLabel.isNotBlank())
        assertNotEquals(en.updateAvailableTitle, bn.updateAvailableTitle)

        val defaultCfg = AppConfig()
        assertEquals(0L, defaultCfg.latestVersionCode)
        assertEquals("", defaultCfg.latestVersionName)
        assertEquals("", defaultCfg.apkDownloadUrl)
        assertEquals("", defaultCfg.apkUrl)
        assertFalse(defaultCfg.forceUpdate)
        assertEquals("", defaultCfg.updateMessage)
        assertEquals("", defaultCfg.updateNotes)

        assertTrue(UpdateVersionComparator.isRemoteNewer("v1.0-15", "BaatKiya v1.0.15", 1, "1.0"))
        assertFalse(UpdateVersionComparator.isRemoteNewer("v1.0-15", "BaatKiya v1.0.15", 15, "1.0.15"))
        assertTrue(UpdateVersionComparator.isRemoteNewer("v1.0-16", "BaatKiya v1.0.16", 15, "1.0.15"))
        assertTrue(UpdateVersionComparator.isRemoteNewer("v2.0.0", "BaatKiya v2.0.0", 15, "1.0.15"))
        assertTrue(UpdateVersionComparator.isRemoteNewer("v1.0.1012", "BaatKiya v1.0.1012", 1011, "1.0.1011", remoteVersionCode = 1012))
        assertFalse(UpdateVersionComparator.isRemoteNewer("v1.0-4", "BaatKiya v1.0.4", 1001, "1.0.1001"))
        assertFalse(UpdateVersionComparator.isRemoteNewer("v1.0.1012", "BaatKiya v1.0.1012", 1012, "1.0.1012", remoteVersionCode = 1012))
        assertFalse(UpdateVersionComparator.isRemoteNewer("v1.0.1011", "BaatKiya v1.0.1011", 1012, "1.0.1012", remoteVersionCode = 1011))

        assertTrue(ApkShareAndUpdateHelper.isPlayStoreOrExternalPageUrl("https://play.google.com/store/apps/details?id=com.aistudio.kothabolo.vkmrqp"))
        assertFalse(ApkShareAndUpdateHelper.isPlayStoreOrExternalPageUrl("https://github.com/jonaetkhan3179-spec/kotha-kotha-bolo/releases/download/v1.0.1012/BaatKiya-Video-Chat.apk"))
    }

    @Test
    fun checkForAppUpdate_triggersOn1011To1012_andSkipsOnSameVersion() = runBlocking {
        val remote1012 = FirestoreAppUpdateInfo(
            latestVersionCode = 1012,
            latestVersionName = "1.0.1012",
            apkUrl = "https://github.com/jonaetkhan3179-spec/kotha-kotha-bolo/releases/download/v1.0.1012/BaatKiya-Video-Chat.apk",
            forceUpdate = false,
            updateMessage = "New update available"
        )

        // Installed 1011 -> Firestore 1012 MUST trigger popup
        val updateFor1011 = ApkShareAndUpdateHelper.checkForAppUpdate(
            firestoreInfo = remote1012,
            localVersionCode = 1011,
            localVersionName = "1.0.1011",
            checkGitHubFallback = false
        )
        assertNotNull(updateFor1011)
        assertEquals("v1.0.1012", updateFor1011!!.tagName)
        assertEquals(1012, updateFor1011.versionCode)
        assertEquals("New update available", updateFor1011.releaseNotes)
        assertFalse(updateFor1011.forceUpdate)

        // Force update flag propagation
        val forcedUpdate = ApkShareAndUpdateHelper.checkForAppUpdate(
            firestoreInfo = remote1012.copy(forceUpdate = true),
            localVersionCode = 1011,
            localVersionName = "1.0.1011",
            checkGitHubFallback = false
        )
        assertNotNull(forcedUpdate)
        assertTrue(forcedUpdate!!.forceUpdate)

        // Installed 1012 -> Same Firestore 1012 MUST NOT trigger popup
        val updateFor1012 = ApkShareAndUpdateHelper.checkForAppUpdate(
            firestoreInfo = remote1012,
            localVersionCode = 1012,
            localVersionName = "1.0.1012",
            checkGitHubFallback = false
        )
        assertNull(updateFor1012)

        // Signature conflict message & certificate digest determinism
        val en = stringsFor(AppLang.EN)
        val bn = stringsFor(AppLang.BN)
        assertTrue(en.updateSignatureConflictMsg.contains("in-place"))
        assertTrue(bn.updateSignatureConflictMsg.contains("Uninstall"))
        val certHash = ApkShareAndUpdateHelper.sha256HexFromCertBytes("baatkiya-cert".toByteArray())
        assertEquals(64, certHash.length)
        assertEquals(certHash, ApkShareAndUpdateHelper.sha256HexFromCertBytes("baatkiya-cert".toByteArray()))
    }
}
