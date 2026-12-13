package com.example

import com.example.core.AboutMeValidationError
import com.example.core.AppLang
import com.example.core.ContentValidator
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
            assertTrue(en.paymentMethodShort(pm.code).isNotBlank())
            assertTrue(bn.paymentMethodShort(pm.code).isNotBlank())
        }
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

        assertEquals(8, WithdrawMethod.entries.size)
        assertEquals(8, PaymentMethod.entries.size)
        assertEquals(4.0, cfg.feePercentFor(WithdrawMethod.BKASH), 0.01)
        assertEquals(7.0, cfg.feePercentFor(WithdrawMethod.PAYONEER), 0.01)

        assertTrue(PaymentMethod.BKASH.supportsMerchant)
        assertTrue(PaymentMethod.NAGAD.supportsMerchant)
        assertTrue(PaymentMethod.ROCKET.supportsMerchant)
        assertFalse(PaymentMethod.BANK.supportsMerchant)
        assertTrue(PaymentMethod.GOOGLE_PLAY.isGooglePlay)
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
}
