package com.example

import com.example.core.AboutMeValidationError
import com.example.core.ApkShareAndUpdateHelper
import com.example.core.AppLang
import com.example.core.ContentValidator
import com.example.core.UpdateVersionComparator
import com.example.core.stringsFor
import com.example.model.AppConfig
import com.example.model.KothaConstants
import com.example.model.PaymentMethod
import com.example.model.UserPrivate
import com.example.model.WithdrawMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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

        assertTrue(PaymentMethod.BKASH.supportsMerchant)
        assertTrue(PaymentMethod.NAGAD.supportsMerchant)
        assertTrue(PaymentMethod.ROCKET.supportsMerchant)
        assertFalse(PaymentMethod.BANK.supportsMerchant)
        assertTrue(PaymentMethod.VISA.isCardTransfer)
        assertTrue(PaymentMethod.MASTERCARD.isCardTransfer)
        assertFalse(PaymentMethod.VISA.supportsMerchant)
        assertFalse(PaymentMethod.MASTERCARD.supportsMerchant)
    }

    @Test
    fun userPrivate_andContentValidator_enforceRules() {
        val user = UserPrivate(verified = true, topTalker = true)
        assertTrue(user.isTopTalkerDiscountEligible())
        assertFalse(UserPrivate(verified = false, topTalker = true).isTopTalkerDiscountEligible())

        assertNull(ContentValidator.validateAboutMeError("Happy to learn Bangla and English!"))
        assertEquals(AboutMeValidationError.PHONE_NUMBER, ContentValidator.validateAboutMeError("Call me 01712345678"))
        assertEquals(AboutMeValidationError.SOCIAL_LINK, ContentValidator.validateAboutMeError("Follow https://t.me/test"))
        assertEquals(AboutMeValidationError.BAD_WORDS, ContentValidator.validateAboutMeError("you scam"))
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
        assertEquals("Update Now", en.updateNowLabel)
        assertEquals("Later", en.updateLaterLabel)
        assertNotEquals(en.updateAvailableTitle, bn.updateAvailableTitle)
        assertNotEquals(en.updateNowLabel, bn.updateNowLabel)

        assertTrue(UpdateVersionComparator.isRemoteNewer("v1.0-15", "BaatKiya v1.0.15", 1, "1.0"))
        assertFalse(UpdateVersionComparator.isRemoteNewer("v1.0-15", "BaatKiya v1.0.15", 15, "1.0.15"))
        assertTrue(UpdateVersionComparator.isRemoteNewer("v1.0-16", "BaatKiya v1.0.16", 15, "1.0.15"))
        assertTrue(UpdateVersionComparator.isRemoteNewer("v2.0.0", "BaatKiya v2.0.0", 15, "1.0.15"))
    }
}
