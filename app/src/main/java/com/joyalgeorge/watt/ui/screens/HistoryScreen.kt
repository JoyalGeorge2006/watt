package com.joyalgeorge.watt.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.joyalgeorge.watt.data.History
import com.joyalgeorge.watt.domain.Units
import com.joyalgeorge.watt.domain.rollup.DailyRollup
import com.joyalgeorge.watt.domain.rollup.RollupText
import com.joyalgeorge.watt.ui.SessionRow
import com.joyalgeorge.watt.ui.components.BackHeader
import com.joyalgeorge.watt.ui.components.NotMeasured
import com.joyalgeorge.watt.ui.components.RowDivider
import com.joyalgeorge.watt.ui.components.SectionLabel
import com.joyalgeorge.watt.ui.components.WattCard

/** How many stored days the history page prints before it says it is showing a part of them. */
private const val DAYS_SHOWN = 60

/**
 * The sessions the Charge page does not show, plus the days Watt kept for them. Nothing here is a
 * summary of a session: each row is the measurement that was written down when the samples behind it
 * were still on the phone.
 */
@Composable
fun HistoryScreen(
    rows: List<SessionRow>,
    rollups: List<DailyRollup>,
    total: Int,
    loading: Boolean,
    units: Units = Units.MILLIAMP,
    onBack: () -> Unit,
    onOpenSession: (SessionRow) -> Unit,
) {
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
                    title = "History",
                    supporting = when {
                        loading -> "Reading what is stored"
                        total == 0 -> "Nothing stored yet"
                        else -> "$total sessions stored, ${rows.size} of them older than the Charge page"
                    },
                    onBack = onBack,
                )
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel(
                        text = "Daily totals",
                        trailing = if (rollups.size > DAYS_SHOWN) {
                            "showing $DAYS_SHOWN of ${rollups.size}"
                        } else if (rollups.isNotEmpty()) {
                            "${rollups.size} days"
                        } else {
                            null
                        },
                    )
                    Spacer(Modifier.height(4.dp))
                    if (loading) {
                        Spacer(Modifier.height(8.dp))
                        NotMeasured("Reading the days Watt stored.")
                    } else if (rollups.isEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        NotMeasured("No day stored yet. The rollup job writes one as soon as a day has samples.")
                    } else {
                        rollups.take(DAYS_SHOWN).forEachIndexed { index, rollup ->
                            RollupRow(rollup)
                            if (index < minOf(rollups.size, DAYS_SHOWN) - 1) RowDivider()
                        }
                    }
                }
            }
            item {
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionLabel(
                        text = "Older sessions",
                        trailing = when {
                            loading -> null
                            rows.isEmpty() -> null
                            else -> "${rows.size} kept"
                        },
                    )
                    Spacer(Modifier.height(4.dp))
                    if (loading) {
                        Spacer(Modifier.height(8.dp))
                        NotMeasured("Reading the sessions Watt stored.")
                    } else if (rows.isEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        NotMeasured("No older sessions. Everything recorded so far fits on the Charge page.")
                    } else {
                        Spacer(Modifier.height(8.dp))
                        NotMeasured("These sessions are older than the ${History.CARDS} the Charge page shows. None of them were deleted.")
                    }
                }
            }
            items(rows) { session ->
                WattCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SessionListRow(session = session, units = units, onClick = { onOpenSession(session) })
                }
            }
        }
    }
}

@Composable
private fun RollupRow(rollup: DailyRollup) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(
            text = RollupText.dayLabel(rollup.day),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = RollupText.durations(rollup),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = RollupText.energy(rollup),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = RollupText.use(rollup),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
