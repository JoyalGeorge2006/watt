package com.joyalgeorge.watt.domain

/**
 * One page of the tutorial. [asksForOverlays] marks the step where Android's draw-over-other-apps
 * permission is asked for, because the overlays are useless without it and Watt says so plainly.
 */
data class TutorialStep(
    val title: String,
    val body: String,
    val note: String? = null,
    val asksForOverlays: Boolean = false,
)

/** The tutorial, in the app's own voice: what it measures, what it will not guess, what stays local. */
object Tutorial {
    val steps: List<TutorialStep> = listOf(
        TutorialStep(
            title = "Watt measures, it does not guess",
            body = "Every number here comes from your phone. The battery service reports level, " +
                "current, voltage, temperature and the charge counter, and Watt records them as it goes.",
            note = "When the phone reports nothing, the page says not measured.",
        ),
        TutorialStep(
            title = "The charge counter is the ruler",
            body = "Capacity, cycles and charge speed all come from the charge counter moving. That is " +
                "why the first figures take a charge or two to appear, and why they get tighter the " +
                "longer Watt runs.",
        ),
        TutorialStep(
            title = "Time left needs a discharge",
            body = "Time left is how fast your battery has actually been falling, not a formula. Watt " +
                "needs to watch a discharge before it can give you a rate.",
        ),
        TutorialStep(
            title = "Overlays sit on top of other apps",
            body = "Battery current sits in the bottom left, CPU cores in the bottom right and Watt's " +
                "own process CPU in the top right. They are off until you turn one on in the menu.",
            note = "Android needs display over other apps before anything can be drawn there. Refuse it " +
                "and the overlays stay off. Watt will not pretend they are on.",
            asksForOverlays = true,
        ),
        TutorialStep(
            title = "Nothing leaves the phone",
            body = "Watt has no internet permission. Samples, sessions and exports stay on this device, " +
                "and the only way out is a file you export yourself.",
        ),
    )

    fun progress(index: Int): Float = ((index + 1).toFloat() / steps.size.toFloat()).coerceIn(0f, 1f)

    fun isLast(index: Int): Boolean = index >= steps.lastIndex
}
