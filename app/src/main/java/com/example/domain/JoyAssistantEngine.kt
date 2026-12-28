package com.example.domain

import com.example.data.local.ProductionEntryEntity
import com.example.data.local.SessionWithProblems
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * LYCRA CENTERING PRO – VERSION 03
 * Unified 100% offline deterministic assistant: "জয় (JOY)".
 * Combines:
 *   A. Production Intelligence (exact-integer 24 cones = 1 bag, strict Count + Lot + Color grouping)
 *   B. Centering Inspection Intelligence (528 spindles: Side A 1–262, Side B 263–528)
 *
 * Strictly READ-ONLY: never writes, edits, or deletes any database record.
 * Never claims to use a remote/local LLM; powered by deterministic local queries & templates.
 * Never invents numbers, machines, spindles, or repair status.
 */
object JoyAssistantEngine {

    enum class Domain { PRODUCTION, CENTERING, COMBINED }

    enum class Intent {
        // Production
        TOTAL_SUMMARY,
        COUNT_QUERY,
        LOT_QUERY,
        COLOR_QUERY,
        COMBINATION_QUERY,
        TOP_COUNT,
        TOP_COLOR,
        REMAINING_CONES,
        NO_FULL_BAG_GROUPS,
        REPORT_SUMMARY,
        VERIFICATION_STATUS,
        FOLLOW_UP_REMAINING,
        // Centering
        CENTERING_TOP_SPINDLES,
        CENTERING_SPINDLE_LOOKUP,
        CENTERING_MACHINE_RANKING,
        CENTERING_MACHINE_SUMMARY,
        CENTERING_MACHINE_LATEST,
        CENTERING_MACHINE_BEST,
        CENTERING_MACHINE_TREND,
        CENTERING_SIDE_ANALYSIS,
        CENTERING_REPEATED_SPINDLES,
        CENTERING_DATE_SUMMARY,
        CENTERING_PERIOD_COMPARISON,
        CENTERING_FOLLOW_UP_RANK,
        CENTERING_AMBIGUOUS,
        // Shared
        COMBINED_DAILY_SUMMARY,
        HELP,
        UNKNOWN
    }

    data class JoyQueryContext(
        val lastDomain: String? = null,
        val lastCount: String? = null,
        val lastLot: String? = null,
        val lastColorNames: List<String> = emptyList(),
        val lastColorIdentityKey: String? = null,
        val lastMachine: String? = null,
        val lastSpindle: Int? = null,
        val lastSide: String? = null,
        val lastStartDate: String? = null,
        val lastEndDate: String? = null,
        val lastDateLabel: String? = null,
        val lastRankIndex: Int? = null,
        val lastRankKind: String? = null, // "SPINDLE" or "MACHINE"
        val lastCenteringReportType: String? = null,
        val lastIntent: String? = null
    ) {
        fun toJson(): String = JSONObject().apply {
            lastDomain?.let { put("lastDomain", it) }
            lastCount?.let { put("lastCount", it) }
            lastLot?.let { put("lastLot", it) }
            if (lastColorNames.isNotEmpty()) {
                put("lastColorNames", JSONArray().apply { lastColorNames.forEach { put(it) } })
            }
            lastColorIdentityKey?.let { put("lastColorIdentityKey", it) }
            lastMachine?.let { put("lastMachine", it) }
            lastSpindle?.let { put("lastSpindle", it) }
            lastSide?.let { put("lastSide", it) }
            lastStartDate?.let { put("lastStartDate", it) }
            lastEndDate?.let { put("lastEndDate", it) }
            lastDateLabel?.let { put("lastDateLabel", it) }
            lastRankIndex?.let { put("lastRankIndex", it) }
            lastRankKind?.let { put("lastRankKind", it) }
            lastCenteringReportType?.let { put("lastCenteringReportType", it) }
            lastIntent?.let { put("lastIntent", it) }
        }.toString()

        companion object {
            fun fromJson(raw: String?): JoyQueryContext {
                if (raw.isNullOrBlank()) return JoyQueryContext()
                return runCatching {
                    val o = JSONObject(raw)
                    val cols = mutableListOf<String>()
                    o.optJSONArray("lastColorNames")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            arr.optString(i).takeIf { it.isNotBlank() }?.let { cols.add(it) }
                        }
                    }
                    JoyQueryContext(
                        lastDomain = o.optString("lastDomain").takeIf { it.isNotBlank() },
                        lastCount = o.optString("lastCount").takeIf { it.isNotBlank() },
                        lastLot = o.optString("lastLot").takeIf { it.isNotBlank() },
                        lastColorNames = cols,
                        lastColorIdentityKey = o.optString("lastColorIdentityKey").takeIf { it.isNotBlank() },
                        lastMachine = o.optString("lastMachine").takeIf { it.isNotBlank() },
                        lastSpindle = if (o.has("lastSpindle")) o.optInt("lastSpindle") else null,
                        lastSide = o.optString("lastSide").takeIf { it.isNotBlank() },
                        lastStartDate = o.optString("lastStartDate").takeIf { it.isNotBlank() },
                        lastEndDate = o.optString("lastEndDate").takeIf { it.isNotBlank() },
                        lastDateLabel = o.optString("lastDateLabel").takeIf { it.isNotBlank() },
                        lastRankIndex = if (o.has("lastRankIndex")) o.optInt("lastRankIndex") else null,
                        lastRankKind = o.optString("lastRankKind").takeIf { it.isNotBlank() },
                        lastCenteringReportType = o.optString("lastCenteringReportType").takeIf { it.isNotBlank() },
                        lastIntent = o.optString("lastIntent").takeIf { it.isNotBlank() }
                    )
                }.getOrDefault(JoyQueryContext())
            }
        }
    }

    data class JoyReportFilter(
        val domain: Domain = Domain.PRODUCTION,
        val count: String? = null,
        val lot: String? = null,
        val colorIdentityKey: String? = null,
        val machineFilter: String? = null,
        val sideFilter: String? = null,
        val centeringReportType: CenteringAnalysisEngine.CenteringReportType? = null,
        val startDate: String? = null,
        val endDate: String? = null,
        val label: String = ""
    )

    data class JoyResponse(
        val text: String,
        val updatedContext: JoyQueryContext,
        val isVerified: Boolean,
        val hasReportShortcut: Boolean = false,
        val reportFilter: JoyReportFilter? = null
    )

    private val COLOR_SYNONYMS: List<Pair<String, List<String>>> = listOf(
        "Red" to listOf("red", "লাল", "লালে", "লালের"),
        "Green" to listOf("green", "সবুজ", "সবুজে", "সবুজের"),
        "Blue" to listOf("blue", "নীল", "নীলে", "নীলের"),
        "Yellow" to listOf("yellow", "হলুদ", "হলুদে", "হলুদের"),
        "Black" to listOf("black", "কালো", "কালোয়", "কালোর"),
        "Purple" to listOf("purple", "violet", "বেগুনি", "বেগুনী", "বেগুনির"),
        "White" to listOf("white", "সাদা", "সাদায়", "সাদার"),
        "Orange" to listOf("orange", "কমলা", "কমলার"),
        "Pink" to listOf("pink", "গোলাপি", "গোলাপী"),
        "Brown" to listOf("brown", "বাদামি", "বাদামী"),
        "Grey" to listOf("grey", "gray", "ধূসর"),
        "Maroon" to listOf("maroon", "মেরুন"),
        "Cyan" to listOf("cyan", "sky", "আকাশি", "আকাশী")
    )

    private val BN_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun normalizeDigits(input: String): String = buildString(input.length) {
        for (ch in input) {
            val idx = BN_DIGITS.indexOf(ch)
            if (idx >= 0) append(('0' + idx)) else append(ch)
        }
    }

    private fun fmtNum(value: Long, isBangla: Boolean): String {
        val raw = value.toString()
        if (!isBangla) return raw
        return buildString(raw.length) {
            for (ch in raw) {
                if (ch in '0'..'9') append(BN_DIGITS[ch - '0']) else append(ch)
            }
        }
    }

    private fun fmtNum(value: Int, isBangla: Boolean): String = fmtNum(value.toLong(), isBangla)

    private fun fmtPct(value: Double, isBangla: Boolean): String {
        val raw = CenteringAnalysisEngine.formatPercent(value)
        if (!isBangla) return raw
        return buildString(raw.length) {
            for (ch in raw) {
                if (ch in '0'..'9') append(BN_DIGITS[ch - '0']) else append(ch)
            }
        }
    }

    private fun matchesColorAlias(entryColor: ConeColorItem, canonicalOrCustom: String): Boolean {
        val target = canonicalOrCustom.trim().lowercase(Locale.US)
        val entryName = entryColor.name.trim().lowercase(Locale.US)
        if (entryName == target || entryName.contains(target) || target.contains(entryName)) return true
        val synEntry = COLOR_SYNONYMS.firstOrNull { (canon, aliases) ->
            canon.equals(target, ignoreCase = true) || aliases.any { it == target }
        }
        if (synEntry != null) {
            return synEntry.second.any { entryName == it || entryName.contains(it) } ||
                entryName == synEntry.first.lowercase(Locale.US)
        }
        return false
    }

    private fun detectDateRange(
        normLower: String,
        isBangla: Boolean,
        nowMs: Long
    ): Triple<String?, String?, String?> {
        // Explicit custom ISO date range: yyyy-MM-dd to/থেকে yyyy-MM-dd
        Regex("(20\\d{2}-\\d{2}-\\d{2})\\s*(?:to|থেকে|–|-|~|and|এবং)\\s*(20\\d{2}-\\d{2}-\\d{2})")
            .find(normLower)?.let { m ->
                val a = m.groupValues[1]
                val b = m.groupValues[2]
                val start = if (a <= b) a else b
                val end = if (a <= b) b else a
                return Triple(start, end, "$start – $end")
            }
        // Single explicit ISO date
        Regex("\\b(20\\d{2}-\\d{2}-\\d{2})\\b").find(normLower)?.groupValues?.get(1)?.let { iso ->
            return Triple(iso, iso, iso)
        }
        return when {
            normLower.contains("গতকাল") || normLower.contains("yesterday") -> {
                val d = DateTimeUtil.daysAgoKey(1, nowMs)
                Triple(d, d, if (isBangla) "গতকাল ($d)" else "Yesterday ($d)")
            }
            normLower.contains("আজ") || normLower.contains("আজকে") || normLower.contains("today") -> {
                val d = DateTimeUtil.todayKey(nowMs)
                Triple(d, d, if (isBangla) "আজ ($d)" else "Today ($d)")
            }
            normLower.contains("গত 30 দিন") || normLower.contains("গত ৩০ দিন") ||
                normLower.contains("গত ত্রিশ দিন") || normLower.contains("30 দিন") ||
                normLower.contains("last 30 days") || normLower.contains("past 30 days") -> {
                val start = DateTimeUtil.daysAgoKey(29, nowMs)
                val end = DateTimeUtil.todayKey(nowMs)
                Triple(start, end, if (isBangla) "গত ৩০ দিন ($start – $end)" else "Last 30 days ($start – $end)")
            }
            normLower.contains("গত 7 দিন") || normLower.contains("গত ৭ দিন") ||
                normLower.contains("গত সাত দিন") || normLower.contains("গত সপ্তাহ") ||
                normLower.contains("7 দিন") || normLower.contains("last 7 days") ||
                normLower.contains("past 7 days") || normLower.contains("last week") ||
                normLower.contains("this week") -> {
                val start = DateTimeUtil.daysAgoKey(6, nowMs)
                val end = DateTimeUtil.todayKey(nowMs)
                Triple(start, end, if (isBangla) "গত ৭ দিন ($start – $end)" else "Last 7 days ($start – $end)")
            }
            normLower.contains("গত মাস") || normLower.contains("আগের মাস") ||
                normLower.contains("previous month") || normLower.contains("last month") -> {
                val (s, e) = DateTimeUtil.lastMonthRange(nowMs)
                Triple(s, e, if (isBangla) "গত মাস ($s – $e)" else "Last month ($s – $e)")
            }
            normLower.contains("এই মাস") || normLower.contains("চলতি মাস") || normLower.contains("this month") -> {
                val (s, e) = DateTimeUtil.thisMonthRange(nowMs)
                Triple(s, e, if (isBangla) "এই মাস ($s – $e)" else "This month ($s – $e)")
            }
            else -> Triple(null, null, null)
        }
    }

    private fun extractCount(normLower: String, knownCounts: List<String>): String? {
        val sortedKnown = knownCounts.distinct().sortedByDescending { it.length }
        for (c in sortedKnown) {
            val cLower = c.trim().lowercase(Locale.US)
            val baseNum = cLower.removeSuffix("s").trim()
            if (Regex("(^|[\\s,.:;!?])${Regex.escape(cLower)}(\\s|কাউন্ট|কাউন্টে|count|এর|$)").containsMatchIn(normLower)) {
                return c
            }
            if (baseNum.isNotEmpty() && baseNum.all { it.isDigit() } &&
                Regex("(^|\\s)$baseNum\\s*(s|কাউন্ট|কাউন্টে|count)?(\\s|$)").containsMatchIn(normLower) &&
                (normLower.contains("কাউন্ট") || normLower.contains("count") || normLower.contains("${baseNum}s"))
            ) {
                return c
            }
        }
        Regex("\\b(\\d{1,3})\\s*s\\b").find(normLower)?.groupValues?.get(1)?.let { num ->
            val matchKnown = sortedKnown.firstOrNull { it.lowercase(Locale.US) == "${num}s" || it == num }
            return matchKnown ?: "${num}s"
        }
        Regex("(\\d{1,3})\\s*(?:কাউন্ট|কাউন্টে|কাউন্টের|count)").find(normLower)?.groupValues?.get(1)?.let { num ->
            val matchKnown = sortedKnown.firstOrNull { it.lowercase(Locale.US) == "${num}s" || it == num }
            return matchKnown ?: "${num}s"
        }
        Regex("(?:count|কাউন্ট)\\s*[:#]?\\s*(\\d{1,3})").find(normLower)?.groupValues?.get(1)?.let { num ->
            val matchKnown = sortedKnown.firstOrNull { it.lowercase(Locale.US) == "${num}s" || it == num }
            return matchKnown ?: "${num}s"
        }
        return null
    }

    private fun extractLot(rawNorm: String, normLower: String, knownLots: List<String>): String? {
        val sortedLots = knownLots.distinct().sortedByDescending { it.length }
        for (l in sortedLots) {
            val lLower = l.trim().lowercase(Locale.US)
            if (lLower.isNotEmpty() && Regex("(^|[\\s,.:;!?/])${Regex.escape(lLower)}([\\s,.:;!?/]|এর|$)").containsMatchIn(normLower)) {
                return l
            }
        }
        Regex("\\b(l-\\d+[a-z0-9-]*)\\b", RegexOption.IGNORE_CASE).find(rawNorm)?.groupValues?.get(1)?.let {
            return it.uppercase(Locale.US)
        }
        Regex("(?:lot|লট|লটে|লটের)\\s*(?:নম্বর|no\\.?|#|:)?\\s*([a-z0-9][a-z0-9_-]*)", RegexOption.IGNORE_CASE)
            .find(rawNorm)?.groupValues?.get(1)?.let { return it }
        return null
    }

    private fun extractColors(normLower: String, knownColorNames: List<String>): List<String> {
        val found = linkedSetOf<String>()
        for (custom in knownColorNames.distinct().sortedByDescending { it.length }) {
            val cl = custom.trim().lowercase(Locale.US)
            if (cl.length >= 2 && normLower.contains(cl)) {
                found.add(custom)
            }
        }
        for ((canonical, aliases) in COLOR_SYNONYMS) {
            if (aliases.any { alias ->
                    Regex("(^|[\\s,+&/\\-]|\\b)${Regex.escape(alias)}([\\s,+&/\\-]|এর|র|ে|$)").containsMatchIn(normLower)
                }
            ) {
                if (found.none { it.equals(canonical, ignoreCase = true) }) {
                    found.add(canonical)
                }
            }
        }
        return found.toList()
    }

    private fun extractMachine(rawNorm: String, normLower: String, knownMachines: List<String>): String? {
        val stopWords = setOf(
            "WISE", "IN", "IS", "HAS", "HAVE", "PROBLEM", "PROBLEMS", "HISTORY", "REPORT",
            "REPORTS", "WITH", "THAT", "AND", "OR", "THE", "LIST", "RANKING", "NUMBER",
            "NUM", "COUNT", "INSPECTION", "COMPARISON", "COMPARE", "SIDE", "ALL", "MOST"
        )
        // Explicit Machine / M/C / RM / মেশিন pattern
        Regex("(?:machine|m/c|mc|rm|মেশিন)\\s*(?:no\\.?|নম্বর|#|:|-)?\\s*([a-z0-9]+)", RegexOption.IGNORE_CASE)
            .find(rawNorm)?.groupValues?.get(1)?.let { token ->
                val upper = token.uppercase(Locale.US)
                val targetKey = CenteringAnalysisEngine.normalizeMachineKey(token)
                val matchKnown = knownMachines.firstOrNull { CenteringAnalysisEngine.normalizeMachineKey(it) == targetKey }
                if (matchKnown != null) return matchKnown
                if (upper !in stopWords && token.any { it.isDigit() }) return upper
            }
        // Check exact stored machine labels (like "RM-05")
        for (mc in knownMachines.distinct().sortedByDescending { it.length }) {
            val ml = mc.trim().lowercase(Locale.US)
            if (ml.length >= 3 && normLower.contains(ml)) return mc
        }
        return null
    }

    private fun extractSpindleNumber(normLower: String): Int? {
        Regex("(?:spindle|স্পিন্ডল|স্পিন্ডেল)\\s*(?:no\\.?|নম্বর|#|:|-)?\\s*(\\d{1,3})")
            .find(normLower)?.groupValues?.get(1)?.toIntOrNull()?.let { return it }
        Regex("(\\d{1,3})\\s*(?:নম্বর|no\\.?)?\\s*(?:spindle|স্পিন্ডল|স্পিন্ডেল)")
            .find(normLower)?.groupValues?.get(1)?.toIntOrNull()?.let { return it }
        return null
    }

    private fun extractSideFilter(normLower: String): String? {
        val mentionsA = normLower.contains("side a") || normLower.contains("side-a") || normLower.contains("সাইড a") || normLower.contains("সাইড এ")
        val mentionsB = normLower.contains("side b") || normLower.contains("side-b") || normLower.contains("সাইড b") || normLower.contains("সাইড বি")
        return when {
            mentionsA && mentionsB -> null // Comparing both
            mentionsA -> SpindleSpec.SIDE_A_CODE
            mentionsB -> SpindleSpec.SIDE_B_CODE
            else -> null
        }
    }

    private fun extractTopLimit(normLower: String, defaultLimit: Int = 10): Int {
        Regex("(?:top|শীর্ষ|সেরা)\\s*(\\d{1,2})").find(normLower)?.groupValues?.get(1)?.toIntOrNull()?.let {
            return it.coerceIn(1, 50)
        }
        Regex("(\\d{1,2})\\s*(?:টি|টা)?\\s*(?:spindle|স্পিন্ডল|machine|মেশিন)").find(normLower)?.groupValues?.get(1)?.toIntOrNull()?.let {
            if (normLower.contains("সবচেয়ে") || normLower.contains("সর্বাধিক") || normLower.contains("top") || normLower.contains("দেখাও") || normLower.contains("show")) {
                return it.coerceIn(1, 50)
            }
        }
        return defaultLimit
    }

    private fun extractOrdinalFollowUp(normLower: String): Int? = when {
        normLower.contains("দ্বিতীয়") || normLower.contains("২য়") || normLower.contains("second") || normLower.contains("2nd") -> 1
        normLower.contains("তৃতীয়") || normLower.contains("৩য়") || normLower.contains("third") || normLower.contains("3rd") -> 2
        normLower.contains("চতুর্থ") || normLower.contains("৪র্থ") || normLower.contains("fourth") || normLower.contains("4th") -> 3
        normLower.contains("পঞ্চম") || normLower.contains("৫ম") || normLower.contains("fifth") || normLower.contains("5th") -> 4
        else -> null
    }

    private fun dateRangeText(isBn: Boolean, dateLabel: String?): String =
        dateLabel ?: if (isBn) "সকল সংরক্ষিত ইতিহাস (All History)" else "All Available History"

    /**
     * Backward-compatible production-only overload (kept for existing tests/callers).
     */
    fun answer(
        question: String,
        entries: List<ProductionEntryEntity>,
        language: AppLanguage,
        priorContext: JoyQueryContext = JoyQueryContext(),
        nowMs: Long = System.currentTimeMillis()
    ): JoyResponse = answer(
        question = question,
        entries = entries,
        centeringSessions = emptyList(),
        language = language,
        priorContext = priorContext,
        nowMs = nowMs
    )

    /**
     * Unified read-only query entry point for Production + Centering Intelligence.
     */
    fun answer(
        question: String,
        entries: List<ProductionEntryEntity>,
        centeringSessions: List<SessionWithProblems>,
        language: AppLanguage,
        priorContext: JoyQueryContext = JoyQueryContext(),
        nowMs: Long = System.currentTimeMillis()
    ): JoyResponse {
        val isBn = language == AppLanguage.BANGLA
        val trimmed = question.trim()
        if (trimmed.isEmpty()) {
            return JoyResponse(
                text = if (isBn) "দয়া করে আপনার প্রশ্ন লিখুন।" else "Please type your question.",
                updatedContext = priorContext,
                isVerified = true
            )
        }

        val verification = ProductionCalculationEngine.verifyCalculationIntegrity(entries)
        val normText = normalizeDigits(trimmed)
        val lower = normText.lowercase(Locale.US)

        val knownCounts = entries.map { it.countSnapshot }.distinct()
        val knownLots = entries.map { it.lotSnapshot }.distinct()
        val knownColorNames = entries.flatMap { e -> e.colors.map { it.name } }.distinct()
        val knownMachines = centeringSessions.map { it.session.machineNumber }.distinct()

        val (startDate, endDate, dateLabel) = detectDateRange(lower, isBn, nowMs)
        val extractedCount = extractCount(lower, knownCounts)
        val extractedLot = extractLot(normText, lower, knownLots)
        val extractedColors = extractColors(lower, knownColorNames)
        val extractedMachine = extractMachine(normText, lower, knownMachines)
        val extractedSpindle = extractSpindleNumber(lower)
        val extractedSide = extractSideFilter(lower)
        val ordinalIdx = extractOrdinalFollowUp(lower)

        val mentionsBanglaCone = Regex("(?:কত|মোট|বাকি|অবশিষ্ট|খুচরা|পূর্ণ|একটি|টি|\\d+)\\s*কোন|কোন\\s*(?:টু|বাকি|অবশিষ্ট|আছে|হয়েছে)").containsMatchIn(lower)
        val mentionsProduction = lower.contains("ব্যাগ") || lower.contains("bag") ||
            mentionsBanglaCone || lower.contains("cone") ||
            lower.contains("কাউন্ট") || lower.contains("count") ||
            lower.contains("লট") || lower.contains("lot") ||
            lower.contains("প্রোডাকশন") || lower.contains("production") ||
            lower.contains("কালার") || lower.contains("রঙ") || lower.contains("color") ||
            extractedCount != null || extractedLot != null || extractedColors.isNotEmpty()

        val mentionsCentering = lower.contains("spindle") || lower.contains("স্পিন্ডল") || lower.contains("স্পিন্ডেল") ||
            lower.contains("machine") || lower.contains("মেশিন") || lower.contains("m/c") ||
            lower.contains("side a") || lower.contains("side b") || lower.contains("সাইড") ||
            lower.contains("centering") || lower.contains("সেন্টারিং") ||
            lower.contains("inspection") || lower.contains("ইন্সপেকশন") ||
            lower.contains("problem") || lower.contains("সমস্যা") ||
            lower.contains("repeat") || lower.contains("বারবার") ||
            lower.contains("পুনরাবৃত্তি") || lower.contains("ranking") || lower.contains("র‍্যাংকিং") ||
            extractedMachine != null || extractedSpindle != null

        val isHelpAsk = lower.contains("সাহায্য") || lower.contains("কী করতে পারো") || lower.contains("কি করতে পারো") ||
            lower.contains("help") || lower.contains("what can you") ||
            lower == "hi" || lower == "hello" || lower == "হ্যালো" || lower == "জয়"

        val isVerifyAsk = lower.contains("যাচাই") || lower.contains("ভুল") || lower.contains("অমিল") ||
            lower.contains("verify") || lower.contains("check calculation") || lower.contains("integrity") || lower.contains("discrepancy")

        if (isHelpAsk) {
            return helpResponse(isBn, priorContext, verification)
        }
        if (isVerifyAsk && !mentionsCentering) {
            return verificationResponse(isBn, priorContext, verification)
        }

        // Combined query: both Production AND Centering explicitly asked together
        if (mentionsProduction && mentionsCentering) {
            return answerCombined(
                entries = entries,
                centeringSessions = centeringSessions,
                isBn = isBn,
                startDate = startDate,
                endDate = endDate,
                dateLabel = dateLabel,
                verification = verification,
                priorContext = priorContext
            )
        }

        // Follow-up routing using prior domain context
        val isOrdinalFollowUp = ordinalIdx != null && priorContext.lastRankKind != null && !mentionsProduction
        val isCenteringFollowUp = (priorContext.lastDomain == Domain.CENTERING.name) &&
            !mentionsProduction &&
            (lower.startsWith("সেখানে") || lower.startsWith("ওখানে") || lower.startsWith("ওই মেশিন") ||
                lower.startsWith("তার ") || lower.startsWith("আর ") || lower.startsWith("there") ||
                lower.contains("which spindle") || lower.contains("second") || lower.contains("next") ||
                isOrdinalFollowUp)

        if (mentionsCentering || isCenteringFollowUp) {
            return answerCentering(
                lower = lower,
                sessions = centeringSessions,
                isBn = isBn,
                startDate = startDate,
                endDate = endDate,
                dateLabel = dateLabel,
                extractedMachine = extractedMachine,
                extractedSpindle = extractedSpindle,
                extractedSide = extractedSide,
                ordinalIdx = ordinalIdx,
                priorContext = priorContext,
                nowMs = nowMs
            )
        }

        // Otherwise handle Production Intelligence (existing exact-integer v3 logic)
        return answerProduction(
            lower = lower,
            entries = entries,
            isBn = isBn,
            startDate = startDate,
            endDate = endDate,
            dateLabel = dateLabel,
            extractedCount = extractedCount,
            extractedLot = extractedLot,
            extractedColors = extractedColors,
            verification = verification,
            priorContext = priorContext
        )
    }

    // ==================== CENTERING INTELLIGENCE ENGINE ====================

    private fun answerCentering(
        lower: String,
        sessions: List<SessionWithProblems>,
        isBn: Boolean,
        startDate: String?,
        endDate: String?,
        dateLabel: String?,
        extractedMachine: String?,
        extractedSpindle: Int?,
        extractedSide: String?,
        ordinalIdx: Int?,
        priorContext: JoyQueryContext,
        nowMs: Long
    ): JoyResponse {
        // Honest empty database guard
        if (sessions.isEmpty()) {
            val msg = if (isBn) {
                "এই মুহূর্তে কোনো Centering Inspection রেকর্ড সংরক্ষিত নেই। তাই কোনো মেশিন, স্পিন্ডল বা Side A/B পরিসংখ্যান দেখানো যাচ্ছে না।"
            } else {
                "No Centering Inspection records are saved yet, so no machine, spindle, or Side A/B statistics exist."
            }
            return JoyResponse(msg, JoyQueryContext(lastDomain = Domain.CENTERING.name), true)
        }

        val effMachine = extractedMachine ?: if (
            lower.startsWith("সেখানে") || lower.startsWith("ওখানে") ||
            lower.contains("there") || lower.startsWith("তার") ||
            (ordinalIdx != null && priorContext.lastRankKind == "SPINDLE")
        ) priorContext.lastMachine else null

        val effStart = startDate ?: if (ordinalIdx != null || lower.startsWith("সেখানে") || lower.contains("there")) priorContext.lastStartDate else null
        val effEnd = endDate ?: if (ordinalIdx != null || lower.startsWith("সেখানে") || lower.contains("there")) priorContext.lastEndDate else null
        val effDateLabel = dateLabel ?: if (ordinalIdx != null || lower.startsWith("সেখানে") || lower.contains("there")) priorContext.lastDateLabel else null
        val rangeDisplay = dateRangeText(isBn, effDateLabel)

        val isTopAsk = lower.contains("সবচেয়ে বেশি") || lower.contains("সর্বাধিক") || lower.contains("শীর্ষ") ||
            lower.contains("top") || lower.contains("most") || lower.contains("highest") || lower.contains("বেশি")
        val isBestAsk = lower.contains("সবচেয়ে ভালো") || lower.contains("কম সমস্যা") || lower.contains("কম problem") ||
            lower.contains("best") || lower.contains("lowest") || lower.contains("cleanest") || lower.contains("fewest")
        val isLatestAsk = lower.contains("সর্বশেষ") || lower.contains("শেষ ") || lower.contains("latest") || lower.contains("last inspection")
        val isRepeatAsk = lower.contains("repeat") || lower.contains("বারবার") || lower.contains("পুনরাবৃত্তি") ||
            lower.contains("একই spindle") || lower.contains("recurring") || lower.contains("multiple")
        val isSideAsk = lower.contains("side a") || lower.contains("side b") || lower.contains("সাইড") ||
            lower.contains("percentage") || lower.contains("শতকরা") || lower.contains("হার")
        val isCompareMonths = (lower.contains("তুলনা") || lower.contains("compare") || lower.contains("বেড়েছে নাকি কমেছে")) &&
            (lower.contains("গত মাস") || lower.contains("আগের মাস") || lower.contains("last month") || lower.contains("previous month"))
        val isTrendAsk = lower.contains("আগের তুলনায়") || lower.contains("বেড়েছে") || lower.contains("কমেছে") ||
            lower.contains("increased") || lower.contains("decreased") || lower.contains("trend")
        val isRankingAsk = lower.contains("ranking") || lower.contains("র‍্যাংকিং") || lower.contains("তালিকা") ||
            lower.contains("তুলনা") || lower.contains("compare")
        val isMentionsSpindle = lower.contains("spindle") || lower.contains("স্পিন্ডল") || lower.contains("স্পিন্ডেল")
        val isMentionsMachine = lower.contains("machine") || lower.contains("মেশিন") || lower.contains("m/c")

        val baseCtx = JoyQueryContext(
            lastDomain = Domain.CENTERING.name,
            lastMachine = effMachine,
            lastSpindle = extractedSpindle,
            lastSide = extractedSide,
            lastStartDate = effStart,
            lastEndDate = effEnd,
            lastDateLabel = effDateLabel
        )

        // 1. Ordinal follow-up ("আর দ্বিতীয়টি?" / "and the second one?")
        if (ordinalIdx != null && priorContext.lastRankKind != null) {
            if (priorContext.lastRankKind == "SPINDLE") {
                val list = CenteringAnalysisEngine.getSpindleProblemFrequency(
                    sessions, effStart, effEnd, effMachine, extractedSide ?: priorContext.lastSide
                )
                if (ordinalIdx >= list.size) {
                    val msg = if (isBn) "এই শর্তে মাত্র ${fmtNum(list.size, true)}টি Problem Spindle রেকর্ড পাওয়া গেছে, তাই ${fmtNum(ordinalIdx + 1, true)} নম্বর নেই।"
                    else "Only ${list.size} problem spindle(s) exist for this filter, so rank #${ordinalIdx + 1} is unavailable."
                    return JoyResponse(msg, baseCtx, true)
                }
                val item = list[ordinalIdx]
                val msg = if (isBn) {
                    val mcScope = effMachine?.let { "Machine $it-এর " }.orEmpty()
                    "${mcScope}History অনুযায়ী #${fmtNum(ordinalIdx + 1, true)} সর্বাধিক Problem Spindle হলো **Spindle ${item.spindleNumber}** (Side ${item.side}) — ${fmtNum(item.occurrenceCount, true)}টি Inspection Record-এ পাওয়া গেছে।\nDate Range: $rangeDisplay"
                } else {
                    val mcScope = effMachine?.let { "Machine $it: " }.orEmpty()
                    "${mcScope}Rank #${ordinalIdx + 1} problem spindle is **Spindle ${item.spindleNumber}** (Side ${item.side}), recorded in ${item.occurrenceCount} inspection session(s).\nDate Range: $rangeDisplay"
                }
                return JoyResponse(
                    text = msg,
                    updatedContext = baseCtx.copy(
                        lastSpindle = item.spindleNumber,
                        lastRankIndex = ordinalIdx,
                        lastRankKind = "SPINDLE",
                        lastCenteringReportType = CenteringAnalysisEngine.CenteringReportType.TOP_10_SPINDLES.name,
                        lastIntent = Intent.CENTERING_FOLLOW_UP_RANK.name
                    ),
                    isVerified = true,
                    hasReportShortcut = true,
                    reportFilter = JoyReportFilter(
                        domain = Domain.CENTERING,
                        machineFilter = effMachine,
                        sideFilter = extractedSide ?: priorContext.lastSide,
                        centeringReportType = CenteringAnalysisEngine.CenteringReportType.TOP_10_SPINDLES,
                        startDate = effStart,
                        endDate = effEnd,
                        label = effMachine?.let { "M/C $it Top Spindles" } ?: "Top Spindles"
                    )
                )
            } else {
                val list = CenteringAnalysisEngine.getMachineProblemRanking(sessions, effStart, effEnd, extractedSide)
                if (ordinalIdx >= list.size) {
                    val msg = if (isBn) "মাত্র ${fmtNum(list.size, true)}টি Machine রেকর্ড আছে, তাই ${fmtNum(ordinalIdx + 1, true)} নম্বর পাওয়া যায়নি।"
                    else "Only ${list.size} machine(s) are recorded, so rank #${ordinalIdx + 1} is unavailable."
                    return JoyResponse(msg, baseCtx, true)
                }
                val m = list[ordinalIdx]
                val msg = if (isBn) {
                    "Machine Ranking #${fmtNum(ordinalIdx + 1, true)}: **Machine ${m.machineNumber}**\n" +
                        "• মোট Problem Record: ${fmtNum(m.totalProblemRecords, true)}\n" +
                        "• আলাদা (Unique) Spindle: ${fmtNum(m.uniqueProblemSpindles, true)}\n" +
                        "• Repeat Problem Spindle: ${fmtNum(m.repeatedProblemSpindleCount, true)}\n" +
                        "• Inspection সেশন: ${fmtNum(m.totalSessions, true)}\nDate Range: $rangeDisplay"
                } else {
                    "Machine Rank #${ordinalIdx + 1}: **Machine ${m.machineNumber}**\n" +
                        "• Total Problem Records: ${m.totalProblemRecords}\n" +
                        "• Unique Problem Spindles: ${m.uniqueProblemSpindles}\n" +
                        "• Repeated Problem Spindles: ${m.repeatedProblemSpindleCount}\n" +
                        "• Inspection Sessions: ${m.totalSessions}\nDate Range: $rangeDisplay"
                }
                return JoyResponse(
                    text = msg,
                    updatedContext = baseCtx.copy(
                        lastMachine = m.machineNumber,
                        lastRankIndex = ordinalIdx,
                        lastRankKind = "MACHINE",
                        lastCenteringReportType = CenteringAnalysisEngine.CenteringReportType.MACHINE_COMPARISON.name,
                        lastIntent = Intent.CENTERING_FOLLOW_UP_RANK.name
                    ),
                    isVerified = true,
                    hasReportShortcut = true,
                    reportFilter = JoyReportFilter(
                        domain = Domain.CENTERING,
                        machineFilter = m.machineNumber,
                        centeringReportType = CenteringAnalysisEngine.CenteringReportType.MACHINE_SUMMARY,
                        startDate = effStart,
                        endDate = effEnd,
                        label = "M/C ${m.machineNumber}"
                    )
                )
            }
        }

        // 2. Period comparison (This month vs Last month)
        if (isCompareMonths) {
            val (curS, curE) = DateTimeUtil.thisMonthRange(nowMs)
            val (prevS, prevE) = DateTimeUtil.lastMonthRange(nowMs)
            val cmp = CenteringAnalysisEngine.compareDatePeriods(
                sessions = sessions,
                currentStart = curS,
                currentEnd = curE,
                currentLabel = if (isBn) "এই মাস ($curS – $curE)" else "This Month ($curS – $curE)",
                previousStart = prevS,
                previousEnd = prevE,
                previousLabel = if (isBn) "গত মাস ($prevS – $prevE)" else "Last Month ($prevS – $prevE)",
                machineFilter = effMachine
            )
            val dirBn = when {
                cmp.problemDelta > 0 -> "বেড়েছে (+${fmtNum(cmp.problemDelta, true)})"
                cmp.problemDelta < 0 -> "কমেছে (${fmtNum(cmp.problemDelta, true)})"
                else -> "অপরিবর্তিত (০)"
            }
            val dirEn = when {
                cmp.problemDelta > 0 -> "Increased (+${cmp.problemDelta})"
                cmp.problemDelta < 0 -> "Decreased (${cmp.problemDelta})"
                else -> "Unchanged (0)"
            }
            val note = if (cmp.currentSessions != cmp.previousSessions) {
                if (isBn) "\nনোট: দুই মাসে Inspection সেশন সংখ্যা ভিন্ন (${fmtNum(cmp.previousSessions, true)} বনাম ${fmtNum(cmp.currentSessions, true)}), তাই শুধু মোট সংখ্যা দিয়ে প্রকৃত হার তুলনা করা ঠিক নয়।"
                else "\nNote: Session counts differ (${cmp.previousSessions} vs ${cmp.currentSessions}), so raw problem totals alone do not show a true rate change."
            } else ""
            val msg = if (isBn) {
                "মাসভিত্তিক Centering তুলনা${effMachine?.let { " (Machine $it)" }.orEmpty()}:\n" +
                    "• ${cmp.previousLabel}: ${fmtNum(cmp.previousProblems, true)} Problem Record (${fmtNum(cmp.previousSessions, true)} সেশন, Side A: ${fmtNum(cmp.previousSideA, true)}, Side B: ${fmtNum(cmp.previousSideB, true)})\n" +
                    "• ${cmp.currentLabel}: ${fmtNum(cmp.currentProblems, true)} Problem Record (${fmtNum(cmp.currentSessions, true)} সেশন, Side A: ${fmtNum(cmp.currentSideA, true)}, Side B: ${fmtNum(cmp.currentSideB, true)})\n" +
                    "• পরিবর্তন: **$dirBn**$note"
            } else {
                "Month-over-Month Centering Comparison${effMachine?.let { " (Machine $it)" }.orEmpty()}:\n" +
                    "• ${cmp.previousLabel}: ${cmp.previousProblems} problem record(s) (${cmp.previousSessions} session(s), Side A: ${cmp.previousSideA}, Side B: ${cmp.previousSideB})\n" +
                    "• ${cmp.currentLabel}: ${cmp.currentProblems} problem record(s) (${cmp.currentSessions} session(s), Side A: ${cmp.currentSideA}, Side B: ${cmp.currentSideB})\n" +
                    "• Change: **$dirEn**$note"
            }
            return JoyResponse(
                text = msg,
                updatedContext = baseCtx.copy(
                    lastCenteringReportType = CenteringAnalysisEngine.CenteringReportType.DATE_WISE.name,
                    lastIntent = Intent.CENTERING_PERIOD_COMPARISON.name
                ),
                isVerified = true,
                hasReportShortcut = true,
                reportFilter = JoyReportFilter(
                    domain = Domain.CENTERING,
                    machineFilter = effMachine,
                    centeringReportType = CenteringAnalysisEngine.CenteringReportType.DATE_WISE,
                    label = if (isBn) "তারিখভিত্তিক রিপোর্ট" else "Date-wise Report"
                )
            )
        }

        // 3. Machine increase/decrease trend check
        if (isTrendAsk) {
            val summaries = CenteringAnalysisEngine.getMachineInspectionSummary(sessions, effStart, effEnd, extractedSide)
            val withTwo = summaries.mapNotNull { m ->
                val ordered = sessions
                    .filter { CenteringAnalysisEngine.normalizeMachineKey(it.session.machineNumber) == CenteringAnalysisEngine.normalizeMachineKey(m.machineNumber) }
                    .sortedByDescending { maxOf(it.session.completedAtMs ?: 0L, it.session.updatedAtMs) }
                if (ordered.size < 2) null
                else {
                    val delta = ordered[0].problemCount - ordered[1].problemCount
                    Triple(m.machineNumber, ordered[1].problemCount to ordered[0].problemCount, delta)
                }
            }.sortedByDescending { it.third }

            if (withTwo.isEmpty()) {
                val msg = if (isBn) "তুলনা করার মতো কোনো Machine-এ কমপক্ষে ২টি Inspection সেশন সংরক্ষিত নেই।"
                else "No machine has at least 2 inspection sessions yet to measure a trend."
                return JoyResponse(msg, baseCtx, true)
            }
            val lines = withTwo.take(6).joinToString("\n") { (mc, pair, delta) ->
                val tag = when {
                    delta > 0 -> if (isBn) "বেড়েছে +${fmtNum(delta, true)}" else "↑ +$delta"
                    delta < 0 -> if (isBn) "কমেছে ${fmtNum(delta, true)}" else "↓ $delta"
                    else -> if (isBn) "অপরিবর্তিত" else "no change"
                }
                if (isBn) "• Machine $mc: ${fmtNum(pair.first, true)} → ${fmtNum(pair.second, true)} ($tag)"
                else "• Machine $mc: ${pair.first} → ${pair.second} ($tag)"
            }
            val msg = if (isBn) {
                "সর্বশেষ দুটি Inspection সেশনের তুলনা (Machine-wise Trend):\n$lines\n\nনোট: কোনো স্পিন্ডল তালিকা থেকে বাদ পড়া মানেই সেটি মেরামত হয়েছে এমন নয়; যাচাইকৃত সমাধান রেকর্ড ছাড়া মেরামত নিশ্চিত বলা যায় না।"
            } else {
                "Latest vs Previous Inspection Trend (per machine):\n$lines\n\nNote: Absence of a spindle in a newer session does not automatically prove it was repaired."
            }
            return JoyResponse(
                text = msg,
                updatedContext = baseCtx.copy(lastCenteringReportType = CenteringAnalysisEngine.CenteringReportType.MACHINE_COMPARISON.name),
                isVerified = true,
                hasReportShortcut = true,
                reportFilter = JoyReportFilter(
                    domain = Domain.CENTERING,
                    centeringReportType = CenteringAnalysisEngine.CenteringReportType.MACHINE_COMPARISON,
                    label = if (isBn) "মেশিন তুলনা" else "Machine Comparison"
                )
            )
        }

        // 4. Specific Spindle Lookup ("Spindle 125 কতবার Problem হিসেবে এসেছে?")
        if (extractedSpindle != null) {
            if (!SpindleSpec.isValidSpindle(extractedSpindle)) {
                val msg = if (isBn) "Spindle $extractedSpindle অবৈধ। প্রতিটি মেশিনে মোট ৫২৮টি স্পিন্ডল থাকে (Side A: ১–২৬২, Side B: ২৬৩–৫২৮)।"
                else "Spindle $extractedSpindle is out of range. Every machine has 528 spindles (Side A: 1–262, Side B: 263–528)."
                return JoyResponse(msg, baseCtx, true)
            }
            val freqList = CenteringAnalysisEngine.getSpindleProblemFrequency(sessions, effStart, effEnd, effMachine, null)
            val hit = freqList.firstOrNull { it.spindleNumber == extractedSpindle }
            val side = SpindleSpec.sideFor(extractedSpindle)
            val msg = if (hit == null) {
                if (isBn) "Spindle ${fmtNum(extractedSpindle, true)} (Side $side) — $rangeDisplay সময়ে${effMachine?.let { " Machine $it-এ" }.orEmpty()} কোনো Problem রেকর্ড পাওয়া যায়নি।"
                else "Spindle $extractedSpindle (Side $side) has 0 recorded problems in $rangeDisplay${effMachine?.let { " for Machine $it" }.orEmpty()}."
            } else {
                val mList = hit.machines.joinToString(", ")
                val dList = hit.dates.take(5).joinToString(", ")
                val repeatNoteBn = if (hit.isRepeated) "হ্যাঁ (একাধিক সেশনে Repeat Problem)" else "না (একবার রেকর্ড হয়েছে)"
                val repeatNoteEn = if (hit.isRepeated) "Yes (repeated across sessions)" else "No (recorded once)"
                if (isBn) {
                    "Spindle ${fmtNum(extractedSpindle, true)} (Side $side) বিশ্লেষণ:\n" +
                        "• মোট Problem হিসেবে এসেছে: **${fmtNum(hit.occurrenceCount, true)} বার**\n" +
                        "• Repeat Problem?: $repeatNoteBn\n" +
                        "• Machine(s): $mList\n" +
                        "• তারিখসমূহ: $dList\n" +
                        "Date Range: $rangeDisplay"
                } else {
                    "Spindle $extractedSpindle (Side $side) Analysis:\n" +
                        "• Recorded as problem: **${hit.occurrenceCount} time(s)**\n" +
                        "• Repeated problem?: $repeatNoteEn\n" +
                        "• Machine(s): $mList\n" +
                        "• Date(s): $dList\n" +
                        "Date Range: $rangeDisplay"
                }
            }
            return JoyResponse(
                text = msg,
                updatedContext = baseCtx.copy(
                    lastSpindle = extractedSpindle,
                    lastSide = side,
                    lastCenteringReportType = CenteringAnalysisEngine.CenteringReportType.SPINDLE_FREQUENCY.name,
                    lastIntent = Intent.CENTERING_SPINDLE_LOOKUP.name
                ),
                isVerified = true,
                hasReportShortcut = true,
                reportFilter = JoyReportFilter(
                    domain = Domain.CENTERING,
                    machineFilter = effMachine,
                    sideFilter = side,
                    centeringReportType = CenteringAnalysisEngine.CenteringReportType.SPINDLE_FREQUENCY,
                    startDate = effStart,
                    endDate = effEnd,
                    label = "Spindle $extractedSpindle"
                )
            )
        }

        // 5. Latest Inspection for a Machine (or overall)
        if (isLatestAsk) {
            val latest = CenteringAnalysisEngine.getLatestMachineInspection(sessions, effMachine)
            if (latest == null) {
                val msg = if (isBn) "${effMachine?.let { "Machine $it-এর " }.orEmpty()}কোনো Inspection সেশন পাওয়া যায়নি।"
                else "No inspection session found${effMachine?.let { " for Machine $it" }.orEmpty()}."
                return JoyResponse(msg, baseCtx, true)
            }
            val sideAList = latest.sideAProblems
            val sideBList = latest.sideBProblems
            val continuity = CenteringAnalysisEngine.classifySpindleContinuity(sessions, latest.session.machineNumber)
            val absentNoteBn = if (continuity.historicalAbsentFromLatest.isNotEmpty()) {
                "\n• পূর্বের সেশনে ছিল কিন্তু সর্বশেষটায় নেই: ${fmtNum(continuity.historicalAbsentFromLatest.size, true)}টি (এর মানেই মেরামত নিশ্চিত নয়)"
            } else ""
            val absentNoteEn = if (continuity.historicalAbsentFromLatest.isNotEmpty()) {
                "\n• Present earlier, absent in latest: ${continuity.historicalAbsentFromLatest.size} (does not prove repair without verification)"
            } else ""
            val msg = if (isBn) {
                "Machine ${latest.session.machineNumber}-এর সর্বশেষ Inspection:\n" +
                    "• তারিখ ও সময়: ${DateTimeUtil.formatDateTime(latest.session.updatedAtMs)}\n" +
                    "• অবস্থা: ${latest.session.status}\n" +
                    "• মোট Problem Spindle: **${fmtNum(latest.problemCount, true)}**\n" +
                    "• Side A (${SpindleSpec.SIDE_A_START}–${SpindleSpec.SIDE_A_END}): ${fmtNum(sideAList.size, true)}টি\n" +
                    "• Side B (${SpindleSpec.SIDE_B_START}–${SpindleSpec.SIDE_B_END}): ${fmtNum(sideBList.size, true)}টি" +
                    absentNoteBn +
                    if (latest.problemCount > 0) "\n• Problem স্পিন্ডল: ${latest.problemSpindles.map { it.spindleNumber }.sorted().take(20).joinToString(", ")}" else ""
            } else {
                "Latest Inspection for Machine ${latest.session.machineNumber}:\n" +
                    "• Date & Time: ${DateTimeUtil.formatDateTime(latest.session.updatedAtMs)}\n" +
                    "• Status: ${latest.session.status}\n" +
                    "• Problem Spindles: **${latest.problemCount}**\n" +
                    "• Side A (${SpindleSpec.SIDE_A_START}–${SpindleSpec.SIDE_A_END}): ${sideAList.size}\n" +
                    "• Side B (${SpindleSpec.SIDE_B_START}–${SpindleSpec.SIDE_B_END}): ${sideBList.size}" +
                    absentNoteEn +
                    if (latest.problemCount > 0) "\n• Spindles: ${latest.problemSpindles.map { it.spindleNumber }.sorted().take(20).joinToString(", ")}" else ""
            }
            return JoyResponse(
                text = msg,
                updatedContext = baseCtx.copy(
                    lastMachine = latest.session.machineNumber,
                    lastCenteringReportType = CenteringAnalysisEngine.CenteringReportType.LATEST_INSPECTION.name,
                    lastIntent = Intent.CENTERING_MACHINE_LATEST.name
                ),
                isVerified = true,
                hasReportShortcut = true,
                reportFilter = JoyReportFilter(
                    domain = Domain.CENTERING,
                    machineFilter = latest.session.machineNumber,
                    centeringReportType = CenteringAnalysisEngine.CenteringReportType.LATEST_INSPECTION,
                    label = "M/C ${latest.session.machineNumber} Latest"
                )
            )
        }

        // 6. Side A vs Side B Analysis
        if (isSideAsk) {
            val sideSummary = CenteringAnalysisEngine.getSideWiseProblemSummary(sessions, effStart, effEnd, effMachine)
            if (sideSummary.sessionCount == 0) {
                return JoyResponse(noCenteringMatchMsg(isBn, rangeDisplay), baseCtx, true)
            }
            val leaderBn = when {
                sideSummary.sideAProblemCount > sideSummary.sideBProblemCount -> "Side A-তে বেশি Problem পাওয়া গেছে।"
                sideSummary.sideBProblemCount > sideSummary.sideAProblemCount -> "Side B-তে বেশি Problem পাওয়া গেছে।"
                else -> "Side A এবং Side B-তে সমান Problem রেকর্ড রয়েছে।"
            }
            val leaderEn = when {
                sideSummary.sideAProblemCount > sideSummary.sideBProblemCount -> "Side A has more recorded problems."
                sideSummary.sideBProblemCount > sideSummary.sideAProblemCount -> "Side B has more recorded problems."
                else -> "Side A and Side B have equal recorded problems."
            }
            val pctABn = sideSummary.sideASharePercentOfProblems?.let { fmtPct(it, true) } ?: "N/A"
            val pctBBn = sideSummary.sideBSharePercentOfProblems?.let { fmtPct(it, true) } ?: "N/A"
            val pctAEn = sideSummary.sideASharePercentOfProblems?.let { fmtPct(it, false) } ?: "N/A"
            val pctBEn = sideSummary.sideBSharePercentOfProblems?.let { fmtPct(it, false) } ?: "N/A"

            // Also identify which machine has highest Side A / Side B if user asked
            val extraLeader = if (isMentionsMachine && effMachine == null && extractedSide != null) {
                val ranked = CenteringAnalysisEngine.getMachineProblemRanking(sessions, effStart, effEnd, extractedSide)
                ranked.firstOrNull()?.let { top ->
                    if (isBn) "\nসর্বাধিক Side $extractedSide Problem: **Machine ${top.machineNumber}** (${fmtNum(top.totalProblemRecords, true)} রেকর্ড)।"
                    else "\nHighest Side $extractedSide problems: **Machine ${top.machineNumber}** (${top.totalProblemRecords} record(s))."
                }.orEmpty()
            } else ""

            val msg = if (isBn) {
                "Side A বনাম Side B বিশ্লেষণ${effMachine?.let { " (Machine $it)" }.orEmpty()}:\n" +
                    "• Side A (${sideSummary.sideARange}, মোট ${fmtNum(sideSummary.sideASpindleCapacity, true)} স্পিন্ডল): **${fmtNum(sideSummary.sideAProblemCount, true)}** রেকর্ড (মোট সমস্যার অংশ: $pctABn)\n" +
                    "• Side B (${sideSummary.sideBRange}, মোট ${fmtNum(sideSummary.sideBSpindleCapacity, true)} স্পিন্ডল): **${fmtNum(sideSummary.sideBProblemCount, true)}** রেকর্ড (মোট সমস্যার অংশ: $pctBBn)\n" +
                    "• মোট Inspection সেশন: ${fmtNum(sideSummary.sessionCount, true)}\n" +
                    "• সিদ্ধান্ত: $leaderBn$extraLeader\n\n" +
                    "নোট: প্রকৃত পরীক্ষিত (inspected) স্পিন্ডল সংখ্যা আলাদাভাবে সংরক্ষিত নেই, তাই উপরের % হলো মোট Problem রেকর্ডের অংশ — ৫২৮ ধরে অনুমানকৃত হার নয়।\nDate Range: $rangeDisplay"
            } else {
                "Side A vs Side B Analysis${effMachine?.let { " (Machine $it)" }.orEmpty()}:\n" +
                    "• Side A (${sideSummary.sideARange}, ${sideSummary.sideASpindleCapacity} spindles): **${sideSummary.sideAProblemCount}** record(s) (share of problems: $pctAEn)\n" +
                    "• Side B (${sideSummary.sideBRange}, ${sideSummary.sideBSpindleCapacity} spindles): **${sideSummary.sideBProblemCount}** record(s) (share of problems: $pctBEn)\n" +
                    "• Inspection Sessions: ${sideSummary.sessionCount}\n" +
                    "• Result: $leaderEn$extraLeader\n\n" +
                    "Note: Actual inspected spindle count per session is not stored, so percentages above represent share of recorded problem entries (not a rate assumed against all 528 spindles).\nDate Range: $rangeDisplay"
            }
            return JoyResponse(
                text = msg,
                updatedContext = baseCtx.copy(
                    lastSide = extractedSide,
                    lastCenteringReportType = CenteringAnalysisEngine.CenteringReportType.SIDE_COMPARISON.name,
                    lastIntent = Intent.CENTERING_SIDE_ANALYSIS.name
                ),
                isVerified = true,
                hasReportShortcut = true,
                reportFilter = JoyReportFilter(
                    domain = Domain.CENTERING,
                    machineFilter = effMachine,
                    sideFilter = extractedSide,
                    centeringReportType = CenteringAnalysisEngine.CenteringReportType.SIDE_COMPARISON,
                    startDate = effStart,
                    endDate = effEnd,
                    label = if (isBn) "Side A বনাম B" else "Side A vs B"
                )
            )
        }

        // 7. Repeated Problem Detection & Continuity
        if (isRepeatAsk) {
            val repeated = CenteringAnalysisEngine.getRepeatedProblemSpindles(sessions, effStart, effEnd, effMachine, extractedSide)
            val continuity = CenteringAnalysisEngine.classifySpindleContinuity(sessions, effMachine, effStart, effEnd)
            val lines = if (repeated.isEmpty()) {
                if (isBn) "• এই সময়সীমায় কোনো স্পিন্ডল একাধিক (২+) সেশনে পুনরাবৃত্ত হয়নি।"
                else "• No spindle appeared in 2 or more inspection sessions in this date range."
            } else {
                repeated.take(10).joinToString("\n") { item ->
                    val statusTag = if (item.presentInLatestSession) {
                        if (isBn) "সর্বশেষ সেশনে উপস্থিত" else "in latest"
                    } else {
                        if (isBn) "সর্বশেষটায় নেই (মেরামত নিশ্চিত নয়)" else "absent in latest (not verified repaired)"
                    }
                    if (isBn) "• Spindle ${fmtNum(item.spindleNumber, true)} (Side ${item.side}) — ${fmtNum(item.occurrenceCount, true)} বার [$statusTag]"
                    else "• Spindle ${item.spindleNumber} (Side ${item.side}) — ${item.occurrenceCount} time(s) [$statusTag]"
                }
            }
            val msg = if (isBn) {
                "Repeat Problem Spindle বিশ্লেষণ${effMachine?.let { " (Machine $it)" }.orEmpty()}:\n" +
                    "$lines\n\n" +
                    "• মোট Repeat Spindle: ${fmtNum(repeated.size, true)}\n" +
                    "• সর্বশেষ সেশনে নতুন রিপোর্ট: ${fmtNum(continuity.newlyReportedInLatest.size, true)}\n" +
                    "• পূর্বের সেশনে ছিল, সর্বশেষটায় নেই: ${fmtNum(continuity.historicalAbsentFromLatest.size, true)}\n" +
                    "নোট: পরবর্তী সেশনে অনুপস্থিত থাকা মানেই স্পিন্ডল মেরামত হয়েছে এমন নয়; যাচাইকৃত সমাধান রেকর্ড ছাড়া মেরামত নিশ্চিত ধরা হয় না।\nDate Range: $rangeDisplay"
            } else {
                "Repeated Problem Spindle Analysis${effMachine?.let { " (Machine $it)" }.orEmpty()}:\n" +
                    "$lines\n\n" +
                    "• Repeated spindles (2+ sessions): ${repeated.size}\n" +
                    "• Newly reported in latest session: ${continuity.newlyReportedInLatest.size}\n" +
                    "• Historically problematic, absent from latest: ${continuity.historicalAbsentFromLatest.size}\n" +
                    "Note: Absence from a newer inspection does NOT prove a spindle was repaired without a verified resolution record.\nDate Range: $rangeDisplay"
            }
            return JoyResponse(
                text = msg,
                updatedContext = baseCtx.copy(
                    lastRankIndex = 0,
                    lastRankKind = "SPINDLE",
                    lastCenteringReportType = CenteringAnalysisEngine.CenteringReportType.REPEATED_SPINDLES.name,
                    lastIntent = Intent.CENTERING_REPEATED_SPINDLES.name
                ),
                isVerified = true,
                hasReportShortcut = true,
                reportFilter = JoyReportFilter(
                    domain = Domain.CENTERING,
                    machineFilter = effMachine,
                    sideFilter = extractedSide,
                    centeringReportType = CenteringAnalysisEngine.CenteringReportType.REPEATED_SPINDLES,
                    startDate = effStart,
                    endDate = effEnd,
                    label = if (isBn) "Repeat Spindle রিপোর্ট" else "Repeated Spindles"
                )
            )
        }

        // 8. Best / lowest problem machine (with honest frequency caveat!)
        if (isBestAsk && isMentionsMachine) {
            val cmp = CenteringAnalysisEngine.compareMachineInspectionHistory(sessions, effStart, effEnd, extractedSide)
            if (cmp.machines.isEmpty()) {
                return JoyResponse(noCenteringMatchMsg(isBn, rangeDisplay), baseCtx, true)
            }
            val lowest = cmp.machines.minWithOrNull(compareBy<CenteringAnalysisEngine.MachineInspectionSummary> { it.avgProblemsPerSession }.thenBy { it.totalProblemRecords })!!
            val freqCaveatBn = if (cmp.inspectionFrequencyDiffers) {
                "\nসতর্কতা: মেশিনগুলোর Inspection সংখ্যা ভিন্ন (${fmtNum(cmp.minSessions, true)}–${fmtNum(cmp.maxSessions, true)} সেশন)। তাই শুধু মোট সংখ্যা দিয়ে সবচেয়ে ভালো/খারাপ বলা উচিত নয়।"
            } else ""
            val freqCaveatEn = if (cmp.inspectionFrequencyDiffers) {
                "\nCaution: Inspection frequencies differ (${cmp.minSessions}–${cmp.maxSessions} sessions), so raw totals alone should not rank a machine as best/worst."
            } else ""
            val msg = if (isBn) {
                "সেশনপ্রতি গড় সমস্যার ভিত্তিতে সবচেয়ে কম Problem রেকর্ড: **Machine ${lowest.machineNumber}**\n" +
                    "• মোট Problem Record: ${fmtNum(lowest.totalProblemRecords, true)}\n" +
                    "• Unique Problem Spindle: ${fmtNum(lowest.uniqueProblemSpindles, true)}\n" +
                    "• মোট সেশন: ${fmtNum(lowest.totalSessions, true)} (গড় ${String.format(Locale.US, "%.1f", lowest.avgProblemsPerSession)}/সেশন)$freqCaveatBn\n" +
                    "Date Range: $rangeDisplay"
            } else {
                "Lowest average recorded problems per session: **Machine ${lowest.machineNumber}**\n" +
                    "• Total Problem Records: ${lowest.totalProblemRecords}\n" +
                    "• Unique Problem Spindles: ${lowest.uniqueProblemSpindles}\n" +
                    "• Sessions: ${lowest.totalSessions} (avg ${String.format(Locale.US, "%.1f", lowest.avgProblemsPerSession)}/session)$freqCaveatEn\n" +
                    "Date Range: $rangeDisplay"
            }
            return JoyResponse(
                text = msg,
                updatedContext = baseCtx.copy(
                    lastMachine = lowest.machineNumber,
                    lastCenteringReportType = CenteringAnalysisEngine.CenteringReportType.MACHINE_COMPARISON.name,
                    lastIntent = Intent.CENTERING_MACHINE_BEST.name
                ),
                isVerified = true,
                hasReportShortcut = true,
                reportFilter = JoyReportFilter(
                    domain = Domain.CENTERING,
                    machineFilter = lowest.machineNumber,
                    centeringReportType = CenteringAnalysisEngine.CenteringReportType.MACHINE_COMPARISON,
                    startDate = effStart,
                    endDate = effEnd,
                    label = if (isBn) "মেশিন তুলনা" else "Machine Comparison"
                )
            )
        }

        // 9. Top Problem Spindles (or Top 10)
        if ((isMentionsSpindle && (isTopAsk || lower.contains("দেখাও") || lower.contains("show"))) ||
            (lower.startsWith("সেখানে") && isMentionsSpindle)
        ) {
            val limit = extractTopLimit(lower, 10)
            val topList = CenteringAnalysisEngine.getTopProblemSpindles(sessions, limit, effStart, effEnd, effMachine, extractedSide)
            if (topList.isEmpty()) {
                return JoyResponse(noCenteringMatchMsg(isBn, rangeDisplay), baseCtx, true)
            }
            val lines = topList.mapIndexed { idx, item ->
                if (isBn) "${fmtNum(idx + 1, true)}. Spindle ${fmtNum(item.spindleNumber, true)} (Side ${item.side}) – ${fmtNum(item.occurrenceCount, true)} বার"
                else "${idx + 1}. Spindle ${item.spindleNumber} (Side ${item.side}) – ${item.occurrenceCount} time(s)"
            }.joinToString("\n")
            val msg = if (isBn) {
                "সংরক্ষিত Centering History অনুযায়ী${effMachine?.let { " (Machine $it)" }.orEmpty()}:\n" +
                    "সবচেয়ে বেশি Problem হিসেবে পাওয়া Spindle:\n$lines\n\nDate Range: $rangeDisplay"
            } else {
                "Based on saved Centering History${effMachine?.let { " (Machine $it)" }.orEmpty()}:\n" +
                    "Most frequently recorded problem spindles:\n$lines\n\nDate Range: $rangeDisplay"
            }
            return JoyResponse(
                text = msg,
                updatedContext = baseCtx.copy(
                    lastSpindle = topList.first().spindleNumber,
                    lastRankIndex = 0,
                    lastRankKind = "SPINDLE",
                    lastCenteringReportType = CenteringAnalysisEngine.CenteringReportType.TOP_10_SPINDLES.name,
                    lastIntent = Intent.CENTERING_TOP_SPINDLES.name
                ),
                isVerified = true,
                hasReportShortcut = true,
                reportFilter = JoyReportFilter(
                    domain = Domain.CENTERING,
                    machineFilter = effMachine,
                    sideFilter = extractedSide,
                    centeringReportType = CenteringAnalysisEngine.CenteringReportType.TOP_10_SPINDLES,
                    startDate = effStart,
                    endDate = effEnd,
                    label = effMachine?.let { "M/C $it Top Spindles" } ?: "Top 10 Spindles"
                )
            )
        }

        // 10. Specific Machine Summary ("Machine 5-এ মোট কয়টি Problem Spindle পাওয়া গেছে?")
        if (effMachine != null && !isRankingAsk) {
            val history = CenteringAnalysisEngine.getCenteringHistory(sessions, effStart, effEnd, effMachine, extractedSide)
            if (history.totalSessions == 0) {
                return JoyResponse(
                    if (isBn) "Machine $effMachine-এর জন্য $rangeDisplay সময়ে কোনো Inspection রেকর্ড পাওয়া যায়নি।"
                    else "No inspection records found for Machine $effMachine in $rangeDisplay.",
                    baseCtx, true
                )
            }
            val latest = CenteringAnalysisEngine.getLatestMachineInspection(history.sessions, effMachine)
            val msg = if (isBn) {
                "Machine $effMachine Centering সারসংক্ষেপ:\n" +
                    "• মোট Inspection সেশন: ${fmtNum(history.totalSessions, true)}\n" +
                    "• মোট Problem Record (সব সেশন মিলিয়ে): **${fmtNum(history.totalProblemRecords, true)}**\n" +
                    "• আলাদা (Unique) Problem Spindle: **${fmtNum(history.uniqueSpindleNumbers.size, true)}**\n" +
                    "• Repeat Problem Spindle (২+ সেশন): **${fmtNum(history.repeatedSpindleNumbers.size, true)}**\n" +
                    "• Side A (${SpindleSpec.SIDE_A_START}–${SpindleSpec.SIDE_A_END}): ${fmtNum(history.sideARecords, true)} | Side B (${SpindleSpec.SIDE_B_START}–${SpindleSpec.SIDE_B_END}): ${fmtNum(history.sideBRecords, true)}\n" +
                    "• সর্বশেষ Inspection সমস্যা: ${fmtNum(latest?.problemCount ?: 0, true)}\n" +
                    "Date Range: $rangeDisplay"
            } else {
                "Machine $effMachine Centering Summary:\n" +
                    "• Inspection Sessions: ${history.totalSessions}\n" +
                    "• Total Problem Records (across sessions): **${history.totalProblemRecords}**\n" +
                    "• Unique Problem Spindles: **${history.uniqueSpindleNumbers.size}**\n" +
                    "• Repeated Problem Spindles (2+ sessions): **${history.repeatedSpindleNumbers.size}**\n" +
                    "• Side A (${SpindleSpec.SIDE_A_START}–${SpindleSpec.SIDE_A_END}): ${history.sideARecords} | Side B (${SpindleSpec.SIDE_B_START}–${SpindleSpec.SIDE_B_END}): ${history.sideBRecords}\n" +
                    "• Latest Inspection Problems: ${latest?.problemCount ?: 0}\n" +
                    "Date Range: $rangeDisplay"
            }
            return JoyResponse(
                text = msg,
                updatedContext = baseCtx.copy(
                    lastMachine = effMachine,
                    lastCenteringReportType = CenteringAnalysisEngine.CenteringReportType.MACHINE_SUMMARY.name,
                    lastIntent = Intent.CENTERING_MACHINE_SUMMARY.name
                ),
                isVerified = true,
                hasReportShortcut = true,
                reportFilter = JoyReportFilter(
                    domain = Domain.CENTERING,
                    machineFilter = effMachine,
                    sideFilter = extractedSide,
                    centeringReportType = CenteringAnalysisEngine.CenteringReportType.MACHINE_SUMMARY,
                    startDate = effStart,
                    endDate = effEnd,
                    label = "M/C $effMachine"
                )
            )
        }

        // 11. Machine-wise Problem Ranking / Comparison
        if (isMentionsMachine || isRankingAsk) {
            val cmp = CenteringAnalysisEngine.compareMachineInspectionHistory(sessions, effStart, effEnd, extractedSide)
            if (cmp.machines.isEmpty()) {
                return JoyResponse(noCenteringMatchMsg(isBn, rangeDisplay), baseCtx, true)
            }
            val lines = cmp.machines.take(10).mapIndexed { idx, m ->
                if (isBn) {
                    "${fmtNum(idx + 1, true)}. Machine ${m.machineNumber} – ${fmtNum(m.totalProblemRecords, true)} রেকর্ড (Unique: ${fmtNum(m.uniqueProblemSpindles, true)}, Repeat: ${fmtNum(m.repeatedProblemSpindleCount, true)}, সেশন: ${fmtNum(m.totalSessions, true)})"
                } else {
                    "${idx + 1}. Machine ${m.machineNumber} – ${m.totalProblemRecords} record(s) (Unique: ${m.uniqueProblemSpindles}, Repeat: ${m.repeatedProblemSpindleCount}, Sessions: ${m.totalSessions})"
                }
            }.joinToString("\n")
            val top = cmp.machines.first()
            val caveat = if (cmp.inspectionFrequencyDiffers) {
                if (isBn) "\nসতর্কতা: Inspection সেশন সংখ্যা ভিন্ন (${fmtNum(cmp.minSessions, true)}–${fmtNum(cmp.maxSessions, true)})। তাই শুধু মোট সংখ্যা দিয়ে সবচেয়ে খারাপ মেশিন নির্ধারণ করা উচিত নয়।"
                else "\nCaution: Session counts differ (${cmp.minSessions}–${cmp.maxSessions}), so raw totals alone do not prove worst/best condition."
            } else ""
            val msg = if (isBn) {
                "Machine-wise Centering Analysis:\n$lines\n\nসর্বাধিক Problem Record পাওয়া গেছে **Machine ${top.machineNumber}**-এ।$caveat\nDate Range: $rangeDisplay"
            } else {
                "Machine-wise Centering Analysis:\n$lines\n\nHighest raw problem record count: **Machine ${top.machineNumber}**.$caveat\nDate Range: $rangeDisplay"
            }
            return JoyResponse(
                text = msg,
                updatedContext = baseCtx.copy(
                    lastMachine = top.machineNumber,
                    lastRankIndex = 0,
                    lastRankKind = "MACHINE",
                    lastCenteringReportType = CenteringAnalysisEngine.CenteringReportType.MACHINE_COMPARISON.name,
                    lastIntent = Intent.CENTERING_MACHINE_RANKING.name
                ),
                isVerified = true,
                hasReportShortcut = true,
                reportFilter = JoyReportFilter(
                    domain = Domain.CENTERING,
                    sideFilter = extractedSide,
                    centeringReportType = CenteringAnalysisEngine.CenteringReportType.MACHINE_COMPARISON,
                    startDate = effStart,
                    endDate = effEnd,
                    label = if (isBn) "মেশিন র‍্যাংকিং" else "Machine Ranking"
                )
            )
        }

        // 12. Date-wise Centering Summary (fallback for Centering questions like "আজকের Centering History থেকে Summary দাও")
        val history = CenteringAnalysisEngine.getCenteringHistory(sessions, effStart, effEnd, null, extractedSide)
        if (history.totalSessions == 0) {
            return JoyResponse(noCenteringMatchMsg(isBn, rangeDisplay), baseCtx, true)
        }
        val machineCount = history.sessions.map { CenteringAnalysisEngine.normalizeMachineKey(it.session.machineNumber) }.distinct().size
        val topSpindles = CenteringAnalysisEngine.getTopProblemSpindles(sessions, 3, effStart, effEnd, null, extractedSide)
        val topText = if (topSpindles.isEmpty()) "" else {
            val sList = topSpindles.joinToString(", ") { "#${it.spindleNumber} (${fmtNum(it.occurrenceCount, isBn)}×)" }
            if (isBn) "\n• শীর্ষ Problem Spindle: $sList" else "\n• Top problem spindles: $sList"
        }
        val msg = if (isBn) {
            "Centering Inspection সারসংক্ষেপ ($rangeDisplay):\n" +
                "• মোট Inspection সেশন: ${fmtNum(history.totalSessions, true)} (${fmtNum(machineCount, true)}টি মেশিন)\n" +
                "• মোট Problem Record: **${fmtNum(history.totalProblemRecords, true)}**\n" +
                "• আলাদা (Unique) Problem Spindle: ${fmtNum(history.uniqueSpindleNumbers.size, true)}\n" +
                "• Repeat Problem Spindle (২+ সেশন): ${fmtNum(history.repeatedSpindleNumbers.size, true)}\n" +
                "• Side A (${SpindleSpec.SIDE_A_START}–${SpindleSpec.SIDE_A_END}): ${fmtNum(history.sideARecords, true)} | Side B (${SpindleSpec.SIDE_B_START}–${SpindleSpec.SIDE_B_END}): ${fmtNum(history.sideBRecords, true)}" +
                topText
        } else {
            "Centering Inspection Summary ($rangeDisplay):\n" +
                "• Inspection Sessions: ${history.totalSessions} ($machineCount machine(s))\n" +
                "• Total Problem Records: **${history.totalProblemRecords}**\n" +
                "• Unique Problem Spindles: ${history.uniqueSpindleNumbers.size}\n" +
                "• Repeated Problem Spindles (2+ sessions): ${history.repeatedSpindleNumbers.size}\n" +
                "• Side A (${SpindleSpec.SIDE_A_START}–${SpindleSpec.SIDE_A_END}): ${history.sideARecords} | Side B (${SpindleSpec.SIDE_B_START}–${SpindleSpec.SIDE_B_END}): ${history.sideBRecords}" +
                topText
        }
        return JoyResponse(
            text = msg,
            updatedContext = baseCtx.copy(
                lastCenteringReportType = CenteringAnalysisEngine.CenteringReportType.DATE_WISE.name,
                lastIntent = Intent.CENTERING_DATE_SUMMARY.name
            ),
            isVerified = true,
            hasReportShortcut = true,
            reportFilter = JoyReportFilter(
                domain = Domain.CENTERING,
                sideFilter = extractedSide,
                centeringReportType = CenteringAnalysisEngine.CenteringReportType.DATE_WISE,
                startDate = effStart,
                endDate = effEnd,
                label = effDateLabel ?: if (isBn) "সেন্টারিং রিপোর্ট" else "Centering Report"
            )
        )
    }

    // ==================== COMBINED PRODUCTION + CENTERING ====================

    private fun answerCombined(
        entries: List<ProductionEntryEntity>,
        centeringSessions: List<SessionWithProblems>,
        isBn: Boolean,
        startDate: String?,
        endDate: String?,
        dateLabel: String?,
        verification: ProductionCalculationEngine.VerificationResult,
        priorContext: JoyQueryContext
    ): JoyResponse {
        val rangeDisplay = dateRangeText(isBn, dateLabel)
        val pFiltered = entries.filter { DateTimeUtil.isWithinDateRange(it.entryDate, startDate, endDate) }
        val pGroups = ProductionCalculationEngine.aggregateProductionGroups(pFiltered)
        val pTotals = ProductionCalculationEngine.calculateGrandTotals(pGroups)
        val cHistory = CenteringAnalysisEngine.getCenteringHistory(centeringSessions, startDate, endDate)

        val text = if (isBn) {
            "সমন্বিত রিপোর্ট ($rangeDisplay)\n\n" +
                "【ক】 প্রোডাকশন (২৪ কোন = ১ ব্যাগ):\n" +
                "• মোট কোন: ${fmtNum(pTotals.totalCones, true)}\n" +
                "• পূর্ণ ব্যাগ (আলাদা গ্রুপ যোগফল): ${fmtNum(pTotals.totalFullBags, true)}\n" +
                "• অবশিষ্ট কোন: ${fmtNum(pTotals.totalRemainingCones, true)}\n" +
                "• আলাদা গ্রুপ: ${fmtNum(pTotals.groupCount, true)}\n\n" +
                "【খ】 সেন্টারিং ইন্সপেকশন (৫২৮ স্পিন্ডল):\n" +
                "• Inspection সেশন: ${fmtNum(cHistory.totalSessions, true)}\n" +
                "• মোট Problem Record: ${fmtNum(cHistory.totalProblemRecords, true)}\n" +
                "• Unique Problem Spindle: ${fmtNum(cHistory.uniqueSpindleNumbers.size, true)}\n" +
                "• Repeat Problem Spindle: ${fmtNum(cHistory.repeatedSpindleNumbers.size, true)}\n" +
                "• Side A (${SpindleSpec.SIDE_A_START}–${SpindleSpec.SIDE_A_END}): ${fmtNum(cHistory.sideARecords, true)} | Side B (${SpindleSpec.SIDE_B_START}–${SpindleSpec.SIDE_B_END}): ${fmtNum(cHistory.sideBRecords, true)}"
        } else {
            "Combined Report ($rangeDisplay)\n\n" +
                "[A] PRODUCTION (24 cones = 1 bag):\n" +
                "• Total Cones: ${pTotals.totalCones}\n" +
                "• Full Bags (strict sum): ${pTotals.totalFullBags}\n" +
                "• Remaining Cones: ${pTotals.totalRemainingCones}\n" +
                "• Separate Groups: ${pTotals.groupCount}\n\n" +
                "[B] CENTERING INSPECTION (528 spindles):\n" +
                "• Inspection Sessions: ${cHistory.totalSessions}\n" +
                "• Total Problem Records: ${cHistory.totalProblemRecords}\n" +
                "• Unique Problem Spindles: ${cHistory.uniqueSpindleNumbers.size}\n" +
                "• Repeated Problem Spindles: ${cHistory.repeatedSpindleNumbers.size}\n" +
                "• Side A (${SpindleSpec.SIDE_A_START}–${SpindleSpec.SIDE_A_END}): ${cHistory.sideARecords} | Side B (${SpindleSpec.SIDE_B_START}–${SpindleSpec.SIDE_B_END}): ${cHistory.sideBRecords}"
        }

        return JoyResponse(
            text = text,
            updatedContext = priorContext.copy(
                lastDomain = Domain.COMBINED.name,
                lastStartDate = startDate,
                lastEndDate = endDate,
                lastDateLabel = dateLabel,
                lastIntent = Intent.COMBINED_DAILY_SUMMARY.name
            ),
            isVerified = verification.isValid,
            hasReportShortcut = true,
            reportFilter = JoyReportFilter(
                domain = Domain.CENTERING,
                centeringReportType = CenteringAnalysisEngine.CenteringReportType.DATE_WISE,
                startDate = startDate,
                endDate = endDate,
                label = if (isBn) "সেন্টারিং রিপোর্ট" else "Centering Report"
            )
        )
    }

    // ==================== PRODUCTION INTELLIGENCE ENGINE ====================

    private fun answerProduction(
        lower: String,
        entries: List<ProductionEntryEntity>,
        isBn: Boolean,
        startDate: String?,
        endDate: String?,
        dateLabel: String?,
        extractedCount: String?,
        extractedLot: String?,
        extractedColors: List<String>,
        verification: ProductionCalculationEngine.VerificationResult,
        priorContext: JoyQueryContext
    ): JoyResponse {
        val isFollowUpCue = Regex("^(আর|এবং|তার|এটার|ওটার|ওটা|and|what about|how about|remaining|rem)").containsMatchIn(lower) ||
            (lower.contains("বাকি") && extractedCount == null && extractedLot == null && extractedColors.isEmpty()) ||
            (lower.contains("remaining") && extractedCount == null && extractedLot == null && extractedColors.isEmpty())

        val isRemainingAsk = lower.contains("বাকি") || lower.contains("অবশিষ্ট") || lower.contains("খুচরা") ||
            lower.contains("remaining") || lower.contains("loose") || lower.contains("leftover")
        val isNoFullBagAsk = lower.contains("পূর্ণ ব্যাগ হয়নি") || lower.contains("পূর্ণ ব্যাগ হয় নি") ||
            lower.contains("কোনো ব্যাগ হয়নি") || lower.contains("একটিও ব্যাগ") ||
            lower.contains("no full bag") || lower.contains("zero bag") || lower.contains("incomplete bag")
        val isTopAsk = lower.contains("সবচেয়ে বেশি") || lower.contains("সর্বাধিক") || lower.contains("শীর্ষ") ||
            lower.contains("top") || lower.contains("most") || lower.contains("highest")
        val isReportAsk = lower.contains("রিপোর্ট") || lower.contains("report") || lower.contains("সারাংশ") ||
            lower.contains("summary") || lower.contains("সারসংক্ষেপ")

        val intent = when {
            isNoFullBagAsk -> Intent.NO_FULL_BAG_GROUPS
            isTopAsk && (lower.contains("কালার") || lower.contains("রঙ") || lower.contains("color")) -> Intent.TOP_COLOR
            isTopAsk && (lower.contains("কাউন্ট") || lower.contains("count")) -> Intent.TOP_COUNT
            isFollowUpCue && isRemainingAsk && hasPriorProdEntity(priorContext) -> Intent.FOLLOW_UP_REMAINING
            extractedColors.size > 1 -> Intent.COMBINATION_QUERY
            extractedCount != null -> Intent.COUNT_QUERY
            extractedLot != null -> Intent.LOT_QUERY
            extractedColors.size == 1 -> Intent.COLOR_QUERY
            isRemainingAsk -> Intent.REMAINING_CONES
            isReportAsk && (startDate != null || lower.contains("রিপোর্ট") || lower.contains("report")) -> Intent.REPORT_SUMMARY
            lower.contains("মোট") || lower.contains("কত") || lower.contains("কয়") ||
                lower.contains("total") || lower.contains("how many") || startDate != null -> Intent.TOTAL_SUMMARY
            else -> Intent.UNKNOWN
        }

        val warnBanner = if (!verification.isValid) {
            val detail = if (isBn) verification.discrepancies.firstOrNull()?.messageBn.orEmpty()
            else verification.discrepancies.firstOrNull()?.messageEn.orEmpty()
            if (isBn) "\n\nসতর্কতা: হিসাব যাচাইয়ে অমিল পাওয়া গেছে ($detail)। দয়া করে রিপোর্ট স্ক্রিন থেকে 'পুনরায় হিসাব করুন' চাপুন।"
            else "\n\nWarning: Verification detected a discrepancy ($detail). Please run Repair in Reports."
        } else ""

        if (entries.isEmpty()) {
            val msg = if (isBn) {
                "এই মুহূর্তে কোনো প্রোডাকশন এন্ট্রি সংরক্ষিত নেই। তাই কোনো ব্যাগ বা কোন হিসাব দেখানো যাচ্ছে না।"
            } else {
                "There are no saved production entries right now, so no cone or bag totals exist yet."
            }
            return JoyResponse(msg, JoyQueryContext(lastDomain = Domain.PRODUCTION.name), verification.isValid)
        }

        val effCount = if (intent == Intent.FOLLOW_UP_REMAINING) priorContext.lastCount else extractedCount
        val effLot = if (intent == Intent.FOLLOW_UP_REMAINING) priorContext.lastLot else extractedLot
        val effColors = if (intent == Intent.FOLLOW_UP_REMAINING) priorContext.lastColorNames else extractedColors
        val effStart = if (intent == Intent.FOLLOW_UP_REMAINING) (startDate ?: priorContext.lastStartDate) else startDate
        val effEnd = if (intent == Intent.FOLLOW_UP_REMAINING) (endDate ?: priorContext.lastEndDate) else endDate
        val effDateLabel = if (intent == Intent.FOLLOW_UP_REMAINING) (dateLabel ?: priorContext.lastDateLabel) else dateLabel

        val newContext = if (intent == Intent.UNKNOWN) priorContext else JoyQueryContext(
            lastDomain = Domain.PRODUCTION.name,
            lastCount = effCount,
            lastLot = effLot,
            lastColorNames = effColors,
            lastStartDate = effStart,
            lastEndDate = effEnd,
            lastDateLabel = effDateLabel,
            lastIntent = intent.name
        )

        if (intent == Intent.UNKNOWN) {
            val msg = if (isBn) {
                "দুঃখিত, আমি এই প্রশ্নটি পুরোপুরি বুঝতে পারিনি। প্রোডাকশন (কাউন্ট, লট, কালার, ব্যাগ) অথবা সেন্টারিং (মেশিন, স্পিন্ডল, Side A/B, Repeat Problem) সম্পর্কে জিজ্ঞাসা করুন।"
            } else {
                "I couldn't clearly map that question. Try asking about Production (Count, Lot, Color, Bags) or Centering (Machine, Spindle, Side A/B, Repeated Problems)."
            }
            return JoyResponse(msg, priorContext, verification.isValid)
        }

        val dateFiltered = entries.filter { DateTimeUtil.isWithinDateRange(it.entryDate, effStart, effEnd) }

        if (intent == Intent.TOP_COUNT) {
            val list = ProductionCalculationEngine.calculateCountWiseSummary(dateFiltered)
                .sortedWith(compareByDescending<ProductionCalculationEngine.CategorySummary> { it.totalFullBags }.thenByDescending { it.totalCones })
            if (list.isEmpty()) return JoyResponse(noProdMatchMsg(isBn, effDateLabel), newContext, verification.isValid)
            val top = list.first()
            val ranking = list.take(5).joinToString("\n") { c ->
                if (isBn) "• ${c.label}: ${fmtNum(c.totalFullBags, true)} ব্যাগ, ${fmtNum(c.totalRemainingCones, true)} অবশিষ্ট (${fmtNum(c.totalCones, true)} কোন)"
                else "• ${c.label}: ${c.totalFullBags} bags, ${c.totalRemainingCones} rem (${c.totalCones} cones)"
            }
            val text = if (isBn) {
                "${effDateLabel?.let { "$it — " }.orEmpty()}সবচেয়ে বেশি ব্যাগ হয়েছে **${top.label}** কাউন্টে: " +
                    "${fmtNum(top.totalFullBags, true)} পূর্ণ ব্যাগ এবং ${fmtNum(top.totalRemainingCones, true)} অবশিষ্ট কোন (মোট ${fmtNum(top.totalCones, true)} কোন)।\n\n$ranking"
            } else {
                "${effDateLabel?.let { "$it — " }.orEmpty()}Top Count is **${top.label}**: " +
                    "${top.totalFullBags} full bag(s) and ${top.totalRemainingCones} remaining cone(s) (${top.totalCones} total cones).\n\n$ranking"
            }
            return JoyResponse(
                text = text + warnBanner,
                updatedContext = newContext.copy(lastCount = top.label),
                isVerified = verification.isValid,
                hasReportShortcut = true,
                reportFilter = JoyReportFilter(domain = Domain.PRODUCTION, count = top.label, startDate = effStart, endDate = effEnd, label = top.label)
            )
        }

        if (intent == Intent.TOP_COLOR) {
            val list = ProductionCalculationEngine.calculateColorWiseSummary(dateFiltered)
                .sortedWith(compareByDescending<ProductionCalculationEngine.CategorySummary> { it.totalFullBags }.thenByDescending { it.totalCones })
            if (list.isEmpty()) return JoyResponse(noProdMatchMsg(isBn, effDateLabel), newContext, verification.isValid)
            val top = list.first()
            val ranking = list.take(5).joinToString("\n") { c ->
                if (isBn) "• ${c.label}: ${fmtNum(c.totalFullBags, true)} ব্যাগ, ${fmtNum(c.totalRemainingCones, true)} অবশিষ্ট (${fmtNum(c.totalCones, true)} কোন)"
                else "• ${c.label}: ${c.totalFullBags} bags, ${c.totalRemainingCones} rem (${c.totalCones} cones)"
            }
            val text = if (isBn) {
                "${effDateLabel?.let { "$it — " }.orEmpty()}সবচেয়ে বেশি ব্যাগ হয়েছে **${top.label}** কালার কম্বিনেশনে: " +
                    "${fmtNum(top.totalFullBags, true)} পূর্ণ ব্যাগ এবং ${fmtNum(top.totalRemainingCones, true)} অবশিষ্ট কোন (মোট ${fmtNum(top.totalCones, true)} কোন)।\n\n$ranking"
            } else {
                "${effDateLabel?.let { "$it — " }.orEmpty()}Top Color Combination is **${top.label}**: " +
                    "${top.totalFullBags} full bag(s) and ${top.totalRemainingCones} remaining cone(s) (${top.totalCones} total cones).\n\n$ranking"
            }
            return JoyResponse(
                text = text + warnBanner,
                updatedContext = newContext,
                isVerified = verification.isValid,
                hasReportShortcut = true,
                reportFilter = JoyReportFilter(domain = Domain.PRODUCTION, colorIdentityKey = top.key, startDate = effStart, endDate = effEnd, label = top.label)
            )
        }

        if (intent == Intent.NO_FULL_BAG_GROUPS) {
            val groups = ProductionCalculationEngine.aggregateProductionGroups(dateFiltered).filter { it.hasNoFullBagYet }
            if (groups.isEmpty()) {
                val msg = if (isBn) "কোনো অসমাপ্ত গ্রুপ নেই যেখানে পূর্ণ ব্যাগ হয়নি।"
                else "There are no groups with zero full bags and loose remaining cones."
                return JoyResponse(msg + warnBanner, newContext, verification.isValid)
            }
            val lines = groups.take(10).joinToString("\n") { g ->
                if (isBn) "• ${g.countLabel} / ${g.lotLabel} / ${g.colorDisplay}: ${fmtNum(g.totalCones, true)} কোন (০ ব্যাগ, ${fmtNum(g.remainingCones, true)} অবশিষ্ট)"
                else "• ${g.countLabel} / ${g.lotLabel} / ${g.colorDisplay}: ${g.totalCones} cones (0 bags, ${g.remainingCones} rem)"
            }
            val msg = if (isBn) "যে গ্রুপগুলোতে এখনো কোনো পূর্ণ ব্যাগ হয়নি (${fmtNum(groups.size, true)} টি):\n$lines"
            else "Groups without any full bag yet (${groups.size}):\n$lines"
            return JoyResponse(
                text = msg + warnBanner,
                updatedContext = newContext,
                isVerified = verification.isValid,
                hasReportShortcut = true,
                reportFilter = JoyReportFilter(domain = Domain.PRODUCTION, startDate = effStart, endDate = effEnd, label = effDateLabel ?: if (isBn) "ব্যাগভিত্তিক রিপোর্ট" else "Bag-wise Report")
            )
        }

        val matchedEntries = dateFiltered.filter { e ->
            val okCount = effCount == null || e.countSnapshot.equals(effCount, ignoreCase = true) ||
                e.countSnapshot.removeSuffix("s").equals(effCount.removeSuffix("s"), ignoreCase = true)
            val okLot = effLot == null || e.lotSnapshot.equals(effLot, ignoreCase = true)
            val okColors = when {
                effColors.isEmpty() -> true
                effColors.size == 1 -> e.colors.size == 1 && matchesColorAlias(e.colors.first(), effColors.first())
                else -> e.colors.size == effColors.size && effColors.all { wanted -> e.colors.any { matchesColorAlias(it, wanted) } }
            }
            okCount && okLot && okColors
        }

        val filterParts = buildList {
            effDateLabel?.let { add(it) }
            effCount?.let { add(if (isBn) "কাউন্ট $it" else "Count $it") }
            effLot?.let { add(if (isBn) "লট $it" else "Lot $it") }
            if (effColors.isNotEmpty()) add(effColors.joinToString(" + "))
        }
        val scopeLabel = if (filterParts.isEmpty()) (if (isBn) "সকল রেকর্ড" else "All Records") else filterParts.joinToString(" • ")

        val extraMixedGroups = if (effColors.size == 1) {
            dateFiltered.filter { e ->
                (effCount == null || e.countSnapshot.equals(effCount, ignoreCase = true)) &&
                    (effLot == null || e.lotSnapshot.equals(effLot, ignoreCase = true)) &&
                    e.colors.size > 1 && e.colors.any { matchesColorAlias(it, effColors.first()) }
            }.let { ProductionCalculationEngine.aggregateProductionGroups(it) }
        } else emptyList()

        if (matchedEntries.isEmpty()) {
            val mixedHint = if (extraMixedGroups.isNotEmpty()) {
                val names = extraMixedGroups.joinToString(", ") { "${it.colorDisplay} (${fmtNum(it.totalCones, isBn)})" }
                if (isBn) "\nনোট: একক ${effColors.first()} নেই, তবে এই মিশ্র কম্বিনেশনগুলো আলাদা গ্রুপে রয়েছে: $names"
                else "\nNote: No single ${effColors.first()} records exist, but mixed combinations containing it are tracked separately: $names"
            } else ""
            return JoyResponse(
                text = (if (isBn) "$scopeLabel — এই শর্তের কোনো প্রোডাকশন রেকর্ড পাওয়া যায়নি।$mixedHint"
                else "$scopeLabel — No matching production records found.$mixedHint") + warnBanner,
                updatedContext = newContext,
                isVerified = verification.isValid
            )
        }

        val groups = ProductionCalculationEngine.aggregateProductionGroups(matchedEntries)
        val totals = ProductionCalculationEngine.calculateGrandTotals(groups)

        if (intent == Intent.FOLLOW_UP_REMAINING || intent == Intent.REMAINING_CONES) {
            val breakdownLines = groups.take(8).joinToString("\n") { g ->
                if (isBn) "• ${g.countLabel} / ${g.lotLabel} / ${g.colorDisplay}: ${fmtNum(g.remainingCones, true)} টি অবশিষ্ট (${fmtNum(g.fullBags, true)} ব্যাগ)"
                else "• ${g.countLabel} / ${g.lotLabel} / ${g.colorDisplay}: ${g.remainingCones} rem (${g.fullBags} bag)"
            }
            val msg = if (isBn) {
                "$scopeLabel-এ মোট অবশিষ্ট কোন: **${fmtNum(totals.totalRemainingCones, true)} টি**\n" +
                    "(মোট কোন: ${fmtNum(totals.totalCones, true)}, পূর্ণ ব্যাগ: ${fmtNum(totals.totalFullBags, true)}, আলাদা গ্রুপ: ${fmtNum(totals.groupCount, true)})\n\n" +
                    "গ্রুপভিত্তিক হিসাব:\n$breakdownLines\n\n(ভিন্ন কাউন্ট/লট/কালারের অবশিষ্ট কোন কখনো একসাথে যোগ করে নতুন ব্যাগ ধরা হয় না।)"
            } else {
                "$scopeLabel — Total remaining cones: **${totals.totalRemainingCones}**\n" +
                    "(Total cones: ${totals.totalCones}, Full bags: ${totals.totalFullBags}, Separate groups: ${totals.groupCount})\n\n" +
                    "Per-group breakdown:\n$breakdownLines\n\n(Remainders from different groups are never pooled into extra bags.)"
            }
            return JoyResponse(
                text = msg + warnBanner,
                updatedContext = newContext,
                isVerified = verification.isValid,
                hasReportShortcut = true,
                reportFilter = JoyReportFilter(domain = Domain.PRODUCTION, count = effCount, lot = effLot, startDate = effStart, endDate = effEnd, label = scopeLabel)
            )
        }

        val groupLines = groups.take(10).joinToString("\n") { g ->
            if (isBn) "• ${g.countLabel} / ${g.lotLabel} / ${g.colorDisplay}: ${fmtNum(g.totalCones, true)} কোন = ${fmtNum(g.fullBags, true)} ব্যাগ + ${fmtNum(g.remainingCones, true)} অবশিষ্ট"
            else "• ${g.countLabel} / ${g.lotLabel} / ${g.colorDisplay}: ${g.totalCones} cones = ${g.fullBags} bag(s) + ${g.remainingCones} rem"
        }
        val mixedNote = if (extraMixedGroups.isNotEmpty()) {
            val mixedNames = extraMixedGroups.joinToString(", ") { "${it.colorDisplay}: ${fmtNum(it.totalCones, isBn)}" }
            if (isBn) "\n\nআলাদা মিশ্র কম্বিনেশন (একত্রে যোগ করা হয়নি): $mixedNames"
            else "\n\nSeparate mixed combinations (not combined above): $mixedNames"
        } else ""

        val responseText = if (isBn) {
            "$scopeLabel — সংরক্ষিত তথ্যের সঠিক হিসাব:\n" +
                "• মোট কোন: **${fmtNum(totals.totalCones, true)} টি**\n" +
                "• মোট পূর্ণ ব্যাগ: **${fmtNum(totals.totalFullBags, true)} টি**\n" +
                "• মোট অবশিষ্ট কোন: **${fmtNum(totals.totalRemainingCones, true)} টি**\n" +
                "• আলাদা গ্রুপ: ${fmtNum(totals.groupCount, true)} টি (${fmtNum(totals.entryCount, true)} টি এন্ট্রি)\n\n" +
                "আলাদা ব্যাগভিত্তিক হিসাব:\n$groupLines$mixedNote\n\nহিসাবের নিয়ম: ২৪ কোন = ১ পূর্ণ ব্যাগ।"
        } else {
            "$scopeLabel — Exact calculation from saved records:\n" +
                "• Total Cones: **${totals.totalCones}**\n" +
                "• Full Bags (strict sum): **${totals.totalFullBags}**\n" +
                "• Remaining Cones: **${totals.totalRemainingCones}**\n" +
                "• Separate Groups: ${totals.groupCount} (${totals.entryCount} entries)\n\n" +
                "Separate group breakdown:\n$groupLines$mixedNote\n\nRule: 24 cones = 1 bag."
        }

        val resolvedColorKey = if (effColors.isNotEmpty() && groups.map { it.colorIdentityKey }.distinct().size == 1) {
            groups.first().colorIdentityKey
        } else null

        return JoyResponse(
            text = responseText + warnBanner,
            updatedContext = newContext.copy(lastColorIdentityKey = resolvedColorKey),
            isVerified = verification.isValid,
            hasReportShortcut = true,
            reportFilter = JoyReportFilter(
                domain = Domain.PRODUCTION,
                count = effCount,
                lot = effLot,
                colorIdentityKey = resolvedColorKey,
                startDate = effStart,
                endDate = effEnd,
                label = scopeLabel
            )
        )
    }

    private fun helpResponse(
        isBn: Boolean,
        priorContext: JoyQueryContext,
        verification: ProductionCalculationEngine.VerificationResult
    ): JoyResponse {
        val msg = if (isBn) {
            "আমি জয় (JOY), আপনার ১০০% অফলাইন প্রোডাকশন ও সেন্টারিং বিশ্লেষণ সহকারী (লোকাল কোয়েরি ইঞ্জিন, কোনো অনলাইন LLM নয়)।\n\n" +
                "【প্রোডাকশন প্রশ্ন】\n" +
                "• আজ মোট কত ব্যাগ হয়েছে?\n" +
                "• ২৪ কাউন্টে মোট কয় ব্যাগ হয়েছে?\n" +
                "• কোন কাউন্টে সবচেয়ে বেশি ব্যাগ হয়েছে?\n\n" +
                "【সেন্টারিং প্রশ্ন (৫২৮ স্পিন্ডল: A ১–২৬২, B ২৬৩–৫২৮)】\n" +
                "• কোন Spindle-এ সবচেয়ে বেশি সমস্যা হয়েছে?\n" +
                "• কোন Machine-এ সবচেয়ে বেশি Problem?\n" +
                "• Side A না Side B-তে বেশি Problem?\n" +
                "• Repeat Problem Spindle দেখাও\n" +
                "• Machine 05-এর সর্বশেষ Inspection দেখাও\n" +
                "• গত মাসের তুলনায় এই মাসে Problem বেড়েছে নাকি কমেছে?"
        } else {
            "I am JOY, your 100% offline Production & Centering assistant (deterministic local query engine, not a cloud LLM).\n\n" +
                "[Production Queries]\n" +
                "• How many full bags today?\n" +
                "• How many bags for 24 count?\n" +
                "• Which count has the most bags?\n\n" +
                "[Centering Queries (528 spindles: Side A 1–262, Side B 263–528)]\n" +
                "• Which spindle has the most recorded problems?\n" +
                "• Which machine has the highest problem count?\n" +
                "• Compare Side A and Side B\n" +
                "• Which spindles have repeated problems?\n" +
                "• Show Machine 05's latest inspection\n" +
                "• Compare this month with last month"
        }
        return JoyResponse(msg, priorContext, verification.isValid)
    }

    private fun verificationResponse(
        isBn: Boolean,
        priorContext: JoyQueryContext,
        verification: ProductionCalculationEngine.VerificationResult
    ): JoyResponse {
        val msg = if (verification.isValid) {
            if (isBn) {
                "হিসাব যাচাই সম্পন্ন — কোনো অমিল নেই।\n" +
                    "• মোট এন্ট্রি: ${fmtNum(verification.sourceEntryCount, true)}\n" +
                    "• আলাদা গ্রুপ: ${fmtNum(verification.groupCount, true)}\n" +
                    "• মোট কোন: ${fmtNum(verification.sourceTotalCones, true)}\n" +
                    "• মোট পূর্ণ ব্যাগ: ${fmtNum(verification.grandTotalFullBags, true)}\n" +
                    "• মোট অবশিষ্ট কোন: ${fmtNum(verification.grandTotalRemainingCones, true)}"
            } else {
                "Calculation verification PASSED — no discrepancies found.\n" +
                    "• Entries verified: ${verification.sourceEntryCount}\n" +
                    "• Strict groups: ${verification.groupCount}\n" +
                    "• Total cones: ${verification.sourceTotalCones}\n" +
                    "• Full bags (strict sum): ${verification.grandTotalFullBags}\n" +
                    "• Remaining cones: ${verification.grandTotalRemainingCones}"
            }
        } else {
            val list = verification.discrepancies.take(3).joinToString("\n• ") {
                if (isBn) it.messageBn else it.messageEn
            }
            if (isBn) "হিসাব যাচাইয়ে সমস্যা পাওয়া গেছে:\n• $list\n\nরিপোর্ট স্ক্রিন থেকে 'পুনরায় হিসাব করুন' চাপুন।"
            else "Verification detected issue(s):\n• $list\n\nRun Repair from Production Reports."
        }
        return JoyResponse(
            text = msg,
            updatedContext = priorContext,
            isVerified = verification.isValid,
            hasReportShortcut = true,
            reportFilter = JoyReportFilter(domain = Domain.PRODUCTION, label = if (isBn) "সব রেকর্ড" else "All Records")
        )
    }

    private fun hasPriorProdEntity(ctx: JoyQueryContext): Boolean =
        ctx.lastCount != null || ctx.lastLot != null || ctx.lastColorNames.isNotEmpty() || ctx.lastStartDate != null

    private fun noProdMatchMsg(isBn: Boolean, dateLabel: String?): String =
        if (isBn) "${dateLabel?.let { "$it — " }.orEmpty()}এই সময়সীমায় কোনো প্রোডাকশন রেকর্ড পাওয়া যায়নি।"
        else "${dateLabel?.let { "$it — " }.orEmpty()}No production records found for this date range."

    private fun noCenteringMatchMsg(isBn: Boolean, dateRange: String): String =
        if (isBn) "$dateRange — এই সময়সীমায় কোনো Centering Inspection রেকর্ড পাওয়া যায়নি।"
        else "$dateRange — No Centering Inspection records found for this date range."
}
