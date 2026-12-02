package com.hereliesaz.conveyance.compose

import androidx.compose.runtime.Composable

@Composable
internal actual fun platformPrefersReducedMotion(): Boolean = false

@Composable
internal actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit
