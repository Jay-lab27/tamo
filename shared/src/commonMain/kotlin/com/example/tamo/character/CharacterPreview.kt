package com.example.tamo.character

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import tamo.shared.generated.resources.*

/** Reference-traced native pixel layers, scaled by whole physical pixels. */
@Composable
fun CharacterPreview(appearance: CharacterAppearance, modifier: Modifier = Modifier, pixelsPerUnit: Int = 8) {
    require(pixelsPerUnit > 0) { "pixelsPerUnit must be positive" }
    val width = with(LocalDensity.current) { (CharacterPixelWidth * pixelsPerUnit).toDp() }
    val height = with(LocalDensity.current) { (CharacterPixelHeight * pixelsPerUnit).toDp() }
    val look = androidx.compose.runtime.remember(appearance) { appearance.withType(appearance.type) }
    val layers = androidx.compose.runtime.remember(look) { characterSlices(look) }
    Box(modifier.requiredSize(width, height).semantics(mergeDescendants = true) {
        fun readable(value:String)=value.replace(Regex("([a-z])([A-Z])"),"$1 $2").lowercase()
        val clothing=if(look.costume!=CostumeStyle.None)readable(look.costume.name)+" costume" else
            "${look.topColor.label.lowercase()} ${look.top.labelFor(look.type).lowercase()}, ${look.bottomColor.label.lowercase()} ${look.bottom.labelFor(look.type).lowercase()}"
        contentDescription = "${look.type.label} character with ${look.skin.label.lowercase()} skin, " +
            "${look.hairColor.label.lowercase()} ${look.hair.label.lowercase()} hair, ${look.eyes.label.lowercase()} eyes, $clothing" +
            (if(look.costume.hasToggleableHeadgear())if(look.helmetVisible&&look.headwear==Headwear.None)", matching headgear shown" else ", face or custom headwear visible" else "") +
            (if(look.accessory==CharacterAccessory.None)"" else ", ${look.accessory.label.lowercase()}") +
            listOf(look.shopTop.name,look.shopBottom.name,look.shopShoes.name,look.headwear.name,look.faceWear.name,look.backWear.name,look.aura.name).filter{it!="None"}.joinToString(separator=", ",prefix=", "){readable(it)}

    }) {
        AnimatedAuraLayer(look.aura, animated = false)
        layers.forEach { CharacterLayer(it.resource, it.tint, it.hideAbove) }

    }
}

@Composable
internal fun androidx.compose.foundation.layout.BoxScope.CharacterLayer(resource: DrawableResource, tint: Color? = null,hideAbove:Float=0f,tintMode:BlendMode=BlendMode.Modulate) {
    Image(painterResource(resource), contentDescription = null, modifier = Modifier.matchParentSize().drawWithContent{clipRect(top=size.height*hideAbove/CharacterPixelHeight){this@drawWithContent.drawContent()}},
        colorFilter = tint?.let { ColorFilter.tint(it, tintMode) })
}
