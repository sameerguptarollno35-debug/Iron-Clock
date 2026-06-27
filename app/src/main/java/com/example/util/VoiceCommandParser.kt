package com.example.util

import com.example.domain.model.VoiceCommand

object VoiceCommandParser {

    // ── Duration extraction ───────────────────────────────────────────
    // Matches: "5 minutes", "5min", "5m", "30 seconds", "30s", "30sec",
    //          "1 hour", "1h", "1.5 minutes", "one minute", "ninety seconds"
    
    private val HOURS_PATTERN = Regex(
        """(\d+(?:\.\d+)?)\s*(?:hours?|hrs?|h)\b""",
        RegexOption.IGNORE_CASE
    )
    private val MINUTES_PATTERN = Regex(
        """(\d+(?:\.\d+)?)\s*(?:minutes?|mins?|m)\b""",
        RegexOption.IGNORE_CASE
    )
    private val SECONDS_PATTERN = Regex(
        """(\d+(?:\.\d+)?)\s*(?:seconds?|secs?|s)\b""",
        RegexOption.IGNORE_CASE
    )
    // For "90 second", "30 second" (unit singular, no trailing 's')
    private val BARE_NUMBER_SECONDS = Regex(
        """^(\d+)\s*$""" // Lone number with no unit → assume seconds
    )

    private val WORD_NUMBERS = mapOf(
        "zero" to 0, "one" to 1, "two" to 2, "three" to 3,
        "four" to 4, "five" to 5, "six" to 6, "seven" to 7,
        "eight" to 8, "nine" to 9, "ten" to 10, "eleven" to 11,
        "twelve" to 12, "fifteen" to 15, "twenty" to 20, "thirty" to 30,
        "forty" to 40, "forty-five" to 45, "fifty" to 50, "sixty" to 60,
        "ninety" to 90, "hundred" to 100
    )

    // ── Command triggers ──────────────────────────────────────────────
    private val START_TRIGGERS = setOf("start", "begin", "set", "go", "run", "create")
    private val PAUSE_TRIGGERS = setOf("pause", "hold", "wait", "freeze", "stop counting")
    private val RESUME_TRIGGERS = setOf("resume", "continue", "unpause", "go", "start again", "keep going")
    private val STOP_TRIGGERS = setOf("stop", "cancel", "end", "quit", "terminate", "finish")
    private val RESET_TRIGGERS = setOf("reset", "restart", "clear", "new", "zero")
    private val LAP_TRIGGERS = setOf("lap", "split", "mark", "checkpoint")
    private val STATUS_TRIGGERS = setOf("time", "status", "remaining", "how much", "how long", "tell me")
    private val STOPWATCH_KEYWORDS = setOf("stopwatch", "count up", "counting", "elapsed", "how long")
    private val INTERVAL_KEYWORDS = setOf("interval", "hiit", "rounds", "circuit", "tabata")
    private val ADD_TRIGGERS = setOf("add", "plus", "extra", "more", "extend", "increase")
    private val SUB_TRIGGERS = setOf("subtract", "minus", "remove", "reduce", "less", "decrease")

    fun parse(rawText: String): VoiceCommand {
        val text = normalizeText(rawText)

        // 1. Status query
        if (STATUS_TRIGGERS.any { text.contains(it) }) return VoiceCommand.QueryStatus

        // 2. Lap
        if (LAP_TRIGGERS.any { text.contains(it) }) return VoiceCommand.Lap

        // 3. Pause (check before resume; "pause" also contains "a")
        if (PAUSE_TRIGGERS.any { text.contains(it) } && !RESUME_TRIGGERS.any { text.contains(it) }) {
            return VoiceCommand.Pause
        }

        // 4. Resume
        if (RESUME_TRIGGERS.any { text.contains(it) }) return VoiceCommand.Resume

        // 5. Stop (must not be "stopwatch")
        if (STOP_TRIGGERS.any { text.contains(it) } && !text.contains("stopwatch")) {
            return VoiceCommand.Stop
        }

        // 6. Reset
        if (RESET_TRIGGERS.any { text.contains(it) }) return VoiceCommand.Reset

        // 7. Add time
        if (ADD_TRIGGERS.any { text.contains(it) }) {
            val duration = extractDurationMillis(text)
            if (duration > 0) return VoiceCommand.AddTime(duration)
        }

        // 8. Subtract time
        if (SUB_TRIGGERS.any { text.contains(it) }) {
            val duration = extractDurationMillis(text)
            if (duration > 0) return VoiceCommand.SubtractTime(duration)
        }

        // 9. Stopwatch
        if (STOPWATCH_KEYWORDS.any { text.contains(it) }) return VoiceCommand.StartStopwatch

        // 10. Interval timer: "30 on 15 off 8 rounds"
        val intervalCmd = tryParseInterval(text)
        if (intervalCmd != null) return intervalCmd

        // 11. Countdown timer with duration
        val duration = extractDurationMillis(text)
        if (duration > 0) {
            return if (START_TRIGGERS.any { text.contains(it) } || text.contains("timer")) {
                VoiceCommand.StartCountdown(duration)
            } else {
                // Bare duration like "90 seconds" → quick preset/start
                VoiceCommand.QuickPreset(duration)
            }
        }

        return VoiceCommand.Unknown(rawText)
    }

    fun extractDurationMillis(text: String): Long {
        var totalMillis = 0L
        val processedText = replaceWordNumbers(text)

        HOURS_PATTERN.find(processedText)?.let {
            totalMillis += (it.groupValues[1].toDouble() * 3_600_000).toLong()
        }
        MINUTES_PATTERN.find(processedText)?.let {
            totalMillis += (it.groupValues[1].toDouble() * 60_000).toLong()
        }
        SECONDS_PATTERN.find(processedText)?.let {
            totalMillis += (it.groupValues[1].toDouble() * 1_000).toLong()
        }

        // Lone number fallback — assume seconds
        if (totalMillis == 0L) {
            BARE_NUMBER_SECONDS.find(text.trim())?.let {
                totalMillis = it.groupValues[1].toLong() * 1_000
            }
        }

        return totalMillis
    }

    private fun tryParseInterval(text: String): VoiceCommand.StartInterval? {
        // Pattern: "[work] on [rest] off [rounds] rounds"
        // e.g., "30 seconds on 15 seconds off 8 rounds"
        val intervalPattern = Regex(
            """(\d+)\s*(?:seconds?|secs?|s|minutes?|mins?|m)?\s*on\s+(\d+)\s*(?:seconds?|secs?|s|minutes?|mins?|m)?\s*off\s+(\d+)\s*(?:rounds?|sets?|times?)?""",
            RegexOption.IGNORE_CASE
        )
        val match = intervalPattern.find(text) ?: return null
        val workSec = match.groupValues[1].toLong() * 1000
        val restSec = match.groupValues[2].toLong() * 1000
        val rounds = match.groupValues[3].toIntOrNull() ?: 8
        return VoiceCommand.StartInterval(workSec, restSec, rounds)
    }

    private fun normalizeText(text: String): String =
        text.lowercase().trim()
            .replace(Regex("""[^\w\s.']"""), " ")
            .replace(Regex("""\s+"""), " ")

    private fun replaceWordNumbers(text: String): String {
        var result = text
        WORD_NUMBERS.forEach { (word, num) ->
            result = result.replace(Regex("""\b$word\b""", RegexOption.IGNORE_CASE), num.toString())
        }
        return result
    }
}
