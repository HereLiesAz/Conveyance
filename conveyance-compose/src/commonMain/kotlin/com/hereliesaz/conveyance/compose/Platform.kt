package com.hereliesaz.conveyance.compose

import androidx.compose.runtime.Composable

/**
 * Whether the person has asked this platform for less motion.
 *
 * Read once, where the host starts. Android reports its "remove animations" setting, the browser
 * its `prefers-reduced-motion` query; desktop has no such setting to ask, so it reports false.
 * What a person's preference changes is [com.hereliesaz.conveyance.Signature.reduced]'s business, not this function's.
 */
@Composable
internal expect fun platformPrefersReducedMotion(): Boolean

/**
 * The platform's own Back, handed to [onBack] while [enabled].
 *
 * Android's system Back would otherwise leave the application from inside a place that grew out of
 * something. Where a platform has no such gesture this does nothing: those hosts call
 * [PlacesState.back] from whatever their own Return is.
 */
@Composable
internal expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)
