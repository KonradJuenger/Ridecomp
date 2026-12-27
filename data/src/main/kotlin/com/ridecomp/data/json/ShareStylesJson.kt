package com.ridecomp.data.json

import com.ridecomp.core.engine.share.ElementPlacement
import com.ridecomp.core.engine.share.SavedShareStyle
import com.ridecomp.core.engine.share.ShareColors
import com.ridecomp.core.engine.share.ShareDesign
import com.ridecomp.core.engine.share.ShareElement
import com.ridecomp.core.engine.share.ShareFont
import com.ridecomp.core.engine.share.ShareFormat
import com.ridecomp.core.engine.share.ShareStat
import com.ridecomp.core.engine.share.ShareStyle
import com.ridecomp.data.mapper.toDbValue
import com.ridecomp.data.mapper.toEnumOrNull
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * "Gayaku" as `{"v":1,"s":[…]}` (T34.3). Decoding never throws and never trusts a value (SEC-IN-03): a damaged
 * document gives no styles, a style of an unknown design is skipped, numbers are brought back into range.
 */
internal object ShareStylesJson {
    private const val VERSION = 1
    private const val V = "v"
    private const val STYLES = "s"
    private const val NAME = "name"
    private const val DESIGN = "design"
    private const val BACKGROUND = "bg"
    private const val LINE = "line"
    private const val FONT = "font"
    private const val CARD_CORNER = "corner"
    private const val CONTENT_CORNER = "inner"
    private const val BLUR = "blur"
    private const val DARK = "dark"
    private const val FORMAT = "format"
    private const val ENDS_HIDDEN = "ends"
    private const val STATS = "stats"
    private const val PLACES = "places"
    private const val X = "x"
    private const val Y = "y"
    private const val SCALE = "k"
    private const val ROTATION = "r"
    private const val HIDDEN = "h"
    private const val OPAQUE = 0xFF shl 24
    private const val MAX_OFFSET = 2_000.0
    private const val HALF_TURN = 180.0

    fun encode(styles: List<SavedShareStyle>): String = JSONObject()
        .put(V, VERSION)
        .put(STYLES, JSONArray(styles.map(::toJson)))
        .toString()

    fun decode(json: String?): List<SavedShareStyle> = try {
        val root = JSONObject(json.orEmpty())
        val array = if (root.optInt(V) == VERSION) root.getJSONArray(STYLES) else JSONArray()
        (0 until array.length()).mapNotNull { fromJson(array.getJSONObject(it)) }.takeLast(SavedShareStyle.MAX_SAVED)
    } catch (_: JSONException) {
        emptyList()
    }

    private fun toJson(saved: SavedShareStyle): JSONObject = with(saved.style) {
        val json = JSONObject().put(NAME, saved.name).put(DESIGN, saved.design.toDbValue())
            .put(FONT, font.toDbValue()).put(FORMAT, format.toDbValue())
            .put(CARD_CORNER, cardCornerPercent).put(CONTENT_CORNER, contentCornerPercent)
            .put(BLUR, blurPercent).put(DARK, darkPercent).put(ENDS_HIDDEN, isEndsHidden)
        colors?.let { json.put(BACKGROUND, it.background).put(LINE, it.line) }
        stats?.let { all -> json.put(STATS, JSONArray(all.map { it.toDbValue() })) }
        val places = JSONObject()
        placements.forEach { (element, p) ->
            places.put(
                element.toDbValue(),
                JSONObject().put(X, p.dx.toDouble()).put(Y, p.dy.toDouble()).put(SCALE, p.scale.toDouble())
                    .put(ROTATION, p.rotationDeg.toDouble()).put(HIDDEN, p.isHidden),
            )
        }
        json.put(PLACES, places)
    }

    private fun fromJson(json: JSONObject): SavedShareStyle? {
        val design = json.getString(DESIGN).toEnumOrNull<ShareDesign>() ?: return null
        val default = ShareStyle()
        val style = ShareStyle(
            colors = if (json.has(BACKGROUND)) {
                ShareColors(json.getInt(BACKGROUND) or OPAQUE, json.getInt(LINE) or OPAQUE)
            } else {
                null
            },
            font = json.optString(FONT).toEnumOrNull<ShareFont>() ?: default.font,
            cardCornerPercent = json.percent(CARD_CORNER, default.cardCornerPercent),
            contentCornerPercent = json.percent(CONTENT_CORNER, default.contentCornerPercent),
            blurPercent = json.percent(BLUR, default.blurPercent),
            darkPercent = json.percent(DARK, default.darkPercent),
            format = json.optString(FORMAT).toEnumOrNull<ShareFormat>() ?: default.format,
            // Privacy: anything unreadable hides the ends.
            isEndsHidden = json.optBoolean(ENDS_HIDDEN, true),
            stats = json.optJSONArray(STATS)?.let { all ->
                (0 until all.length()).mapNotNull { all.optString(it).toEnumOrNull<ShareStat>() }.distinct()
            },
            placements = placements(json.optJSONObject(PLACES)),
        )
        return SavedShareStyle(json.getString(NAME), design, style)
    }

    private fun placements(json: JSONObject?): Map<ShareElement, ElementPlacement> {
        if (json == null) return emptyMap()
        return json.keys().asSequence().mapNotNull { key ->
            val element = key.toEnumOrNull<ShareElement>() ?: return@mapNotNull null
            val p = json.getJSONObject(key)
            element to ElementPlacement(
                dx = p.number(X, -MAX_OFFSET, MAX_OFFSET),
                dy = p.number(Y, -MAX_OFFSET, MAX_OFFSET),
                scale = p.number(SCALE, ElementPlacement.MIN_SCALE.toDouble(), ElementPlacement.MAX_SCALE.toDouble()),
                rotationDeg = p.number(ROTATION, -HALF_TURN, HALF_TURN),
                isHidden = p.optBoolean(HIDDEN),
            )
        }.toMap()
    }

    private fun JSONObject.percent(name: String, default: Int): Int =
        optInt(name, default).coerceIn(0, ShareStyle.PERCENT_MAX)

    /** JSON has no NaN or infinity, so a parsed number is finite. */
    private fun JSONObject.number(name: String, min: Double, max: Double): Float =
        getDouble(name).coerceIn(min, max).toFloat()
}
