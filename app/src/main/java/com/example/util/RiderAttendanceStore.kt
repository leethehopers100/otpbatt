package com.example.util

import android.content.Context
import com.example.data.ReportFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import java.util.UUID

data class RiderAttendanceRecord(
    val id: String = UUID.randomUUID().toString(),
    val branchId: String,
    val riderProfileId: String,
    val riderName: String,
    val date: String,
    val clockInTime: String,
    val clockOutTime: String = "",
    val clockInMs: Long = 0L,
    val clockOutMs: Long = 0L,
    val note: String = ""
) {
    val isOpen: Boolean get() = clockOutTime.isBlank()
}

object RiderAttendanceStore {
    private const val PREFS_NAME = "pb_rider_attendance"
    private const val KEY_RECORDS = "records_json"
    private const val MAX_RECORDS = 1000

    private val _version = MutableStateFlow(0L)
    val version: StateFlow<Long> = _version.asStateFlow()

    fun getAll(context: Context): List<RiderAttendanceRecord> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECORDS, "[]")
            .orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        RiderAttendanceRecord(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            branchId = o.optString("branchId"),
                            riderProfileId = o.optString("riderProfileId"),
                            riderName = o.optString("riderName"),
                            date = o.optString("date"),
                            clockInTime = o.optString("clockInTime"),
                            clockOutTime = o.optString("clockOutTime"),
                            clockInMs = o.optLong("clockInMs", 0L),
                            clockOutMs = o.optLong("clockOutMs", 0L),
                            note = o.optString("note")
                        )
                    )
                }
            }.sortedWith(
                compareByDescending<RiderAttendanceRecord> { it.date }
                    .thenByDescending { it.clockInTime }
                    .thenByDescending { it.clockInMs }
            )
        }.getOrDefault(emptyList())
    }

    fun getForBranch(context: Context, branchId: String): List<RiderAttendanceRecord> =
        getAll(context).filter { it.branchId == branchId || (branchId.isBlank() && it.branchId.isBlank()) }

    fun getForBranchAndMonth(context: Context, branchId: String, yearMonth: String): List<RiderAttendanceRecord> =
        getForBranch(context, branchId).filter { it.date.startsWith(yearMonth) }

    fun getOpenSessionForRider(
        context: Context,
        branchId: String,
        riderProfileId: String,
        riderName: String
    ): RiderAttendanceRecord? {
        return getForBranch(context, branchId).firstOrNull { rec ->
            rec.isOpen && matchesRider(rec, riderProfileId, riderName)
        }
    }

    private fun matchesRider(rec: RiderAttendanceRecord, profileId: String, name: String): Boolean {
        if (profileId.isNotBlank() && rec.riderProfileId.isNotBlank() && rec.riderProfileId == profileId) {
            return true
        }
        return name.isNotBlank() && rec.riderName.trim().equals(name.trim(), ignoreCase = true)
    }

    fun clockIn(
        context: Context,
        branchId: String,
        riderProfileId: String,
        riderName: String,
        date: String,
        timeHm: String,
        note: String = ""
    ) {
        val current = getAll(context).toMutableList()
        val normalizedTime = normalizeHm(timeHm)
        val ts = combineDateTimeMs(date, normalizedTime)
        val existingTodayOpenIdx = current.indexOfFirst {
            it.branchId == branchId &&
                it.isOpen &&
                it.date == date &&
                matchesRider(it, riderProfileId, riderName)
        }
        if (existingTodayOpenIdx >= 0) {
            val prev = current[existingTodayOpenIdx]
            current[existingTodayOpenIdx] = prev.copy(
                clockInTime = normalizedTime,
                clockInMs = ts,
                note = note.ifBlank { prev.note }
            )
        } else {
            current.add(
                0,
                RiderAttendanceRecord(
                    branchId = branchId,
                    riderProfileId = riderProfileId,
                    riderName = riderName.trim(),
                    date = date,
                    clockInTime = normalizedTime,
                    clockOutTime = "",
                    clockInMs = ts,
                    clockOutMs = 0L,
                    note = note.trim()
                )
            )
        }
        save(context, current.take(MAX_RECORDS))
    }

    fun clockOut(
        context: Context,
        branchId: String,
        riderProfileId: String,
        riderName: String,
        date: String,
        timeHm: String,
        note: String = ""
    ) {
        val current = getAll(context).toMutableList()
        val normalizedTime = normalizeHm(timeHm)
        val openIdx = current.indexOfFirst {
            it.branchId == branchId &&
                it.isOpen &&
                matchesRider(it, riderProfileId, riderName)
        }
        if (openIdx >= 0) {
            val prev = current[openIdx]
            var outMs = combineDateTimeMs(date, normalizedTime)
            if (prev.clockInMs > 0L && outMs < prev.clockInMs) {
                outMs += 86_400_000L
            }
            current[openIdx] = prev.copy(
                clockOutTime = normalizedTime,
                clockOutMs = outMs,
                note = note.ifBlank { prev.note }
            )
        } else {
            val outMs = combineDateTimeMs(date, normalizedTime)
            current.add(
                0,
                RiderAttendanceRecord(
                    branchId = branchId,
                    riderProfileId = riderProfileId,
                    riderName = riderName.trim(),
                    date = date,
                    clockInTime = "",
                    clockOutTime = normalizedTime,
                    clockInMs = 0L,
                    clockOutMs = outMs,
                    note = note.trim().ifBlank { "Clock-out recorded" }
                )
            )
        }
        save(context, current.take(MAX_RECORDS))
    }

    fun saveRecord(context: Context, record: RiderAttendanceRecord) {
        val current = getAll(context).toMutableList()
        val inHm = if (record.clockInTime.isNotBlank()) normalizeHm(record.clockInTime) else ""
        val outHm = if (record.clockOutTime.isNotBlank()) normalizeHm(record.clockOutTime) else ""
        val inMs = if (inHm.isNotBlank()) combineDateTimeMs(record.date, inHm) else 0L
        var outMs = if (outHm.isNotBlank()) combineDateTimeMs(record.date, outHm) else 0L
        if (inMs > 0L && outMs > 0L && outMs < inMs) {
            outMs += 86_400_000L
        }
        val clean = record.copy(
            riderName = record.riderName.trim(),
            clockInTime = inHm,
            clockOutTime = outHm,
            clockInMs = inMs,
            clockOutMs = outMs,
            note = record.note.trim()
        )
        val idx = current.indexOfFirst { it.id == clean.id }
        if (idx >= 0) {
            current[idx] = clean
        } else {
            current.add(0, clean)
        }
        save(context, current.take(MAX_RECORDS))
    }

    fun delete(context: Context, id: String) {
        val filtered = getAll(context).filterNot { it.id == id }
        save(context, filtered)
    }

    fun deleteForBranch(context: Context, branchId: String) {
        val filtered = getAll(context).filterNot { it.branchId == branchId }
        save(context, filtered)
    }

    fun currentTimeHm(): String {
        val cal = Calendar.getInstance()
        return String.format(Locale.US, "%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    }

    fun parseHm(hm: String): Pair<Int, Int> {
        val parts = hm.trim().split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23)
            ?: Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59)
            ?: Calendar.getInstance().get(Calendar.MINUTE)
        return hour to minute
    }

    fun normalizeHm(hm: String): String {
        val (h, m) = parseHm(hm)
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    fun formatTime12h(hm: String): String {
        if (hm.isBlank()) return "—"
        val (h, m) = parseHm(hm)
        val amPm = if (h < 12) "AM" else "PM"
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
    }

    fun combineDateTimeMs(isoDate: String, hm: String): Long {
        val base = runCatching {
            val parts = isoDate.split("-")
            val y = parts[0].toInt()
            val mo = parts[1].toInt() - 1
            val d = parts[2].toInt()
            val (h, m) = parseHm(hm)
            Calendar.getInstance().apply {
                set(Calendar.YEAR, y)
                set(Calendar.MONTH, mo)
                set(Calendar.DAY_OF_MONTH, d)
                set(Calendar.HOUR_OF_DAY, h)
                set(Calendar.MINUTE, m)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }.getOrNull()
        return base ?: System.currentTimeMillis()
    }

    fun computeDurationMinutes(record: RiderAttendanceRecord): Long {
        if (record.clockInTime.isBlank() || record.clockOutTime.isBlank()) return 0L
        if (record.clockInMs > 0L && record.clockOutMs >= record.clockInMs) {
            return (record.clockOutMs - record.clockInMs) / 60_000L
        }
        val (inH, inM) = parseHm(record.clockInTime)
        val (outH, outM) = parseHm(record.clockOutTime)
        var diff = (outH * 60 + outM) - (inH * 60 + inM)
        if (diff < 0) diff += 24 * 60
        return diff.toLong().coerceAtLeast(0L)
    }

    fun formatDuration(totalMinutes: Long): String {
        if (totalMinutes <= 0L) return "0m"
        val h = totalMinutes / 60L
        val m = totalMinutes % 60L
        return when {
            h > 0L && m > 0L -> "${h}h ${m}m"
            h > 0L -> "${h}h"
            else -> "${m}m"
        }
    }

    fun buildAttendanceReportNote(
        branchName: String,
        monthLabel: String,
        records: List<RiderAttendanceRecord>
    ): String = buildString {
        appendLine("*${branchName.uppercase().ifBlank { "BRANCH" }} — Rider Working Hours Report*")
        appendLine("Period: $monthLabel")
        appendLine("--------------------------------")
        if (records.isEmpty()) {
            appendLine("No working hours recorded.")
        } else {
            val byRider = records.groupBy { it.riderName.uppercase() }.toSortedMap()
            var grandTotalMinutes = 0L
            byRider.forEach { (rider, list) ->
                val riderMinutes = list.sumOf { computeDurationMinutes(it) }
                grandTotalMinutes += riderMinutes
                appendLine("*$rider* — ${list.size} shift(s) • ${formatDuration(riderMinutes)}")
                list.sortedWith(compareBy<RiderAttendanceRecord> { it.date }.thenBy { it.clockInTime })
                    .forEach { rec ->
                        val dateTxt = ReportFormatter.formatDisplayDate(rec.date)
                        val inTxt = if (rec.clockInTime.isNotBlank()) formatTime12h(rec.clockInTime) else "—"
                        val outTxt = if (rec.clockOutTime.isNotBlank()) formatTime12h(rec.clockOutTime) else "On Duty"
                        val durTxt = if (rec.isOpen) "" else " (${formatDuration(computeDurationMinutes(rec))})"
                        appendLine("  • $dateTxt: $inTxt – $outTxt$durTxt")
                    }
                appendLine()
            }
            appendLine("Total Shifts: ${records.size}")
            appendLine("Total Hours: ${formatDuration(grandTotalMinutes)}")
        }
    }.trimEnd()

    private fun save(context: Context, list: List<RiderAttendanceRecord>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("branchId", r.branchId)
                    put("riderProfileId", r.riderProfileId)
                    put("riderName", r.riderName)
                    put("date", r.date)
                    put("clockInTime", r.clockInTime)
                    put("clockOutTime", r.clockOutTime)
                    put("clockInMs", r.clockInMs)
                    put("clockOutMs", r.clockOutMs)
                    put("note", r.note)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RECORDS, arr.toString())
            .apply()
        _version.value = _version.value + 1L
    }
}
