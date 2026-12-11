package com.joyalgeorge.watt.ui.overlays

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.joyalgeorge.watt.WattApp
import com.joyalgeorge.watt.domain.OverlayId
import com.joyalgeorge.watt.domain.OverlayInterval
import com.joyalgeorge.watt.domain.OverlaySize
import com.joyalgeorge.watt.overlay.OverlayActions
import com.joyalgeorge.watt.service.OverlayService

/** What the menu and the overlay settings need to know. Built by [OverlayMenuController]. */
data class OverlayUiState(
    val enabled: Map<OverlayId, Boolean> = OverlayId.entries.associateWith { false },
    val canDrawOverlays: Boolean = false,
    val failure: String? = null,
) {
    fun enabled(id: OverlayId): Boolean = enabled[id] ?: false
}

/** The look of the overlays, as the user set it. */
data class OverlayLook(
    val size: OverlaySize = OverlaySize.REGULAR,
    val interval: OverlayInterval = OverlayInterval.NORMAL,
    val showLabels: Boolean = true,
)

/** The header menu. Rendered by [com.joyalgeorge.watt.ui.components.WattHeader]. */
val LocalWattMenu = staticCompositionLocalOf<(@Composable () -> Unit)?> { null }

/**
 * Owns the overlay switches. Turning one on without Android's draw-over-other-apps permission opens
 * that screen first; if the user comes back without granting it, the switch stays off and Watt says
 * why rather than drawing nothing and looking broken.
 */
class OverlayMenuController(private val app: WattApp) {

    var enabled by mutableStateOf(OverlayActions.enabled(app))
        private set
    var canDrawOverlays by mutableStateOf(OverlayActions.canDraw(app))
        private set
    var refused by mutableStateOf<OverlayId?>(null)
        private set
    var failure by mutableStateOf<String?>(null)
        private set

    private var pending: OverlayId? = null

    fun state(): OverlayUiState = OverlayUiState(
        enabled = enabled,
        canDrawOverlays = canDrawOverlays,
        failure = failure,
    )

    fun toggle(id: OverlayId, wanted: Boolean, openPermissionScreen: () -> Unit) {
        if (!wanted) {
            OverlayActions.setEnabled(app, id, false)
            refresh()
            return
        }
        if (!OverlayActions.canDraw(app)) {
            pending = id
            openPermissionScreen()
            return
        }
        OverlayActions.setEnabled(app, id, true)
        refresh()
    }

    /** Called when the permission screen closes, whichever way the user decided. */
    fun onPermissionResult() {
        canDrawOverlays = OverlayActions.canDraw(app)
        val waiting = pending
        pending = null
        if (waiting != null) {
            if (canDrawOverlays) {
                OverlayActions.setEnabled(app, waiting, true)
            } else {
                refused = waiting
            }
        }
        refresh()
    }

    fun retryPermission(openPermissionScreen: () -> Unit) {
        refused?.let { pending = it }
        refused = null
        openPermissionScreen()
    }

    fun dismissRefusal() {
        refused = null
    }

    fun refresh() {
        enabled = OverlayActions.enabled(app)
        canDrawOverlays = OverlayActions.canDraw(app)
        failure = OverlayService.lastFailure
    }
}

@Composable
fun WattMenu(
    state: OverlayUiState,
    onToggleOverlay: (OverlayId, Boolean) -> Unit,
    onConfigure: () -> Unit,
    onReplayTutorial: () -> Unit,
    onUnhideTips: () -> Unit,
    tipsShowing: Int,
) {
    var open by remember { mutableStateOf(false) }

    Box {
        FilledIconButton(
            onClick = { open = true },
            modifier = Modifier
                .size(48.dp)
                .semantics { contentDescription = "Menu" },
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Icon(Icons.Filled.MoreVert, contentDescription = null, modifier = Modifier.size(22.dp))
        }

        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            MenuLabel("Overlays")
            OverlayId.entries.forEach { id ->
                OverlayRow(
                    id = id,
                    state = state,
                    onToggle = { wanted -> onToggleOverlay(id, wanted) },
                )
            }
            if (state.failure != null) {
                MenuNote(state.failure)
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            MenuLabel("App")
            DropdownMenuItem(
                text = { Text("Configure the overlay", style = MaterialTheme.typography.bodyLarge) },
                onClick = {
                    open = false
                    onConfigure()
                },
                leadingIcon = {
                    Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(20.dp))
                },
            )
            DropdownMenuItem(
                text = { Text("Replay the tutorial", style = MaterialTheme.typography.bodyLarge) },
                onClick = {
                    open = false
                    onReplayTutorial()
                },
                leadingIcon = {
                    Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(20.dp))
                },
            )
            DropdownMenuItem(
                text = {
                    Column {
                        Text("Unhide tip cards", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = if (tipsShowing == 0) "All tip cards are showing" else "$tipsShowing put away",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                onClick = {
                    open = false
                    onUnhideTips()
                },
            )
        }
    }
}

@Composable
private fun OverlayRow(id: OverlayId, state: OverlayUiState, onToggle: (Boolean) -> Unit) {
    val on = state.enabled(id)
    DropdownMenuItem(
        onClick = { onToggle(!on) },
        text = {
            Column {
                Text(
                    text = id.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (state.canDrawOverlays) {
                        id.corner.label
                    } else {
                        "${id.corner.label} \u00b7 needs display over other apps"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        trailingIcon = { Switch(checked = on, onCheckedChange = null) },
    )
}

@Composable
private fun MenuLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 2.dp),
    )
}

@Composable
private fun MenuNote(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.Warning,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.error,
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

/** Shown when the user came back from the system screen without allowing the permission. */
@Composable
fun PermissionRefusedDialog(id: OverlayId, onRetry: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Overlay not allowed") },
        text = {
            Column {
                Text(
                    "Android did not allow Watt to display over other apps, so the " +
                        id.title.lowercase() + " overlay is still off.",
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Watt will not show a number it cannot measure, and it will not show an overlay " +
                        "Android has blocked. Allow display over other apps to turn it on.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = onRetry) { Text("Allow") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Not now") } },
    )
}
