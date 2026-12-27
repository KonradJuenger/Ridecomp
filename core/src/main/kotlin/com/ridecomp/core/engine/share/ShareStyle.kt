package com.ridecomp.core.engine.share

import kotlin.math.IEEErem
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/** Fonts of a share card: Outfit is bundled (D-298), the others come with Android. */
public enum class ShareFont { OUTFIT, CONDENSED, SERIF, MONO }

/**
 * Two chosen colours (opaque ARGB); everything else follows from them so text stays readable on any
 * background, also one the rider mixed.
 */
public data class ShareColors(val background: Int, val line: Int) {
    val isLight: Boolean get() = contrast(BLACK, background) > contrast(WHITE, background)

    /** Black or white, whichever reads better. */
    val ink: Int get() = if (isLight) BLACK else WHITE

    /** Labels: the ink moved towards the background as far as it stays readable. */
    val soft: Int
        get() = SOFT_SHARES.map { mix(ink, background, it) }.firstOrNull { contrast(it, background) >= MIN_SOFT } ?: ink

    /** Quiet shapes on the background: bars, hills, tiles. */
    val fill: Int
        get() = if (isLight) mix(background, ink, FILL_SHARE) else brighter(mix(background, ink, GLOW_SHARE))

    public companion object {
        public const val WHITE: Int = -0x1
        public const val BLACK: Int = -0xebe8e6
        private const val MIN_SOFT = 3.0
        private const val FILL_SHARE = 0.13f

        // A dark background keeps its hue when it is lit instead of whitened.
        private const val GLOW_SHARE = 0.06f
        private const val GLOW = 1.25f
        private val SOFT_SHARES = listOf(0.32f, 0.2f, 0.1f)
        private const val CHANNEL_MASK = 0xFF
        private const val CHANNEL_MAX = 255.0
        private const val OPAQUE = CHANNEL_MASK shl 24
        private val SHIFTS = listOf(16, 8, 0)

        // WCAG relative luminance.
        private val WEIGHTS = listOf(0.2126, 0.7152, 0.0722)
        private const val LINEAR_LIMIT = 0.04045
        private const val LINEAR_DIVISOR = 12.92
        private const val GAMMA_OFFSET = 0.055
        private const val GAMMA = 2.4
        private const val FLARE = 0.05

        public val NAVY: ShareColors = ShareColors(-0xefd9b6, -0x75b4)
        public val GRAPHITE: ShareColors = ShareColors(-0xe8e6e3, -0x85c3)
        public val FOREST: ShareColors = ShareColors(-0xf0c4cd, -0x4a1c95)
        public val MAROON: ShareColors = ShareColors(-0xade5d4, -0x4e67)
        public val STEEL: ShareColors = ShareColors(-0xd7a676, WHITE)
        public val PAPER: ShareColors = ShareColors(-0xd0c10, -0x1da6d5)

        /** The gold on graphite of the record card; not offered as a preset. */
        public val GOLD: ShareColors = ShareColors(-0xe8e6e3, -0x1c48a5)
        public val PRESETS: List<ShareColors> = listOf(NAVY, GRAPHITE, FOREST, MAROON, STEEL, PAPER)

        /** [a] with [share] of [b] mixed in. */
        public fun mix(a: Int, b: Int, share: Float): Int = SHIFTS.fold(OPAQUE) { color, shift ->
            val from = a shr shift and CHANNEL_MASK
            val to = b shr shift and CHANNEL_MASK
            color or ((from + (to - from) * share).toInt() shl shift)
        }

        private fun brighter(color: Int): Int = SHIFTS.fold(OPAQUE) { all, shift ->
            val channel = ((color shr shift and CHANNEL_MASK) * GLOW).toInt().coerceAtMost(CHANNEL_MASK)
            all or (channel shl shift)
        }

        /** WCAG contrast ratio, 1..21. */
        public fun contrast(a: Int, b: Int): Double {
            val (dark, light) = listOf(luminance(a), luminance(b)).sorted()
            return (light + FLARE) / (dark + FLARE)
        }

        private fun luminance(color: Int): Double = SHIFTS.zip(WEIGHTS).sumOf { (shift, weight) ->
            val c = (color shr shift and CHANNEL_MASK) / CHANNEL_MAX
            weight * if (c <= LINEAR_LIMIT) c / LINEAR_DIVISOR else ((c + GAMMA_OFFSET) / (1 + GAMMA_OFFSET)).pow(GAMMA)
        }
    }
}

/** Where an element is drawn before the rider moved it, in card units (360 across). */
public data class ElementBox(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val centerX: Float get() = (left + right) / 2
    val centerY: Float get() = (top + bottom) / 2
}

/** How the rider moved, scaled, turned or hid one element, around its own centre, in card units. */
public data class ElementPlacement(
    val dx: Float = 0f,
    val dy: Float = 0f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val isHidden: Boolean = false,
) {
    /** The nearest placement that keeps the element on the card; larger than the card, its centre stays on it. */
    public fun keptInside(box: ElementBox, cardWidth: Float, cardHeight: Float): ElementPlacement {
        val size = scale.coerceIn(MIN_SCALE, MAX_SCALE)
        val angle = Math.toRadians(rotationDeg.toDouble())
        val across = abs(cos(angle)).toFloat()
        val along = abs(sin(angle)).toFloat()
        val width = (box.right - box.left) * size
        val height = (box.bottom - box.top) * size
        return copy(
            dx = kept(box.centerX + dx, (width * across + height * along) / 2, cardWidth) - box.centerX,
            dy = kept(box.centerY + dy, (width * along + height * across) / 2, cardHeight) - box.centerY,
            scale = size,
            // Between half a turn left and right, however often the rider turned it.
            rotationDeg = rotationDeg.IEEErem(FULL_TURN_DEG),
        )
    }

    /** Jumps to the middle of the card, and to upright or a quarter turn, when it is almost there. */
    public fun snapped(box: ElementBox, cardWidth: Float, cardHeight: Float): ElementPlacement {
        val toMiddle = cardWidth / 2 - box.centerX
        val toHalfway = cardHeight / 2 - box.centerY
        val upright = (rotationDeg / QUARTER_DEG).roundToInt() * QUARTER_DEG
        return copy(
            dx = if (abs(dx - toMiddle) < SNAP_UNITS) toMiddle else dx,
            dy = if (abs(dy - toHalfway) < SNAP_UNITS) toHalfway else dy,
            rotationDeg = if (abs(rotationDeg - upright) < SNAP_DEG) upright else rotationDeg,
        )
    }

    public fun isCenteredAcross(box: ElementBox, cardWidth: Float): Boolean =
        abs(box.centerX + dx - cardWidth / 2) < ON_LINE

    public fun isCenteredDown(box: ElementBox, cardHeight: Float): Boolean =
        abs(box.centerY + dy - cardHeight / 2) < ON_LINE

    private fun kept(center: Float, half: Float, length: Float): Float =
        if (half * 2 <= length) center.coerceIn(half, length - half) else center.coerceIn(0f, length)

    public companion object {
        public const val MIN_SCALE: Float = 0.4f
        public const val MAX_SCALE: Float = 2.5f
        private const val SNAP_UNITS = 6f
        private const val SNAP_DEG = 4f
        private const val QUARTER_DEG = 90f
        private const val FULL_TURN_DEG = 360f
        private const val ON_LINE = 0.5f
    }
}

/** The rider's own photo behind a card: [x]/[y] shift it in card units from the centred crop. */
public data class SharePhoto(
    val uri: String,
    val zoom: Float = 1f,
    val x: Float = 0f,
    val y: Float = 0f,
    /** 0..100: black over the photo. */
    val dimPercent: Int = 0,
    /** 0..100: the card's own background mixed into the photo. */
    val blendPercent: Int = 0,
) {
    public companion object {
        public const val MAX_ZOOM: Float = 4f
    }
}

/** Everything the rider can change on one design (Phase 34); null = as the design comes. */
public data class ShareStyle(
    val colors: ShareColors? = null,
    val font: ShareFont = ShareFont.OUTFIT,
    /** The ride's name when null. */
    val title: String? = null,
    /** Outer corners of the picture; 0 by default because some apps fill transparent corners. */
    val cardCornerPercent: Int = 0,
    /** Corners of labels, bars, tiles and the photo frame. */
    val contentCornerPercent: Int = DEFAULT_CONTENT_CORNER,
    val blurPercent: Int = DEFAULT_BLUR,
    val darkPercent: Int = DEFAULT_DARK,
    val format: ShareFormat = ShareFormat.STORY,
    /** Privacy (§11): first and last 500 m hidden, on by default. */
    val isEndsHidden: Boolean = true,
    val stats: List<ShareStat>? = null,
    val photo: SharePhoto? = null,
    val placements: Map<ShareElement, ElementPlacement> = emptyMap(),
) {
    /** The logo is always shown (D-299), whatever was stored. */
    public fun isShown(element: ShareElement): Boolean =
        element == ShareElement.LOGO || placements[element]?.isHidden != true

    public fun withPlacement(element: ShareElement, placement: ElementPlacement): ShareStyle =
        copy(placements = placements + (element to placement))

    /** The statistics [design] shows out of those the ride has. */
    public fun statsFor(design: ShareDesign, available: List<ShareStat>): List<ShareStat> {
        val offered = available.filterNot { design.isDistanceHero && it == ShareStat.DISTANCE }
        val chosen = stats?.filter { it in offered }?.takeIf { it.isNotEmpty() || stats.isEmpty() }
        return (chosen ?: preferred(design).filter { it in offered }).take(design.maxStats)
    }

    /** Adds or removes [stat]; when the design is full the last one makes room. */
    public fun toggled(stat: ShareStat, design: ShareDesign, available: List<ShareStat>): ShareStyle {
        val shown = statsFor(design, available)
        val next = if (stat in shown) shown - stat else shown.take(design.maxStats - 1) + stat
        return copy(stats = ShareStat.entries.filter { it in next })
    }

    /** Three rows fit the ride's basics; the longer lists take everything in order. */
    private fun preferred(design: ShareDesign): List<ShareStat> = when {
        design.maxStats > ShareCardConfig.ROW_STATS -> ShareStat.entries
        design.isDistanceHero -> listOf(ShareStat.ASCENT, ShareStat.TIME, ShareStat.AVG_SPEED)
        design == ShareDesign.PEAKS -> listOf(ShareStat.DISTANCE, ShareStat.TIME, ShareStat.AVG_SPEED)
        else -> listOf(ShareStat.DISTANCE, ShareStat.ASCENT, ShareStat.TIME)
    }

    public companion object {
        public const val DEFAULT_CONTENT_CORNER: Int = 50
        public const val DEFAULT_BLUR: Int = 60
        public const val DEFAULT_DARK: Int = 30
        public const val PERCENT_MAX: Int = 100
        public const val MAX_TITLE_LENGTH: Int = 60
    }
}

/** A look the rider keeps ("Gayaku"): never the photo, title or privacy, those belong to one ride. */
public class SavedShareStyle private constructor(
    public val name: String,
    public val design: ShareDesign,
    public val style: ShareStyle,
) {
    /** Puts this look on [current]; positions only fit the design they were made on. */
    public fun applyTo(current: ShareStyle, target: ShareDesign): ShareStyle = style.copy(
        title = current.title,
        photo = current.photo,
        isEndsHidden = current.isEndsHidden,
        placements = if (target == design) style.placements else emptyMap(),
    )

    override fun equals(other: Any?): Boolean =
        other is SavedShareStyle && name == other.name && design == other.design && style == other.style

    override fun hashCode(): Int = listOf(name, design, style).hashCode()

    override fun toString(): String = "SavedShareStyle($name, $design, $style)"

    public companion object {
        public const val MAX_NAME_LENGTH: Int = 24
        public const val MAX_SAVED: Int = 20

        public operator fun invoke(name: String, design: ShareDesign, style: ShareStyle): SavedShareStyle =
            SavedShareStyle(
                name.trim().take(MAX_NAME_LENGTH),
                design,
                style.copy(title = null, photo = null, isEndsHidden = true),
            )
    }
}

/**
 * Undo and redo (Phase 34). Edits with the same [gesture] in a row are one step, so dragging a slider or an
 * element is undone at once; [endGesture] is called when the finger lifts.
 */
public data class EditHistory<T>(
    val present: T,
    private val past: List<T> = emptyList(),
    private val future: List<T> = emptyList(),
    private val gesture: String? = null,
) {
    val canUndo: Boolean get() = past.isNotEmpty()
    val canRedo: Boolean get() = future.isNotEmpty()

    public fun edit(value: T, gesture: String? = null): EditHistory<T> = when {
        value == present -> this
        gesture != null && gesture == this.gesture -> copy(present = value, future = emptyList())
        else -> EditHistory(value, (past + present).takeLast(MAX_STEPS), emptyList(), gesture)
    }

    public fun endGesture(): EditHistory<T> = copy(gesture = null)

    public fun undo(): EditHistory<T> =
        if (canUndo) EditHistory(past.last(), past.dropLast(1), future + present) else this

    public fun redo(): EditHistory<T> =
        if (canRedo) EditHistory(future.last(), past + present, future.dropLast(1)) else this

    public companion object {
        public const val MAX_STEPS: Int = 50
    }
}
