package com.wanderwildwood.mizumori.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.vectorResource
import com.wanderwildwood.mizumori.R
import androidx.compose.ui.unit.dp
import com.wanderwildwood.mizumori.core.Angles

/**
 * The instrument itself, drawn rather than composed of components.
 *
 * MMD has buttons and rows and tabs, and no spirit level, which is right — a vial is not
 * a control. It is drawn here in the same terms as everything else on the screen: pure
 * black on white, one line weight, no gradient, no shadow and nothing that moves except
 * the bubble.
 *
 * The bubble is a ring, and fills solid only when the reading is level. That is the
 * whole of the feedback: on a panel with sixteen greys and a slow repaint, a shape
 * changing weight is legible across a room and a colour change is not legible at all.
 * On a phone with a colour screen the level ring is also drawn green ([levelColour]); on E Ink
 * it stays black.
 */

/** How far off level puts the bubble against the end of its travel. */
private const val EDGE_RANGE_DEGREES = 6f
private const val FLAT_RANGE_DEGREES = 6f

/**
 * The one-axis vial, for a phone stood on any of its four edges.
 *
 * Wider than it is tall, with the bubble running left and right, because that is what a
 * spirit level looks like and the shape itself says which way to read it. [degrees] is
 * positive towards the right of the screen, whichever way the screen is turned.
 *
 * With [tortoise] (seven quick taps on the vial) a shorter tube rests on the shell of a
 * Hermann's tortoise. The bubble behaves exactly as before; only the travel is shorter.
 */
@Composable
fun EdgeVial(degrees: Float, isLevel: Boolean, modifier: Modifier = Modifier, tortoise: Boolean = false) {
    val levelInk = levelColour(Color.Black)
    val tortoisePainter = if (tortoise) rememberVectorPainter(ImageVector.vectorResource(R.drawable.level_tortoise)) else null
    val jawOpen = remember { mutableStateOf(false) }
    Chewing(tortoise, isLevel, jawOpen)
    run {
        Canvas(modifier = modifier) {
            val stroke = 3.dp.toPx()
            val inset = 8.dp.toPx()

            // Without the tortoise the tube is the full width, centred. With it, the tube is a
            // shorter one resting on the highest point of the shell, and the two together are
            // centred in the space.
            val bubbleRadius: Float
            val tubeLeft: Float
            val tubeWidth: Float
            val tubeTop: Float
            if (tortoisePainter != null) {
                bubbleRadius = 18.dp.toPx()
                val tubeHeight = bubbleRadius * 2 + stroke * 3
                val drawWidth = minOf(size.width, (size.height - tubeHeight) * TORTOISE_W / TORTOISE_H)
                val drawHeight = drawWidth * TORTOISE_H / TORTOISE_W
                val peakDrop = drawHeight * TORTOISE_PEAK_Y / TORTOISE_H
                val left = (size.width - drawWidth) / 2f
                tubeTop = (size.height - (tubeHeight + drawHeight - peakDrop)) / 2f
                val drawTop = tubeTop + tubeHeight - peakDrop
                val peakX = left + drawWidth * TORTOISE_PEAK_X / TORTOISE_W
                tubeWidth = drawWidth * 0.62f
                tubeLeft = (peakX - tubeWidth / 2f).coerceIn(0f, size.width - tubeWidth)
                val scale = drawWidth / TORTOISE_W
                withTransform({
                    translate(left, drawTop)
                    scale(scale, scale, pivot = Offset.Zero)
                }) {
                    val whole = Size(TORTOISE_W, TORTOISE_H)
                    if (!jawOpen.value) {
                        with(tortoisePainter) { draw(whole) }
                    } else {
                        // Everything but the lower jaw where it is, then the jaw tipped open on its hinge.
                        clipPath(JAW, ClipOp.Difference) { with(tortoisePainter) { draw(whole) } }
                        rotate(JAW_OPEN_DEGREES, pivot = JAW_HINGE) {
                            clipPath(JAW) { with(tortoisePainter) { draw(whole) } }
                        }
                    }
                }
            } else {
                bubbleRadius = 26.dp.toPx()
                val tubeHeight = bubbleRadius * 2 + stroke * 3
                tubeTop = (size.height - tubeHeight) / 2f
                tubeLeft = inset
                tubeWidth = size.width - inset * 2
            }

            val tubeHeight = bubbleRadius * 2 + stroke * 3
            val travel = (tubeWidth - bubbleRadius * 2 - stroke * 2) / 2f

            // the tube, white inside so nothing drawn under it shows through
            val corner = androidx.compose.ui.geometry.CornerRadius(tubeHeight / 2f)
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(tubeLeft, tubeTop),
                size = Size(tubeWidth, tubeHeight),
                cornerRadius = corner,
            )
            drawRoundRect(
                color = Color.Black,
                topLeft = Offset(tubeLeft, tubeTop),
                size = Size(tubeWidth, tubeHeight),
                cornerRadius = corner,
                style = Stroke(width = stroke),
            )

            // the two centre marks a bubble is read against
            val centre = tubeLeft + tubeWidth / 2f
            listOf(centre - bubbleRadius, centre + bubbleRadius).forEach { x ->
                drawLine(
                    color = Color.Black,
                    start = Offset(x, tubeTop + stroke),
                    end = Offset(x, tubeTop + tubeHeight - stroke),
                    strokeWidth = stroke,
                )
            }

            // the bubble
            val offset = Angles.bubbleOffset(degrees, EDGE_RANGE_DEGREES)
            drawBubble(
                centre = Offset(centre + offset * travel, tubeTop + tubeHeight / 2f),
                radius = bubbleRadius,
                stroke = stroke,
                filled = isLevel,
                levelInk = levelInk,
            )
        }
    }
}

/**
 * A few slow bites when the tortoise appears and each time the reading comes level, then
 * still. Two frames, shut and open, because on E Ink every frame is a redraw: a tortoise
 * chewing for as long as the app is open would keep that corner of the panel flickering.
 */
@Composable
private fun Chewing(tortoise: Boolean, isLevel: Boolean, jawOpen: MutableState<Boolean>) {
    val shown = remember { mutableStateOf(false) }
    LaunchedEffect(tortoise, isLevel) {
        jawOpen.value = false
        val justArrived = tortoise && !shown.value
        shown.value = tortoise
        if (!tortoise || !(justArrived || isLevel)) return@LaunchedEffect
        repeat(BITES) {
            delay(BITE_SHUT_MS)
            jawOpen.value = true
            delay(BITE_OPEN_MS)
            jawOpen.value = false
        }
    }
}

private const val BITES = 4
private const val BITE_OPEN_MS = 350L
private const val BITE_SHUT_MS = 450L

/** The lower jaw, below the line of the mouth, in the drawing's viewport; it opens on a hinge at the back. */
private val JAW = Path().apply {
    moveTo(6f, 204f)
    lineTo(24f, 198f)
    lineTo(36f, 200f)
    lineTo(48f, 203f)
    lineTo(60f, 209f)
    lineTo(72f, 210f)
    lineTo(84f, 212f)
    lineTo(96f, 214f)
    lineTo(104f, 220f)
    lineTo(104f, 252f)
    lineTo(0f, 252f)
    close()
}
private val JAW_HINGE = Offset(104f, 228f)
private const val JAW_OPEN_DEGREES = -10f

/** The tortoise drawing's viewport, and the highest point of its shell, in R.drawable.level_tortoise. */
private const val TORTOISE_W = 922f
private const val TORTOISE_H = 500f
private const val TORTOISE_PEAK_X = 565f
private const val TORTOISE_PEAK_Y = 6f

/**
 * The two-axis bullseye, for a phone lying on its back.
 *
 * A round vial because both axes matter at once and neither is more important; the
 * crosshairs are what you line the bubble up on.
 */
@Composable
fun FlatVial(
    rightDegrees: Float,
    downDegrees: Float,
    isLevel: Boolean,
    modifier: Modifier = Modifier,
) {
    val levelInk = levelColour(Color.Black)
    run {
        Canvas(modifier = modifier) {
            val stroke = 3.dp.toPx()
            val bubbleRadius = 26.dp.toPx()
            val centre = Offset(size.width / 2f, size.height / 2f)
            val outer = minOf(size.width, size.height) / 2f - stroke * 2

            drawCircle(
                color = Color.Black,
                radius = outer,
                center = centre,
                style = Stroke(width = stroke),
            )

            // the ring the bubble sits inside when it is level
            drawCircle(
                color = Color.Black,
                radius = bubbleRadius,
                center = centre,
                style = Stroke(width = stroke),
            )

            // crosshairs, stopping short of the middle so they never crowd the bubble
            val gap = bubbleRadius + 6.dp.toPx()
            drawLine(
                Color.Black,
                Offset(centre.x - outer, centre.y),
                Offset(centre.x - gap, centre.y),
                strokeWidth = stroke,
            )
            drawLine(
                Color.Black,
                Offset(centre.x + gap, centre.y),
                Offset(centre.x + outer, centre.y),
                strokeWidth = stroke,
            )
            drawLine(
                Color.Black,
                Offset(centre.x, centre.y - outer),
                Offset(centre.x, centre.y - gap),
                strokeWidth = stroke,
            )
            drawLine(
                Color.Black,
                Offset(centre.x, centre.y + gap),
                Offset(centre.x, centre.y + outer),
                strokeWidth = stroke,
            )

            val travel = outer - bubbleRadius - stroke
            val dx = Angles.bubbleOffset(rightDegrees, FLAT_RANGE_DEGREES) * travel
            val dy = Angles.bubbleOffset(downDegrees, FLAT_RANGE_DEGREES) * travel

            drawBubble(
                centre = Offset(centre.x + dx, centre.y + dy),
                radius = bubbleRadius,
                stroke = stroke,
                filled = isLevel,
                levelInk = levelInk,
            )
        }
    }
}

/**
 * A ring, drawn heavier once it is level.
 *
 * Deliberately not a solid disc. A filled bubble reads well on paper and badly here: it
 * is the largest block of black on the screen and it moves, which is precisely the shape
 * E Ink ghosts worst — the trail it leaves behind is still faintly there several
 * refreshes later, so the vial ends up with a smear of old bubbles down it. A ring that
 * doubles its stroke weight says the same thing, is legible at the same distance, and
 * leaves almost nothing behind.
 *
 * White-filled underneath either way, so the tube's centre marks do not show through it.
 */
private fun DrawScope.drawBubble(
    centre: Offset,
    radius: Float,
    stroke: Float,
    filled: Boolean,
    levelInk: Color,
) {
    drawCircle(color = Color.White, radius = radius, center = centre)
    drawCircle(
        color = if (filled) levelInk else Color.Black,
        radius = radius,
        center = centre,
        style = Stroke(width = if (filled) stroke * 3f else stroke),
    )
}
