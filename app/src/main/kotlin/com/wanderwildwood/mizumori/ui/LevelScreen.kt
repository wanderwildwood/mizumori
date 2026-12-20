package com.wanderwildwood.mizumori.ui

import android.os.SystemClock
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mudita.mmd.components.text.TextMMD
import com.mudita.mmd.components.top_app_bar.TopAppBarMMD
import com.wanderwildwood.mizumori.R
import com.wanderwildwood.mizumori.core.Angles
import com.wanderwildwood.mizumori.core.ScreenFrame
import com.wanderwildwood.mizumori.core.TapCount
import com.wanderwildwood.mizumori.level.LevelState

/**
 * The whole instrument: a vial, the angle in words, and a way into settings.
 *
 * Which vial is decided by how the phone is being held, not by a mode the reader has to
 * choose. Lying on its back it is a bullseye with two axes; stood on an edge it is a
 * tube with one. A level you have to tell which kind of level it is being is a level
 * that has to be operated rather than used.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LevelScreen(
    state: LevelState,
    rotation: Int,
    soundFailed: Boolean,
    onSettings: () -> Unit,
    onToggleDisplay: () -> Unit,
    onToggleTortoise: () -> Unit = {},
) {
    // Said for a few seconds when seven taps have just put the level on the tortoise; not when
    // the app opens with it already there.
    val wasTortoise = remember { mutableStateOf(state.tortoise) }
    val announceTortoise = remember { mutableStateOf(false) }
    LaunchedEffect(state.tortoise) {
        val arrived = state.tortoise && !wasTortoise.value
        wasTortoise.value = state.tortoise
        announceTortoise.value = arrived
        if (arrived) {
            delay(TORTOISE_ANNOUNCE_MS)
            announceTortoise.value = false
        }
    }
    val partying = showsColour && state.tortoise && state.isLevel && state.reading?.orientation?.isFlat == false
    Scaffold(
        containerColor = if (partying) rainbow() else MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBarMMD(
                title = { TextMMD(text = stringResource(R.string.app_name)) },
                actions = { BarButton(Icons.Settings, stringResource(R.string.level_cd_settings), onSettings) },
            )
        },
    ) { contentPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(horizontal = 20.dp),
        ) {
            val reading = state.reading
            val availableHeight = maxHeight
            val landscape = maxWidth > availableHeight

            if (!state.hasSensor) {
                NoSensor()
            } else if (reading == null) {
                Column(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    TextMMD(text = stringResource(R.string.level_finding), style = MaterialTheme.typography.titleSmall)
                }
            } else if (landscape) {
                // Turned on its side there is room beside the vial rather than under it, and
                // not enough under it for both.
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxHeight().padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) { Vial(state, rotation, onToggleTortoise, Modifier.fillMaxWidth().height(availableHeight - 16.dp)) }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) { Readout(state, soundFailed, announceTortoise.value, onToggleDisplay) }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(20.dp))
                    val vialHeight = when {
                        reading.orientation.isFlat -> 260.dp
                        state.tortoise -> 214.dp
                        else -> 120.dp
                    }
                    Vial(state, rotation, onToggleTortoise, Modifier.fillMaxWidth().height(vialHeight))
                    Spacer(Modifier.height(20.dp))
                    Readout(state, soundFailed, announceTortoise.value, onToggleDisplay)
                }
            }
        }
    }
}

/** The vial for however the phone is lying, drawn for however the screen is turned. */
@Composable
private fun Vial(state: LevelState, rotation: Int, onToggleTortoise: () -> Unit, modifier: Modifier) {
    val reading = state.reading ?: return
    val said = stringResource(if (state.isLevel) R.string.vial_level else R.string.vial_not_level)
    val modifier = modifier.semantics { contentDescription = said }
    if (reading.orientation.isFlat) {
        val (right, down) = ScreenFrame.flat(reading, rotation)
        FlatVial(rightDegrees = right, downDegrees = down, isLevel = state.isLevel, modifier = modifier)
    } else {
        // Seven quick taps on the tube put it on a tortoise's back, and seven more take it off.
        // Counted with a bare tap detector rather than clickable, so the vial does not become a
        // button: no ripple, and nothing new for TalkBack to offer.
        val taps = remember { TapCount() }
        EdgeVial(
            degrees = ScreenFrame.edge(reading, rotation),
            isLevel = state.isLevel,
            tortoise = state.tortoise,
            modifier = modifier.pointerInput(Unit) {
                detectTapGestures { if (taps.tap(SystemClock.uptimeMillis())) onToggleTortoise() }
            },
        )
    }
}

/** The angle in words and a press on it changes what the number means. */
@Composable
private fun Readout(state: LevelState, soundFailed: Boolean, announceTortoise: Boolean, onToggleDisplay: () -> Unit) {
    val reading = state.reading ?: return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleDisplay)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (reading.orientation.isFlat) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Axis(stringResource(R.string.level_axis_across), reading.acrossAngle, state)
                Axis(stringResource(R.string.level_axis_along), reading.alongAngle, state)
            }
        } else {
            TextMMD(
                text = Angles.format(reading.angle, state.display),
                fontSize = 56.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        Spacer(Modifier.height(10.dp))

        // One word, and only when it is true. A label that reads "not level" the
        // rest of the time would be on screen permanently, saying nothing the
        // bubble has not already said.
        TextMMD(
            text = if (state.isLevel) stringResource(R.string.level_is_level) else " ",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = levelColour(MaterialTheme.colorScheme.onSurface),
        )

        if (state.lockOrientation) {
            Spacer(Modifier.height(4.dp))
            TextMMD(text = stringResource(R.string.level_orientation_locked), style = MaterialTheme.typography.labelSmall)
        }

        if (announceTortoise) {
            Spacer(Modifier.height(12.dp))
            TextMMD(
                text = stringResource(R.string.level_tortoise_on),
                // An old arcade screen's lettering, as on wanderthe.dev. Departure Mono is drawn on an
                // 11-pixel grid, so it is set at twice that on the Kompakt's panel (22 px at 1.5x) to
                // keep every pixel of the letters square and sharp.
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = FontFamily(Font(R.font.departure_mono)),
                    fontWeight = FontWeight.Normal,
                    fontSize = (22f / 1.5f).sp,
                    lineHeight = 22.sp,
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }

        // Said when the tone for "Sound when level" could not play; gone at the next press.
        if (soundFailed) {
            Spacer(Modifier.height(8.dp))
            TextMMD(
                text = stringResource(R.string.level_sound_failed),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
private fun Axis(label: String, degrees: Float, state: LevelState) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        TextMMD(
            text = Angles.format(degrees, state.display),
            fontSize = 34.sp,
            fontWeight = FontWeight.Medium,
        )
        TextMMD(text = label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun NoSensor() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TextMMD(
            text = stringResource(R.string.level_no_sensor),
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun BarButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier.size(48.dp).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** How long the calm-mode line stays after the tortoise arrives. */
private const val TORTOISE_ANNOUNCE_MS = 4_000L

/**
 * Tortoise mode, level, on a colour screen: the whole background sweeps slowly round the colour
 * wheel for as long as it stays level. One smooth turn every [RAINBOW_TURN_MS], never a flash,
 * and pale enough that the black drawing and numbers stay easy to read on top. E Ink phones
 * never get here ([showsColour]).
 */
@Composable
private fun rainbow(): Color {
    val hue by rememberInfiniteTransition(label = "rainbow").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(RAINBOW_TURN_MS, easing = LinearEasing)),
        label = "hue",
    )
    val colour = Color.hsv(hue % 360f, 0.45f, 1f)
    // Dark mode turns the window inside out; draw the colour already inverted so it comes out right.
    return if (DarkMode.on) inverted(colour) else colour
}

private const val RAINBOW_TURN_MS = 6_000
