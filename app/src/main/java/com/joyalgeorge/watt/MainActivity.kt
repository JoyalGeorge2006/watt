package com.joyalgeorge.watt

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.joyalgeorge.watt.service.MonitorService
import com.joyalgeorge.watt.ui.WattRoot

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        MonitorService.start(this)
        setContent {
            WattRoot(WattApp.from(this))
        }
    }
}
