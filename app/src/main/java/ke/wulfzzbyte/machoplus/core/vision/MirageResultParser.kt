package ke.wulfzzbyte.machoplus.core.vision

import org.json.JSONObject

internal data class MirageSuggestion(
    val label: String,
    val confidence: Double?,
    val boundingBox: List<Double>?
)

/** Only object detections can become review suggestions. OCR text is never stock. */
internal object MirageResultParser {
    fun parseObjects(rawJson: String): List<MirageSuggestion> {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
        val objects = root.optJSONArray("objects")
            ?: root.optJSONArray("detections")
            ?: root.optJSONObject("data")?.optJSONArray("objects")
            ?: return emptyList()

        val suggestions = mutableListOf<MirageSuggestion>()
        for (index in 0 until objects.length()) {
            val item = objects.optJSONObject(index) ?: continue
            val label = firstString(item, "name", "label", "object", "class", "description")
                ?: continue
            val score = firstNumber(item, "score", "confidence")
            val array = item.optJSONArray("bbox")
            val box = if (array == null) null else {
                val values = (0 until array.length()).map { array.optDouble(it, Double.NaN) }
                values.takeIf { it.isNotEmpty() && it.all(Double::isFinite) }
            }
            suggestions += MirageSuggestion(label.trim(), score, box)
        }
        return suggestions
    }

    private fun firstString(item: JSONObject, vararg keys: String): String? {
        keys.forEach { key ->
            val value = item.opt(key)
            if (value is String && value.isNotBlank()) return value
        }
        return null
    }

    private fun firstNumber(item: JSONObject, vararg keys: String): Double? {
        keys.forEach { key ->
            if (item.has(key)) {
                val value = item.optDouble(key, Double.NaN)
                if (value.isFinite()) return value
            }
        }
        return null
    }
}
