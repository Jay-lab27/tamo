package com.example.tamo.character

import androidx.compose.ui.graphics.Color
import kotlin.random.Random

internal const val CharacterPixelWidth = 80
internal const val CharacterPixelHeight = 112

enum class CharacterType(val label: String) { Male("Male"), Female("Female") }

enum class CharacterAccessory(val label: String) { None("None"), Glasses("Glasses"), Headband("Sport headband") }

enum class CharacterTone(val label: String, val color: Color) {
    Sand("Sand", Color(0xFFFFD4B5)), Honey("Honey", Color(0xFFFFC3A1)),
    Clay("Clay", Color(0xFFE2A586)), Umber("Umber", Color(0xFFB78062)), Cocoa("Cocoa", Color(0xFF905A44)),
}
enum class HairStyle(val label: String) {
    Crop("Textured crop"), Swept("Side sweep"), Bob("Soft bob"), Long("Long layers"),
    Ponytail("Side ponytail"), Fade("Comma hair"), Bun("Sleek bun"),
    Buzz("Buzz cut"), Quiff("High quiff"), Mohawk("Mohawk"),
    SpaceBuns("Space buns"), TwinBraids("Twin braids"), WavyLob("Wavy lob"),
    CurlyTop("Curly top"), TopKnot("Top knot"), HighPuff("High puff"), SideBraid("Side braid"),
    Curtains("Curtains");

    companion object {
        fun availableFor(type: CharacterType): List<HairStyle> = when (type) {
            CharacterType.Male -> listOf(Crop, Swept, Fade, Buzz, Quiff, Mohawk, CurlyTop, TopKnot, Curtains)
            CharacterType.Female -> listOf(Bob, Long, Ponytail, Bun, SpaceBuns, TwinBraids, WavyLob, HighPuff, SideBraid)
        }
    }
}

enum class EyeColor(val label: String, val color: Color) {
    Dark("Dark", Color(0xFF201217)), Brown("Brown", Color(0xFF865136)),
    Blue("Blue", Color(0xFF527896)), Hazel("Hazel", Color(0xFF9D7E3D)),
}
enum class HairColor(val label: String, val color: Color) {
    Ink("Ink", Color(0xFF625867)), Brown("Brown", Color(0xFF805444)),
    Auburn("Auburn", Color(0xFFAD5345)), Blonde("Blonde", Color(0xFFC9AE7D)), Silver("Silver", Color(0xFFB8BAC5)),
}
enum class TopStyle(val label: String) {
    Tee("Training tee"), Sweatshirt("Track top"), Hoodie("Hoodie"), Tank("Training tank"), ZipVest("Zip vest");

    fun labelFor(type: CharacterType): String = when (this) {
        Tee -> if (type == CharacterType.Male) "Crew tee" else "Fitted tee"
        Sweatshirt -> if (type == CharacterType.Male) "Track jacket" else "Zip jacket"
        Hoodie -> if (type == CharacterType.Male) "Pullover hoodie" else "Fitted hoodie"
        Tank -> if (type == CharacterType.Male) "Training tank" else "Racer tank"
        ZipVest -> "Zip vest"
    }
}
enum class BottomStyle(val label: String) {
    Shorts("Training shorts"), Joggers("Joggers"), TrackPants("Track pants");

    fun labelFor(type: CharacterType): String = when (this) {
        Shorts -> if (type == CharacterType.Male) "Training shorts" else "Running shorts"
        Joggers -> if (type == CharacterType.Male) "Joggers" else "Leggings"
        TrackPants -> "Track pants"
    }
}

enum class StarterOutfit(val label: String) { Default("Default"), Train("Train"), WarmUp("Warm-up"), Sprint("Sprint set") }
enum class CostumeStyle { None,Santa,Elf,SnowParka,Gingerbread,Vampire,Witch,Skeleton,Pumpkin,Wizard,Knight,Ninja,Samurai,Astronaut,SpacePilot,Pirate,Detective,Medic,Firefighter,CyberRunner,Champion,AshenWarden,BriarExile,CathedralSentinel,DuskRonin,Frostgrave,Dawnrelic,VisayanPintado,HighlandKalasag,TagalogMaginoo,LanaoLangkit,TboliDreamweaver,LakanBukangLiwayway }
enum class ShopTop { None,SignalTee,SlateTrack,StoneHood,LevelTen,Varsity,Jersey,Tech,Denim,Puffer,Flannel,Dragon,Knit }
enum class ShopBottom { None,Burgundy,Cargo,Racing,Armored,Winter,Galaxy }
enum class ShopShoes { None,Chalk,HighTops,Runner,Boots,Flame,Crystal,Sandals }
enum class Headwear { None,SignalBand,Beanie,Cap,Bucket,Santa,Elf,Witch,Pumpkin,Wizard,Crown,CatEars,Antlers,Space,Pirate,Laurel,RustedHelm,PilgrimHood,HollowCirclet,PutongCrimson,PisSiyabit,SinagCrown }
enum class FaceWear { None,Studio,RoundFrames,Shades,StarShades,Visor,Masquerade,Monocle }
enum class BackWear { None,Cape,BatWings,AngelWings,Jetpack,Katana,Backpack,CinderMantle,MossCloak,IvoryCape,Alampay,Kalasag,Kampilan }
enum class CharacterAura { None,Ember,Frost,Volt,Starlight,Champion,Ashfall,Wisp,Fireflies,Sinag }
enum class OutfitColor(val label: String, val color: Color) {
    Chalk("Chalk", Color(0xFFE3DED7)), Graphite("Graphite", Color(0xFF535463)),
    Red("Signal red", Color(0xFFCE4C4E)), Slate("Slate", Color(0xFF657E9C)),
    Oat("Stone", Color(0xFFB2A28D)), Rose("Burgundy", Color(0xFF9D6177)),
}

/** Store choices rather than generating a bitmap for every outfit combination. */
data class CharacterAppearance(
    val type: CharacterType = CharacterType.Male,
    val skin: CharacterTone = CharacterTone.Honey,
    val hair: HairStyle = HairStyle.Crop,
    val hairColor: HairColor = HairColor.Ink,
    val top: TopStyle = TopStyle.Tee,
    val topColor: OutfitColor = OutfitColor.Chalk,
    val bottom: BottomStyle = BottomStyle.Joggers,
    val bottomColor: OutfitColor = OutfitColor.Graphite,
    val shoeColor: OutfitColor = OutfitColor.Graphite,
    val eyes: EyeColor = EyeColor.Dark,
    val accessory: CharacterAccessory = CharacterAccessory.None,
    val costume: CostumeStyle = CostumeStyle.None,
    val shopTop: ShopTop = ShopTop.None,
    val shopBottom: ShopBottom = ShopBottom.None,
    val shopShoes: ShopShoes = ShopShoes.None,
    val headwear: Headwear = Headwear.None,
    val faceWear: FaceWear = FaceWear.None,
    val backWear: BackWear = BackWear.None,
    val aura: CharacterAura = CharacterAura.None,
    val helmetVisible:Boolean=true,
) {
    fun randomized(random: Random = Random.Default): CharacterAppearance = copy(
        skin = CharacterTone.entries.random(random), hair = HairStyle.availableFor(type).random(random),
        hairColor = HairColor.entries.random(random), top = TopStyle.entries.random(random),
        topColor = OutfitColor.entries.random(random), bottom = BottomStyle.entries.random(random),
        bottomColor = OutfitColor.entries.random(random), shoeColor = OutfitColor.entries.random(random),
        eyes = EyeColor.entries.random(random),
        accessory = CharacterAccessory.entries.random(random),
    )

    fun withType(newType: CharacterType): CharacterAppearance = copy(
        type = newType,
        hair = if (hair in HairStyle.availableFor(newType)) hair else starter(newType).hair,
    )

    /** All starter presets are available immediately, with no currency or unlock state. */
    fun withOutfit(outfit: StarterOutfit): CharacterAppearance {
        val base = copy(bottomColor = OutfitColor.Graphite, shoeColor = OutfitColor.Graphite,
            costume=CostumeStyle.None,shopTop=ShopTop.None,shopBottom=ShopBottom.None,shopShoes=ShopShoes.None)
        return when (outfit) {
            StarterOutfit.Default -> base.copy(top = TopStyle.Tee, topColor = OutfitColor.Chalk, bottom = BottomStyle.Joggers)
            StarterOutfit.Train -> base.copy(top = TopStyle.Tank,
                topColor = if (type == CharacterType.Female) OutfitColor.Red else OutfitColor.Slate,
                bottom = BottomStyle.Shorts)
            StarterOutfit.WarmUp -> base.copy(
                top = if (type == CharacterType.Female) TopStyle.Sweatshirt else TopStyle.Hoodie,
                topColor = if (type == CharacterType.Female) OutfitColor.Slate else OutfitColor.Oat,
                bottom = BottomStyle.Joggers)
            StarterOutfit.Sprint -> base.copy(top = TopStyle.ZipVest, topColor = OutfitColor.Red,
                bottom = BottomStyle.TrackPants, shoeColor = OutfitColor.Chalk)
        }
    }

    fun isWearing(outfit: StarterOutfit): Boolean = this == withOutfit(outfit)

    fun keys(): List<String> = listOf(type.name, skin.name, hair.name, hairColor.name, top.name,
        topColor.name, bottom.name, bottomColor.name, shoeColor.name, eyes.name, accessory.name,
        costume.name,shopTop.name,shopBottom.name,shopShoes.name,headwear.name,faceWear.name,backWear.name,aura.name,helmetVisible.toString())

    companion object {
        fun starter(type: CharacterType) = CharacterAppearance(
            type = type, hair = if (type == CharacterType.Female) HairStyle.Ponytail else HairStyle.Crop,
        )

        fun fromKeys(keys: List<String>): CharacterAppearance = runCatching {
            CharacterAppearance(
                type = CharacterType.valueOf(keys[0]), skin = CharacterTone.valueOf(keys[1]),
                hair = HairStyle.valueOf(keys[2]), hairColor = HairColor.valueOf(keys[3]),
                top = TopStyle.valueOf(keys[4]), topColor = OutfitColor.valueOf(keys[5]),
                bottom = BottomStyle.valueOf(keys[6]), bottomColor = OutfitColor.valueOf(keys[7]),
                shoeColor = OutfitColor.valueOf(keys[8]), eyes = EyeColor.valueOf(keys[9]),
                accessory = keys.getOrNull(10)?.let(CharacterAccessory::valueOf) ?: CharacterAccessory.None,
                costume=keys.getOrNull(11)?.let(CostumeStyle::valueOf)?:CostumeStyle.None,
                shopTop=keys.getOrNull(12)?.let(ShopTop::valueOf)?:ShopTop.None,
                shopBottom=keys.getOrNull(13)?.let(ShopBottom::valueOf)?:ShopBottom.None,
                shopShoes=keys.getOrNull(14)?.let(ShopShoes::valueOf)?:ShopShoes.None,
                headwear=keys.getOrNull(15)?.let(Headwear::valueOf)?:Headwear.None,
                faceWear=keys.getOrNull(16)?.let(FaceWear::valueOf)?:FaceWear.None,
                backWear=keys.getOrNull(17)?.let(BackWear::valueOf)?:BackWear.None,
                aura=keys.getOrNull(18)?.let(CharacterAura::valueOf)?:CharacterAura.None,
                helmetVisible=keys.getOrNull(19)?.toBooleanStrictOrNull()?:true,
            ).let { it.withType(it.type) }
        }.getOrDefault(CharacterAppearance())
    }
}

fun CostumeStyle.isArmor()=this in setOf(CostumeStyle.AshenWarden,CostumeStyle.BriarExile,CostumeStyle.CathedralSentinel,CostumeStyle.DuskRonin,CostumeStyle.Frostgrave,CostumeStyle.Dawnrelic)

fun CostumeStyle.isMaharlika()=this in setOf(CostumeStyle.VisayanPintado,CostumeStyle.HighlandKalasag,CostumeStyle.TagalogMaginoo,CostumeStyle.LanaoLangkit,CostumeStyle.TboliDreamweaver,CostumeStyle.LakanBukangLiwayway)

fun CostumeStyle.hasToggleableHeadgear()=isArmor()||isMaharlika()
