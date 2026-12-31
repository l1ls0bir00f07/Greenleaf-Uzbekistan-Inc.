package com.example

import android.Manifest
import android.app.Application
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.ThemeMode
import com.example.location.formatAddressForDisplay
import com.example.location.formatStructuredAddress
import com.example.location.stripPlusCodesAndCountry
import com.example.ui.i18n.AppStrings
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HelpCenterScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.theme.TavenTheme
import com.example.util.isValidNamePart
import com.example.util.sanitizeNameInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class ProfileAndAddressPolishTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `name sanitizer strips digits and symbols and applies Title Case`() {
        assertEquals("Алишер", sanitizeNameInput("аЛиШеР123!@#"))
        assertEquals("Анна-Мария", sanitizeNameInput("анна-мария9"))
        assertEquals("O'ktam", sanitizeNameInput("o'ktam42"))
        assertEquals("", sanitizeNameInput("12345$$$"))
        assertEquals("Дильшод", sanitizeNameInput("  дильшод  "))

        assertTrue(isValidNamePart("Алишер"))
        assertTrue(isValidNamePart("Анна-Мария"))
        assertTrue(isValidNamePart("O'ktam"))
        assertFalse(isValidNamePart("А"))
        assertFalse(isValidNamePart("Ali123"))
        assertFalse(isValidNamePart("Ali!"))
        assertFalse(isValidNamePart("-Ali"))
    }

    @Test
    fun `address formatting removes Plus Codes duplicates region and country`() {
        val raw = "Нукус, FJG2+WH6, Нукус, Республика Каракалпакстан, Узбекистан"
        assertEquals("Нукус", stripPlusCodesAndCountry(raw, "Нукус"))

        val structured = formatStructuredAddress(
            city = "Ташкент",
            district = "Чиланзарский район",
            street = "ул. Бунёдкор",
            house = "д. 15"
        )
        assertEquals("Ташкент, Чиланзарский район, ул. Бунёдкор, д. 15", structured)

        assertEquals(
            "Нукус, ул. Бердаха, д. 12",
            formatAddressForDisplay("Нукус", "Нукус, FJG2+WH6, ул. Бердаха, д. 12, Республика Каракалпакстан, Узбекистан")
        )
    }

    @Test
    fun `AuthScreen omits TG required badge`() {
        composeRule.setContent {
            TavenTheme(themeMode = ThemeMode.LIGHT) {
                AuthScreen(
                    language = AppLanguage.RU,
                    onLanguageChange = {},
                    onAuthSuccess = {}
                )
            }
        }

        composeRule.onAllNodesWithText("+998 • TG обязателен").assertCountEquals(0)
        composeRule.onAllNodesWithText("TG обязателен").assertCountEquals(0)
    }

    @Test
    fun `SupportScreen displays corrected phone number and operator chat button`() {
        val strings = AppStrings.forLanguage(AppLanguage.RU)
        composeRule.setContent {
            TavenTheme(themeMode = ThemeMode.LIGHT) {
                SupportScreen(
                    strings = strings,
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("support_phone_text")
            .assertIsDisplayed()
        composeRule.onNodeWithText("+998 91 337 42 11")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("support_chat_operator_button")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `ProfileScreen hides push button when granted removes standalone delete and shows version`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val strings = AppStrings.forLanguage(AppLanguage.RU)

        composeRule.setContent {
            TavenTheme(themeMode = ThemeMode.LIGHT) {
                ProfileScreen(
                    lang = AppLanguage.RU,
                    strings = strings,
                    userProfile = null,
                    userEmail = "test@taven.uz",
                    userName = "Ali Karimov",
                    ordersCount = 2,
                    favoritesCount = 1,
                    unreadNotifications = 0,
                    isAdmin = false,
                    onLanguageChange = {},
                    onSaveProfile = { _, _, _, _, _, cb -> cb(true) },
                    onOpenOrders = {},
                    onOpenFavorites = {},
                    onOpenNotifications = {},
                    onOpenAdminPanel = {},
                    onSignOut = {},
                    onOpenProfileSettings = {},
                    onOpenHelpCenter = {}
                )
            }
        }

        composeRule.onAllNodesWithTag("profile_enable_notifications_button").assertCountEquals(0)
        composeRule.onAllNodesWithTag("profile_delete_account_row").assertCountEquals(0)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("profile_settings_row"))
        composeRule.onNodeWithTag("profile_settings_row").assertIsDisplayed()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("profile_help_row"))
        composeRule.onNodeWithTag("profile_help_row").assertIsDisplayed()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("profile_app_version"))
        composeRule.onNodeWithTag("profile_app_version").assertIsDisplayed()
    }

    @Test
    fun `ProfileSettingsScreen confirms logout and 180 day deletion with Yes and No`() {
        val strings = AppStrings.forLanguage(AppLanguage.RU)
        var logoutCalled = false
        var deleteCalled = false

        composeRule.setContent {
            TavenTheme(themeMode = ThemeMode.LIGHT) {
                ProfileSettingsScreen(
                    uid = "u1",
                    strings = strings,
                    currentFullName = "Алишер Каримов",
                    currentEmail = "ali@taven.uz",
                    currentAvatarPath = null,
                    currentBirthDate = "12.05.1995",
                    currentGenderCode = "male",
                    isSuperAdmin = false,
                    onBack = {},
                    onSaveProfileDetails = { _, _, _, _, _, cb -> cb(true) },
                    onRequestEmailUpdate = { _, cb -> cb(Result.success(Unit)) },
                    onSignOut = { logoutCalled = true },
                    onScheduleDeleteProfile = { deleteCalled = true }
                )
            }
        }

        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("profile_settings_logout_button"))
        composeRule.onNodeWithTag("profile_settings_logout_button")
            .performClick()
        composeRule.onNodeWithTag("profile_logout_confirm_no").assertIsDisplayed().performClick()
        assertFalse(logoutCalled)

        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("profile_settings_delete_button"))
        composeRule.onNodeWithTag("profile_settings_delete_button")
            .performClick()
        composeRule.onNodeWithTag("profile_delete_confirm_yes").assertIsDisplayed().performClick()
        assertTrue(deleteCalled)
    }

    @Test
    fun `HelpCenterScreen expands FAQ item on tap`() {
        val strings = AppStrings.forLanguage(AppLanguage.RU)
        composeRule.setContent {
            TavenTheme(themeMode = ThemeMode.LIGHT) {
                HelpCenterScreen(
                    lang = AppLanguage.RU,
                    strings = strings,
                    onBack = {},
                    onOpenSupport = {}
                )
            }
        }

        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("help_faq_item_0"))
        composeRule.onNodeWithTag("help_faq_item_0")
            .performClick()
        composeRule.onNodeWithText("Чтобы сохранить вашу корзину, адреса и историю заказов. После входа вы автоматически вернётесь именно к тому товару, который рассматривали.")
            .assertIsDisplayed()
    }
}
