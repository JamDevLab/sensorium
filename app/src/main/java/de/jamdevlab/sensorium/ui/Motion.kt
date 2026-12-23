package de.jamdevlab.sensorium.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import de.jamdevlab.sensorium.core.unwrapDegrees

// All of these respect the system setting that turns animations off.

/** Glides between sensor readings. */
@Composable
fun smooth(target: Float): State<Float> = animateFloatAsState(target, spring(stiffness = Spring.StiffnessMedium), label = "reading")

/** Like [smooth], but takes the short way across north. */
@Composable
fun smoothAngle(degrees: Float): State<Float> {
    val last = remember { floatArrayOf(degrees) }
    last[0] = unwrapDegrees(last[0], degrees)
    return smooth(last[0])
}

/** A tool grows out of the home screen and shrinks back into it. */
fun pageTransition(opening: Boolean): ContentTransform =
    if (opening) (fadeIn(tween(220)) + scaleIn(tween(220), 0.92f)) togetherWith fadeOut(tween(120))
    else fadeIn(tween(220)) togetherWith (fadeOut(tween(160)) + scaleOut(tween(160), 0.92f))

/** Rolls a number up when the turn grows, down when it shrinks. */
fun AnimatedContentTransitionScope<Pair<Int, String>>.rollTransition(): ContentTransform {
    val up = if (targetState.first >= initialState.first) 1 else -1
    return (slideInVertically { up * it / 2 } + fadeIn()) togetherWith (slideOutVertically { -up * it / 2 } + fadeOut()) using SizeTransform(clip = false)
}
