package com.joyalgeorge.watt.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.joyalgeorge.watt.MainActivity
import com.joyalgeorge.watt.domain.WidgetBar
import com.joyalgeorge.watt.domain.WidgetFace
import com.joyalgeorge.watt.domain.WidgetFaces
import com.joyalgeorge.watt.domain.WidgetSize

/**
 * One widget class per size, so the launcher's picker really offers four, and each draws the face
 * that fits it. Colours come from the wallpaper on Android 12 and up.
 */
abstract class WattWidgetBase(private val size: WidgetSize) : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = WidgetData.read(context)
        val face = WidgetFaces.face(
            size = size,
            level = data.level,
            pluggedLabel = data.pluggedLabel,
            charging = data.charging,
            timeLeftMin = data.timeLeftMin,
            minutesToFull = data.minutesToFull,
            drainOverall = data.drainOverall,
            lastSampleTs = data.lastSampleTs,
            now = System.currentTimeMillis(),
        )
        val colors = WidgetColors.forContext(context)
        provideContent { GlanceTheme(colors = colors) { Face(face, size) } }
    }

    @Composable
    private fun Face(face: WidgetFace, size: WidgetSize) {
        val box = LocalSize.current
        val padH = if (size == WidgetSize.SMALL) 12.dp else 16.dp
        val padV = if (size == WidgetSize.SMALL) 8.dp else 12.dp
        val colors = GlanceTheme.colors
        val compact = size == WidgetSize.SMALL || size == WidgetSize.WIDE
        Column(
            verticalAlignment = if (compact) Alignment.Top else Alignment.CenterVertically,
            modifier = GlanceModifier
                .then(if (compact) GlanceModifier.fillMaxWidth() else GlanceModifier.fillMaxSize())
                .background(colors.surface)
                .cornerRadius(24.dp)
                .padding(horizontal = padH, vertical = padV)
                .clickable(actionStartActivity<MainActivity>()),
        ) {
            // Title and level share the top row on the short sizes, so the state line cannot run
            // into the bar the way it did in 0.4.0.
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Time left",
                    style = TextStyle(color = colors.onSurfaceVariant, fontSize = 12.sp),
                    modifier = GlanceModifier.defaultWeight(),
                )
                if (compact) {
                    face.levelLabel?.let {
                        Text(text = it, style = TextStyle(color = colors.onSurfaceVariant, fontSize = 11.sp))
                    }
                }
            }
            Spacer(GlanceModifier.height(2.dp))
            if (face.headline == null) {
                Text(
                    text = "Not measured",
                    style = TextStyle(
                        color = colors.onSurfaceVariant,
                        fontSize = if (compact) 17.sp else 21.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
                face.state?.let {
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = it,
                        style = TextStyle(
                            color = colors.onSurfaceVariant,
                            fontSize = if (compact) 10.sp else 11.sp,
                        ),
                    )
                }
                // The short sizes have no room for a track under the reason, and a track at zero
                // would read as "0% left" anyway. The tall sizes keep it, at the bottom of the face.
                if (!compact) {
                    Spacer(GlanceModifier.height(8.dp))
                    Bar(
                        fillWidth = 0.dp,
                        trackWidth = innerWidth(box.width, padH),
                        height = 4.dp,
                        fill = colors.primary,
                        track = colors.surfaceVariant,
                    )
                }
            } else {
                Text(
                    text = face.headline,
                    style = TextStyle(
                        color = colors.onSurface,
                        fontSize = when (size) {
                            WidgetSize.SMALL -> 18.sp
                            WidgetSize.WIDE -> 20.sp
                            WidgetSize.SQUARE -> 22.sp
                            else -> 26.sp
                        },
                        fontWeight = FontWeight.Bold,
                    ),
                )
                if (!compact) {
                    face.state?.let {
                        Spacer(GlanceModifier.height(2.dp))
                        Text(text = it, style = TextStyle(color = colors.onSurfaceVariant, fontSize = 11.sp))
                    }
                }
                if (size == WidgetSize.SQUARE && face.secondaryValue != null) {
                    // Its own line: at 2x2 there is no room for it beside the headline.
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = "${face.secondaryLabel ?: ""} ${face.secondaryValue}",
                        style = TextStyle(color = colors.onSurfaceVariant, fontSize = 11.sp),
                    )
                }
                Spacer(GlanceModifier.height(8.dp))
                val inner = innerWidth(box.width, padH)
                val widths = WidgetBar.widths(face.fraction, inner.value)
                Bar(
                    fillWidth = widths.first.dp,
                    trackWidth = widths.second.dp,
                    height = if (compact) 4.dp else 5.dp,
                    fill = colors.primary,
                    track = colors.surfaceVariant,
                )
            }
        }
    }

    private fun innerWidth(total: Dp, padH: Dp): Dp = (total - padH * 2).coerceAtLeast(0.dp)

    @Composable
    private fun Bar(fillWidth: Dp, trackWidth: Dp, height: Dp, fill: androidx.glance.unit.ColorProvider, track: androidx.glance.unit.ColorProvider) {
        Row(modifier = GlanceModifier.fillMaxWidth().height(height)) {
            if (fillWidth > 0.dp) {
                Box(
                    modifier = GlanceModifier
                        .width(fillWidth)
                        .height(height)
                        .background(fill)
                        .cornerRadius(height / 2),
                ) {}
            }
            if (trackWidth > 0.dp) {
                Box(
                    modifier = GlanceModifier
                        .width(trackWidth)
                        .height(height)
                        .background(track)
                        .cornerRadius(height / 2),
                ) {}
            }
        }
    }
}

/** 2x1: the estimate and the level. */
class WattWidgetSmall : WattWidgetBase(WidgetSize.SMALL)

/** 4x1: the estimate, the level and the bar. */
class WattWidgetWide : WattWidgetBase(WidgetSize.WIDE)

/** 4x2: everything, with room to breathe. */
class WattWidgetLarge : WattWidgetBase(WidgetSize.LARGE)

/** 2x2: the estimate plus time to full, or the drain rate. */
class WattWidgetSquare : WattWidgetBase(WidgetSize.SQUARE)
