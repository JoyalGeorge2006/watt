package com.joyalgeorge.watt.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import kotlinx.coroutines.launch

/** The four entries the launcher's picker offers, one per size. */
class WattWidgetSmallReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WattWidgetSmall()

    override fun onEnabled(context: android.content.Context) {
        super.onEnabled(context)
        WidgetRefresh.onWidgetAdded(context)
    }
}

class WattWidgetWideReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WattWidgetWide()

    override fun onEnabled(context: android.content.Context) {
        super.onEnabled(context)
        WidgetRefresh.onWidgetAdded(context)
    }
}

class WattWidgetLargeReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WattWidgetLarge()

    override fun onEnabled(context: android.content.Context) {
        super.onEnabled(context)
        WidgetRefresh.onWidgetAdded(context)
    }
}

class WattWidgetSquareReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WattWidgetSquare()

    override fun onEnabled(context: android.content.Context) {
        super.onEnabled(context)
        WidgetRefresh.onWidgetAdded(context)
    }
}
