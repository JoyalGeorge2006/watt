package com.joyalgeorge.watt.ui.screens

import androidx.compose.runtime.Composable
import com.joyalgeorge.watt.ui.WattUi
import com.joyalgeorge.watt.ui.components.WattDestination

/**
 * The pages a card can open. Each one is the full account of the figure on the card face: the
 * basis line, the confidence, the history and which parts are missing.
 */
enum class WattDetail(
    val page: WattDestination,
    val title: String,
    val supporting: String,
) {
    TIME_LEFT(WattDestination.NOW, "Time left", "What the estimate is built from"),
    CABLE_OUT(WattDestination.NOW, "Cable out", "The last charge that ended"),
    FULL_BY(WattDestination.NOW, "Time to full", "What the estimate is built from"),
    ALARM(WattDestination.NOW, "Charge alarm", "What stopping here costs the pack"),

    TIME_TO_FULL(WattDestination.CHARGE, "Time to full", "What the estimate is built from"),
    LIVE(WattDestination.CHARGE, "Live", "The raw readings from the phone"),
    TOTALS(WattDestination.CHARGE, "Charge totals", "Where these figures come from"),
    CURVE(WattDestination.CHARGE, "Charge curve", "Power across a charge"),
    SESSIONS(WattDestination.CHARGE, "Recent sessions", "Every charge that ended"),
    DISCHARGED(WattDestination.CHARGE, "Discharged", "Every discharge that ended"),

    DRAIN(WattDestination.USE, "Drain", "How the rate was measured"),
    DRAIN_BY_HOUR(WattDestination.USE, "Drain by hour", "The last 24 hours, hour by hour"),
    USED_BY_SCREEN_STATE(WattDestination.USE, "Used by screen state", "Charge moved in each state"),
    SCREEN_ON_TIME(WattDestination.USE, "Screen on time", "What counts as screen on"),
    SEVEN_DAYS(WattDestination.USE, "Seven days", "The week the estimates use"),
    DEEP_SLEEP(WattDestination.USE, "Deep sleep", "Time asleep against time measured"),
    APPS(WattDestination.USE, "Apps", "Foreground time in the last 24 hours"),

    CAPACITY(WattDestination.HEALTH, "Capacity", "How the figure was measured"),
    EFFICIENCY(WattDestination.HEALTH, "Efficiency", "Level gained per cycle of wear"),
    CAPACITY_PER_CHARGE(WattDestination.HEALTH, "Capacity per charge", "Every charge, measured and rejected"),
    WEAR(WattDestination.HEALTH, "Daily wear", "Wear across the days measured"),
    ADVICE(WattDestination.HEALTH, "Advice", "What would slow the wear"),
    TOP_OFF(WattDestination.HEALTH, "Top off", "Charges that stopped short of full"),
    PLATFORM_HEALTH(WattDestination.HEALTH, "Phone health", "What Android reports itself"),
    WHAT_IT_MEANS(WattDestination.HEALTH, "What it means", "Years to 80% and why"),
    ;

    companion object {
        fun forPage(page: WattDestination): List<WattDetail> = entries.filter { it.page == page }
    }
}

/**
 * One full page per card, reached by tapping that card. It carries what the card face no longer
 * shows: the basis line, the confidence, the history and which parts are missing.
 */
@Composable
fun WattDetailScreen(
    detail: WattDetail,
    ui: WattUi,
    onBack: () -> Unit,
    onThresholdChange: (Int) -> Unit,
) {
    when (detail.page) {
        WattDestination.NOW -> NowScreen(
            ui = ui,
            onSelect = {},
            onSettings = {},
            onThresholdChange = onThresholdChange,
            detail = detail,
            onBack = onBack,
        )

        WattDestination.CHARGE -> ChargeScreen(
            ui = ui,
            onSelect = {},
            onSettings = {},
            onThresholdChange = onThresholdChange,
            onOpenSession = {},
            onOpenHistory = {},
            onExportCsv = {},
            onExportJson = {},
            detail = detail,
            onBack = onBack,
        )

        WattDestination.USE -> UseScreen(
            ui = ui,
            onSelect = {},
            onSettings = {},
            onGrantUsageAccess = {},
            detail = detail,
            onBack = onBack,
        )

        WattDestination.HEALTH -> HealthScreen(
            ui = ui,
            onSelect = {},
            onSettings = {},
            detail = detail,
            onBack = onBack,
        )

        else -> Unit
    }
}
