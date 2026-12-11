package com.joyalgeorge.watt.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable

/** The pages a card can open. Each one is the full account of the figure on the card face. */
enum class WattDetail { TIME_LEFT, TIME_TO_FULL, DRAIN, CAPACITY }

/**
 * One full page per card, reached by tapping that card. It carries what the card face no longer
 * shows: the basis line, the confidence, the history and which parts are missing.
 */
@Composable
fun WattDetailScreen(
    detail: WattDetail,
    ui: com.joyalgeorge.watt.ui.WattUi,
    onBack: () -> Unit,
    onThresholdChange: (Int) -> Unit,
) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        when (detail) {
            WattDetail.TIME_LEFT -> NowScreen(
                ui = ui,
                onSelect = {},
                onSettings = {},
                onThresholdChange = onThresholdChange,
                detail = true,
                onBack = onBack,
            )

            WattDetail.TIME_TO_FULL -> ChargeScreen(
                ui = ui,
                onSelect = {},
                onSettings = {},
                onThresholdChange = onThresholdChange,
                onOpenSession = {},
                onOpenHistory = {},
                onExportCsv = {},
                onExportJson = {},
                detail = true,
                onBack = onBack,
            )

            WattDetail.DRAIN -> UseScreen(
                ui = ui,
                onSelect = {},
                onSettings = {},
                onGrantUsageAccess = {},
                detail = true,
                onBack = onBack,
            )

            WattDetail.CAPACITY -> HealthScreen(
                ui = ui,
                onSelect = {},
                onSettings = {},
                detail = true,
                onBack = onBack,
            )
        }
    }
}
