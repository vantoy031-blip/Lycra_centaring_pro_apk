package com.example.domain

import com.example.data.local.SessionWithProblems
import com.example.data.local.SpindleProblemEntity

/**
 * LYCRA CENTERING PRO – VERSION 03
 * Centralized READ-ONLY Centering Inspection Query & Analysis Layer.
 *
 * Guarantees:
 * - Zero writes, edits, or deletions (strictly read-only pure functions).
 * - Preserves 528-spindle structure via SpindleSpec: Side A (1–262, 262), Side B (263–528, 266).
 * - Distinguishes Total Problem Records, Unique Problem Spindles, and Repeated Problem Spindles.
 * - Never assumes full 528 spindles were inspected unless explicitly supplied.
 * - Never describes a spindle absent from a newer inspection as "repaired".
 */
object CenteringAnalysisEngine {

    enum class CenteringReportType {
        MACHINE_SUMMARY,
        SPINDLE_FREQUENCY,
        TOP_10_SPINDLES,
        REPEATED_SPINDLES,
        SIDE_COMPARISON,
        DATE_WISE,
        MACHINE_COMPARISON,
        LATEST_INSPECTION
    }

    data class FilteredHistoryResult(
        val sessions: List<SessionWithProblems>,
        val totalSessions: Int,
        val totalProblemRecords: Int,
        val uniqueSpindleNumbers: Set<Int>,
        val repeatedSpindleNumbers: Set<Int>,
        val sideARecords: Int,
        val sideBRecords: Int,
        val startDate: String?,
        val endDate: String?,
        val machineFilter: String?,
        val sideFilter: String?
    )

    data class SpindleFrequencyItem(
        val spindleNumber: Int,
        val side: String,
        val occurrenceCount: Int,
        val sessionIds: List<String>,
        val machines: List<String>,
        val dates: List<String>,
        val isRepeated: Boolean,
        val presentInLatestSession: Boolean
    )

    data class MachineInspectionSummary(
        val machineNumber: String,
        val totalSessions: Int,
        val totalProblemRecords: Int,
        val uniqueProblemSpindles: Int,
        val repeatedProblemSpindleCount: Int,
        val sideAProblemRecords: Int,
        val sideBProblemRecords: Int,
        val latestSession: SessionWithProblems?,
        val latestProblemCount: Int,
        val inspectedSpindleCount: Int? = null,
        val verifiedProblemRatePercent: Double? = null,
        val avgProblemsPerSession: Double
    )

    data class SideWiseProblemSummary(
        val sideARange: String,
        val sideBRange: String,
        val sideASpindleCapacity: Int,
        val sideBSpindleCapacity: Int,
        val sideAProblemCount: Int,
        val sideBProblemCount: Int,
        val totalProblemRecords: Int,
        val sideASharePercentOfProblems: Double?,
        val sideBSharePercentOfProblems: Double?,
        val sessionCount: Int,
        val sideAInspectedSpindles: Int? = null,
        val sideBInspectedSpindles: Int? = null,
        val sideAVerifiedRatePercent: Double? = null,
        val sideBVerifiedRatePercent: Double? = null
    )

    data class SpindleContinuityReport(
        val machineFilter: String?,
        val latestSession: SessionWithProblems?,
        val previousSessionCount: Int,
        val repeatedSpindles: List<Int>,
        val presentInLatest: List<Int>,
        val newlyReportedInLatest: List<Int>,
        val historicalAbsentFromLatest: List<Int>
    )

    data class DateWiseInspectionRow(
        val dateKey: String,
        val sessionCount: Int,
        val machines: List<String>,
        val totalProblemRecords: Int,
        val uniqueSpindles: Int,
        val sideARecords: Int,
        val sideBRecords: Int
    )

    data class PeriodComparison(
        val currentLabel: String,
        val previousLabel: String,
        val currentSessions: Int,
        val previousSessions: Int,
        val currentProblems: Int,
        val previousProblems: Int,
        val currentUniqueSpindles: Int,
        val previousUniqueSpindles: Int,
        val currentSideA: Int,
        val previousSideA: Int,
        val currentSideB: Int,
        val previousSideB: Int
    ) {
        val problemDelta: Int get() = currentProblems - previousProblems
        val sessionDelta: Int get() = currentSessions - previousSessions
    }

    data class MachineComparisonResult(
        val machines: List<MachineInspectionSummary>,
        val inspectionFrequencyDiffers: Boolean,
        val minSessions: Int,
        val maxSessions: Int
    )

    private fun normalizeSide(rawSide: String?): String? = when (rawSide?.trim()?.uppercase()) {
        "A", "SIDE A" -> SpindleSpec.SIDE_A_CODE
        "B", "SIDE B" -> SpindleSpec.SIDE_B_CODE
        else -> null
    }

    private fun matchesMachine(sessionMachine: String, filter: String?): Boolean {
        if (filter.isNullOrBlank()) return true
        val normSession = normalizeMachineKey(sessionMachine)
        val normFilter = normalizeMachineKey(filter)
        return normSession == normFilter
    }

    fun normalizeMachineKey(raw: String): String {
        val cleaned = raw.trim().uppercase()
            .replace(Regex("^(M/C|MC|MACHINE|RM|মেশিন)[\\s#-]*"), "")
            .trim()
        val numOnly = cleaned.toIntOrNull()
        return if (numOnly != null) numOnly.toString() else cleaned
    }

    private fun filterProblemsBySide(
        problems: List<SpindleProblemEntity>,
        sideFilter: String?
    ): List<SpindleProblemEntity> {
        val side = normalizeSide(sideFilter) ?: return problems
        return problems.filter { SpindleSpec.sideFor(it.spindleNumber) == side }
    }

    private data class HistoryCacheKey(
        val dataSignature: Long,
        val sessionCount: Int,
        val startDate: String?,
        val endDate: String?,
        val machineFilter: String?,
        val sideFilter: String?
    )

    private const val MAX_HISTORY_CACHE_SIZE = 24
    private val historyCacheLock = Any()
    private val historyCache = object : LinkedHashMap<HistoryCacheKey, FilteredHistoryResult>(
        MAX_HISTORY_CACHE_SIZE,
        0.75f,
        true
    ) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<HistoryCacheKey, FilteredHistoryResult>?): Boolean {
            return size > MAX_HISTORY_CACHE_SIZE
        }
    }

    /** Clears memoized analysis results (called automatically on invalidation or in tests). */
    fun clearCache() {
        synchronized(historyCacheLock) {
            historyCache.clear()
        }
    }

    internal fun cacheSizeForTest(): Int = synchronized(historyCacheLock) { historyCache.size }

    private fun computeDataSignature(sessions: List<SessionWithProblems>): Long {
        var hash = 1125899906842597L
        for (swp in sessions) {
            val s = swp.session
            hash = 31L * hash + s.id.hashCode()
            hash = 31L * hash + s.machineNumber.hashCode()
            hash = 31L * hash + s.inspectionDate.hashCode()
            hash = 31L * hash + s.updatedAtMs
            hash = 31L * hash + s.status.hashCode()
            hash = 31L * hash + swp.problemSpindles.size
            for (p in swp.problemSpindles) {
                hash = 31L * hash + p.spindleNumber
            }
        }
        return hash
    }

    /**
     * Central read-only history query filtered by optional date range, machine, and side.
     * Memoized in a bounded LRU cache keyed by immutable data signature so toggling tabs/filters is O(1)
     * and any record edit/addition/deletion automatically invalidates stale entries.
     */
    fun getCenteringHistory(
        sessions: List<SessionWithProblems>,
        startDate: String? = null,
        endDate: String? = null,
        machineFilter: String? = null,
        sideFilter: String? = null
    ): FilteredHistoryResult {
        val normSide = normalizeSide(sideFilter)
        val cacheKey = HistoryCacheKey(
            dataSignature = computeDataSignature(sessions),
            sessionCount = sessions.size,
            startDate = startDate,
            endDate = endDate,
            machineFilter = machineFilter?.let { normalizeMachineKey(it) },
            sideFilter = normSide
        )
        synchronized(historyCacheLock) {
            historyCache[cacheKey]?.let { return it }
        }

        val filteredSessions = sessions.filter { swp ->
            DateTimeUtil.isWithinDateRange(swp.session.inspectionDate, startDate, endDate) &&
                matchesMachine(swp.session.machineNumber, machineFilter)
        }.map { swp ->
            if (normSide == null) swp
            else swp.copy(problemSpindles = filterProblemsBySide(swp.problemSpindles, normSide))
        }.sortedByDescending { it.session.updatedAtMs }

        val spindleSessionCounts = HashMap<Int, MutableSet<String>>()
        var totalRecords = 0
        var sideA = 0
        var sideB = 0

        for (swp in filteredSessions) {
            for (p in swp.problemSpindles) {
                totalRecords++
                spindleSessionCounts.getOrPut(p.spindleNumber) { HashSet() }.add(swp.session.id)
                if (SpindleSpec.sideFor(p.spindleNumber) == SpindleSpec.SIDE_A_CODE) sideA++ else sideB++
            }
        }

        val repeated = spindleSessionCounts.filterValues { it.size >= 2 }.keys.toSortedSet()

        val result = FilteredHistoryResult(
            sessions = filteredSessions,
            totalSessions = filteredSessions.size,
            totalProblemRecords = totalRecords,
            uniqueSpindleNumbers = spindleSessionCounts.keys.toSortedSet(),
            repeatedSpindleNumbers = repeated,
            sideARecords = sideA,
            sideBRecords = sideB,
            startDate = startDate,
            endDate = endDate,
            machineFilter = machineFilter,
            sideFilter = normSide
        )
        synchronized(historyCacheLock) {
            historyCache[cacheKey] = result
        }
        return result
    }

    /**
     * Exact problem rate calculation. Returns null if actual inspected spindle count is unknown.
     * NEVER silently substitutes 528 when actual inspected count is unavailable.
     */
    fun calculateVerifiedProblemRate(
        problemCount: Int,
        inspectedSpindleCount: Int?
    ): Double? {
        if (inspectedSpindleCount == null || inspectedSpindleCount <= 0) return null
        return (problemCount.toDouble() / inspectedSpindleCount.toDouble()) * 100.0
    }

    /**
     * Latest inspection session for a machine (or overall if machineNumber is null).
     */
    fun getLatestMachineInspection(
        sessions: List<SessionWithProblems>,
        machineNumber: String? = null
    ): SessionWithProblems? {
        return sessions
            .filter { matchesMachine(it.session.machineNumber, machineNumber) }
            .maxByOrNull { maxOf(it.session.completedAtMs ?: 0L, it.session.updatedAtMs, it.session.startTimeMs) }
    }

    /**
     * Spindle-wise problem frequency across filtered inspections.
     */
    fun getSpindleProblemFrequency(
        sessions: List<SessionWithProblems>,
        startDate: String? = null,
        endDate: String? = null,
        machineFilter: String? = null,
        sideFilter: String? = null
    ): List<SpindleFrequencyItem> {
        val history = getCenteringHistory(sessions, startDate, endDate, machineFilter, sideFilter)
        val latest = history.sessions.maxByOrNull { maxOf(it.session.completedAtMs ?: 0L, it.session.updatedAtMs) }
        val latestSet = latest?.problemSet ?: emptySet()

        val map = HashMap<Int, MutableList<Pair<SessionWithProblems, SpindleProblemEntity>>>()
        for (swp in history.sessions) {
            for (p in swp.problemSpindles) {
                map.getOrPut(p.spindleNumber) { mutableListOf() }.add(swp to p)
            }
        }

        return map.entries.map { (spindle, hits) ->
            val uniqueSessionIds = hits.map { it.first.session.id }.distinct()
            val machines = hits.map { it.first.session.machineNumber }.distinct().sorted()
            val dates = hits.map { it.first.session.inspectionDate }.distinct().sortedDescending()
            SpindleFrequencyItem(
                spindleNumber = spindle,
                side = SpindleSpec.sideFor(spindle),
                occurrenceCount = uniqueSessionIds.size,
                sessionIds = uniqueSessionIds,
                machines = machines,
                dates = dates,
                isRepeated = uniqueSessionIds.size >= 2,
                presentInLatestSession = latestSet.contains(spindle)
            )
        }.sortedWith(
            compareByDescending<SpindleFrequencyItem> { it.occurrenceCount }
                .thenBy { it.spindleNumber }
        )
    }

    /**
     * Top N most frequently recorded problem spindles.
     */
    fun getTopProblemSpindles(
        sessions: List<SessionWithProblems>,
        limit: Int = 10,
        startDate: String? = null,
        endDate: String? = null,
        machineFilter: String? = null,
        sideFilter: String? = null
    ): List<SpindleFrequencyItem> =
        getSpindleProblemFrequency(sessions, startDate, endDate, machineFilter, sideFilter)
            .take(limit.coerceAtLeast(1))

    /**
     * Spindles recorded as problematic in 2 or more inspection sessions within the filter.
     */
    fun getRepeatedProblemSpindles(
        sessions: List<SessionWithProblems>,
        startDate: String? = null,
        endDate: String? = null,
        machineFilter: String? = null,
        sideFilter: String? = null
    ): List<SpindleFrequencyItem> =
        getSpindleProblemFrequency(sessions, startDate, endDate, machineFilter, sideFilter)
            .filter { it.isRepeated }

    /**
     * Machine-wise inspection summary distinguishing total problem records,
     * unique problem spindles, and repeated problem spindles.
     */
    fun getMachineInspectionSummary(
        sessions: List<SessionWithProblems>,
        startDate: String? = null,
        endDate: String? = null,
        sideFilter: String? = null
    ): List<MachineInspectionSummary> {
        val history = getCenteringHistory(sessions, startDate, endDate, null, sideFilter)
        val grouped = history.sessions.groupBy { normalizeMachineKey(it.session.machineNumber) }

        return grouped.values.map { machineSessions ->
            // Display the most recently used machine label
            val displayMachine = machineSessions.maxByOrNull { it.session.updatedAtMs }!!.session.machineNumber
            val latest = machineSessions.maxByOrNull { maxOf(it.session.completedAtMs ?: 0L, it.session.updatedAtMs) }

            val spindleSessions = HashMap<Int, MutableSet<String>>()
            var totalRecords = 0
            var sideA = 0
            var sideB = 0

            for (swp in machineSessions) {
                for (p in swp.problemSpindles) {
                    totalRecords++
                    spindleSessions.getOrPut(p.spindleNumber) { HashSet() }.add(swp.session.id)
                    if (SpindleSpec.sideFor(p.spindleNumber) == SpindleSpec.SIDE_A_CODE) sideA++ else sideB++
                }
            }

            val uniqueCount = spindleSessions.size
            val repeatedCount = spindleSessions.count { it.value.size >= 2 }
            val sessionCount = machineSessions.size
            val avg = if (sessionCount > 0) totalRecords.toDouble() / sessionCount.toDouble() else 0.0

            // Current Room schema does not store partial vs full inspected spindle count per session.
            val knownInspectedCount: Int? = null

            MachineInspectionSummary(
                machineNumber = displayMachine,
                totalSessions = sessionCount,
                totalProblemRecords = totalRecords,
                uniqueProblemSpindles = uniqueCount,
                repeatedProblemSpindleCount = repeatedCount,
                sideAProblemRecords = sideA,
                sideBProblemRecords = sideB,
                latestSession = latest,
                latestProblemCount = latest?.problemCount ?: 0,
                inspectedSpindleCount = knownInspectedCount,
                verifiedProblemRatePercent = calculateVerifiedProblemRate(totalRecords, knownInspectedCount),
                avgProblemsPerSession = avg
            )
        }.sortedWith(
            compareByDescending<MachineInspectionSummary> { it.totalProblemRecords }
                .thenByDescending { it.uniqueProblemSpindles }
                .thenBy { normalizeMachineKey(it.machineNumber).toIntOrNull() ?: Int.MAX_VALUE }
                .thenBy { it.machineNumber }
        )
    }

    /**
     * Machine problem ranking (descending by total problem records, tie-break by unique spindles).
     */
    fun getMachineProblemRanking(
        sessions: List<SessionWithProblems>,
        startDate: String? = null,
        endDate: String? = null,
        sideFilter: String? = null
    ): List<MachineInspectionSummary> =
        getMachineInspectionSummary(sessions, startDate, endDate, sideFilter)

    /**
     * Multi-indicator machine comparison including whether inspection frequencies differ.
     */
    fun compareMachineInspectionHistory(
        sessions: List<SessionWithProblems>,
        startDate: String? = null,
        endDate: String? = null,
        sideFilter: String? = null
    ): MachineComparisonResult {
        val list = getMachineInspectionSummary(sessions, startDate, endDate, sideFilter)
        val counts = list.map { it.totalSessions }
        val minS = counts.minOrNull() ?: 0
        val maxS = counts.maxOrNull() ?: 0
        return MachineComparisonResult(
            machines = list,
            inspectionFrequencyDiffers = list.size > 1 && minS != maxS,
            minSessions = minS,
            maxSessions = maxS
        )
    }

    /**
     * Side A (1–262, 262 spindles) vs Side B (263–528, 266 spindles) summary.
     * Clearly reports share-of-problem-records separately from verified inspected problem rate.
     */
    fun getSideWiseProblemSummary(
        sessions: List<SessionWithProblems>,
        startDate: String? = null,
        endDate: String? = null,
        machineFilter: String? = null
    ): SideWiseProblemSummary {
        val history = getCenteringHistory(sessions, startDate, endDate, machineFilter, null)
        val total = history.sideARecords + history.sideBRecords
        val shareA = if (total > 0) (history.sideARecords.toDouble() / total.toDouble()) * 100.0 else null
        val shareB = if (total > 0) (history.sideBRecords.toDouble() / total.toDouble()) * 100.0 else null

        return SideWiseProblemSummary(
            sideARange = "${SpindleSpec.SIDE_A_START}–${SpindleSpec.SIDE_A_END}",
            sideBRange = "${SpindleSpec.SIDE_B_START}–${SpindleSpec.SIDE_B_END}",
            sideASpindleCapacity = SpindleSpec.SIDE_A_TOTAL,
            sideBSpindleCapacity = SpindleSpec.SIDE_B_TOTAL,
            sideAProblemCount = history.sideARecords,
            sideBProblemCount = history.sideBRecords,
            totalProblemRecords = total,
            sideASharePercentOfProblems = shareA,
            sideBSharePercentOfProblems = shareB,
            sessionCount = history.totalSessions,
            sideAInspectedSpindles = null,
            sideBInspectedSpindles = null,
            sideAVerifiedRatePercent = null,
            sideBVerifiedRatePercent = null
        )
    }

    /**
     * Continuity & repeated-problem analysis distinguishing:
     * - Repeated problems (>=2 sessions)
     * - Currently present in latest inspection
     * - Newly reported in latest inspection
     * - Historically problematic spindles absent from latest inspection (NOT claimed repaired!)
     */
    fun classifySpindleContinuity(
        sessions: List<SessionWithProblems>,
        machineFilter: String? = null,
        startDate: String? = null,
        endDate: String? = null
    ): SpindleContinuityReport {
        val history = getCenteringHistory(sessions, startDate, endDate, machineFilter, null)
        if (history.sessions.isEmpty()) {
            return SpindleContinuityReport(
                machineFilter = machineFilter,
                latestSession = null,
                previousSessionCount = 0,
                repeatedSpindles = emptyList(),
                presentInLatest = emptyList(),
                newlyReportedInLatest = emptyList(),
                historicalAbsentFromLatest = emptyList()
            )
        }

        val ordered = history.sessions.sortedByDescending { maxOf(it.session.completedAtMs ?: 0L, it.session.updatedAtMs) }
        val latest = ordered.first()
        val earlier = ordered.drop(1)

        val latestSet = latest.problemSet
        val earlierSet = earlier.flatMapTo(HashSet()) { it.problemSet }

        val freq = HashMap<Int, Int>()
        for (swp in ordered) {
            for (sp in swp.problemSet) {
                freq[sp] = (freq[sp] ?: 0) + 1
            }
        }

        val repeated = freq.filterValues { it >= 2 }.keys.sorted()
        val newlyReported = latestSet.filter { !earlierSet.contains(it) }.sorted()
        val absentFromLatest = earlierSet.filter { !latestSet.contains(it) }.sorted()

        return SpindleContinuityReport(
            machineFilter = machineFilter,
            latestSession = latest,
            previousSessionCount = earlier.size,
            repeatedSpindles = repeated,
            presentInLatest = latestSet.sorted(),
            newlyReportedInLatest = newlyReported,
            historicalAbsentFromLatest = absentFromLatest
        )
    }

    /**
     * Date-wise inspection breakdown sorted newest first.
     */
    fun getDateWiseInspectionSummary(
        sessions: List<SessionWithProblems>,
        startDate: String? = null,
        endDate: String? = null,
        machineFilter: String? = null,
        sideFilter: String? = null
    ): List<DateWiseInspectionRow> {
        val history = getCenteringHistory(sessions, startDate, endDate, machineFilter, sideFilter)
        return history.sessions.groupBy { it.session.inspectionDate }
            .entries.map { (date, list) ->
                var total = 0
                var sideA = 0
                var sideB = 0
                val unique = HashSet<Int>()
                for (swp in list) {
                    for (p in swp.problemSpindles) {
                        total++
                        unique.add(p.spindleNumber)
                        if (SpindleSpec.sideFor(p.spindleNumber) == SpindleSpec.SIDE_A_CODE) sideA++ else sideB++
                    }
                }
                DateWiseInspectionRow(
                    dateKey = date,
                    sessionCount = list.size,
                    machines = list.map { it.session.machineNumber }.distinct().sorted(),
                    totalProblemRecords = total,
                    uniqueSpindles = unique.size,
                    sideARecords = sideA,
                    sideBRecords = sideB
                )
            }
            .sortedByDescending { it.dateKey }
    }

    /**
     * Compare two date periods (e.g., This Month vs Last Month).
     */
    fun compareDatePeriods(
        sessions: List<SessionWithProblems>,
        currentStart: String,
        currentEnd: String,
        currentLabel: String,
        previousStart: String,
        previousEnd: String,
        previousLabel: String,
        machineFilter: String? = null
    ): PeriodComparison {
        val cur = getCenteringHistory(sessions, currentStart, currentEnd, machineFilter, null)
        val prev = getCenteringHistory(sessions, previousStart, previousEnd, machineFilter, null)
        return PeriodComparison(
            currentLabel = currentLabel,
            previousLabel = previousLabel,
            currentSessions = cur.totalSessions,
            previousSessions = prev.totalSessions,
            currentProblems = cur.totalProblemRecords,
            previousProblems = prev.totalProblemRecords,
            currentUniqueSpindles = cur.uniqueSpindleNumbers.size,
            previousUniqueSpindles = prev.uniqueSpindleNumbers.size,
            currentSideA = cur.sideARecords,
            previousSideA = prev.sideARecords,
            currentSideB = cur.sideBRecords,
            previousSideB = prev.sideBRecords
        )
    }

    fun formatPercent(value: Double): String = String.format(java.util.Locale.US, "%.1f%%", value)
}
