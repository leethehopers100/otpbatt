package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList

data class DiagnosticEvent(
    val timestamp: String,
    val level: String,
    val tag: String,
    val message: String
)

object AppDiagnosticsLog {
    private const val MAX_EVENTS = 40
    private val events = CopyOnWriteArrayList<DiagnosticEvent>()
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    fun log(level: String, tag: String, message: String) {
        val clean = message.trim().take(240)
        if (clean.isEmpty()) return
        events.add(
            DiagnosticEvent(
                timestamp = timeFormat.format(Date()),
                level = level.uppercase(),
                tag = tag.take(30),
                message = clean
            )
        )
        while (events.size > MAX_EVENTS) {
            events.removeAt(0)
        }
    }

    fun recordError(tag: String, message: String) = log("ERROR", tag, message)

    fun recordInfo(tag: String, message: String) = log("INFO", tag, message)

    fun getRecentEvents(): List<DiagnosticEvent> = events.toList().asReversed()

    fun formatForPrompt(): String {
        val recent = getRecentEvents().take(15)
        if (recent.isEmpty()) return "No recent runtime errors logged."
        return recent.joinToString("\n") { "[${it.timestamp}] ${it.level}/${it.tag}: ${it.message}" }
    }

    fun clear() {
        events.clear()
    }
}
