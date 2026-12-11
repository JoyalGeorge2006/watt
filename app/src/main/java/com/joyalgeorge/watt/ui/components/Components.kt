package com.joyalgeorge.watt.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.material3.LinearWavyProgressIndicator
import com.joyalgeorge.watt.domain.EstimateConfidence
import com.joyalgeorge.watt.domain.PartialSet
import com.joyalgeorge.watt.domain.label
import com.joyalgeorge.watt.ui.overlays.LocalWattMenu

@Composable
fun WattHeader(
    title: String,
    supporting: String?,
    onSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (supporting != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val menu = LocalWattMenu.current
        if (menu != null) {
            Spacer(Modifier.width(8.dp))
            menu()
        }
        if (onSettings != null) {
            Spacer(Modifier.width(8.dp))
            FilledIconButton(
                onClick = onSettings,
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = "Settings" },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
fun BackHeader(
    title: String,
    supporting: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        FilledIconButton(
            onClick = onBack,
            modifier = Modifier
                .size(48.dp)
                .semantics { contentDescription = "Back" },
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (supporting != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun WattCard(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(20.dp)) { content() }
    }
}

@Composable
fun SectionLabel(text: String, trailing: String? = null, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun WavyBar(progress: Float, modifier: Modifier = Modifier) {
    val clamped = progress.coerceIn(0f, 1f)
    LinearWavyProgressIndicator(
        progress = { clamped },
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.outlineVariant,
        stroke = Stroke(width = 6.dp.value * 2.2f, cap = StrokeCap.Round),
        trackStroke = Stroke(width = 6.dp.value * 2.2f, cap = StrokeCap.Round),
        gapSize = 0.dp,
        stopSize = 0.dp,
        wavelength = 34.dp,
        amplitude = { 1f },
    )
}

@Composable
fun PillChip(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun NotMeasured(text: String = "Not measured yet", modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/**
 * The one way Watt puts a figure it does not have: the same two words in the place the number would
 * go, then the app's own reason underneath. No dash, no zero, no blank space, and no number that
 * nothing measured. Every card that can lack a value uses this, so "not measured" reads the same
 * everywhere and means the same thing.
 */
@Composable
fun UnmeasuredValue(
    reason: String? = null,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Column(modifier) {
        Text(
            text = "Not measured",
            style = if (compact) {
                MaterialTheme.typography.titleMedium
            } else {
                MaterialTheme.typography.displayMedium
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (reason != null) {
            Spacer(Modifier.height(6.dp))
            NotMeasured(reason)
        }
    }
}

/**
 * A labelled figure that may not be there. Measured renders as the number it is; unmeasured renders
 * as the standard "Not measured" with its reason, in the same slot, at the same size.
 */
@Composable
fun StatValue(
    label: String,
    value: String?,
    unit: String? = null,
    reason: String? = null,
    modifier: Modifier = Modifier,
) {
    if (value != null) {
        StatBlock(label = label, value = value, unit = unit, modifier = modifier)
    } else {
        Column(modifier = modifier) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Not measured",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (reason != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** "± 9% · medium confidence", or just the level when the estimate carries no measured spread. */
fun confidenceChipText(confidence: EstimateConfidence): String {
    val spread = confidence.spreadPct
    return if (spread != null && spread.isFinite() && spread > 0.0) {
        String.format(java.util.Locale.US, "± %.0f%% · %s", spread, confidence.label)
    } else {
        confidence.label
    }
}

/** The chip alone, for a column too narrow to carry the history behind it. */
@Composable
fun ConfidenceChip(confidence: EstimateConfidence?, modifier: Modifier = Modifier) {
    if (confidence == null) return
    PillChip(text = confidenceChipText(confidence), modifier = modifier)
}

/**
 * The confidence beside an estimate: the level and its measured spread, with the history it was
 * counted from right beside it. Every estimate on screen carries one.
 */
@Composable
fun ConfidenceLine(confidence: EstimateConfidence?, modifier: Modifier = Modifier) {
    if (confidence == null) return
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        PillChip(text = confidenceChipText(confidence))
        if (confidence.basis.isNotBlank()) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = confidence.basis,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * How much of a card's set of figures is measured. A card with two of three says so and names the
 * one that is missing; a card with all three says nothing extra.
 */
@Composable
fun PartialNote(partial: PartialSet, missing: String? = null, modifier: Modifier = Modifier) {
    if (partial.isComplete) return
    val head = if (partial.isEmpty) "Nothing here is measured yet." else "${partial.count}."
    NotMeasured(
        text = listOfNotNull(head, missing).joinToString(" "),
        modifier = modifier,
    )
}

/** 16dp track, pill thumb, stop dot at the end: the expressive slider from the mockups. */
@Composable
fun WattSlider(
    value: Int,
    valueRange: IntRange,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val range = valueRange.first.toFloat()..valueRange.last.toFloat()
    val state = remember { SliderState(value.toFloat(), 0, range) }
    state.value = value.toFloat()
    Slider(
        state = state,
        onValueChange = { onValueChange(it.toInt()) },
        modifier = modifier.fillMaxWidth(),
        colors = SliderDefaultsColors(),
        thumb = {
            Box(
                Modifier
                    .width(6.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.onSurface),
            )
        },
        track = { sliderState ->
            val fraction = ((sliderState.value - range.start) / (range.endInclusive - range.start))
                .coerceIn(0f, 1f)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(30.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                )
                Box(
                    Modifier
                        .fillMaxWidth(fraction)
                        .height(16.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primary),
                )
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant),
                )
            }
        },
    )
}

@Composable
private fun SliderDefaultsColors() = androidx.compose.material3.SliderDefaults.colors(
    thumbColor = Color.Transparent,
    activeTrackColor = Color.Transparent,
    inactiveTrackColor = Color.Transparent,
    activeTickColor = Color.Transparent,
    inactiveTickColor = Color.Transparent,
)

/** Filled split button: the main action plus a chevron for the other option. */
@Composable
fun SplitAction(
    label: String,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SplitButtonLayout(
        modifier = modifier.fillMaxWidth(),
        leadingButton = {
            Button(
                onClick = onPrimary,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge)
            }
        },
        trailingButton = {
            FilledIconButton(
                onClick = onSecondary,
                modifier = Modifier.size(56.dp),
                shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 28.dp, bottomEnd = 28.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            ) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "More export options")
            }
        },
    )
}

/** Connected segmented group: one outline, the selected segment filled. */
@Composable
fun SegmentedGroup(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(modifier = Modifier.height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            options.forEachIndexed { index, option ->
                val selected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(
                            when {
                                selected -> RoundedCornerShape(50)
                                index == 0 -> RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp)
                                index == options.lastIndex -> RoundedCornerShape(topEnd = 50.dp, bottomEnd = 50.dp)
                                else -> RoundedCornerShape(0.dp)
                            }
                        )
                        .background(
                            if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                        )
                        .clickable { onSelect(index) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                if (!selected && index < options.lastIndex && !(index + 1 == selectedIndex)) {
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(24.dp)
                            .background(MaterialTheme.colorScheme.outline),
                    )
                }
            }
        }
    }
}

@Composable
fun StatBlock(label: String, value: String, unit: String? = null, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (unit != null) {
                Spacer(Modifier.width(4.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
        }
    }
}

@Composable
fun SettingsRow(
    title: String,
    value: String?,
    onClick: (() -> Unit)? = null,
    destructive: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (value != null) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(10.dp))
        }
        if (onClick != null) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun RowDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

enum class WattDestination(val label: String) {
    NOW("Now"),
    HEALTH("Health"),
    USE("Use"),
    CHARGE("Charge"),
}

@Composable
fun WattNavBar(selected: WattDestination, onSelect: (WattDestination) -> Unit) {
    Column {
        // A short fade so a line of content at the fold dissolves into the bar instead of being sliced.
        Box(
            Modifier
                .fillMaxWidth()
                .height(22.dp)
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.background.copy(alpha = 0f),
                            MaterialTheme.colorScheme.surfaceContainerLow,
                        )
                    )
                ),
        )
        WattNavBarItems(selected, onSelect)
    }
}

@Composable
private fun WattNavBarItems(selected: WattDestination, onSelect: (WattDestination) -> Unit) {
    ShortNavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        WattDestination.entries.forEach { destination ->
            ShortNavigationBarItem(
                selected = destination == selected,
                onClick = { onSelect(destination) },
                icon = { NavGlyph(destination, tint = MaterialTheme.colorScheme.onSurface) },
                label = if (destination == selected) {
                    { Text(destination.label) }
                } else {
                    null
                },
            )
        }
    }
}

@Composable
fun QuietHoursChip(startMinutes: Int, endMinutes: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavGlyph(WattDestination.CHARGE, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Quiet hours " + com.joyalgeorge.watt.domain.Format.hourMinuteRange(startMinutes, endMinutes),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun CenterText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun Space(height: Int) = Spacer(Modifier.height(height.dp))

@Composable
fun FillRow(spacing: Int = 12, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.dp),
        verticalAlignment = Alignment.Top,
        content = content,
    )
}

@Composable
fun Emphasis(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    )
}


/** The four destinations, drawn as line glyphs so the nav matches the mockups without an icon pack. */
@Composable
fun NavGlyph(
    destination: WattDestination,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    Canvas(modifier = modifier.size(24.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        when (destination) {
            WattDestination.NOW -> {
                val p = Path().apply {
                    moveTo(w * 0.58f, h * 0.08f)
                    lineTo(w * 0.26f, h * 0.56f)
                    lineTo(w * 0.47f, h * 0.56f)
                    lineTo(w * 0.42f, h * 0.94f)
                    lineTo(w * 0.74f, h * 0.44f)
                    lineTo(w * 0.53f, h * 0.44f)
                    close()
                }
                drawPath(p, tint)
            }
            WattDestination.HEALTH -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.08f, h * 0.16f),
                    size = Size(w * 0.84f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                    style = stroke,
                )
                val p = Path().apply {
                    moveTo(w * 0.24f, h * 0.62f)
                    lineTo(w * 0.40f, h * 0.40f)
                    lineTo(w * 0.56f, h * 0.62f)
                    lineTo(w * 0.76f, h * 0.32f)
                }
                drawPath(p, tint, style = stroke)
            }
            WattDestination.USE -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.10f)
                    cubicTo(w * 0.50f, h * 0.10f, w * 0.20f, h * 0.46f, w * 0.20f, h * 0.64f)
                    cubicTo(w * 0.20f, h * 0.84f, w * 0.33f, h * 0.94f, w * 0.50f, h * 0.94f)
                    cubicTo(w * 0.67f, h * 0.94f, w * 0.80f, h * 0.84f, w * 0.80f, h * 0.64f)
                    cubicTo(w * 0.80f, h * 0.46f, w * 0.50f, h * 0.10f, w * 0.50f, h * 0.10f)
                    close()
                }
                drawPath(p, tint, style = stroke)
            }
            WattDestination.CHARGE -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.10f, h * 0.22f),
                    size = Size(w * 0.66f, h * 0.56f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = stroke,
                )
                drawLine(tint, Offset(w * 0.80f, h * 0.40f), Offset(w * 0.88f, h * 0.40f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.80f, h * 0.60f), Offset(w * 0.88f, h * 0.60f), stroke.width, StrokeCap.Round)
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.32f)
                    lineTo(w * 0.38f, h * 0.52f)
                    lineTo(w * 0.47f, h * 0.52f)
                    lineTo(w * 0.44f, h * 0.70f)
                    lineTo(w * 0.56f, h * 0.50f)
                    lineTo(w * 0.47f, h * 0.50f)
                    close()
                }
                drawPath(p, tint)
            }
        }
    }
}
