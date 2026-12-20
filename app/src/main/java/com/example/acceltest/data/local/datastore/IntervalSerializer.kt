package com.example.acceltest.data.local.datastore

import com.example.acceltest.domain.model.SpeedInterval

/**
 * Serializes the interval list to and from a stable JSON representation.
 *
 * The format is a flat JSON array of objects:
 * `[{"startSpeed":0.0,"targetSpeed":30.0},{"startSpeed":60.0,"targetSpeed":100.0}]`
 *
 * The parser is hand written on purpose: it has to work on a plain JVM in unit tests, where
 * `org.json` is not available.
 */
object IntervalSerializer {

    private val START_SPEED = Regex("\"startSpeed\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?(?:[eE][-+]?\\d+)?)")
    private val TARGET_SPEED = Regex("\"targetSpeed\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?(?:[eE][-+]?\\d+)?)")

    /** Serializes [intervals] into the JSON array representation. */
    fun serialize(intervals: List<SpeedInterval>): String {
        return intervals.joinToString(separator = ",", prefix = "[", postfix = "]") { interval ->
            """{"startSpeed":${interval.startSpeed},"targetSpeed":${interval.targetSpeed}}"""
        }
    }

    /**
     * Parses the JSON array representation.
     *
     * Malformed entries are skipped instead of failing the whole list, so a corrupted
     * preference can never lock the user out of the screen.
     */
    fun deserialize(json: String): List<SpeedInterval> {
        val trimmed = json.trim()
        if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) return emptyList()

        val inner = trimmed.substring(1, trimmed.length - 1).trim()
        if (inner.isEmpty()) return emptyList()

        return inner.split("},").mapNotNull { part ->
            val cleaned = part.trim().removePrefix("{").removeSuffix("}").trim()
            val start = START_SPEED.find(cleaned)?.groupValues?.get(1)?.toDoubleOrNull()
                ?: return@mapNotNull null
            val target = TARGET_SPEED.find(cleaned)?.groupValues?.get(1)?.toDoubleOrNull()
                ?: return@mapNotNull null
            runCatching { SpeedInterval(startSpeed = start, targetSpeed = target) }.getOrNull()
        }
    }

    /** The intervals a fresh installation starts with. */
    val defaultIntervals: List<SpeedInterval> = listOf(
        SpeedInterval(startSpeed = 0.0, targetSpeed = 30.0),
        SpeedInterval(startSpeed = 0.0, targetSpeed = 60.0),
        SpeedInterval(startSpeed = 0.0, targetSpeed = 100.0),
        SpeedInterval(startSpeed = 60.0, targetSpeed = 100.0),
    )
}
