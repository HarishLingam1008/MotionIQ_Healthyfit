package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AnimationPrefs
import com.example.ui.components.FloatingChip
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientText
import com.example.ui.components.LocalSceneSpec
import com.example.ui.components.OrbitRingDecoration
import com.example.ui.components.SceneBackground
import com.example.ui.components.ScreenScenes
import com.example.ui.theme.CyberAccentMint
import com.example.ui.theme.CyberPrimaryCyan
import com.example.ui.theme.CyberSecondaryViolet
import com.example.ui.theme.SoftPrimary

@Composable
fun LoginScreen(
    isLoading: Boolean,
    errorMessage: String?,
    successMessage: String? = null,
    onSignInClick: (email: String, pass: String) -> Unit = { _, _ -> },
    onSignUpClick: (fullName: String, email: String, pass: String, confirmPass: String) -> Unit = { _, _, _, _ -> },
    onForgotPasswordClick: (email: String) -> Unit = {},
    onGoogleSignInClick: () -> Unit = {},
    onGuestClick: () -> Unit = {},
    onAuthError: (String) -> Unit = {},
    onClearMessages: () -> Unit = {}
) {
    var selectedTabIndex by remember { mutableIntStateOf(0) } // 0 = Sign In, 1 = Sign Up

    // Form fields
    var signInEmail by remember { mutableStateOf("") }
    var signInPassword by remember { mutableStateOf("") }
    var signInPasswordVisible by remember { mutableStateOf(false) }

    var signUpFullName by remember { mutableStateOf("") }
    var signUpEmail by remember { mutableStateOf("") }
    var signUpPassword by remember { mutableStateOf("") }
    var signUpConfirmPassword by remember { mutableStateOf("") }
    var signUpPasswordVisible by remember { mutableStateOf(false) }

    // v1.3.0 immersive entrance: logo drops/scales in, card rises with rotationX.
    val logoEntrance = remember { Animatable(0f) }
    val cardEntrance = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        // Calm (default): short gentle fade/rise, no bounce. Full: springy drop-in.
        if (AnimationPrefs.fullAnimations) {
            launch { logoEntrance.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 90f)) }
            delay(220)
            cardEntrance.animateTo(1f, tween(750, easing = FastOutSlowInEasing))
        } else {
            launch { logoEntrance.animateTo(1f, tween(350, easing = FastOutSlowInEasing)) }
            cardEntrance.animateTo(1f, tween(350, easing = FastOutSlowInEasing))
        }
    }

    // Forgot password dialog
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var resetEmailInput by remember { mutableStateOf("") }

    CompositionLocalProvider(LocalSceneSpec provides ScreenScenes.Login) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("login_screen"),
        color = Color.Transparent
    ) {
      Box(modifier = Modifier.fillMaxSize()) {
        // Immersive aurora-nebula 3D scene (non-interactive, never blocks taps).
        SceneBackground(ScreenScenes.Login)
        // v1.3.1 fix: do NOT centre a taller-than-screen column inside a
        // scrollable Box (contentAlignment = Center). The 3D header made the
        // form taller than the viewport, so it was placed at a negative
        // offset (logo clipped off-screen) and tap targets were displaced
        // from where buttons were drawn — nothing was clickable.
        // BoxWithConstraints + heightIn(min = viewport) centres when it fits
        // and scrolls correctly, with aligned hit-testing, when it does not.
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = maxHeight)
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // MotionIQ Branding Header: glossy 3D sphere logo orbited by rings.
                Box(
                    modifier = Modifier
                        .size(168.dp)
                        .graphicsLayer {
                            val e = logoEntrance.value
                            scaleX = 0.4f + 0.6f * e
                            scaleY = 0.4f + 0.6f * e
                            translationY = (1f - e) * -160f
                            rotationY = (1f - e) * 70f
                            alpha = e.coerceIn(0f, 1f)
                            cameraDistance = 16f * density
                        },
                    contentAlignment = Alignment.Center
                ) {
                    OrbitRingDecoration(
                        colors = listOf(CyberPrimaryCyan, CyberSecondaryViolet, Color(0xFFFF4D8D)),
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .shadow(28.dp, CircleShape, clip = false, ambientColor = CyberSecondaryViolet, spotColor = CyberPrimaryCyan)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color.White, CyberPrimaryCyan, CyberSecondaryViolet, Color(0xFF2A0E5E))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                            contentDescription = "MotionIQ Logo",
                            tint = Color.White,
                            modifier = Modifier.size(52.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                GradientText(
                    text = "MotionIQ",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    ),
                    colors = listOf(Color(0xFF7DEBFF), Color.White, Color(0xFFC4B5FD), Color(0xFFFF8FBE))
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "PREMIUM HEALTH & AI FITNESS",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    ),
                    color = Color(0xFFBFE9FF)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Floating fitness chips bobbing in 3D around the header.
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FloatingChip("👟 Steps", Color(0xFF0077B6), phaseOffset = 0f)
                    FloatingChip("🔥 Calories", Color(0xFFD9046C), phaseOffset = 1.6f)
                    FloatingChip("🤖 AI Coach", Color(0xFF6D28D9), phaseOffset = 3.1f)
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Sign In / Sign Up Card Container
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val e = cardEntrance.value
                            translationY = (1f - e) * 180f
                            rotationX = (1f - e) * 22f
                            alpha = 0.15f + 0.85f * e
                            cameraDistance = 18f * density
                        },
                    shape = RoundedCornerShape(28.dp),
                    glowColor = CyberPrimaryCyan
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Sign In / Sign Up Tabs
                        TabRow(
                            selectedTabIndex = selectedTabIndex,
                            containerColor = Color.Transparent,
                            contentColor = CyberPrimaryCyan,
                            indicator = { tabPositions ->
                                TabRowDefaults.SecondaryIndicator(
                                    Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                                    color = CyberPrimaryCyan,
                                    height = 3.dp
                                )
                            },
                            divider = {}
                        ) {
                            Tab(
                                selected = selectedTabIndex == 0,
                                onClick = {
                                    onClearMessages()
                                    selectedTabIndex = 0
                                },
                                text = {
                                    Text(
                                        text = "Sign In",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = if (selectedTabIndex == 0) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                }
                            )
                            Tab(
                                selected = selectedTabIndex == 1,
                                modifier = Modifier.testTag("signup_tab"),
                                onClick = {
                                    onClearMessages()
                                    selectedTabIndex = 1
                                },
                                text = {
                                    Text(
                                        text = "Sign Up",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = if (selectedTabIndex == 1) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Error Banner
                        AnimatedVisibility(visible = errorMessage != null) {
                            errorMessage?.let { errorText ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 16.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ErrorOutline,
                                                contentDescription = "Error",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = errorText,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }

                                        // If invalid email/password on Sign In tab, offer immediate 1-tap recovery
                                        if (selectedTabIndex == 0 && (errorText.contains("Invalid email or password", ignoreCase = true) || errorText.contains("No account found", ignoreCase = true) || errorText.contains("credential", ignoreCase = true))) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(
                                                text = "Don't have an account yet or forgot your password?",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = {
                                                        signUpEmail = signInEmail
                                                        signUpPassword = signInPassword
                                                        signUpConfirmPassword = signInPassword
                                                        onClearMessages()
                                                        selectedTabIndex = 1
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("switch_to_signup_button"),
                                                    shape = RoundedCornerShape(10.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = CyberSecondaryViolet,
                                                        contentColor = Color.White
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = "Sign Up Instead",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                }

                                                OutlinedButton(
                                                    onClick = {
                                                        resetEmailInput = signInEmail
                                                        showForgotPasswordDialog = true
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("error_reset_password_button"),
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = "Reset Password",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Success Banner
                        AnimatedVisibility(visible = successMessage != null) {
                            successMessage?.let { successText ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 16.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = CyberAccentMint.copy(alpha = 0.2f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Success",
                                            tint = CyberAccentMint,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = successText,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        if (isLoading) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(
                                    color = CyberPrimaryCyan,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (selectedTabIndex == 0) "Signing in..." else "Creating account...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CyberPrimaryCyan
                                )
                            }
                        } else {
                            if (selectedTabIndex == 0) {
                                // --- SIGN IN FORM ---
                                OutlinedTextField(
                                    value = signInEmail,
                                    onValueChange = { signInEmail = it },
                                    label = { Text("Email Address") },
                                    placeholder = { Text("example@gmail.com") },
                                    leadingIcon = {
                                        Icon(imageVector = Icons.Default.Email, contentDescription = "Email")
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Next
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("email_input"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = CyberPrimaryCyan,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                    )
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                OutlinedTextField(
                                    value = signInPassword,
                                    onValueChange = { signInPassword = it },
                                    label = { Text("Password") },
                                    leadingIcon = {
                                        Icon(imageVector = Icons.Default.Lock, contentDescription = "Password")
                                    },
                                    trailingIcon = {
                                        IconButton(onClick = { signInPasswordVisible = !signInPasswordVisible }) {
                                            Icon(
                                                imageVector = if (signInPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                contentDescription = "Toggle password visibility"
                                            )
                                        }
                                    },
                                    singleLine = true,
                                    visualTransformation = if (signInPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            onSignInClick(signInEmail, signInPassword)
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("password_input"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = CyberPrimaryCyan,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                    )
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Text(
                                        text = "Forgot Password?",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = CyberPrimaryCyan,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        modifier = Modifier
                                            .clickable {
                                                resetEmailInput = signInEmail
                                                showForgotPasswordDialog = true
                                            }
                                            .padding(vertical = 4.dp, horizontal = 2.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                Button(
                                    onClick = {
                                        onSignInClick(signInEmail, signInPassword)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .shadow(18.dp, RoundedCornerShape(14.dp), clip = false, ambientColor = CyberPrimaryCyan, spotColor = CyberSecondaryViolet)
                                        .testTag("signin_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CyberPrimaryCyan,
                                        contentColor = Color.Black
                                    )
                                ) {
                                    Text(
                                        text = "Sign In",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            } else {
                                // --- SIGN UP FORM ---
                                OutlinedTextField(
                                    value = signUpFullName,
                                    onValueChange = { signUpFullName = it },
                                    label = { Text("Full Name") },
                                    leadingIcon = {
                                        Icon(imageVector = Icons.Default.Person, contentDescription = "Full Name")
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Text,
                                        imeAction = ImeAction.Next
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("signup_name_input"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = CyberPrimaryCyan,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                    )
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = signUpEmail,
                                    onValueChange = { signUpEmail = it },
                                    label = { Text("Email Address") },
                                    placeholder = { Text("example@gmail.com") },
                                    leadingIcon = {
                                        Icon(imageVector = Icons.Default.Email, contentDescription = "Email")
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Next
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("signup_email_input"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = CyberPrimaryCyan,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                    )
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = signUpPassword,
                                    onValueChange = { signUpPassword = it },
                                    label = { Text("Password (min. 8 chars)") },
                                    leadingIcon = {
                                        Icon(imageVector = Icons.Default.Lock, contentDescription = "Password")
                                    },
                                    trailingIcon = {
                                        IconButton(onClick = { signUpPasswordVisible = !signUpPasswordVisible }) {
                                            Icon(
                                                imageVector = if (signUpPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                contentDescription = "Toggle password visibility"
                                            )
                                        }
                                    },
                                    singleLine = true,
                                    visualTransformation = if (signUpPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Next
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("signup_password_input"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = CyberPrimaryCyan,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                    )
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = signUpConfirmPassword,
                                    onValueChange = { signUpConfirmPassword = it },
                                    label = { Text("Confirm Password") },
                                    leadingIcon = {
                                        Icon(imageVector = Icons.Default.Lock, contentDescription = "Confirm Password")
                                    },
                                    singleLine = true,
                                    visualTransformation = if (signUpPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            onSignUpClick(signUpFullName, signUpEmail, signUpPassword, signUpConfirmPassword)
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("signup_confirm_password_input"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = CyberPrimaryCyan,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                    )
                                )

                                Spacer(modifier = Modifier.height(20.dp))

                                Button(
                                    onClick = {
                                        onSignUpClick(signUpFullName, signUpEmail, signUpPassword, signUpConfirmPassword)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .shadow(18.dp, RoundedCornerShape(14.dp), clip = false, ambientColor = CyberSecondaryViolet, spotColor = Color(0xFFFF4D8D))
                                        .testTag("signup_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CyberSecondaryViolet,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text(
                                        text = "Create Account",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(1.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant)
                                )
                                Text(
                                    text = "  OR  ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(1.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant)
                                )
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            // Google Sign-In Button: glowing depth + press squash.
                            val googleInteraction = remember { MutableInteractionSource() }
                            val googlePressed by googleInteraction.collectIsPressedAsState()
                            val googleScale by animateFloatAsState(
                                targetValue = if (googlePressed) 0.94f else 1f,
                                animationSpec = spring(dampingRatio = 0.5f, stiffness = 300f),
                                label = "googlePressScale"
                            )
                            Button(
                                onClick = {
                                    onClearMessages()
                                    onGoogleSignInClick()
                                },
                                interactionSource = googleInteraction,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .graphicsLayer {
                                        scaleX = googleScale; scaleY = googleScale
                                        rotationX = if (googlePressed) 6f else 0f
                                        cameraDistance = 16f * density
                                    }
                                    .shadow(
                                        elevation = if (googlePressed) 6.dp else 20.dp,
                                        shape = RoundedCornerShape(16.dp), clip = false,
                                        ambientColor = CyberPrimaryCyan, spotColor = CyberSecondaryViolet
                                    )
                                    .testTag("google_signin_button"),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    1.5.dp,
                                    Brush.horizontalGradient(listOf(CyberPrimaryCyan, CyberSecondaryViolet, Color(0xFFFF4D8D)))
                                ),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White.copy(alpha = 0.96f),
                                    contentColor = Color(0xFF1F2430)
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    GoogleIcon(modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "Continue with Google",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = Color(0xFF1F2430)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            TextButton(
                                onClick = {
                                    onClearMessages()
                                    onGuestClick()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("guest_signin_button")
                            ) {
                                Text(
                                    text = "Continue as Guest / Offline Mode",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "By signing in, you agree to MotionIQ's Terms of Service and Privacy Policy",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center
                )
            }
        }
      }
    }
    }

    // Password Reset Dialog
    if (showForgotPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showForgotPasswordDialog = false },
            title = {
                Text(
                    text = "Reset Password",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column {
                    Text(
                        text = "Enter your account email address. We will send a password reset link to your inbox.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = resetEmailInput,
                        onValueChange = { resetEmailInput = it },
                        label = { Text("Gmail Address") },
                        placeholder = { Text("example@gmail.com") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showForgotPasswordDialog = false
                        onForgotPasswordClick(resetEmailInput)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberPrimaryCyan, contentColor = Color.Black)
                ) {
                    Text("Send Reset Link", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotPasswordDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun GoogleIcon(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val strokeWidth = width * 0.22f

        drawArc(
            color = Color(0xEA, 0x43, 0x35),
            startAngle = 200f,
            sweepAngle = 105f,
            useCenter = false,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth)
        )
        drawArc(
            color = Color(0xFB, 0xBC, 0x05),
            startAngle = 105f,
            sweepAngle = 95f,
            useCenter = false,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth)
        )
        drawArc(
            color = Color(0x34, 0xA8, 0x53),
            startAngle = 0f,
            sweepAngle = 105f,
            useCenter = false,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth)
        )
        drawArc(
            color = Color(0x42, 0x85, 0xF4),
            startAngle = 305f,
            sweepAngle = 55f,
            useCenter = false,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth)
        )
        drawLine(
            color = Color(0x42, 0x85, 0xF4),
            start = androidx.compose.ui.geometry.Offset(width / 2f, height / 2f),
            end = androidx.compose.ui.geometry.Offset(width * 0.95f, height / 2f),
            strokeWidth = strokeWidth
        )
    }
}
