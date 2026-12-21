package com.example.telecomhand

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * Retours haptiques nets, pour piloter sans regarder l'écran. Passe par View.performHapticFeedback :
 * les types Compose disponibles (TextHandleMove) sont à peine perceptibles sur beaucoup de téléphones.
 */
internal class Haptics(private val view: View) {
    private fun play(constant: Int) {
        view.performHapticFeedback(constant)
    }

    /** Touche, direction, onglet : un clic bref. */
    fun tap() = play(HapticFeedbackConstants.KEYBOARD_TAP)

    /** Validation (OK, clic de souris) : plus franc que tap. */
    fun confirm() = play(HapticFeedbackConstants.VIRTUAL_KEY)

    /** Début d'une saisie (glisser) ou d'un appui long. */
    fun hold() = play(HapticFeedbackConstants.LONG_PRESS)

    /** Cran de volume, répétition d'une direction. */
    fun tick() = play(HapticFeedbackConstants.CLOCK_TICK)

    /** Commande impossible : appareil hors ligne. */
    fun reject() = play(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS)
}

@Composable
internal fun rememberHaptics(): Haptics {
    val view = LocalView.current
    return remember(view) { Haptics(view) }
}
