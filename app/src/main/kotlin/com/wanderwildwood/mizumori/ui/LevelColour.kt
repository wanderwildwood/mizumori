package com.wanderwildwood.mizumori.ui

import android.os.Build
import androidx.compose.ui.graphics.Color

/**
 * The one colour in the app: green, when it is level, on a phone with a colour screen.
 *
 * On a Mudita phone (E Ink, sixteen greys) the level stays pure black on white: a green there
 * is a mid grey, weaker than the black it would replace, and the heavier ring already says
 * "level". There is no reliable way to ask Android whether a panel is E Ink, so the maker's
 * name decides; every other phone gets the green.
 */
val showsColour: Boolean = !Build.MANUFACTURER.equals("Mudita", ignoreCase = true)

/** Green on white, and a lighter green on black in dark mode. */
private val LevelGreen = Color(0xFF1E8E3E)
private val LevelGreenDark = Color(0xFF5BD27A)

/**
 * The colour to draw "level" in, or [otherwise] where there is no colour.
 *
 * Dark mode turns the whole window inside out ([DarkMode]: each channel becomes 255 minus
 * itself), which would show a green as magenta. So in dark mode the colour is drawn already
 * inverted, and the inversion turns it back into the green.
 */
fun levelColour(otherwise: Color): Color {
    if (!showsColour) return otherwise
    return if (DarkMode.on) inverted(LevelGreenDark) else LevelGreen
}

internal fun inverted(colour: Color): Color =
    Color(red = 1f - colour.red, green = 1f - colour.green, blue = 1f - colour.blue, alpha = colour.alpha)
