package com.joyalgeorge.watt.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        MonitorService.start(context)
        if (OverlayService.anyEnabled(context)) OverlayService.start(context)
    }
}
