package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AnimationPrefs
import com.example.ui.components.GradientText
import com.example.ui.components.OrbitRingDecoration
import com.example.ui.components.SceneBackground
import com.example.ui.components.ScreenScenes
import com.example.ui.theme.CyberPrimaryCyan
import com.example.ui.theme.CyberSecondaryViolet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Premium intro matching the login nebula: glossy logo sphere with orbit
 * rings dropping in with a 3D flip, animated gradient title.
 */
@Composable
fun SplashScreen(onNavigateToHome: () -> Unit) {
    val entrance = remember { Animatable(0f) }
    val titleEntrance = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        if (AnimationPrefs.fullAnimations) {
            launch { entrance.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 85f)) }
            delay(280)
            launch { titleEntrance.animateTo(1f, tween(durationMillis = 650)) }
        } else {
            launch { entrance.animateTo(1f, tween(durationMillis = 300)) }
            launch { titleEntrance.animateTo(1f, tween(durationMillis = 300)) }
        }
        delay(1000)
        onNavigateToHome()
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        SceneBackground(ScreenScenes.Splash)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .graphicsLayer {
                        val e = entrance.value
                        scaleX = 0.35f + 0.65f * e
                        scaleY = 0.35f + 0.65f * e
                        translationY = (1f - e) * -220f
                        rotationY = (1f - e) * -80f
                        rotationX = (1f - e) * 25f
                        alpha = e.coerceIn(0f, 1f)
                        cameraDistance = 16f * density
                    },
                contentAlignment = Alignment.Center
            ) {
                OrbitRingDecoration(
                    colors = listOf(CyberSecondaryViolet, CyberPrimaryCyan, Color(0xFF00E5A0)),
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .size(124.dp)
                        .shadow(34.dp, CircleShape, clip = false, ambientColor = CyberSecondaryViolet, spotColor = CyberPrimaryCyan)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Color.White, CyberPrimaryCyan, CyberSecondaryViolet, Color(0xFF2A0E5E))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.motioniq_icon_fg_1785160164069),
                        contentDescription = "MotionIQ Logo",
                        modifier = Modifier.size(96.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier.graphicsLayer {
                    val e = titleEntrance.value
                    translationY = (1f - e) * 70f
                    rotationX = (1f - e) * -30f
                    alpha = e
                    cameraDistance = 16f * density
                }
            ) {
                GradientText(
                    text = "MotionIQ",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 42.sp,
                        letterSpacing = 2.sp
                    ),
                    colors = listOf(Color(0xFFC4B5FD), Color.White, Color(0xFF7DEBFF), Color(0xFF6EE7B7))
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            GradientText(
                text = "PREMIUM HEALTH & AI FITNESS",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                ),
                colors = listOf(Color(0xFF7DEBFF), Color(0xFFC4B5FD))
            )

            Spacer(modifier = Modifier.height(48.dp))

            CircularProgressIndicator(
                color = CyberPrimaryCyan,
                strokeWidth = 3.dp,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}
