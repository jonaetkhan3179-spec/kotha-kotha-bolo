package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.core.ApkShareAndUpdateHelper
import com.example.core.AppLang
import com.example.core.FirestoreAppUpdateInfo
import com.example.core.stringsFor
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.theme.KothaTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpdatePopupRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun release1012_showsFullscreenPopupOnApp1011_withBanglaHeadlineAndLaterButton() {
        val fsInfo = FirestoreAppUpdateInfo(
            latestVersionCode = 1012,
            latestVersionName = "1.0.1012",
            apkUrl = "https://github.com/jonaetkhan3179-spec/kotha-kotha-bolo/releases/download/v1.0.1012/BaatKiya-Video-Chat.apk",
            forceUpdate = false,
            updateMessage = "New update available"
        )
        val release = runBlocking {
            ApkShareAndUpdateHelper.checkForAppUpdate(
                firestoreInfo = fsInfo,
                localVersionCode = 1011,
                localVersionName = "1.0.1011",
                checkGitHubFallback = false
            )
        }
        assertNotNull(release)

        var dismissed = false
        var visible by mutableStateOf(true)
        composeRule.setContent {
            KothaTheme(darkTheme = false) {
                if (visible) {
                    UpdateAvailableDialog(
                        release = release!!,
                        strings = stringsFor(AppLang.BN),
                        onDismiss = {
                            dismissed = true
                            visible = false
                        }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("fullscreen_update_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("নতুন আপডেট এসেছে v1.0.1012").assertIsDisplayed()
        composeRule.onNodeWithTag("update_now_button").assertIsDisplayed()
        composeRule.onNodeWithTag("update_later_button").assertIsDisplayed()

        composeRule.onNodeWithTag("update_later_button").performClick()
        composeRule.waitForIdle()
        assertTrue(dismissed)
        composeRule.onNodeWithTag("fullscreen_update_dialog").assertDoesNotExist()
    }

    @Test
    fun forceUpdateTrue_hidesLaterButton_andBlocksDismissal() {
        val fsInfo = FirestoreAppUpdateInfo(
            latestVersionCode = 1012,
            latestVersionName = "1.0.1012",
            apkUrl = "https://github.com/jonaetkhan3179-spec/kotha-kotha-bolo/releases/download/v1.0.1012/BaatKiya-Video-Chat.apk",
            forceUpdate = true,
            updateMessage = "New update available"
        )
        val release = runBlocking {
            ApkShareAndUpdateHelper.checkForAppUpdate(
                firestoreInfo = fsInfo,
                localVersionCode = 1011,
                localVersionName = "1.0.1011",
                checkGitHubFallback = false
            )
        }
        assertNotNull(release)

        var dismissed = false
        composeRule.setContent {
            KothaTheme(darkTheme = false) {
                UpdateAvailableDialog(
                    release = release!!,
                    strings = stringsFor(AppLang.EN),
                    onDismiss = { dismissed = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("fullscreen_update_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("New Update Available v1.0.1012").assertIsDisplayed()
        composeRule.onNodeWithTag("update_now_button").assertIsDisplayed()
        composeRule.onNodeWithTag("update_later_button").assertDoesNotExist()
        assertFalse(dismissed)
    }
}
