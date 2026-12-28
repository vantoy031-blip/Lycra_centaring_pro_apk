package com.example.domain

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Represents a single distinct Cone Tip Color.
 * Multi-color profiles store a list of ConeColorItem — never blended into one HEX.
 */
data class ConeColorItem(
    val id: String,
    val name: String,
    val hex: String
) {
    val normalizedHex: String
        get() = ColorSpec.normalizeHex(hex)

    val rgbLabel: String
        get() = ColorSpec.hexToRgbString(normalizedHex)
}

object ColorSpec {
    val DEFAULT_COLORS: List<Triple<String, String, String>> = listOf(
        // (stableId, name, hex)
        Triple("default_red", "Red", "#DC2626"),
        Triple("default_black", "Black", "#111827"),
        Triple("default_purple", "Purple", "#7C3AED"),
        Triple("default_yellow", "Yellow", "#EAB308"),
        Triple("default_blue", "Blue", "#2563EB"),
        Triple("default_green", "Green", "#16A34A")
    )

    fun normalizeHex(raw: String): String {
        val cleaned = raw.trim().removePrefix("#").uppercase(Locale.US)
        val valid = when {
            cleaned.length == 6 && cleaned.all { it in "0123456789ABCDEF" } -> cleaned
            cleaned.length == 3 && cleaned.all { it in "0123456789ABCDEF" } ->
                buildString { cleaned.forEach { append(it); append(it) } }
            else -> "64748B"
        }
        return "#$valid"
    }

    fun isValidHex(raw: String): Boolean {
        val cleaned = raw.trim().removePrefix("#").uppercase(Locale.US)
        return cleaned.length == 6 && cleaned.all { it in "0123456789ABCDEF" }
    }

    fun hexToRgbString(hex: String): String {
        val h = normalizeHex(hex).removePrefix("#")
        val r = h.substring(0, 2).toInt(16)
        val g = h.substring(2, 4).toInt(16)
        val b = h.substring(4, 6).toInt(16)
        return "RGB($r, $g, $b)"
    }

    fun rgbToHex(r: Int, g: Int, b: Int): String = String.format(
        Locale.US,
        "#%02X%02X%02X",
        r.coerceIn(0, 255),
        g.coerceIn(0, 255),
        b.coerceIn(0, 255)
    )

    fun encodeColors(colors: List<ConeColorItem>): String {
        val arr = JSONArray()
        colors.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name.trim())
                    put("hex", normalizeHex(item.hex))
                }
            )
        }
        return arr.toString()
    }

    fun decodeColors(rawJson: String): List<ConeColorItem> = runCatching {
        val arr = JSONArray(rawJson)
        val result = ArrayList<ConeColorItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val name = obj.optString("name", "").trim()
            if (name.isEmpty()) continue
            val id = obj.optString("id", "c_$i").ifBlank { "c_$i" }
            val hex = normalizeHex(obj.optString("hex", "#64748B"))
            result.add(ConeColorItem(id = id, name = name, hex = hex))
        }
        result
    }.getOrDefault(emptyList())

    fun formatColorNames(colors: List<ConeColorItem>): String =
        if (colors.isEmpty()) "No Color" else colors.joinToString(" + ") { it.name }

    fun formatColorKey(colors: List<ConeColorItem>): String =
        colors.joinToString("|") { "${it.name.uppercase(Locale.US)}:${normalizeHex(it.hex)}" }

    /**
     * Order-independent canonical identity key for a complete color combination.
     * "Red + Green" and "Green + Red" normalize to the exact same key, while
     * single "Red", single "Green", and "Red + Green" always remain distinct.
     * Preserves duplicates only if count matters? Using sorted unique canonical tokens
     * matches the Version 03 rule where color set identity determines group membership.
     */
    fun normalizeColorIdentityKey(colors: List<ConeColorItem>): String {
        if (colors.isEmpty()) return "NO_COLOR"
        return colors
            .map { item ->
                val cleanName = item.name.trim().lowercase(Locale.US).replace(Regex("\\s+"), " ")
                val hex = normalizeHex(item.hex)
                val cleanId = item.id.trim().lowercase(Locale.US)
                // Prefer stable ID when it is a real saved ID (not ephemeral custom_/c_ index),
                // combined with normalized hex so renamed identical colors don't collide across hexes.
                if (cleanId.isNotEmpty() && !cleanId.startsWith("custom_") && !cleanId.startsWith("c_")) {
                    "id:$cleanId"
                } else {
                    "nm:$cleanName@$hex"
                }
            }
            .distinct()
            .sorted()
            .joinToString("|")
    }

    fun splitPercentLabel(count: Int): String {
        if (count <= 0) return ""
        val pct = 100.0 / count
        return if (100 % count == 0) "${100 / count}% each"
        else String.format(Locale.US, "%.2f%% each", pct)
    }
}
