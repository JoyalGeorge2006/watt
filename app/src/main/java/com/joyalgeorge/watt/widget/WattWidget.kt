package com.joyalgeorge.watt.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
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
import com.joyalgeorge.watt.WattApp
import com.joyalgeorge.watt.domain.WidgetFace
import com.joyalgeorge.watt.domain.WidgetFaces
import com.joyalgeorge.watt.domain.WidgetSize

/**
 * Watt's home-screen widget: the same estimate the app leads with, at four sizes, from the same
 * numbers. It never invents a figure: with nothing measured it says so, and a figure that has gone
 * stale says when it was read.
 */
class WattWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(SIZES)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = WattApp.from(context)
        val ui = runCatching { app.repository.ui() }.getOrNull()
        val now = System.currentTimeMillis()
        val faces = WidgetSize.entries.associateWith { size ->
            WidgetFaces.face(
                size = size,
                level = ui?.level,
                pluggedLabel = ui?.pluggedLabel,
                timeLeftMin = ui?.timeLeftMin,
                minutesToFull = ui?.minutesToFull,
                drainOverall = ui?.drainOverall,
                lastSampleTs = ui?.lastSampleTs,
                now = now,
            )
        }
        provideContent { Face(faces) }
    }

    @Composable
    private fun Face(faces: Map<WidgetSize, WidgetFace>) {
        val size = LocalSize.current
        val key = when {
            size.height < 70.dp && size.width < 200.dp -> WidgetSize.SMALL
            size.height < 70.dp -> WidgetSize.WIDE
            size.width < 200.dp -> WidgetSize.WIDE
            size.height >= 150.dp && size.width >= 250.dp -> WidgetSize.SQUARE
            else -> WidgetSize.LARGE
        }
        val face = faces.getValue(key)
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(Color(0xFF1E1E22)))
                .cornerRadius(28.dp)
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .clickable(actionStartActivity<MainActivity>()),
        ) {
            Text(
                text = "Time left",
                style = TextStyle(
                    color = ColorProvider(Color(0xFFA8A49C)),
                    fontSize = 13.sp,
                ),
            )
            Spacer(GlanceModifier.height(4.dp))
            if (face.headline == null) {
                Text(
                    text = "Not measured",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFA8A49C)),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
                face.state?.let {
                    Spacer(GlanceModifier.height(4.dp))
                    Text(
                        text = it,
                        style = TextStyle(color = ColorProvider(Color(0xFF7E7C78)), fontSize = 12.sp),
                    )
                }
                Spacer(GlanceModifier.height(10.dp))
                // A dim track and no fill: a flat line at zero would read as "0% left".
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(ColorProvider(Color(0xFF34343A)))
                        .cornerRadius(2.dp),
                ) {}
            } else {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = face.headline,
                        style = TextStyle(
                            color = ColorProvider(Color(0xFFEEEAE2)),
                            fontSize = if (key == WidgetSize.SMALL) 20.sp else 30.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        modifier = GlanceModifier.defaultWeight(),
                    )
                    if (face.secondaryValue != null) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = face.secondaryLabel ?: "",
                                style = TextStyle(color = ColorProvider(Color(0xFFA8A49C)), fontSize = 11.sp),
                            )
                            Text(
                                text = face.secondaryValue,
                                style = TextStyle(
                                    color = ColorProvider(Color(0xFFEEEAE2)),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                            )
                        }
                    }
                }
                face.state?.let {
                    Spacer(GlanceModifier.height(3.dp))
                    Text(
                        text = it,
                        style = TextStyle(color = ColorProvider(Color(0xFFA8A49C)), fontSize = 12.sp),
                    )
                }
                face.fraction?.let { fraction ->
                    Spacer(GlanceModifier.height(8.dp))
                    val track = (size.width - 36.dp).coerceAtLeast(40.dp)
                    Row(modifier = GlanceModifier.fillMaxWidth().height(4.dp)) {
                        if (fraction > 0f) {
                            Box(
                                modifier = GlanceModifier
                                    .width(track * fraction)
                                    .height(4.dp)
                                    .background(ColorProvider(Color(0xFFF2B457)))
                                    .cornerRadius(2.dp),
                            ) {}
                        }
                        Box(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .height(4.dp)
                                .background(ColorProvider(Color(0xFF3A3A40)))
                                .cornerRadius(2.dp),
                        ) {}
                    }
                }
            }
            Spacer(GlanceModifier.height(0.dp).width(0.dp))
        }
    }

    companion object {
        /** 2x1, 4x1, 4x2 and 2x2 on a Pixel launcher. */
        val SIZES = setOf(
            DpSize(120.dp, 56.dp),
            DpSize(250.dp, 56.dp),
            DpSize(250.dp, 120.dp),
            DpSize(120.dp, 120.dp),
        )
    }
}
