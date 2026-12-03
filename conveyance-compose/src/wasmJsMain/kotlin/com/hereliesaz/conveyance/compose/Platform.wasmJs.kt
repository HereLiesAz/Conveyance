package com.hereliesaz.conveyance.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@JsFun(
    """() => typeof window !== 'undefined' && typeof window.matchMedia === 'function' &&
        window.matchMedia('(prefers-reduced-motion: reduce)').matches""",
)
private external fun browserPrefersReducedMotion(): Boolean

@Composable
internal actual fun platformPrefersReducedMotion(): Boolean = remember { browserPrefersReducedMotion() }

@Composable
internal actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit
