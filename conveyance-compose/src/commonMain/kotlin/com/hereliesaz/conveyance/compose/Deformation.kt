package com.hereliesaz.conveyance.compose

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.hereliesaz.conveyance.Weight

/**
 * The Yield: work shown as a deformation of the thing that was engaged.
 *
 * Never a separate spinner. A spinner severs the link between what the person touched and what is
 * happening, and that link is precisely what they are trying to learn. The element stays
 * recognisably itself throughout: it compresses, it does not disappear behind an indicator, and it
 * is never swapped for something else.
 *
 * No colour is involved. Progress is not a meaning this binding assigns to any colour; deformation
 * is geometry, which is the channel Yield uses.
 *
 * Under reduced motion the element is still deformed, but statically (`grammar.reduced`): work
 * without a known end holds the compressed state rather than pulsing, and known work moves to its
 * proportion at once.
 *
 * @param extent fraction of known work, or null when the end is not known.
 */
@Composable
fun Modifier.yielding(extent: Float?, weight: Weight): Modifier {
    val scale by yieldingScale(extent, weight)
    return graphicsLayer {
        scaleY = scale
    }
}

/** The compression [yielding] applies, as state, so that what it does over time can be read directly. */
@Composable
internal fun yieldingScale(extent: Float?, weight: Weight): State<Float> {
    val reduced = LocalReducedMotion.current
    val compressed = 0.94f
    val target = if (extent != null) {
        compressed + (1f - compressed) * extent.coerceIn(0f, 1f)
    } else if (reduced) {
        compressed
    } else {
        // Work with no known end deforms rhythmically rather than proportionally: an element that
        // sat at a fixed compression would read as broken rather than busy.
        val pulse = rememberInfiniteTransition(label = "yield")
        val value by pulse.animateFloat(
            initialValue = 1f,
            targetValue = compressed,
            animationSpec = infiniteRepeatable(tween(620), RepeatMode.Reverse),
            label = "yield.pulse",
        )
        value
    }
    return animateFloatAsState(
        targetValue = target,
        animationSpec = conveyedSpec(weight),
        label = "yield.scale",
    )
}

/**
 * The Tell: an unpractised element performs a half-rep of its own interaction, once.
 *
 * Not an arrow pointing at it, not a caption, not a coach mark that has to be dismissed. The element
 * does an abbreviated version of the thing it wants the person to do, the way a poker player's hands
 * give them away a beat before they act, and then never mentions it again.
 *
 * It goes out and comes back, a single time each time [owed] becomes true, and it does not repeat
 * while it stays true: an element that keeps hinting after it has been seen is nagging, and a
 * resting offset would be a permanent misalignment rather than a hint. Under reduced motion the
 * half-rep is a traversal, so it is not performed.
 */
@Composable
fun Modifier.tell(owed: Boolean, weight: Weight): Modifier {
    val nudge by tellProgress(owed, weight)
    return graphicsLayer {
        // A half-rep, not a performance: a fraction of the displacement the real gesture would make.
        translationY = nudge * 6f
        scaleX = 1f + nudge * 0.02f
        scaleY = 1f + nudge * 0.02f
    }
}

/** How far into its half-rep a [tell] is: 0 at rest, rising toward 1 and returning to 0. */
@Composable
internal fun tellProgress(owed: Boolean, weight: Weight): State<Float> {
    val reduced = LocalReducedMotion.current
    val progress = remember { Animatable(0f) }
    LaunchedEffect(owed, reduced) {
        if (owed && !reduced) {
            progress.animateTo(1f, Motion.spec(weight))
            progress.animateTo(0f, Motion.spec(weight))
        } else {
            progress.snapTo(0f)
        }
    }
    return progress.asState()
}
