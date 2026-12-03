package com.hereliesaz.conveyance.demo

import com.hereliesaz.conveyance.demo.resources.Res
import com.hereliesaz.conveyance.demo.resources.brick
import com.hereliesaz.conveyance.demo.resources.chelsea
import com.hereliesaz.conveyance.demo.resources.coffee
import com.hereliesaz.conveyance.demo.resources.grass
import com.hereliesaz.conveyance.demo.resources.gravel
import com.hereliesaz.conveyance.demo.resources.hubble
import com.hereliesaz.conveyance.demo.resources.rocket
import org.jetbrains.compose.resources.DrawableResource

/**
 * The photographs the roll is made of.
 *
 * Real photographs, public domain or CC0, bundled as Compose resources so every target reads them
 * from common code. Where each one comes from, who took it and under what terms is in
 * `conveyance-demo/PHOTOGRAPHS.md`. None shows a person.
 *
 * A shot is numbered as it is taken, and its number picks the picture, so a new shot from the shutter
 * is the next picture in this list and the roll repeats once it has used them all.
 */
internal object Photographs {
    val all: List<DrawableResource> = listOf(
        Res.drawable.coffee,
        Res.drawable.chelsea,
        Res.drawable.rocket,
        Res.drawable.hubble,
        Res.drawable.grass,
        Res.drawable.brick,
        Res.drawable.gravel,
    )

    fun of(shot: Shot): DrawableResource = all[(shot.number - 1).mod(all.size)]
}
