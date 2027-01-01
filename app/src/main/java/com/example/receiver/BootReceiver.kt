package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.service.StepTrackingService

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            // Daily step counting is always-on, not only during a workout
            // session, so restart it after reboot / app update.
            try {
                val serviceIntent = Intent(context, StepTrackingService::class.java).apply {
                    action = StepTrackingService.ACTION_DAILY
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
            } catch (e: Exception) {
                // Android may restrict FGS starts from boot on some versions;
                // counting resumes next time the app is opened.
                Log.w("MotionIQ_Boot", "Could not start step service: ${e.message}")
            }
        }
    }
}
