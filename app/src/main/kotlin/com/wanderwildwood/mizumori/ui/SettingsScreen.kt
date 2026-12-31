package com.wanderwildwood.mizumori.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.text.TextMMD
import com.wanderwildwood.mizumori.R
import com.wanderwildwood.mizumori.core.TapAgain
import com.wanderwildwood.mizumori.core.Display
import com.wanderwildwood.mizumori.level.LevelState
import kotlinx.coroutines.launch

/**
 * A few things to set, and a page behind them for calibrating and undoing it.
 *
 * Upstream also offers a bubble "viscosity" — how sluggishly the bubble follows the
 * phone. That is a setting about an animation, and there is no animation here: on E Ink
 * a bubble that slides is a bubble smearing across the panel, so it steps to where it
 * belongs and stops. The setting went with it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: LevelState,
    onClose: () -> Unit,
    onDisplay: () -> Unit,
    onLock: () -> Unit,
    onSound: () -> Unit,
    canBuzz: Boolean,
    onBuzz: () -> Unit,
    onCalibrate: () -> Unit,
    hasCalibrationHere: () -> Boolean,
    onResetCalibration: () -> Unit,
) {
    val context = LocalContext.current
    var aboutOpen by remember { mutableStateOf(false) }
    // Back leaves the calibration page before it leaves Settings. An armed row's own Back is
    // added after this one, so it is asked first and only disarms.
    var calibrating by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = calibrating) { calibrating = false }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBarMMD(
                title = {
                    TextMMD(text = stringResource(if (calibrating) R.string.settings_calibration else R.string.settings_title))
                },
                navigationIcon = {
                    if (calibrating) {
                        BarButton(Icons.Back, stringResource(R.string.settings_cd_back), { calibrating = false })
                    } else {
                        BarButton(Icons.Close, stringResource(R.string.settings_cd_close), onClose)
                    }
                },
                actions = {
                    if (!calibrating) BarButton(Icons.Info, stringResource(R.string.settings_cd_about), { aboutOpen = true })
                },
            )
        },
    ) { contentPadding ->
        // A paged list, not a scrolling Column: it turns a page on whole rows to a swipe and
        // stops. A settings screen that coasts was the one screen in the app that did not
        // behave like the phone it is on. The side padding goes on the rows, not the list,
        // so the scrollbar sits at the screen's edge when the rows need a second page.
        // Each page has its own place in its list.
        key(calibrating) {
            val list = rememberLazyListState()
            val scope = rememberCoroutineScope()
            // An armed row stays armed until the next other touch, Back (which only disarms) or
            // leaving the page. No timer: a question should not take itself back while it is read.
            var resetArmed by rememberArmedFlag()
            var calibrateArmed by rememberArmedFlag()
            PagedColumn(
                state = list,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
                contentPadding = PaddingValues(start = 20.dp, end = 12.dp),
            ) {
                item {
                    Spacer(Modifier.height(8.dp))
                }
                if (!calibrating) {
                    item {
                        ValueRow(
                            title = stringResource(R.string.settings_read_as),
                            value = when (state.display) {
                                Display.DEGREES -> stringResource(R.string.settings_display_degrees)
                                Display.PERCENT -> stringResource(R.string.settings_display_percent)
                            },
                            onClick = onDisplay,
                        )
                    }
                    item {
                        // No title can carry this one: what it locks is which way of holding the
                        // phone is being measured, not the screen rotation everyone else means.
                        SwitchRow(
                            title = stringResource(R.string.settings_lock),
                            on = state.lockOrientation,
                            note = stringResource(R.string.settings_lock_note),
                            onChange = { onLock() },
                        )
                    }
                    item {
                        SwitchRow(
                            title = stringResource(R.string.settings_sound),
                            on = state.soundWhenLevel,
                            note = stringResource(R.string.settings_sound_note),
                            onChange = { onSound() },
                        )
                    }
                    // Only on a phone that can buzz: a switch that does nothing is worse than none.
                    if (canBuzz) {
                        item {
                            SwitchRow(
                                title = stringResource(R.string.settings_buzz),
                                on = state.buzzWhenLevel,
                                onChange = { onBuzz() },
                            )
                        }
                    }
                    if (DarkMode.ownSwitch(context)) item {
                        SwitchRow(
                            title = stringResource(R.string.settings_dark),
                            on = DarkMode.on,
                            onChange = { DarkMode.set(context, it) },
                        )
                    }
                    item {
                        DoorRow(
                            title = stringResource(R.string.settings_calibration),
                            value = stringResource(
                                if (state.isCalibrated) R.string.settings_calibration_set else R.string.settings_calibration_not_set,
                            ),
                            onClick = { calibrating = true },
                        )
                    }
                } else {
                    item {
                        // Calibrating sets the zero for the way the phone is held now (replacing any saved), so the
                        // first press only asks, in the row's own face.
                        ValueRow(
                            title = if (calibrateArmed) {
                                stringResource(R.string.settings_calibrate_armed)
                            } else {
                                stringResource(R.string.settings_calibrate)
                            },
                            value = if (calibrateArmed) {
                                stringResource(if (hasCalibrationHere()) R.string.settings_calibrate_armed_value else R.string.settings_calibrate_armed_new)
                            } else if (state.isCalibrated) {
                                stringResource(R.string.settings_calibration_set)
                            } else {
                                stringResource(R.string.settings_calibration_not_set)
                            },
                            note = stringResource(R.string.settings_calibrate_note),
                            onClick = {
                                // Always asks first: the first tap arms, the second sets the zero.
                                val tap = TapAgain.press(calibrateArmed)
                                calibrateArmed = tap.armed
                                if (tap.confirmed) onCalibrate()
                            },
                        )
                    }
                    item {
                        // Destructive last, after everything that only adjusts — and it asks in its
                        // own face rather than in a dialog. A dialog is two full-panel repaints to ask
                        // one question; the row is one, and it asks where the answer belongs.
                        if (state.isCalibrated) {
                            ValueRow(
                                title = if (resetArmed) {
                                    stringResource(R.string.settings_forget_armed)
                                } else {
                                    stringResource(R.string.settings_forget)
                                },
                                value = if (resetArmed) {
                                    stringResource(R.string.settings_forget_armed_value)
                                } else {
                                    stringResource(R.string.settings_forget_value)
                                },
                                onClick = {
                                    if (resetArmed) {
                                        onResetCalibration()
                                        resetArmed = false
                                        // This row now goes, and it may have been alone on the last page: the
                                        // list turns back to Calibrate, which now says "Not set", instead of a
                                        // page left blank past the end of a shorter list.
                                        scope.launch { list.scrollToItem(0) }
                                    } else {
                                        resetArmed = true
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (aboutOpen) AboutDialog(onDismiss = { aboutOpen = false })
}
