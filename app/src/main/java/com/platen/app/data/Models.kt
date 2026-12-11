package com.platen.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class StampType(val label: String) {
    DRAFT("DRAFT"),
    CONFIDENTIAL("CONFIDENTIAL"),
    URGENT("URGENT"),
    DATE("DATE"),
    WAX_SEAL("SEAL"),
}

/**
 * A rubber stamp or wax seal placed on the paper.
 *
 * Coordinates live in "paper space" so they survive screen sizes and exports:
 *  - [xFrac] centre x as a fraction of the paper width (0..1)
 *  - [yLines] centre y measured in typed line-heights from the top edge of the paper
 */
data class PlacedStamp(
    val id: String = UUID.randomUUID().toString(),
    val type: StampType,
    val xFrac: Float,
    val yLines: Float,
    val rotation: Float,
    val text: String = type.label,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("type", type.name)
        .put("x", xFrac.toDouble())
        .put("y", yLines.toDouble())
        .put("rot", rotation.toDouble())
        .put("text", text)

    companion object {
        fun fromJson(o: JSONObject) = PlacedStamp(
            id = o.optString("id", UUID.randomUUID().toString()),
            type = runCatching { StampType.valueOf(o.getString("type")) }.getOrDefault(StampType.DRAFT),
            xFrac = o.optDouble("x", 0.5).toFloat(),
            yLines = o.optDouble("y", 3.0).toFloat(),
            rotation = o.optDouble("rot", 0.0).toFloat(),
            text = o.optString("text", ""),
        )
    }
}

data class PlatenDocument(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val stamps: List<PlacedStamp> = emptyList(),
    val lineLength: Int = PlatenPrefs.DEFAULT_LINE_LENGTH,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val title: String
        get() = text.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }?.take(40) ?: "Untitled sheet"

    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("text", text)
        .put("lineLength", lineLength)
        .put("createdAt", createdAt)
        .put("updatedAt", updatedAt)
        .put("stamps", JSONArray().apply { stamps.forEach { put(it.toJson()) } })

    companion object {
        fun fromJson(o: JSONObject): PlatenDocument {
            val arr = o.optJSONArray("stamps") ?: JSONArray()
            return PlatenDocument(
                id = o.getString("id"),
                text = o.optString("text", ""),
                stamps = (0 until arr.length()).map { PlacedStamp.fromJson(arr.getJSONObject(it)) },
                lineLength = o.optInt("lineLength", PlatenPrefs.DEFAULT_LINE_LENGTH),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            )
        }
    }
}
