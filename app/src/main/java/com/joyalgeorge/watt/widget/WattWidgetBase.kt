package com.joyalgeorge.watt.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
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
import androidx.glance.unit.ColorProvider
import com.joyalgeorge.watt.MainActivity
import com.joyalgeorge.watt.domain.WidgetBar
import com.joyalgeorge.watt.domain.WidgetFace
import com.joyalgeorge.watt.domain.WidgetFaces
import com.joyalgeorge.watt.domain.WidgetSize

/**
 * Watt's widget faces, in the Material 3 Expressive treatment he approved: type carries the face,
 * tonal containers separate the zones, corners are generous, and the level is a thick filled block
 * rather than a hairline.
 *
 * One class per size, because each size is composed for its own proportions rather than stretched
 * from another. Colours come from the wallpaper on Android 12 and up.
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
        provideContent {
            GlanceTheme(colors = colors) {
                Box(modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity<MainActivity>())) {
                    when (size) {
                        WidgetSize.SMALL -> GlanceSmall(face)
                        WidgetSize.WIDE -> GlanceWide(face)
                        WidgetSize.SQUARE -> GlanceSquare(face)
                        WidgetSize.LARGE -> GlanceLarge(face)
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- 2x1: the glance

    @Composable
    private fun GlanceSmall(face: WidgetFace) {
        val c = GlanceTheme.colors
        val box = LocalSize.current
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(c.primaryContainer)
                .cornerRadius(28.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "TIME LEFT",
                    style = TextStyle(color = c.onPrimaryContainer, fontSize = 10.sp),
                    modifier = GlanceModifier.defaultWeight(),
                )
                face.levelLabel?.let {
                    Text(
                        text = it,
                        style = TextStyle(
                            color = c.onPrimaryContainer,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
            Spacer(GlanceModifier.height(1.dp))
            if (face.headline == null) {
                Text(
                    text = "Not measured",
                    style = TextStyle(color = c.onPrimaryContainer, fontSize = 17.sp, fontWeight = FontWeight.Medium),
                )
            } else {
                Text(
                    text = face.headline,
                    style = TextStyle(color = c.onPrimaryContainer, fontSize = 26.sp, fontWeight = FontWeight.Bold),
                )
            }
            Spacer(GlanceModifier.defaultWeight())
            ThickTrack(
                fraction = face.fraction,
                total = (box.width - 24.dp).coerceAtLeast(20.dp),
                height = 6.dp,
                track = c.primary,
                fill = c.onPrimaryContainer,
            )
        }
    }

    // ---------------------------------------------------------------- 4x1: the status row

    @Composable
    private fun GlanceWide(face: WidgetFace) {
        val c = GlanceTheme.colors
        val box = LocalSize.current
        val gap = 6.dp
        val left = ((box.width - gap) * 0.66f).coerceAtLeast(60.dp)
        val right = (box.width - gap - left).coerceAtLeast(40.dp)
        Row(modifier = GlanceModifier.fillMaxSize()) {
            Column(
                modifier = GlanceModifier
                    .width(left)
                    .fillMaxHeight()
                    .background(c.primaryContainer)
                    .cornerRadius(28.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(text = "TIME LEFT", style = TextStyle(color = c.onPrimaryContainer, fontSize = 10.sp))
                Spacer(GlanceModifier.height(1.dp))
                Text(
                    text = face.headline ?: "Not measured",
                    style = TextStyle(
                        color = c.onPrimaryContainer,
                        fontSize = if (face.headline == null) 17.sp else 32.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
            Spacer(GlanceModifier.width(gap))
            Column(
                modifier = GlanceModifier
                    .width(right)
                    .fillMaxHeight()
                    .background(c.secondaryContainer)
                    .cornerRadius(28.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(text = "LEVEL", style = TextStyle(color = c.onSecondaryContainer, fontSize = 10.sp))
                Spacer(GlanceModifier.height(1.dp))
                Text(
                    text = face.levelLabel?.removeSuffix(" left") ?: "—",
                    style = TextStyle(
                        color = c.onSecondaryContainer,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Spacer(GlanceModifier.defaultWeight())
                ThickTrack(
                    fraction = face.fraction,
                    total = (right - 28.dp).coerceAtLeast(20.dp),
                    height = 6.dp,
                    track = c.outline,
                    fill = c.primary,
                )
            }
        }
    }

    // ---------------------------------------------------------------- 2x2: the pocket panel

    @Composable
    private fun GlanceSquare(face: WidgetFace) {
        val c = GlanceTheme.colors
        val box = LocalSize.current
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(c.background)
                .cornerRadius(28.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "TIME LEFT",
                    style = TextStyle(color = c.onSurfaceVariant, fontSize = 10.sp),
                    modifier = GlanceModifier.defaultWeight(),
                )
                face.levelLabel?.let {
                    Text(
                        text = it,
                        style = TextStyle(color = c.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    )
                }
            }
            Spacer(GlanceModifier.height(2.dp))
            Text(
                text = face.headline ?: "Not measured",
                style = TextStyle(
                    color = c.onSurface,
                    fontSize = if (face.headline == null) 19.sp else 40.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Spacer(GlanceModifier.defaultWeight())
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(c.primaryContainer)
                    .cornerRadius(20.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(
                    text = face.secondaryValue?.let { "${face.secondaryLabel ?: ""} $it" }
                        ?: face.state
                        ?: "no rate measured",
                    style = TextStyle(color = c.onPrimaryContainer, fontSize = 11.sp),
                )
                Spacer(GlanceModifier.height(8.dp))
                ThickTrack(
                    fraction = face.fraction,
                    total = (box.width - 56.dp).coerceAtLeast(20.dp),
                    height = 14.dp,
                    track = c.onPrimaryContainer,
                    fill = c.primary,
                )
            }
        }
    }

    // ---------------------------------------------------------------- 4x2: the composed one

    @Composable
    private fun GlanceLarge(face: WidgetFace) {
        val c = GlanceTheme.colors
        val box = LocalSize.current
        val gap = 6.dp
        val left = ((box.width - gap) * 0.58f).coerceAtLeast(80.dp)
        val right = (box.width - gap - left).coerceAtLeast(60.dp)
        Row(modifier = GlanceModifier.fillMaxSize()) {
            Column(
                modifier = GlanceModifier
                    .width(left)
                    .fillMaxHeight()
                    .background(c.background)
                    .cornerRadius(28.dp)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
            ) {
                Text(text = "TIME LEFT", style = TextStyle(color = c.onSurfaceVariant, fontSize = 11.sp))
                Spacer(GlanceModifier.height(2.dp))
                Text(
                    text = face.headline ?: "Not measured",
                    style = TextStyle(
                        color = c.onSurface,
                        fontSize = if (face.headline == null) 21.sp else 52.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                face.state?.let {
                    Spacer(GlanceModifier.height(4.dp))
                    Text(text = it, style = TextStyle(color = c.onSurfaceVariant, fontSize = 12.sp))
                }
                Spacer(GlanceModifier.defaultWeight())
                Text(
                    text = face.secondaryValue?.let { "${face.secondaryLabel ?: ""} $it" } ?: "",
                    style = TextStyle(color = c.onSurfaceVariant, fontSize = 11.sp),
                )
            }
            Spacer(GlanceModifier.width(gap))
            Column(
                modifier = GlanceModifier
                    .width(right)
                    .fillMaxHeight()
                    .background(c.primaryContainer)
                    .cornerRadius(28.dp)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            ) {
                Text(text = "LEVEL", style = TextStyle(color = c.onPrimaryContainer, fontSize = 11.sp))
                Spacer(GlanceModifier.height(2.dp))
                Text(
                    text = face.levelLabel?.removeSuffix(" left") ?: "—",
                    style = TextStyle(
                        color = c.onPrimaryContainer,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Spacer(GlanceModifier.defaultWeight())
                LevelGauge(fraction = face.fraction, track = c.onPrimaryContainer, fill = c.primary)
            }
        }
    }

    // ---------------------------------------------------------------- pieces

    /** A thick rounded track with the level filled from the left, never a hairline. */
    @Composable
    private fun ThickTrack(
        fraction: Float?,
        total: androidx.compose.ui.unit.Dp,
        height: androidx.compose.ui.unit.Dp,
        track: ColorProvider,
        fill: ColorProvider,
    ) {
        val widths = WidgetBar.widths(fraction, total.value)
        Row(modifier = GlanceModifier.fillMaxWidth().height(height)) {
            if (widths.first > 0f) {
                Box(
                    modifier = GlanceModifier
                        .width(widths.first.dp)
                        .height(height)
                        .background(fill)
                        .cornerRadius(height / 2),
                ) {}
            }
            if (widths.second > 0f) {
                Box(
                    modifier = GlanceModifier
                        .width(widths.second.dp)
                        .height(height)
                        .background(track)
                        .cornerRadius(height / 2),
                ) {}
            }
        }
    }

    /** The level as a vertical gauge filled from the bottom, the way the 4x2 mockup draws it. */
    @Composable
    private fun LevelGauge(fraction: Float?, track: ColorProvider, fill: ColorProvider) {
        val level = (fraction ?: 0f).coerceIn(0f, 1f)
        Box(
            modifier = GlanceModifier
                .width(20.dp)
                .height(60.dp)
                .background(track)
                .cornerRadius(10.dp),
            contentAlignment = Alignment.BottomStart,
        ) {
            if (level > 0f) {
                Box(
                    modifier = GlanceModifier
                        .width(20.dp)
                        .height((60f * level).dp)
                        .background(fill)
                        .cornerRadius(10.dp),
                ) {}
            }
        }
    }
}

/** 2x1: the estimate and the level. */
class WattWidgetSmall : WattWidgetBase(WidgetSize.SMALL)

/** 4x1: the estimate, the level and the track. */
class WattWidgetWide : WattWidgetBase(WidgetSize.WIDE)

/** 4x2: the composed face. */
class WattWidgetLarge : WattWidgetBase(WidgetSize.LARGE)

/** 2x2: the estimate plus the drain rate. */
class WattWidgetSquare : WattWidgetBase(WidgetSize.SQUARE)
