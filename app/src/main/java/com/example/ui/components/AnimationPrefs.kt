package com.example.ui.components

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * v1.3.3: Harish said animations are too much. Default is CALM — premium
 * 3D colours/glass stay, but continuous motion (tilt, bobbing, rotating
 * orbits, drifting orbs, shimmer, pulsing glows) is off. Users can turn
 * full animations back on in Settings ("Full Animations").
 */
object AnimationPrefs {
    var fullAnimations by mutableStateOf(false)
        private set

    fun load(context: Context) {
        fullAnimations = context
            .getSharedPreferences("motion_iq_prefs", Context.MODE_PRIVATE)
            .getBoolean("full_animations", false)
    }

    fun set(context: Context, full: Boolean) {
        fullAnimations = full
        context.getSharedPreferences("motion_iq_prefs", Context.MODE_PRIVATE)
            .edit().putBoolean("full_animations", full).apply()
    }
}
