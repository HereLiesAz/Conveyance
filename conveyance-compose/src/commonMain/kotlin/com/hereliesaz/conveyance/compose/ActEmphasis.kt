package com.hereliesaz.conveyance.compose

import com.hereliesaz.conveyance.ActEmphasis

/**
 * This Act's emphasis resolved against the other visible Acts on the current screen.
 *
 * The same value as [ActScope.emphasis], which [Offer] now resolves and hands to the control, so a
 * control no longer has to ask. Kept so existing callers compile; read [ActScope.emphasis] instead.
 */
@Deprecated(
    "The scope already carries the resolved level.",
    ReplaceWith("emphasis"),
)
fun ActScope.resolvedEmphasis(): ActEmphasis = emphasis

/**
 * The emphasis level this Act declares for itself. Presenting it would skip hero-of-the-hill
 * demotion (`emphasis.declared-vs-resolved`), so controls read [ActScope.emphasis]. Kept so
 * existing callers compile; for the declaration as data, read `act.emphasis`.
 */
@Deprecated(
    "Present ActScope.emphasis, the resolved level. The declaration is act.emphasis.",
    ReplaceWith("emphasis"),
)
val ActScope.declaredEmphasis: ActEmphasis get() = act.emphasis
