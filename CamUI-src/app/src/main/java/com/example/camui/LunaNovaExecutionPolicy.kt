package com.example.camui

/**
 * Execution limits for the bundled Luna Nova 1 native pool.
 *
 * The supplied LunaNova project defines up to 8 worker threads and normally
 * allows at most 6 jobs to execute at once. Thermal throttling changes only
 * scheduling concurrency; it never changes frame count or image algorithms.
 */
internal object LunaNovaExecutionPolicy {
    data class Plan(
        val workerCount: Int,
        val maxInFlightTasks: Int
    )

    const val MAX_WORKERS = 8
    const val NORMAL_MAX_IN_FLIGHT = 6

    // Android PowerManager thermal status values (API 29+):
    // MODERATE=2, SEVERE=3, CRITICAL/EMERGENCY/SHUTDOWN >= 4.
    private const val THERMAL_MODERATE = 2
    private const val THERMAL_SEVERE = 3
    private const val THERMAL_CRITICAL = 4

    fun resolve(availableProcessors: Int, thermalStatus: Int): Plan {
        val workers = availableProcessors.coerceAtLeast(1).coerceAtMost(MAX_WORKERS)
        val thermalTaskLimit = when {
            thermalStatus >= THERMAL_CRITICAL -> 1
            thermalStatus >= THERMAL_SEVERE -> 2
            thermalStatus >= THERMAL_MODERATE -> 4
            else -> NORMAL_MAX_IN_FLIGHT
        }
        return Plan(
            workerCount = workers,
            maxInFlightTasks = minOf(workers, thermalTaskLimit)
        )
    }
}
