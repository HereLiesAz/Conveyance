package com.hereliesaz.conveyance.compose

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import com.hereliesaz.conveyance.Weight

/**
 * Weight, rendered as physics.
 *
 * This is the one place in this binding where a spring is named, and nothing in the public API
 * takes one. That is how an application built on it stays internally consistent without anyone
 * reviewing it for consistency: there is no `animationSpec` parameter to pass, so there is no
 * decision to make differently on a Friday afternoon.
 *
 * The three weights are distinguishable by hand, not just by number. Light overshoots slightly and
 * feels eager. Medium settles clean. Heavy does not overshoot at all and is slow to start and slow
 * to stop, which is what gives a person the beat in which to change their mind — the confirmation
 * dialog, replaced by inertia.
 */
object Motion {

    fun <T> spec(weight: Weight): AnimationSpec<T> = when (weight) {
        Weight.Light -> spring(
            dampingRatio = 0.62f,
            stiffness = Spring.StiffnessMediumLow,
        )
        Weight.Medium -> spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow,
        )
        Weight.Heavy -> spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessVeryLow,
        )
    }

    /** Whether this weight is allowed to overshoot. Heavy never is; consequence should not bounce. */
    fun overshoots(weight: Weight): Boolean = weight == Weight.Light
}

/**
 * The spec a composable should animate with right now: [Motion.spec], or an instant snap when the
 * person has asked for reduced motion.
 *
 * A snap keeps the end state and removes the traversal, which is what the reduced register is
 * (`grammar.reduced`): the element still arrives where it was going, with the same identity, in one
 * frame.
 */
@Composable
internal fun <T> conveyedSpec(weight: Weight): AnimationSpec<T> =
    if (LocalReducedMotion.current) snap() else Motion.spec(weight)
