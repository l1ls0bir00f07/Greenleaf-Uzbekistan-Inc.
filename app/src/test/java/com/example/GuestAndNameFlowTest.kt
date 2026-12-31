package com.example

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.AppLanguage
import com.example.data.GreenleafSeedData
import com.example.data.ProductItem
import com.example.data.ThemeMode
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GuestStoreApp
import com.example.ui.screens.NameSetupScreen
import com.example.ui.theme.TavenTheme
import com.example.util.combineFirstAndLastName
import com.example.util.hasFirstAndLastName
import com.example.util.splitFullName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class GuestAndNameFlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `name helpers handle empty placeholder single and full names`() {
        assertEquals("" to "", splitFullName(""))
        assertEquals("" to "", splitFullName("TAVEN Guest"))
        assertEquals("Ali" to "", splitFullName("Ali"))
        assertEquals("Ali" to "Karimov", splitFullName("  Ali   Karimov  "))

        assertFalse(hasFirstAndLastName(""))
        assertFalse(hasFirstAndLastName("TAVEN Guest"))
        assertFalse(hasFirstAndLastName("Ali"))
        assertFalse(hasFirstAndLastName("A B"))
        assertTrue(hasFirstAndLastName("Ali Karimov"))
        assertTrue(hasFirstAndLastName("Дильшод Рахимов"))
        assertEquals("Ali Karimov", combineFirstAndLastName(" Ali ", " Karimov "))
    }

    @Test
    fun `AuthScreen shows guest button on initial login`() {
        var guestClicked = false
        composeRule.setContent {
            TavenTheme(themeMode = ThemeMode.LIGHT) {
                AuthScreen(
                    language = AppLanguage.RU,
                    onLanguageChange = {},
                    onAuthSuccess = {},
                    showGuestOption = true,
                    onContinueAsGuest = { guestClicked = true }
                )
            }
        }

        composeRule.onNodeWithTag("guest_sign_in_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        assertTrue(guestClicked)
    }

    @Test
    fun `AuthScreen hides guest button and shows notice when redirected from cart`() {
        var cancelled = false
        composeRule.setContent {
            TavenTheme(themeMode = ThemeMode.LIGHT) {
                AuthScreen(
                    language = AppLanguage.RU,
                    onLanguageChange = {},
                    onAuthSuccess = {},
                    showGuestOption = false,
                    isRedirectedFromCart = true,
                    onCancelRedirect = { cancelled = true }
                )
            }
        }

        composeRule.onAllNodesWithTag("guest_sign_in_button").assertCountEquals(0)
        composeRule.onNodeWithTag("auth_cart_redirect_banner")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("auth_back_to_guest_button")
            .performClick()

        assertTrue(cancelled)
    }

    @Test
    fun `NameSetupScreen requires both first and last name and saves combined values`() {
        var savedFirst = ""
        var savedLast = ""
        composeRule.setContent {
            TavenTheme(themeMode = ThemeMode.LIGHT) {
                NameSetupScreen(
                    lang = AppLanguage.RU,
                    initialFullName = "Ali",
                    onLanguageChange = {},
                    onSaveFullName = { first, last, cb ->
                        savedFirst = first
                        savedLast = last
                        cb(true)
                    },
                    onSignOut = {}
                )
            }
        }

        composeRule.onNodeWithTag("name_setup_save_button")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("name_setup_error")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithTag("name_setup_last_name_input")
            .performScrollTo()
            .performTextInput("Karimov")
        composeRule.onNodeWithTag("name_setup_save_button")
            .performScrollTo()
            .performClick()

        assertEquals("Ali", savedFirst)
        assertEquals("Karimov", savedLast)
    }

    @Test
    fun `GuestStoreApp redirects to auth with exact product when adding to cart from detail`() {
        val sampleProduct = GreenleafSeedData.products.first()
        var redirectedProduct: ProductItem? = null
        composeRule.setContent {
            TavenTheme(themeMode = ThemeMode.LIGHT) {
                GuestStoreApp(
                    language = AppLanguage.RU,
                    initialProductId = sampleProduct.id,
                    onLanguageChange = {},
                    onRequireAuthForProduct = { redirectedProduct = it },
                    onRequireAuth = {}
                )
            }
        }

        composeRule.onNodeWithTag("detail_add_to_cart")
            .assertIsDisplayed()
            .performClick()

        assertEquals(sampleProduct.id, redirectedProduct?.id)
    }
}
