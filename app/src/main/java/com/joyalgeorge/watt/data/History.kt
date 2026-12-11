package com.joyalgeorge.watt.data

import com.joyalgeorge.watt.domain.rollup.DailyRollup
import com.joyalgeorge.watt.ui.SessionRow

/**
 * How much of the stored history the Charge page shows. 150 cards is the page's budget; everything
 * older stays in the database and is reachable from the history screen. The counts here are what the
 * page prints, so what it shows and what exists are both on screen.
 */
object History {

    const val CARDS = 150

    fun shown(total: Int): Int = if (total <= CARDS) total else CARDS

    fun older(total: Int): Int = if (total <= CARDS) 0 else total - CARDS

    /** "showing 150 of 412" while there is more, "412 stored" when everything is on the page. */
    fun label(shown: Int, total: Int): String = when {
        total <= 0 -> "nothing stored"
        shown >= total -> "$total stored"
        else -> "showing $shown of $total"
    }
}

/** Everything the history screen needs: the sessions the Charge page does not show, plus the days. */
data class HistoryPage(
    val rows: List<SessionRow>,
    val total: Int,
    val rollups: List<DailyRollup>,
)
