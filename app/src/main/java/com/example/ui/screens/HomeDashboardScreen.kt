package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.Manifest
import android.os.Build
import com.example.data.sensor.StepTrackingManager
import com.example.util.BatteryOptimizationUtils
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.dna.MotionDnaEngine
import com.example.data.local.DailyActivity
import com.example.data.local.UserProfile
import com.example.data.model.AchievementEngine
import com.example.data.model.LevelInfo
import com.example.data.model.StreakInfo
import com.example.ui.components.AnimatedCountUpText
import com.example.ui.components.AnimatedHealthScoreRing
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.FuturisticButton
import com.example.ui.components.FloatingChip
import com.example.ui.components.GlassCard
import com.example.ui.components.LottieCelebrationEffect
import com.example.ui.components.MetricCard
import com.example.ui.components.ProgressRing
import com.example.ui.components.StepGoalCelebrationOverlay
import com.example.ui.components.WeeklyStepHistoryCard
import com.example.ui.theme.*
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Surface
import java.util.Calendar

@Composable
fun HomeDashboardScreen(
    todayActivity: DailyActivity?,
    userProfile: UserProfile,
    allActivities: List<DailyActivity> = emptyList(),
    totalXp: Int = 0,
    levelInfo: LevelInfo = AchievementEngine.calculateLevelInfo(0),
    streakInfo: StreakInfo = StreakInfo(0, 0, false),
    liveSteps: Int = 0,
    activityState: String,
    sensorStatus: String,
    formatDistance: (Double, Boolean) -> String,
    onNavigateToActivity: () -> Unit,
    onNavigateToGoals: () -> Unit,
    onNavigateToAchievements: () -> Unit = {},
    onNavigateToMap: () -> Unit = {},
    onNavigateToMotionDna: () -> Unit = {},
    onAddWater: (Int) -> Unit
) {
    val currentSteps = if (liveSteps > 0 || (todayActivity?.steps ?: 0) == 0) liveSteps else (todayActivity?.steps ?: 0)
    val targetSteps = userProfile.dailyStepGoal.coerceAtLeast(1)
    val progress = (currentSteps.toFloat() / targetSteps.toFloat()).coerceIn(0f, 1f)
    val isImperial = userProfile.unitSystem == "Imperial"

    val strideMeters = if (userProfile.strideLengthMeters > 0) userProfile.strideLengthMeters else 0.75
    val distanceMeters = if (todayActivity?.distanceMeters != null && todayActivity.distanceMeters > 0.0) {
        todayActivity.distanceMeters
    } else {
        currentSteps * strideMeters
    }
    val weightKg = if (userProfile.weightKg > 0) userProfile.weightKg else 70.0
    val calories = if (todayActivity?.calories != null && todayActivity.calories > 0.0) {
        todayActivity.calories
    } else {
        (distanceMeters / 1000.0) * weightKg * 0.75
    }
    val activeMinutes = if (todayActivity?.activeMinutes != null && todayActivity.activeMinutes > 0) {
        todayActivity.activeMinutes
    } else {
        currentSteps / 100
    }
    val waterMl = todayActivity?.waterIntakeMl ?: 0

    // Calculated Health Score
    val healthScore = (progress * 50 + (activeMinutes.coerceAtMost(60) / 60f) * 30 + (waterMl.coerceAtMost(2000) / 2000f) * 20).toInt().coerceIn(15, 100)

    // Time of day greeting
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greetingText = when (hour) {
        in 5..11 -> "Good Morning"
        in 12..17 -> "Good Afternoon"
        else -> "Good Evening"
    }

    var showConfetti by remember(currentSteps >= targetSteps) { mutableStateOf(currentSteps >= targetSteps) }
    var triggerManualCelebration by remember { mutableStateOf(false) }

    // Transparent: the animated 3D aurora scene behind (NavGraph) must show.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_dashboard_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            // Header User Greeting
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = "$greetingText, ${userProfile.name} ✨",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "MotionIQ Spatial AI Dashboard",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.5.sp
                        ),
                        color = CyberPrimaryCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Live Activity Status Pill
                val (statusIcon, statusColor) = when (activityState) {
                    "Running" -> Pair(Icons.AutoMirrored.Filled.DirectionsRun, CyberPinkGlow)
                    "Walking" -> Pair(Icons.AutoMirrored.Filled.DirectionsWalk, CyberPrimaryCyan)
                    else -> Pair(Icons.Default.Accessibility, CyberAccentMint)
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(statusColor.copy(alpha = 0.15f))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = activityState,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = activityState.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = statusColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Live counting status + permission / battery actions
            run {
                val context = LocalContext.current
                val sensorManager = remember { StepTrackingManager.getSensorManager(context) }
                val hasPermission by sensorManager.hasPermission.collectAsStateWithLifecycle()
                val countingActive by sensorManager.countingActive.collectAsStateWithLifecycle()
                val lastStepAt by sensorManager.lastStepAtMs.collectAsStateWithLifecycle()
                val diagnosticsText by sensorManager.diagnosticsText.collectAsStateWithLifecycle()
                LaunchedEffect(Unit) { sensorManager.refreshDiagnostics() }
                var batteryOk by remember {
                    mutableStateOf(BatteryOptimizationUtils.isIgnoringBatteryOptimizations(context))
                }
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            sensorManager.checkPermission()
                            batteryOk = BatteryOptimizationUtils.isIgnoringBatteryOptimizations(context)
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }
                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    sensorManager.checkPermission()
                    sensorManager.startListening()
                    sensorManager.flushSensors()
                    StepTrackingManager.ensureDailyCountingService(context)
                }
                LaunchedEffect(hasPermission) {
                    if (hasPermission) StepTrackingManager.ensureDailyCountingService(context)
                }

                // Counting status chip (always visible)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.75f))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("counting_status_chip"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (countingActive) CyberAccentMint else CyberPinkGlow)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            !hasPermission -> "Counting via motion sensor — permission needed for accuracy"
                            countingActive -> "Counting active • walk and watch steps rise"
                            else -> sensorStatus
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (countingActive) Color(0xFF047857) else CyberPinkGlow
                    )
                    if (lastStepAt > 0L) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "last step just now",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = diagnosticsText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("step_diagnostics")
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (!hasPermission) {
                    GlassCard(
                        glowColor = CyberPinkGlow,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Allow Physical Activity permission",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyberPinkGlow
                            )
                            Text(
                                text = "MotionIQ cannot count your steps without it. Tap below and choose Allow.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FuturisticButton(
                                text = "Grant permission",
                                onClick = {
                                    val perms = mutableListOf<String>()
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                        perms.add(Manifest.permission.ACTIVITY_RECOGNITION)
                                    }
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        perms.add(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    if (perms.isNotEmpty()) permissionLauncher.launch(perms.toTypedArray())
                                },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "grant_activity_permission"
                            )
                        }
                    }
                } else if (!batteryOk) {
                    GlassCard(
                        glowColor = CyberAccentOrange,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Keep counting when app is closed",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyberAccentOrange
                            )
                            Text(
                                text = "Allow MotionIQ to run without battery restriction, otherwise your phone may stop step counting in the background.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FuturisticButton(
                                text = "Allow background counting",
                                onClick = { BatteryOptimizationUtils.requestIgnoreBatteryOptimization(context) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "allow_battery_background"
                            )
                        }
                    }
                }
            }

            // ==================== BENTO GRID ====================

            // 1. Hero Steps Progress Bento Card — deep 3D scene panel
            GlassCard(
                glowColor = CyberSecondaryViolet,
                shape = RoundedCornerShape(32.dp),
                testTag = "hero_step_card"
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xE61E1B4B),
                                    Color(0xE64C1D95),
                                    Color(0xE6007EA7)
                                )
                            )
                        )
                        .padding(vertical = 26.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ProgressRing(
                        progress = progress,
                        currentSteps = currentSteps,
                        targetSteps = targetSteps,
                        size = 230.dp,
                        strokeWidth = 20.dp
                    )
                    FloatingChip(
                        text = "🔥 %.0f kcal".format(calories),
                        color = CyberAccentOrange,
                        modifier = Modifier.align(Alignment.TopStart),
                        phaseOffset = 0f
                    )
                    FloatingChip(
                        text = "📍 " + formatDistance(distanceMeters, isImperial),
                        color = CyberPrimaryCyan,
                        modifier = Modifier.align(Alignment.TopEnd),
                        phaseOffset = 1.6f
                    )
                    FloatingChip(
                        text = "⏱️ $activeMinutes min",
                        color = CyberAccentMint,
                        modifier = Modifier.align(Alignment.BottomStart),
                        phaseOffset = 3.1f
                    )
                    FloatingChip(
                        text = "💧 $waterMl ml",
                        color = CyberSecondaryViolet,
                        modifier = Modifier.align(Alignment.BottomEnd),
                        phaseOffset = 4.7f
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Goal Achieved Celebration Banner if completed
            AnimatedVisibility(
                visible = currentSteps >= targetSteps,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                GlassCard(
                    glowColor = CyberAccentMint,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .padding(bottom = 14.dp)
                        .clickable { triggerManualCelebration = true }
                        .testTag("goal_achieved_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(46.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            LottieCelebrationEffect(
                                isPlaying = true,
                                assetName = "celebration.json",
                                modifier = Modifier.size(46.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily Target Smashed! 🎉",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyberAccentMint
                            )
                            Text(
                                text = "Peak athletic performance achieved today. Tap to celebrate!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2. Bento Row: Health Index & Activity Mode
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Health Score Card
                GlassCard(
                    glowColor = CyberAccentMint,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.weight(1.1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AnimatedHealthScoreRing(
                            score = healthScore,
                            size = 110.dp,
                            strokeWidth = 10.dp
                        )
                    }
                }

                // Active Mode & Sensor Tile
                GlassCard(
                    glowColor = CyberSecondaryViolet,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .clickable { onNavigateToActivity() }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(CyberSecondaryViolet.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SelfImprovement,
                                contentDescription = "Active State",
                                tint = CyberSecondaryViolet,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "STATUS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = sensorStatus,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = CyberSecondaryViolet
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "TAP TO TRACK",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    letterSpacing = 0.5.sp
                                ),
                                color = CyberPrimaryCyan
                            )
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = CyberPrimaryCyan,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Achievements & Level Gamification Banner Card
            GlassCard(
                glowColor = MotionOrange,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToAchievements() }
                    .testTag("dashboard_achievements_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(MotionOrange.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = "Achievements",
                                tint = MotionOrange,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Level ${levelInfo.levelNumber} — ${levelInfo.title}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "⭐ $totalXp XP • 🔥 ${streakInfo.currentStreakDays}-Day Streak",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MotionOrange.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "Badges",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MotionOrange
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Signature Feature: Motion DNA 🧬 Bento Banner
            val quickMotionDna = remember(allActivities, todayActivity, liveSteps, userProfile, streakInfo) {
                MotionDnaEngine.calculateMotionDna(
                    activities = allActivities,
                    todayActivity = todayActivity,
                    liveSteps = liveSteps,
                    stepLogs = emptyList(),
                    completedActivities = emptyList(),
                    userProfile = userProfile,
                    streakInfo = streakInfo,
                    timeframeDays = 30
                )
            }

            GlassCard(
                glowColor = CyberSecondaryViolet,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToMotionDna() }
                    .testTag("dashboard_motion_dna_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            CyberPrimaryCyan.copy(alpha = 0.25f),
                                            CyberSecondaryViolet.copy(alpha = 0.25f)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "🧬", fontSize = 22.sp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Digital Fitness Twin 👤🧬",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = CyberSecondaryViolet.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = if (quickMotionDna.score > 0) "Twin ${quickMotionDna.score}/100" else "EVOLVING",
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Black,
                                            fontSize = 9.sp
                                        ),
                                        color = CyberSecondaryViolet
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (quickMotionDna.hasEnoughData) {
                                    "${quickMotionDna.movementType.title} • ${quickMotionDna.walkingConsistencyPercent}% consistency"
                                } else {
                                    "A profile that evolves with your real movement"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CyberPrimaryCyan.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "View Twin",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CyberPrimaryCyan
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3. Bento Full Tile: Live GPS Map Launcher
            GlassCard(
                glowColor = CyberPrimaryCyan,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToMap() },
                testTag = "bento_gps_map_tile"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(CyberPrimaryCyan.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Navigation,
                                contentDescription = "GPS Map",
                                tint = CyberPrimaryCyan,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column {
                            Text(
                                text = "🗺️ Live GPS Route Tracker",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Text(
                                text = "High-precision navigation & live speed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Open Map",
                        tint = CyberPrimaryCyan,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4. Bento Grid 2x2 Metrics: Calories, Distance, Active Time, Water
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Calories",
                    value = "%.0f".format(calories),
                    unit = "kcal",
                    icon = Icons.Default.LocalFireDepartment,
                    accentColor = CyberAccentOrange,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Distance",
                    value = formatDistance(distanceMeters, isImperial),
                    unit = "",
                    icon = Icons.Default.Navigation,
                    accentColor = CyberPrimaryCyan,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Active Mins",
                    value = "$activeMinutes",
                    unit = "mins",
                    icon = Icons.Default.Timer,
                    accentColor = CyberSecondaryViolet,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Hydration",
                    value = "$waterMl",
                    unit = "ml",
                    icon = Icons.Default.WaterDrop,
                    accentColor = CyberAccentMint,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 5. Bento Row: Sleep Recovery & Heart Rate Pulse
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Sleep / Recovery Card
                GlassCard(
                    glowColor = CyberSecondaryViolet,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(CyberSecondaryViolet.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NightlightRound,
                                contentDescription = "Sleep Recovery",
                                tint = CyberSecondaryViolet,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Text(
                                text = "RECOVERY",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    letterSpacing = 0.8.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "88% Prime",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Heart Rate / Intensity Card
                GlassCard(
                    glowColor = CyberPinkGlow,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(CyberPinkGlow.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = "Heart Pulse",
                                tint = CyberPinkGlow,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Text(
                                text = "HEART PULSE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    letterSpacing = 0.8.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "72 bpm",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 6. Weekly Step History Visualization Bento Card
            WeeklyStepHistoryCard(
                allActivities = allActivities,
                dailyStepGoal = userProfile.dailyStepGoal
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 7. MotionIQ AI Coach Bento Highlight Card
            GlassCard(
                glowColor = CyberSecondaryViolet,
                shape = RoundedCornerShape(28.dp),
                testTag = "ai_coach_card"
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Coach",
                            tint = CyberSecondaryViolet,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "MOTIONIQ AI COACH",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = CyberSecondaryViolet
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val aiInsight = if (progress >= 1.0f) {
                        "Outstanding endurance! You've reached your daily step target. Time for light recovery hydration."
                    } else if (progress >= 0.5f) {
                        "Over halfway to your target! An afternoon 15-minute brisk walk will easily complete your daily goal."
                    } else {
                        "Let's boost your activity! 2,000 extra steps today will burn ~90 extra calories and elevate your wellness score."
                    }

                    Text(
                        text = aiInsight,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Quick Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FuturisticButton(
                    text = "Live Track",
                    onClick = onNavigateToActivity,
                    icon = Icons.Default.PlayArrow,
                    primaryColor = CyberPrimaryCyan,
                    secondaryColor = CyberSecondaryViolet,
                    modifier = Modifier.weight(1f)
                )

                FuturisticButton(
                    text = "+250ml Water",
                    onClick = { onAddWater(250) },
                    icon = Icons.Default.WaterDrop,
                    primaryColor = CyberAccentMint,
                    secondaryColor = CyberPrimaryCyan,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        // Celebration Confetti Canvas
        ConfettiOverlay(
            trigger = showConfetti,
            onFinished = { showConfetti = false }
        )

        // Reusable Lottie Celebratory Animation Overlay when Daily Step Goal is reached
        StepGoalCelebrationOverlay(
            currentSteps = if (triggerManualCelebration) targetSteps else currentSteps,
            stepGoal = targetSteps,
            assetName = "celebration.json",
            onCelebrationCompleted = { triggerManualCelebration = false }
        )
    }
}



