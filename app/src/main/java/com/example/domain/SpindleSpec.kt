package com.example.domain

/**
 * Physical specification for each Lycra Ring Spinning Machine.
 * Total 528 spindles: Side A (1..262 = 262 spindles) and Side B (263..528 = 266 spindles).
 */
object SpindleSpec {
    const val TOTAL_SPINDLES = 528

    const val SIDE_A_CODE = "A"
    const val SIDE_A_START = 1
    const val SIDE_A_END = 262
    const val SIDE_A_TOTAL = 262

    const val SIDE_B_CODE = "B"
    const val SIDE_B_START = 263
    const val SIDE_B_END = 528
    const val SIDE_B_TOTAL = 266

    val SIDE_A_SPINDLES: List<Int> = (SIDE_A_START..SIDE_A_END).toList()
    val SIDE_B_SPINDLES: List<Int> = (SIDE_B_START..SIDE_B_END).toList()

    const val DEVELOPER_FACEBOOK_URL = "https://www.facebook.com/share/1A6qd1doJg/"

    fun sideFor(spindleNumber: Int): String =
        if (spindleNumber in SIDE_A_START..SIDE_A_END) SIDE_A_CODE else SIDE_B_CODE

    fun isValidSpindle(spindleNumber: Int): Boolean =
        spindleNumber in SIDE_A_START..SIDE_B_END

    fun normalizeMachineNumber(raw: String): String =
        raw.trim().uppercase().replace(Regex("\\s+"), " ")
}

enum class InspectionStatus(val label: String) {
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed");

    companion object {
        fun fromStored(value: String): InspectionStatus =
            entries.firstOrNull { it.name == value } ?: IN_PROGRESS
    }
}

enum class KeyDensity(val label: String, val keyHeightDp: Int, val minKeyWidthDp: Int) {
    COMPACT("Compact", 34, 42),
    BALANCED("Balanced", 40, 48),
    LARGE("Large", 46, 56);

    companion object {
        fun fromStored(value: String): KeyDensity =
            entries.firstOrNull { it.name == value } ?: COMPACT
    }
}
