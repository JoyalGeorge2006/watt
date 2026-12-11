package com.joyalgeorge.watt.export

import com.joyalgeorge.watt.domain.Sample
import com.joyalgeorge.watt.ui.SessionRow
import com.joyalgeorge.watt.ui.WattUi
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** CSV and JSON exports built only from stored measurements. */
object Exporter {

    private val iso: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).withZone(ZoneId.systemDefault())

    private fun stamp(ts: Long): String = iso.format(Instant.ofEpochMilli(ts))

    fun csv(samples: List<Sample>, sessions: List<SessionRow>): String {
        val sb = StringBuilder()
        sb.append("# Watt export\n")
        sb.append("# generated,").append(stamp(System.currentTimeMillis())).append('\n')
        sb.append("# sessions\n")
        sb.append("start,end,start_level,end_level,gained_pct,duration_min,added_mah,cycles,peak_w\n")
        for (s in sessions.sortedBy { it.startTs }) {
            sb.append(stamp(s.startTs)).append(',')
                .append(stamp(s.endTs)).append(',')
                .append(s.startLevel).append(',')
                .append(s.endLevel).append(',')
                .append(s.endLevel - s.startLevel).append(',')
                .append(s.durationMin).append(',')
                .append(s.addedMah?.let { String.format(Locale.US, "%.0f", it) } ?: "").append(',')
                .append(s.cycles?.let { String.format(Locale.US, "%.3f", it) } ?: "").append(',')
                .append(s.peakW?.let { String.format(Locale.US, "%.2f", it) } ?: "")
                .append('\n')
        }
        sb.append("# samples\n")
        sb.append("timestamp,level_pct,charge_counter_uah,current_ua,voltage_mv,temp_c,plugged,screen_on,uptime_ms,elapsed_ms\n")
        for (s in samples.sortedBy { it.ts }) {
            sb.append(stamp(s.ts)).append(',')
                .append(s.level).append(',')
                .append(if (s.counterUah > 0) s.counterUah.toString() else "").append(',')
                .append(s.currentUa).append(',')
                .append(s.voltageMv).append(',')
                .append(if (s.tempC.isFinite()) String.format(Locale.US, "%.1f", s.tempC) else "").append(',')
                .append(s.plugged).append(',')
                .append(if (s.screenOn) 1 else 0).append(',')
                .append(s.uptimeMs).append(',')
                .append(s.elapsedMs)
                .append('\n')
        }
        return sb.toString()
    }

    fun json(ui: WattUi, sessions: List<SessionRow>): String {
        fun n(value: Double?, digits: Int = 1): String =
            if (value == null || !value.isFinite()) "null" else String.format(Locale.US, "%.${digits}f", value)

        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"app\": \"Watt\",\n")
        sb.append("  \"generated\": \"").append(stamp(System.currentTimeMillis())).append("\",\n")
        sb.append("  \"note\": \"Every value below is measured on the device. null means not measured.\",\n")
        sb.append("  \"now\": {\n")
        sb.append("    \"level_pct\": ").append(ui.level ?: "null").append(",\n")
        sb.append("    \"charging\": ").append(ui.charging).append(",\n")
        sb.append("    \"charge_counter_mah\": ").append(n(ui.counterMah, 0)).append(",\n")
        sb.append("    \"temperature_c\": ").append(n(ui.temperatureC)).append(",\n")
        sb.append("    \"time_left_min\": ").append(n(ui.timeLeftMin, 0)).append(",\n")
        sb.append("    \"drain_screen_on_pct_per_h\": ").append(n(ui.drainScreenOn)).append(",\n")
        sb.append("    \"drain_screen_off_pct_per_h\": ").append(n(ui.drainScreenOff)).append("\n")
        sb.append("  },\n")
        sb.append("  \"health\": {\n")
        sb.append("    \"measured_capacity_mah\": ").append(n(ui.capacityMah, 0)).append(",\n")
        sb.append("    \"capacity_error_pct\": ").append(n(ui.capacityErrorPct)).append(",\n")
        sb.append("    \"confidence\": ").append(ui.capacityConfidence?.let { "\"${it.name.lowercase(Locale.US)}\"" } ?: "null").append(",\n")
        sb.append("    \"design_capacity_mah\": ").append(n(ui.designMah, 0)).append(",\n")
        sb.append("    \"design_capacity_from_phone\": ").append(ui.designFromPhone).append(",\n")
        sb.append("    \"cycles_used\": ").append(n(ui.cyclesUsed, 2)).append(",\n")
        sb.append("    \"rated_cycles\": ").append(ui.ratedCycles).append(",\n")
        sb.append("    \"sessions_used\": ").append(ui.learnedCharges).append("\n")
        sb.append("  },\n")
        sb.append("  \"use\": {\n")
        sb.append("    \"deep_sleep_fraction\": ").append(n(ui.deepSleep?.fraction, 3)).append(",\n")
        sb.append("    \"samples\": ").append(ui.sampleCount).append(",\n")
        sb.append("    \"usage_access\": ").append(ui.usageAccessGranted).append(",\n")
        sb.append("    \"apps_foreground_ms\": {")
        sb.append(ui.apps.joinToString(", ") { "\"${it.packageName}\": ${it.foregroundMs}" })
        sb.append("}\n")
        sb.append("  },\n")
        sb.append("  \"sessions\": [\n")
        sb.append(
            sessions.sortedBy { it.startTs }.joinToString(",\n") { s ->
                "    {\"start\": \"${stamp(s.startTs)}\", \"end\": \"${stamp(s.endTs)}\", " +
                    "\"start_level\": ${s.startLevel}, \"end_level\": ${s.endLevel}, " +
                    "\"added_mah\": ${s.addedMah?.let { String.format(Locale.US, "%.0f", it) } ?: "null"}, " +
                    "\"cycles\": ${s.cycles?.let { String.format(Locale.US, "%.3f", it) } ?: "null"}, " +
                    "\"peak_w\": ${s.peakW?.let { String.format(Locale.US, "%.2f", it) } ?: "null"}}"
            }
        )
        sb.append("\n  ]\n")
        sb.append("}\n")
        return sb.toString()
    }
}
