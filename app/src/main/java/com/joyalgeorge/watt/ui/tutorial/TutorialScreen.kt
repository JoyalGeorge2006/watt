package com.joyalgeorge.watt.ui.tutorial

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.joyalgeorge.watt.domain.Tutorial
import com.joyalgeorge.watt.domain.TutorialStep
import com.joyalgeorge.watt.ui.components.WattCard
import com.joyalgeorge.watt.ui.components.WavyBar

/**
 * The tutorial, one step at a time. The step that introduces the overlays asks for the permission
 * where it is explained, and says plainly when it has not been granted.
 */
@Composable
fun TutorialScreen(
    steps: List<TutorialStep>,
    canDrawOverlays: Boolean,
    onRequestOverlays: () -> Unit,
    onDone: () -> Unit,
) {
    var index by remember { mutableStateOf(0) }
    if (steps.isEmpty()) {
        onDone()
        return
    }
    val step = steps[index.coerceIn(0, steps.lastIndex)]

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = padding.calculateTopPadding() + 12.dp,
                    bottom = padding.calculateBottomPadding() + 20.dp,
                    start = 20.dp,
                    end = 20.dp,
                ),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Tutorial",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${index + 1} of ${steps.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onDone) { Text("Skip") }
            }
            Spacer(Modifier.height(10.dp))
            WavyBar(progress = Tutorial.progress(index))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Spacer(Modifier.height(28.dp))
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = step.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (step.note != null) {
                    Spacer(Modifier.height(18.dp))
                    WattCard {
                        Text(
                            text = step.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                if (step.asksForOverlays) {
                    Spacer(Modifier.height(18.dp))
                    OverlayPermissionCard(
                        canDrawOverlays = canDrawOverlays,
                        onRequestOverlays = onRequestOverlays,
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (index > 0) {
                    TextButton(onClick = { index -= 1 }) { Text("Back") }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        if (Tutorial.isLast(index)) onDone() else index += 1
                    },
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(
                        text = if (Tutorial.isLast(index)) "Start measuring" else "Next",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun OverlayPermissionCard(canDrawOverlays: Boolean, onRequestOverlays: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Display over other apps",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (canDrawOverlays) {
                    "Allowed. The overlays can be drawn when you switch one on."
                } else {
                    "Not allowed. Every overlay stays off until you allow this, and Watt will say so " +
                        "instead of drawing nothing."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!canDrawOverlays) {
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onRequestOverlays,
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                ) {
                    Text("Allow", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
