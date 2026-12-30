package com.ridecomp.feature.training.ui.share

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ridecomp.core.engine.share.EditHistory
import com.ridecomp.core.engine.share.LinePoint
import com.ridecomp.core.engine.share.ShareCardLine
import com.ridecomp.core.engine.share.ShareDesign
import com.ridecomp.core.engine.share.ShareDetails
import com.ridecomp.core.engine.share.ShareElement
import com.ridecomp.core.engine.share.SharePhoto
import com.ridecomp.core.engine.share.ShareStyle
import com.ridecomp.core.model.Activity
import com.ridecomp.core.model.ActivityStatus
import com.ridecomp.core.model.RideTotals
import com.ridecomp.core.model.UnitSystem
import com.ridecomp.core.usecase.ShareCardData
import com.ridecomp.feature.training.R
import com.ridecomp.feature.training.viewmodel.ShareCardUiEvent
import com.ridecomp.ui.theme.RideCompTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Two fingers and the TalkBack actions on the card (T34.9, plan case 13): what adb cannot do. */
@RunWith(AndroidJUnit4::class)
class CardGesturesTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val renderer = CardRenderer(context)
    private var history by mutableStateOf(EditHistory(ShareStyle()))
    private var selected by mutableStateOf<ShareElement?>(null)
    private val picture = ImageBitmap(300, 300)

    private val data = ShareCardData(
        Activity(1, "u", "Pagi", ActivityStatus.FINISHED, 0, null, RideTotals(distanceM = 9_000.0), 0),
        List(100) { LinePoint(-7.0 + it * 0.001, 110.0 + it % 9 * 0.001, it * 90.0, speedMps = 5.0) },
        ShareDetails(),
    )

    private val edit = Editing { event ->
        history = when (event) {
            is ShareCardUiEvent.Edit -> history.edit(event.change(history.present), event.gesture)
            else -> history.endGesture()
        }
    }

    private fun show(isPhoto: Boolean) = compose.setContent {
        val style = history.present
        val line = ShareCardLine.paced(data.line, isEndsHidden = true)
        val facts = CardFacts(data, UnitSystem.METRIC, context.resources)
        val scene = renderer.layout(
            CardInput(ShareDesign.TRACK_LINE, style, facts, renderer.icons, line, picture.takeIf { isPhoto }, null),
        )
        RideCompTheme {
            Box(Modifier.width(300.dp).aspectRatio(CARD_WIDTH / scene.height)) {
                if (isPhoto) PhotoOverlay(scene, edit) else ElementOverlay(scene, selected, { selected = it }, edit)
            }
        }
    }

    private fun act(label: Int) {
        val withActions = SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)
        val actions = compose.onNode(withActions).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        compose.runOnIdle { actions.first { it.label == context.getString(label) }.action() }
        compose.waitForIdle()
    }

    @Test
    fun aPinchZoomsThePhotoInOneStep() {
        history = EditHistory(ShareStyle(photo = SharePhoto("photo")))
        show(isPhoto = true)

        compose.onRoot().performTouchInput {
            pinch(
                center - Offset(30f, 0f),
                center - Offset(120f, 0f),
                center + Offset(30f, 0f),
                center + Offset(120f, 0f),
            )
        }

        compose.runOnIdle {
            assertTrue("zoom ${history.present.photo?.zoom}", requireNotNull(history.present.photo).zoom > 1.5f)
            assertEquals(1f, history.undo().present.photo?.zoom)
        }
    }

    @Test
    fun partsMoveWithoutAFinger() {
        show(isPhoto = false)
        act(R.string.share_element_next)
        val part = requireNotNull(selected)

        act(R.string.share_element_down)
        act(R.string.share_element_right)

        compose.runOnIdle {
            val placement = requireNotNull(history.present.placements[part])
            assertTrue(placement.dx > 0 && placement.dy > 0)
            // Every action is its own step.
            assertTrue(history.undo().canUndo)
            assertFalse(history.undo().undo().canUndo)
        }
    }
}
