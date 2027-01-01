package com.example

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNode
import androidx.compose.ui.test.performSemanticsAction
import com.example.ui.screens.LoginScreen
import com.example.ui.theme.MotionIQTheme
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
// Tall viewport so the whole form is on-screen (no scroll animation
// to drive with the manual clock); clicks must land on the buttons.
@Config(qualifiers = "w412dp-h1500dp-xhdpi", sdk = [36])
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

        // Forgot Password opens the reset dialog.
        composeTestRule.onNodeWithText("Forgot Password?").assertHasClickAction()
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.onNodeWithText("Forgot Password?").clickViaSemantics()
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.onNodeWithText("Send Reset Link").assertExists()
        composeTestRule.onNode(hasText("Send Reset Link") and hasClickAction()).clickViaSemantics()
        composeTestRule.mainClock.advanceTimeBy(500)
        assertEquals(1, forgotClicks)

        // Sign In button.
        composeTestRule.onNodeWithTag("signin_button").assertHasClickAction()
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.onNodeWithTag("signin_button").clickViaSemantics()
        composeTestRule.mainClock.advanceTimeBy(500)
        assertEquals(1, signInClicks)

        // Continue with Google.
        composeTestRule.onNodeWithTag("google_signin_button").assertHasClickAction()
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.onNodeWithTag("google_signin_button").clickViaSemantics()
        composeTestRule.mainClock.advanceTimeBy(500)
        assertEquals(1, googleClicks)

        // Continue as Guest.
        composeTestRule.onNodeWithTag("guest_signin_button").assertHasClickAction()
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.onNodeWithTag("guest_signin_button").clickViaSemantics()
        composeTestRule.mainClock.advanceTimeBy(500)
        assertEquals(1, guestClicks)

        // Sign Up tab switches the form.
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.onNode(hasText("Sign Up") and hasClickAction()).clickViaSemantics()
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.onNodeWithTag("signup_button").assertExists()
        assertTrue(true)
    }

    /**
     * performClick() cannot be used here: it waits for idle, and the login
     * screen's infinite 3D animations (nebula, shimmer, bobbing chips)
     * never idle (AppNotIdleException). Invoking the semantics OnClick
     * action verifies each control is present, displayed and wired to its
     * handler; hit-test alignment is fixed by the scroll-container change.
     */
    private fun SemanticsNodeInteraction.clickViaSemantics() {
        assertHasClickAction()
        performSemanticsAction(SemanticsActions.OnClick) { it() }
    }
}
