package com.joyalgeorge.watt.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.joyalgeorge.watt.MainActivity
import com.joyalgeorge.watt.R
import com.joyalgeorge.watt.WattApp
import com.joyalgeorge.watt.data.CpuMonitor
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.domain.OverlayCorner
import com.joyalgeorge.watt.domain.OverlayId
import com.joyalgeorge.watt.domain.OverlayInterval
import com.joyalgeorge.watt.domain.OverlayText
import com.joyalgeorge.watt.overlay.OverlayChipView
import com.joyalgeorge.watt.overlay.OverlayReadings
import com.joyalgeorge.watt.overlay.chipState
import com.joyalgeorge.watt.ui.theme.WattScheme
import com.joyalgeorge.watt.ui.theme.resolvedOverlayPalette

/**
 * Draws the overlays the user switched on in the menu. Each figure is re-read from the phone on
 * every tick; when the phone reports nothing, or Android will not let Watt draw, the overlay says
 * so or comes off the screen instead of showing a stale number.
 */
class OverlayService : Service() {

    private lateinit var app: WattApp
    private lateinit var windowManager: WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private val cpu = CpuMonitor()
    private val views = LinkedHashMap<OverlayId, OverlayChipView>()

    private val ticker = object : Runnable {
        override fun run() {
            sync()
            handler.postDelayed(this, app.prefs.overlayInterval.millis)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        app = WattApp.from(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        startForeground(NOTIFICATION_ID, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        handler.removeCallbacks(ticker)
        ticker.run()
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        views.keys.toList().forEach { remove(it) }
        super.onDestroy()
    }

    private fun sync() {
        if (!canDraw()) {
            lastFailure = "Android is not letting Watt draw over other apps, so the overlays are off."
            views.keys.toList().forEach { remove(it) }
            stopSelf()
            return
        }

        val enabled = enabledOverlays()
        if (enabled.isEmpty()) {
            views.keys.toList().forEach { remove(it) }
            stopSelf()
            return
        }

        views.keys.filterNot { enabled.contains(it) }.toList().forEach { remove(it) }
        enabled.forEach { add(it) }

        val readings = read()
        lastReading = readings
        val size = app.prefs.overlaySize
        val showLabels = app.prefs.overlayShowLabels
        val palette = palette()
        views.forEach { (id, view) -> view.render(chipState(id, readings, size, showLabels), palette) }
        if (views.isEmpty()) {
            stopSelf()
        }
    }

    private fun enabledOverlays(): List<OverlayId> {
        val prefs = app.prefs
        return OverlayId.entries.filter { id ->
            when (id) {
                OverlayId.CURRENT -> prefs.overlayCurrent
                OverlayId.CORES -> prefs.overlayCores
                OverlayId.PROCESS -> prefs.overlayProcess
            }
        }
    }

    private fun read(): OverlayReadings {
        val sample = runCatching { app.reader.snapshot() }.getOrNull()
        val reading = cpu.sample(SystemClock.elapsedRealtime())
        return OverlayReadings(
            currentMilliamps = OverlayText.milliamps(sample?.currentUa),
            coresAveragePct = reading.averagePct,
            coreCount = reading.coreCount,
            processPct = reading.processPct,
            ts = System.currentTimeMillis(),
        )
    }

    private fun add(id: OverlayId) {
        if (views.containsKey(id)) return
        val view = OverlayChipView(this)
        val added = runCatching { windowManager.addView(view, layoutParams(id)) }.isSuccess
        if (added) {
            views[id] = view
        } else {
            lastFailure = "Android refused to draw the ${id.title.lowercase()} overlay."
        }
    }

    private fun remove(id: OverlayId) {
        val view = views.remove(id) ?: return
        runCatching { windowManager.removeView(view) }
    }

    private fun canDraw(): Boolean = runCatching { Settings.canDrawOverlays(this) }.getOrDefault(false)

    private fun layoutParams(id: OverlayId): WindowManager.LayoutParams {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        )
        val margin = dp(16)
        val top = margin + statusBarHeight()
        val bottom = margin + navigationBarHeight()
        when (id.corner) {
            OverlayCorner.BOTTOM_LEFT -> {
                params.gravity = Gravity.BOTTOM or Gravity.START
                params.x = margin
                params.y = bottom
            }

            OverlayCorner.BOTTOM_RIGHT -> {
                params.gravity = Gravity.BOTTOM or Gravity.END
                params.x = margin
                params.y = bottom
            }

            OverlayCorner.TOP_RIGHT -> {
                params.gravity = Gravity.TOP or Gravity.END
                params.x = margin
                params.y = top
            }
        }
        params.setTitle("Watt ${id.title}")
        return params
    }

    /**
     * The scheme the app is drawing with, so the overlay follows the wallpaper colours when the app
     * has them. Amber for the system's light or dark setting is the fallback before the app has drawn
     * anything in this process, which is the only case where the overlay has no scheme to follow.
     */
    private fun palette() = resolvedOverlayPalette(WattScheme.current, WattApp.from(this).prefs.theme, isDark())

    private fun isDark(): Boolean {
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        return when (app.prefs.theme) {
            ThemeChoice.DARK -> true
            ThemeChoice.LIGHT -> false
            else -> night
        }
    }

    private fun statusBarHeight(): Int = dimension("status_bar_height", 24)

    private fun navigationBarHeight(): Int = dimension("navigation_bar_height", 48)

    private fun dimension(name: String, fallbackDp: Int): Int {
        val id = resources.getIdentifier(name, "dimen", "android")
        val value = if (id > 0) runCatching { resources.getDimensionPixelSize(id) }.getOrDefault(0) else 0
        return if (value > 0) value else dp(fallbackDp)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, WattApp.CHANNEL_MONITOR)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.notif_overlay_title))
            .setContentText(getString(R.string.notif_overlay_text))
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(open)
            .build()
    }

    companion object {
        private const val NOTIFICATION_ID = 44

        /** The last reading drawn, so the settings preview shows the same numbers. */
        @Volatile
        var lastReading: OverlayReadings? = null
            private set

        /** Why nothing is on screen, when Android refused. Null while the overlays are drawing. */
        @Volatile
        var lastFailure: String? = null
            private set

        fun anyEnabled(context: Context): Boolean {
            val prefs = WattApp.from(context).prefs
            return prefs.overlayCurrent || prefs.overlayCores || prefs.overlayProcess
        }

        fun start(context: Context) {
            runCatching {
                ContextCompat.startForegroundService(context, Intent(context, OverlayService::class.java))
            }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, OverlayService::class.java)) }
        }

        /** Starts the service when something is on, stops it when nothing is. */
        fun refresh(context: Context) {
            if (anyEnabled(context)) start(context) else stop(context)
        }
    }
}
