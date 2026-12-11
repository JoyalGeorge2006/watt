package com.joyalgeorge.watt.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.joyalgeorge.watt.domain.Tip
import com.joyalgeorge.watt.domain.TipFacts
import com.joyalgeorge.watt.domain.TipPage
import com.joyalgeorge.watt.domain.Tips
import com.joyalgeorge.watt.overlay.OverlayActions
import com.joyalgeorge.watt.ui.WattUi

/** Which tip cards the user has put away, and how to put one away or bring them all back. */
class TipsState(
    val dismissed: Set<String>,
    val dismiss: (String) -> Unit,
    val showAll: () -> Unit,
)

val LocalTips = staticCompositionLocalOf { TipsState(emptySet(), {}, {}) }

/** One tip card: a single line in the app's own voice with the action at the end. */
@Composable
fun TipCard(tip: Tip, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = tip.title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismiss) { Text("Got it") }
        }
    }
}

/**
 * Renders the one tip worth showing on this page, or nothing. A tip steps aside as soon as the page
 * has the measurement it was explaining, and stays away once the user has put it away.
 */
@Composable
fun TipHost(page: TipPage, ui: WattUi, modifier: Modifier = Modifier) {
    val tips = LocalTips.current
    val context = LocalContext.current
    val overlaysAllowed = remember { OverlayActions.canDraw(context) }
    val facts = TipFacts(
        timeLeftMeasured = ui.timeLeftMin != null,
        usageAccessGranted = ui.usageAccessGranted,
        designCapacityKnown = ui.designFromPhone || ui.designOverrideMah != null,
        learnedCharges = ui.learnedCharges,
        overlaysAllowed = overlaysAllowed,
    )
    val tip = Tips.forPage(page, tips.dismissed, facts).firstOrNull() ?: return
    TipCard(
        tip = tip,
        onDismiss = { tips.dismiss(tip.id) },
        modifier = modifier.padding(horizontal = 16.dp),
    )
}
