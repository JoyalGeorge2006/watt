package com.joyalgeorge.watt.domain

/** The four pages that can carry a tip card. */
enum class TipPage(val label: String) {
    NOW("Now"),
    HEALTH("Health"),
    USE("Use"),
    CHARGE("Charge"),
}

data class Tip(val id: String, val page: TipPage, val title: String, val body: String)

/** What a tip needs to know before it is worth showing. Filled from the page's own state. */
data class TipFacts(
    val timeLeftMeasured: Boolean = true,
    val usageAccessGranted: Boolean = true,
    val designCapacityKnown: Boolean = true,
    val learnedCharges: Int = 2,
    val overlaysAllowed: Boolean = true,
)

/**
 * The tip cards. Each one explains something Watt will not guess at, and each one steps aside as
 * soon as the page has the measurement it was talking about.
 */
object Tips {
    const val TIME_LEFT = "time_left_needs_discharge"
    const val OVERLAY_PERMISSION = "overlay_needs_permission"
    const val CAPACITY_CHARGES = "capacity_needs_charges"
    const val DESIGN_CAPACITY = "design_capacity_hidden"
    const val USAGE_ACCESS = "usage_access_needed"
    const val CHARGE_ALARM = "charge_alarm_quiet"

    val all: List<Tip> = listOf(
        Tip(
            id = TIME_LEFT,
            page = TipPage.NOW,
            title = "Time left needs a discharge",
            body = "Watt works out time left from how fast your battery has actually been falling. " +
                "It has not watched a discharge yet, so this says not measured instead of a number.",
        ),
        Tip(
            id = OVERLAY_PERMISSION,
            page = TipPage.NOW,
            title = "Overlays need your permission",
            body = "Current, CPU cores and process CPU can sit on top of other apps. Android only lets " +
                "Watt draw there after you allow display over other apps, so they stay off until you do.",
        ),
        Tip(
            id = CAPACITY_CHARGES,
            page = TipPage.HEALTH,
            title = "Capacity comes from charges",
            body = "Watt reads your battery's real capacity from the charge counter moving during a " +
                "charge. One more full charge is enough to start, and every charge after tightens it.",
        ),
        Tip(
            id = DESIGN_CAPACITY,
            page = TipPage.HEALTH,
            title = "Some phones hide design capacity",
            body = "Android does not publish design capacity on most phones. Set the figure from your " +
                "phone's spec sheet in Settings and wear can be stated as a percentage.",
        ),
        Tip(
            id = USAGE_ACCESS,
            page = TipPage.USE,
            title = "App use needs usage access",
            body = "Foreground time per app comes from Android's usage access. Grant it in Settings and " +
                "this page fills in. Without it Watt shows nothing rather than a guess.",
        ),
        Tip(
            id = CHARGE_ALARM,
            page = TipPage.CHARGE,
            title = "Quiet hours keep the alarm silent",
            body = "The charge alarm still fires inside your quiet hours, it just does not make a sound. " +
                "The window is in Settings.",
        ),
    )

    /** The tips for one page, in their written order, that are relevant and not put away. */
    fun forPage(page: TipPage, dismissed: Set<String>, facts: TipFacts): List<Tip> =
        all.filter { tip -> tip.page == page && tip.id !in dismissed && applies(tip.id, facts) }

    fun applies(id: String, facts: TipFacts): Boolean = when (id) {
        TIME_LEFT -> !facts.timeLeftMeasured
        OVERLAY_PERMISSION -> !facts.overlaysAllowed
        CAPACITY_CHARGES -> facts.learnedCharges < 2
        DESIGN_CAPACITY -> !facts.designCapacityKnown
        USAGE_ACCESS -> !facts.usageAccessGranted
        else -> true
    }
}
