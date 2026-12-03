package com.hereliesaz.conveyance.demo

import androidx.compose.ui.graphics.Color

/**
 * This demo's whole interface palette, and it has no hue in it.
 *
 * The photographs are the only colour on screen. Colour does not carry rank in this framework
 * (`channels.hue-rank` is retired; rank is the Act outline, `emphasis.ladder`), and an interface
 * that spends a hue on its controls competes with the one thing a camera roll is for. The Heroic Act
 * is told apart by size and position: it is the photograph itself, edge to edge.
 *
 * Every value here is a neutral grey, which `DemoAudit` checks, so a rank colour cannot creep back
 * in by accident.
 */
object Look {
    /** Pure black: photographs read best on nothing. */
    val ground = Color(0xFF000000)

    val ink = Color(0xFFFFFFFF)

    /** Secondary ink, for glyphs that are not the point: 7.4:1 on [ground]. */
    val quiet = Color(0xFF9A9A9A)

    /** What a face is drawn on before it holds anything. White ink on it is 16.7:1. */
    val surface = Color(0xFF1E1E1E)

    /**
     * Laid over a photograph a face holds, under its initial.
     *
     * Chosen for the worst case, a pure white photograph: white ink still reads at 5.7:1 through it
     * (`DemoAudit` checks the arithmetic), so the initial is legible whatever the picture is.
     */
    val scrim = Color(0x99000000)

    /** Every colour the interface draws with, for the audit. */
    val palette: List<Color> get() = listOf(ground, ink, quiet, surface, scrim)
}
