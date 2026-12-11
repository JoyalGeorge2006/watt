package com.joyalgeorge.watt.service

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings

/**
 * The two Android permissions that decide whether the measurements keep running and whether the
 * charge alarm can break through Do Not Disturb. Watt reads them, explains them in place, and asks
 * for each of them once.
 */
object PowerPolicy {

    fun batteryRowValue(exempt: Boolean): String = if (exempt) "Exempt" else "Not exempt"

    fun dndRowValue(granted: Boolean): String = if (granted) "Allowed" else "Not allowed"

    fun notificationRowValue(hidden: Boolean): String = if (hidden) "Hidden" else "Shown"

    /** The one-time in-place ask: only while Watt is not exempt and has not asked yet. */
    fun shouldOfferExemption(exempt: Boolean, asked: Boolean): Boolean = !exempt && !asked

    fun isBatteryExempt(context: Context): Boolean = runCatching {
        val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        power.isIgnoringBatteryOptimizations(context.packageName)
    }.getOrDefault(false)

    fun hasDndAccess(context: Context): Boolean = runCatching {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.isNotificationPolicyAccessGranted
    }.getOrDefault(false)

    fun exemptionIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${context.packageName}"),
        )

    fun dndAccessIntent(): Intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
}
