package com.example.tamo.character

import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.DrawableResource
import tamo.shared.generated.resources.*

internal data class CharacterSlice(val resource: DrawableResource, val tint: Color? = null, val hideAbove: Float = 0f)

internal fun CharacterAppearance.hasClosedHelm(): Boolean =
    headwear == Headwear.RustedHelm || (headwear == Headwear.None && costume.isArmor() && helmetVisible)

internal fun CharacterAppearance.allowsEyeBlink(): Boolean =
    !hasClosedHelm() &&
        accessory != CharacterAccessory.Glasses &&
        faceWear !in setOf(FaceWear.Shades, FaceWear.StarShades, FaceWear.Visor, FaceWear.Masquerade)

internal fun CharacterAppearance.hasCoveredHair(): Boolean =
    headwear in setOf(Headwear.Beanie,Headwear.Cap,Headwear.Bucket,Headwear.Santa,Headwear.Elf,Headwear.Witch,Headwear.Pumpkin,Headwear.Wizard,Headwear.Pirate,Headwear.PilgrimHood,Headwear.PisSiyabit) ||
        (headwear==Headwear.None&&costume in setOf(CostumeStyle.Santa,CostumeStyle.Elf,CostumeStyle.SnowParka,CostumeStyle.Witch,CostumeStyle.Pumpkin,CostumeStyle.Wizard,CostumeStyle.SpacePilot,CostumeStyle.Pirate,CostumeStyle.Detective,CostumeStyle.Firefighter)) ||
        (headwear==Headwear.None&&type==CharacterType.Male&&helmetVisible&&costume in setOf(CostumeStyle.TagalogMaginoo,CostumeStyle.LanaoLangkit))

/** One wardrobe plan for static previews and the depth renderer. No saved-data migration. */
internal fun characterSlices(appearance: CharacterAppearance): List<CharacterSlice> = buildList {
    fun layer(resource: DrawableResource, tint: Color? = null, hideAbove: Float = 0f) {
        add(CharacterSlice(resource, tint, hideAbove))
    }
    val look = appearance.withType(appearance.type)
    val female = look.type == CharacterType.Female
    val coveredHair=look.hasCoveredHair()
    val closedHelm=look.hasClosedHelm()
    val hairCrop=if(closedHelm)112f else if(coveredHair)23f else 0f
    val backCrop=if(closedHelm)53f else hairCrop
        cosmeticBackLayers(look, ::layer)
        when (look.hair) {
            HairStyle.Bob -> layer(Res.drawable.character_hair_bob_back, look.hairColor.color,backCrop)
            HairStyle.Long -> layer(Res.drawable.character_hair_long_back, look.hairColor.color,backCrop)
            HairStyle.Ponytail -> layer(Res.drawable.character_hair_ponytail_back, look.hairColor.color,backCrop)
            HairStyle.Bun -> layer(Res.drawable.character_hair_bun_back, look.hairColor.color,backCrop)
            HairStyle.SpaceBuns -> layer(Res.drawable.character_hair_space_buns_back, look.hairColor.color,backCrop)
            HairStyle.WavyLob -> layer(Res.drawable.character_hair_wavy_lob_back, look.hairColor.color,backCrop)
            HairStyle.HighPuff -> if (!coveredHair && !closedHelm) layer(Res.drawable.character_hair_high_puff_back, look.hairColor.color)
            else -> Unit
        }
        layer(if (female) Res.drawable.character_body_female else Res.drawable.character_body_male, look.skin.color,if(closedHelm)56f else 0f)
        if(!closedHelm){
            if (look.hair in setOf(HairStyle.SpaceBuns, HairStyle.TwinBraids, HairStyle.WavyLob, HairStyle.HighPuff, HairStyle.SideBraid))
                layer(Res.drawable.character_hair_part_scalp, look.skin.color, hairCrop)
            if (look.hair == HairStyle.Mohawk)
                layer(Res.drawable.character_hair_mohawk_scalp, look.skin.color, hairCrop)
            if (look.hair == HairStyle.Curtains)
                layer(Res.drawable.character_hair_curtains_scalp, look.skin.color, hairCrop)
            layer(if (female) Res.drawable.character_face_female else Res.drawable.character_face_male)
            layer(if (female) Res.drawable.character_brows_female else Res.drawable.character_brows_male)
            layer(if (female) Res.drawable.character_eyes_white_female else Res.drawable.character_eyes_white_male)
            layer(if (female) Res.drawable.character_eyes_female else Res.drawable.character_eyes_male, look.eyes.color)
            layer(if (female) Res.drawable.character_eye_highlights_female else Res.drawable.character_eye_highlights_male)
        }
        if(look.costume==CostumeStyle.None&&look.shopBottom==ShopBottom.None)layer(when (look.bottom) {
            BottomStyle.Shorts -> if (female) Res.drawable.character_bottom_shorts_female else Res.drawable.character_bottom_shorts_male
            BottomStyle.Joggers -> if (female) Res.drawable.character_bottom_joggers_female else Res.drawable.character_bottom_joggers_male
            BottomStyle.TrackPants -> if (female) Res.drawable.character_bottom_track_pants_female else Res.drawable.character_bottom_track_pants_male
        }, look.bottomColor.color)
        if (look.costume == CostumeStyle.None && look.shopBottom == ShopBottom.None && look.bottom == BottomStyle.TrackPants)
            layer(Res.drawable.character_bottom_track_pants_details)
        if(look.costume==CostumeStyle.None&&look.shopTop==ShopTop.None)layer(when (look.top) {
            TopStyle.Tee -> if (female) Res.drawable.character_top_tee_female else Res.drawable.character_top_tee_male
            TopStyle.Sweatshirt -> if (female) Res.drawable.character_top_sweatshirt_female else Res.drawable.character_top_sweatshirt_male
            TopStyle.ZipVest -> if (female) Res.drawable.character_top_zip_vest_female else Res.drawable.character_top_zip_vest_male
            TopStyle.Hoodie -> if (female) Res.drawable.character_top_hoodie_female else Res.drawable.character_top_hoodie_male
            TopStyle.Tank -> if (female) Res.drawable.character_top_tank_female else Res.drawable.character_top_tank_male
        }, look.topColor.color)
        if(look.costume==CostumeStyle.None&&look.shopTop==ShopTop.None)layer(when (look.top) {
            TopStyle.Tee -> Res.drawable.character_top_tee_details
            TopStyle.Sweatshirt -> Res.drawable.character_top_sweatshirt_details
            TopStyle.ZipVest -> Res.drawable.character_top_zip_vest_details
            TopStyle.Hoodie -> Res.drawable.character_top_hoodie_details
            TopStyle.Tank -> Res.drawable.character_top_tank_details
        })
        if(look.costume==CostumeStyle.None&&look.shopShoes==ShopShoes.None){layer(Res.drawable.character_shoes, look.shoeColor.color);layer(Res.drawable.character_shoe_details)}
        cosmeticClothingLayers(look, ::layer)
        layer(when (look.hair) {
            HairStyle.Crop -> Res.drawable.character_hair_crop
            HairStyle.Swept -> Res.drawable.character_hair_swept
            HairStyle.Bob -> Res.drawable.character_hair_bob
            HairStyle.Long -> Res.drawable.character_hair_long
            HairStyle.Ponytail -> Res.drawable.character_hair_ponytail
            HairStyle.Fade -> Res.drawable.character_hair_comma
            HairStyle.Bun -> Res.drawable.character_hair_bun
            HairStyle.Buzz -> Res.drawable.character_hair_buzz
            HairStyle.Quiff -> Res.drawable.character_hair_quiff
            HairStyle.Mohawk -> Res.drawable.character_hair_mohawk
            HairStyle.SpaceBuns -> Res.drawable.character_hair_space_buns
            HairStyle.TwinBraids -> Res.drawable.character_hair_twin_braids
            HairStyle.WavyLob -> Res.drawable.character_hair_wavy_lob
            HairStyle.CurlyTop -> Res.drawable.character_hair_curly_top
            HairStyle.TopKnot -> Res.drawable.character_hair_top_knot
            HairStyle.HighPuff -> Res.drawable.character_hair_high_puff
            HairStyle.SideBraid -> Res.drawable.character_hair_side_braid
            HairStyle.Curtains -> Res.drawable.character_hair_curtains
        }, look.hairColor.color,hairCrop)
        when (look.accessory) {
            CharacterAccessory.None -> Unit
            CharacterAccessory.Glasses -> layer(Res.drawable.character_accessory_glasses)
            CharacterAccessory.Headband -> layer(Res.drawable.character_accessory_headband)
        }
        cosmeticFrontLayers(look, ::layer)
}
