package com.joyalgeorge.watt.overlay

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.joyalgeorge.watt.WattApp
import com.joyalgeorge.watt.domain.OverlayId
import com.joyalgeorge.watt.service.OverlayService

/**
 * Turning an overlay on is a two-part promise: the app records the choice, and Android has to allow
 * drawing over other apps. Nothing here pretends the second part happened.
 */
object OverlayActions {

    fun canDraw(context: Context): Boolean = runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)

    /** The system screen for this app's draw-over-other-apps permission. */
    fun permissionIntent(context: Context): Intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}"),
    )

    fun requestPermission(context: Context) {
        runCatching { context.startActivity(permissionIntent(context)) }
    }

    fun enabled(context: Context): Map<OverlayId, Boolean> {
        val prefs = WattApp.from(context).prefs
        return mapOf(
            OverlayId.CURRENT to prefs.overlayCurrent,
            OverlayId.CORES to prefs.overlayCores,
            OverlayId.PROCESS to prefs.overlayProcess,
        )
    }

    /** Records the choice and starts or stops the service that draws it. */
    fun setEnabled(context: Context, id: OverlayId, enabled: Boolean) {
        val prefs = WattApp.from(context).prefs
        when (id) {
            OverlayId.CURRENT -> prefs.overlayCurrent = enabled
            OverlayId.CORES -> prefs.overlayCores = enabled
            OverlayId.PROCESS -> prefs.overlayProcess = enabled
        }
        OverlayService.refresh(context)
    }

    fun setAll(context: Context, enabled: Boolean) {
        val prefs = WattApp.from(context).prefs
        prefs.overlayCurrent = enabled
        prefs.overlayCores = enabled
        prefs.overlayProcess = enabled
        OverlayService.refresh(context)
    }
}
