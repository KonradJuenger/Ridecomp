package com.ridecomp.feature.training.ui.share

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ridecomp.core.engine.share.ElementPlacement
import com.ridecomp.core.engine.share.ShareElement
import com.ridecomp.core.engine.share.SharePhoto
import com.ridecomp.feature.training.R
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import com.ridecomp.ui.theme.SharePageColors
import kotlin.math.PI
import kotlin.math.atan2

/** Moves and zooms the photo behind the card. */
@Composable
internal fun PhotoOverlay(scene: CardScene, edit: Editing) {
    val current by rememberUpdatedState(scene)
    val placed = scene.input.style.photo ?: return
    Box(
        Modifier.fillMaxSize().pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown()
                trackFingers(edit) { change ->
                    val picture = current.input.photo ?: return@trackFingers
                    val area = current.photoArea
                    edit.drag("photo") {
                        copy(photo = photo?.dragged(change).let { PhotoCrop.kept(picture, area, it) })
                    }
                }
            }
        },
    ) {
        if (placed.zoom == 1f && placed.x == 0f && placed.y == 0f) Hint(stringResource(R.string.share_photo_hint))
    }
}

private fun SharePhoto.dragged(change: FingerChange): SharePhoto {
    val zoomed = (zoom * change.zoom).coerceIn(1f, SharePhoto.MAX_ZOOM)
    return copy(zoom = zoomed, x = x * zoomed / zoom + change.pan.x, y = y * zoomed / zoom + change.pan.y)
}

/** Selects, moves, resizes and turns the parts of the card, with guide lines through its middle. */
@Composable
internal fun ElementOverlay(
    scene: CardScene,
    selected: ShareElement?,
    onSelect: (ShareElement?) -> Unit,
    edit: Editing,
) {
    val current by rememberUpdatedState(scene)
    val chosen by rememberUpdatedState(selected)
    var isDragging by remember { mutableStateOf(false) }
    val accent = RideCompTheme.colors.accent
    val item = scene.items.firstOrNull { it.element == selected && it.element in scene.input.design.movable }
    Box(
        Modifier
            .fillMaxSize()
            .elementActions(scene, item, onSelect, edit)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val at = down.position * (CARD_WIDTH / size.width)
                    val grabbed = current.items.firstOrNull { it.element == chosen }
                    val corner = grabbed?.takeIf {
                        current.isCorner(
                            it,
                            at,
                            HANDLE_TOUCH.toPx() * CARD_WIDTH / size.width,
                        )
                    }
                    val target = corner ?: current.partAt(at) ?: grabbed
                    // A tap beside every part lets go of the chosen one.
                    val isBeside = corner == null && current.partAt(at) == null
                    if (target == null) return@awaitEachGesture
                    onSelect(target.element)
                    val move = PartMove(current, target)
                    trackFingers(edit) { change ->
                        isDragging = true
                        val next = if (corner != null) move.pullCorner(change.position) else move.drag(change)
                        edit.drag("part") { withPlacement(target.element, next) }
                    }
                    if (isBeside && !isDragging) onSelect(null)
                    isDragging = false
                }
            }
            .drawBehind {
                item ?: return@drawBehind
                if (isDragging) drawGuides(scene, item)
                drawFrame(scene, item, accent)
            },
    ) {
        if (selected == null && scene.input.style.placements.isEmpty()) {
            Hint(stringResource(R.string.share_element_hint), Alignment.BottomCenter)
        }
    }
}

/** One finger movement on one part. It keeps where the finger is, so snapping never eats small steps. */
private class PartMove(private val scene: CardScene, private val item: CardItem) {
    private val start = scene.placement(item)
    private var free = start
    private var grip: Offset? = null

    fun drag(change: FingerChange): ElementPlacement = settle(
        free.copy(
            dx = free.dx + change.pan.x,
            dy = free.dy + change.pan.y,
            scale = free.scale * change.zoom,
            rotationDeg = free.rotationDeg + change.rotation,
        ),
    )

    /** The corner follows the finger: away from the middle is larger, around it turns. */
    fun pullCorner(position: Offset): ElementPlacement {
        val center = item.box.center + Offset(start.dx, start.dy)
        val from = grip ?: (position - center).also { grip = it }
        val to = position - center
        if (from.getDistance() < 1f) return start
        return settle(
            start.copy(
                scale = start.scale * to.getDistance() / from.getDistance(),
                rotationDeg = start.rotationDeg + to.angleDeg() - from.angleDeg(),
            ),
        )
    }

    private fun settle(next: ElementPlacement): ElementPlacement {
        free = next.keptInside(item.elementBox, CARD_WIDTH, scene.height)
        return free.snapped(item.elementBox, CARD_WIDTH, scene.height).keptInside(
            item.elementBox,
            CARD_WIDTH,
            scene.height,
        )
    }

    private fun Offset.angleDeg(): Float = atan2(y, x) * HALF_TURN / PI.toFloat()
}

/** What the fingers did since the last event, in card units and degrees. */
private class FingerChange(val pan: Offset, val zoom: Float, val rotation: Float, val position: Offset)

/** Reports every movement until the last finger is lifted; then the step is done, also when the tab changes. */
private suspend fun AwaitPointerEventScope.trackFingers(edit: Editing, onChange: (FingerChange) -> Unit) = try {
    followFingers(onChange)
} finally {
    edit.done()
}

private suspend fun AwaitPointerEventScope.followFingers(onChange: (FingerChange) -> Unit) {
    val unit = CARD_WIDTH / size.width
    var isMoving = false
    var moved = Offset.Zero
    do {
        val event = awaitPointerEvent()
        val pan = event.calculatePan()
        moved += pan
        isMoving = isMoving || event.changes.size > 1 || moved.getDistance() > viewConfiguration.touchSlop
        val position = event.changes.first().position * unit
        if (isMoving) {
            onChange(FingerChange(pan * unit, event.calculateZoom(), event.calculateRotation(), position))
            event.changes.forEach { it.consume() }
        }
    } while (event.changes.any { it.pressed })
}

/** The smallest movable part under the finger, so a number on top of the route can be picked. */
private fun CardScene.partAt(position: Offset): CardItem? = items
    .filter { it.element in input.design.movable && placed(it).inflate(TOUCH_MARGIN).contains(position) }
    .minByOrNull { it.box.width * it.box.height }

private fun CardScene.isCorner(item: CardItem, position: Offset, reach: Float): Boolean =
    item.corners(this).any { (it - position).getDistance() < reach }

private fun CardItem.corners(scene: CardScene): List<Offset> {
    val matrix = scene.placement(this).matrix(box.center)
    return with(box.inflate(FRAME_MARGIN)) { listOf(topLeft, topRight, bottomRight, bottomLeft) }.map(matrix::map)
}

private fun DrawScope.drawFrame(scene: CardScene, item: CardItem, accent: Color) {
    val corners = item.corners(scene).map { it * (size.width / CARD_WIDTH) }
    val frame = Path().apply {
        corners.forEachIndexed { i, at -> if (i == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y) }
        close()
    }
    val line = RideCompDimens.borderSelected.toPx()
    drawPath(frame, accent, style = Stroke(line))
    corners.forEach { at ->
        drawCircle(accent, HANDLE.toPx() + line, at)
        drawCircle(Color.White, HANDLE.toPx(), at)
    }
}

/** Dashed lines while the part stands exactly in the middle. */
private fun DrawScope.drawGuides(scene: CardScene, item: CardItem) {
    val placement = scene.placement(item)
    val dash = RideCompDimens.spacingXs.toPx()
    val effect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))
    val line = RideCompDimens.borderThin.toPx()
    if (placement.isCenteredAcross(item.elementBox, CARD_WIDTH)) {
        drawLine(Color.White, Offset(center.x, 0f), Offset(center.x, size.height), line, pathEffect = effect)
    }
    if (placement.isCenteredDown(item.elementBox, scene.height)) {
        drawLine(Color.White, Offset(0f, center.y), Offset(size.width, center.y), line, pathEffect = effect)
    }
}

/** The same without a finger on the card (TalkBack, switches). */
@Composable
private fun Modifier.elementActions(
    scene: CardScene,
    item: CardItem?,
    onSelect: (ShareElement?) -> Unit,
    edit: Editing,
): Modifier {
    val movable = scene.items.map { it.element }.filter { it in scene.input.design.movable }.distinct()
    val name = item?.let { stringResource(it.element.labelRes(scene.input.design)) }
        ?: stringResource(R.string.share_element_none)
    val next = stringResource(R.string.share_element_next)
    val steps = listOf(
        stringResource(R.string.share_element_up) to Offset(0f, -STEP),
        stringResource(R.string.share_element_down) to Offset(0f, STEP),
        stringResource(R.string.share_element_left) to Offset(-STEP, 0f),
        stringResource(R.string.share_element_right) to Offset(STEP, 0f),
    )
    return semantics {
        contentDescription = name
        customActions = buildList {
            if (movable.isNotEmpty()) {
                add(
                    CustomAccessibilityAction(next) {
                        onSelect(movable[(movable.indexOf(item?.element) + 1) % movable.size])
                        true
                    },
                )
            }
            if (item != null) {
                steps.forEach { (label, by) ->
                    add(
                        CustomAccessibilityAction(label) {
                            edit.once {
                                val from = scene.placement(item)
                                val to = from.copy(dx = from.dx + by.x, dy = from.dy + by.y)
                                withPlacement(item.element, to.keptInside(item.elementBox, CARD_WIDTH, scene.height))
                            }
                            true
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun Hint(text: String, place: Alignment = Alignment.TopCenter) {
    Box(Modifier.fillMaxSize().padding(RideCompDimens.spacingS), contentAlignment = place) {
        Text(
            text = text,
            style = RideCompTheme.typography.caption,
            color = RideCompTheme.colors.textPrimary,
            modifier = Modifier
                .background(SharePageColors.Hint, CircleShape)
                .padding(horizontal = RideCompDimens.spacingSm, vertical = RideCompDimens.spacingXs),
        )
    }
}

/** Card units a part moves with one accessibility action. */
private const val STEP = 20f
private const val TOUCH_MARGIN = 8f
private const val FRAME_MARGIN = 5f
private const val HALF_TURN = 180f
private val HANDLE = 5.dp
private val HANDLE_TOUCH = 22.dp
