package com.joyalgeorge.watt.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.joyalgeorge.watt.domain.OverlayId
import com.joyalgeorge.watt.domain.OverlayInterval
import com.joyalgeorge.watt.domain.OverlaySize
import com.joyalgeorge.watt.overlay.OverlayChipView
import com.joyalgeorge.watt.overlay.OverlayReadings
import com.joyalgeorge.watt.overlay.chipState
import com.joyalgeorge.watt.ui.components.BackHeader
import com.joyalgeorge.watt.ui.components.NotMeasured
import com.joyalgeorge.watt.ui.components.RowDivider
import com.joyalgeorge.watt.ui.components.SectionLabel
import com.joyalgeorge.watt.ui.components.SegmentedGroup
import com.joyalgeorge.watt.ui.components.SettingsRow
import com.joyalgeorge.watt.ui.components.WattCard
import com.joyalgeorge.watt.ui.overlays.OverlayLook
import com.joyalgeorge.watt.ui.overlays.OverlayUiState
import com.joyalgeorge.watt.ui.theme.overlayPalette

/**
 * Where the overlays are configured: the permission Android needs, the three switches, how they
 * look, and a preview drawn with the same view the service uses.
 */
@Composable
fun OverlayConfigScreen(
    state: OverlayUiState,
    look: OverlayLook,
    readings: OverlayReadings?,
    onBack: () -> Unit,
    onToggleOverlay: (OverlayId, Boolean) -> Unit,
    onRequestPermission: () -> Unit,
    onLookChange: (OverlayLook) -> Unit,
) {
    val live = readings?.takeIf { System.currentTimeMillis() - it.ts < LIVE_WINDOW_MS }
    val palette = overlayPalette(MaterialTheme.colorScheme)
    val anyOn = OverlayId.entries.any { state.enabled(it) }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                BackHeader(
                    title = "Overlays",
                    supporting = "Drawn over other apps",
                    onBack = onBack,
                )
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel("Permission")
                    SettingsRow(
                        title = "Display over other apps",
                        value = if (state.canDrawOverlays) "Allowed" else "Not allowed",
                        onClick = onRequestPermission,
                    )
                    RowDivider()
                    NotMeasured(
                        if (state.canDrawOverlays) {
                            "Android allows Watt to draw over other apps. An overlay appears as soon as " +
                                "you switch it on."
                        } else {
                            "Android blocks every overlay until you allow this. The switches below stay " +
                                "off, and Watt will not draw a blank or a guess in their place."
                        },
                    )
                }
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel("Switches", trailing = "off by default")
                    OverlayId.entries.forEach { id ->
                        OverlaySwitchRow(
                            id = id,
                            checked = state.enabled(id),
                            onCheckedChange = { onToggleOverlay(id, it) },
                        )
                        if (id != OverlayId.entries.last()) RowDivider()
                    }
                    if (state.failure != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = state.failure,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel("Look")
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Text size",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(10.dp))
                    SegmentedGroup(
                        options = OverlaySize.entries.map { it.label },
                        selectedIndex = OverlaySize.entries.indexOf(look.size),
                        onSelect = { index -> onLookChange(look.copy(size = OverlaySize.entries[index])) },
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Refresh",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(10.dp))
                    SegmentedGroup(
                        options = OverlayInterval.entries.map { it.label },
                        selectedIndex = OverlayInterval.entries.indexOf(look.interval),
                        onSelect = { index -> onLookChange(look.copy(interval = OverlayInterval.entries[index])) },
                    )
                    Spacer(Modifier.height(6.dp))
                    RowDivider()
                    SettingsRow(
                        title = "Labels",
                        value = if (look.showLabels) "On" else "Off",
                        onClick = { onLookChange(look.copy(showLabels = !look.showLabels)) },
                    )
                }
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel("Preview", trailing = if (live != null) "live" else "no reading")
                    Spacer(Modifier.height(10.dp))
                    if (!anyOn) {
                        NotMeasured("No overlay is switched on. The preview fills in when one is.")
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    shape = RoundedCornerShape(24.dp),
                                )
                                .padding(14.dp),
                        ) {
                            OverlayId.entries.forEach { id ->
                                if (!state.enabled(id)) return@forEach
                                val chip = remember(id, live, look.size, look.showLabels) {
                                    chipState(
                                        id = id,
                                        readings = live ?: OverlayReadings.NONE,
                                        size = look.size,
                                        showLabel = look.showLabels,
                                    )
                                }
                                AndroidView(
                                    factory = { context -> OverlayChipView(context) },
                                    update = { view -> view.render(chip, palette) },
                                    modifier = Modifier.align(
                                        when (id) {
                                            OverlayId.CURRENT -> Alignment.BottomStart
                                            OverlayId.CORES -> Alignment.BottomEnd
                                            OverlayId.PROCESS -> Alignment.TopEnd
                                        },
                                    ),
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        NotMeasured(
                            if (live != null) {
                                "This is what the overlay draws, with the reading from the last refresh."
                            } else {
                                "Nothing has been measured in the last few seconds, so the preview shows " +
                                    "not measured rather than an old number."
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlaySwitchRow(id: OverlayId, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = id.title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${id.corner.label} \u00b7 ${id.detail}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private const val LIVE_WINDOW_MS = 15_000L
