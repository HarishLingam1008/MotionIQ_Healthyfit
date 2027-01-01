package com.example

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.ui.screens.LoginScreen
import com.example.ui.theme.MotionIQTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * v1.3.1 regression test: every login control must actually receive clicks
 * with the 3D scene behind it (v1.3.0 displaced tap targets because the
 * taller-than-screen form was centred inside a scrollable Box).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class LoginScreenClickTest {

    @get:Rule val composeTestRule = createComposeRule()

    @Test
    fun loginControls_areClickable() {
        var signInClicks = 0
        var googleClicks = 0
        var guestClicks = 0
        var forgotClicks = 0

        // Infinite 3D animations never idle; drive the clock manually.
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            MotionIQTheme {
                LoginScreen(
                    isLoading = false,
                    errorMessage = null,
                    onSignInClick = { _, _ -> signInClicks++ },
                    onForgotPasswordClick = { forgotClicks++ },
                    onGoogleSignInClick = { googleClicks++ },
                    onGuestClick = { guestClicks++ }
                )
            }
        }
        // Let entrance animations finish.
        composeTestRule.mainClock.advanceTimeBy(2_000)

        // Email field accepts input (tap target aligned with drawing).
        composeTestRule.onNodeWithTag("email_input").performScrollTo()
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.onNodeWithTag("email_input").performTextInput("harish@example.com")
        composeTestRule.mainClock.advanceTimeBy(500)

        // Forgot Password opens the reset dialog.
        composeTestRule.onNodeWithText("Forgot Password?").assertHasClickAction()
        composeTestRule.onNodeWithText("Forgot Password?").performScrollTo()
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.onNodeWithText("Forgot Password?").performClick()
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.onNodeWithText("Send Reset Link").assertExists()
        composeTestRule.onNodeWithText("Send Reset Link").performClick()
        composeTestRule.mainClock.advanceTimeBy(500)
        assertEquals(1, forgotClicks)

        // Sign In button.
        composeTestRule.onNodeWithTag("signin_button").assertHasClickAction()
        composeTestRule.onNodeWithTag("signin_button").performScrollTo()
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.onNodeWithTag("signin_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(500)
        assertEquals(1, signInClicks)

        // Continue with Google.
        composeTestRule.onNodeWithTag("google_signin_button").assertHasClickAction()
        composeTestRule.onNodeWithTag("google_signin_button").performScrollTo()
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.onNodeWithTag("google_signin_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(500)
        assertEquals(1, googleClicks)

        // Continue as Guest.
        composeTestRule.onNodeWithTag("guest_signin_button").assertHasClickAction()
        composeTestRule.onNodeWithTag("guest_signin_button").performScrollTo()
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.onNodeWithTag("guest_signin_button").performClick()
        composeTestRule.mainClock.advanceTimeBy(500)
        assertEquals(1, guestClicks)

        // Sign Up tab switches the form.
        composeTestRule.onNodeWithText("Sign Up").performScrollTo()
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.onNodeWithText("Sign Up").performClick()
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.onNodeWithTag("signup_button").assertExists()
        assertTrue(true)
    }
}
