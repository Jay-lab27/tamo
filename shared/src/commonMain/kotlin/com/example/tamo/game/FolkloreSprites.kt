package com.example.tamo.game

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.lerp
import kotlin.math.max

/**
 * Shared 16x16 handcrafted Philippine-mythology pixel art & palette for weapons,
 * passives, active skills, and loot pickups. Used identically by UI cards
 * ([FolkloreWeaponGraphic], [FolklorePassiveGraphic], [FolkloreSkillGraphic], [FolkloreMiscGraphic])
 * and in-game sprite baking ([FolkloreAtlas]) so every surface shares one cohesive 16-bit style.
 */
internal object WeaponPixelArt {
    val PALETTE: Map<Char, Color> = mapOf(
        'o' to Color(0xFF0E1018),
        'w' to Color(0xFFFFFFFF),
        'i' to Color(0xFFD6F6FF),
        'b' to Color(0xFF66CFFF),
        'B' to Color(0xFF1C78C0),
        'S' to Color(0xFFEAF2FA),
        's' to Color(0xFF9CB0C4),
        'D' to Color(0xFF516274),
        'y' to Color(0xFFFFF3A8),
        'g' to Color(0xFFFFCF4A),
        'd' to Color(0xFFB87814),
        'r' to Color(0xFFE03038),
        'm' to Color(0xFF8A1820),
        'u' to Color(0xFF704224),
        'U' to Color(0xFF422514),
        'c' to Color(0xFF5CF7DF),
        'C' to Color(0xFF158A7D),
        'f' to Color(0xFFFF7828),
        'F' to Color(0xFFFFBE3B),
        'l' to Color(0xFF46C95E),
        'L' to Color(0xFF9AFF80),
        'G' to Color(0xFF1D6632),
        'v' to Color(0xFFEFE6F8),
        'p' to Color(0xFFB58BE0),
        'P' to Color(0xFF6E3CA6)
    )

    val EVOLVED_PALETTE: Map<Char, Color> = PALETTE + mapOf(
        'B' to Color(0xFFFFCF4A),
        'D' to Color(0xFF8A6518),
        's' to Color(0xFFE6C875),
        'C' to Color(0xFF4AF2D8),
        'P' to Color(0xFF46C95E),
        'f' to Color(0xFFFF4528),
        'r' to Color(0xFFFFCF4A)
    )

    fun uiPattern(weapon: WeaponId): List<String> = when (weapon) {
        WeaponId.Asin -> listOf(
            ".......oo.......",
            "......owbo......",
            "..oo.owiibo.....",
            ".owboowwwibo.oo.",
            ".oiibowwwibbowbo",
            ".oibbwwwwibboibo",
            "..oibwwwiibbobbo",
            "..ooiwwiiibbbbo.",
            "...oiiiiibbbbbo.",
            ".oooooooooooooo.",
            ".oSSSSsssssDDDo.",
            ".oDDssssssssDDo.",
            "..oUUUUUUUUUUo..",
            "...oooooooooo...",
            "................",
            "................"
        )
        WeaponId.Anting -> listOf(
            "......oooo......",
            ".....or..ro.....",
            ".....or..ro.....",
            "......oooo......",
            ".....ogyygo.....",
            "....oggyyggo....",
            "...oggdyydggo...",
            "..oggdyrrydggo..",
            "..ogdoryyrodgo..",
            ".oggdyorroyggdo.",
            ".ogddyyddyyggdo.",
            "oogggggddddddgoo",
            "oooddddddddddooo",
            ".oooooooooooooo.",
            "................",
            "................"
        )
        WeaponId.Bolo -> listOf(
            "...........oooo.",
            "..........oSSswo",
            ".........oSSSSwo",
            "........oSSsSSwo",
            ".......oSSsSSwso",
            "......oSSsSSwso.",
            ".....oSSsSSwso..",
            "....oSSsSSwso...",
            "...oSSsSSwso....",
            "..oggsSSwso.....",
            ".ouuggswso......",
            "ouuuggsoo.......",
            "ouUuuo..........",
            "ouUoo...........",
            ".ooo............",
            "................"
        )
        WeaponId.Bawang -> listOf(
            "......oooo......",
            ".....olLllo.....",
            "......oGGo......",
            "....oovvvvoo....",
            "...ovvvwwvvpo...",
            "..ovvvwwwwvvpo..",
            ".ovvvwvwwvwvvpo.",
            ".ovpwwvwwvwwpPo.",
            ".ovpvwvwwvwvpPo.",
            "..ovpvvvvvvpPo..",
            "..ovppvvvvppPo..",
            "...opppppppPo...",
            "....ooPPPPoo....",
            "......oooo......",
            "................",
            "................"
        )
        WeaponId.Kidlat -> listOf(
            "........ooooo...",
            ".......oBwwwbo..",
            "......oBwwyggo..",
            ".....oBwwyggo...",
            "....oBwwyggo....",
            "...oBwwyggoooo..",
            "..oBwwwwyyyyggo.",
            "..oooBwwyggggo..",
            ".....oBwygggo...",
            "....oBwyggo.....",
            "...oBwyggo......",
            "..oBwyggo.......",
            "..oByggo........",
            "...obgo.........",
            "....oo..........",
            "................"
        )
        WeaponId.Balisong -> listOf(
            ".......oo.......",
            "......oSwo......",
            ".....oSSwwo.....",
            ".....oSSwwo.....",
            "....oSSswwo.....",
            "....oSSswwo.....",
            "....oSSssso.....",
            "....ogggggo.....",
            "..ooDDgugDDoo...",
            ".oDDDo.o.oDDDo..",
            ".oDgDo...oDgDo..",
            "oDDDo.....oDDDo.",
            "oDgDo.....oDgDo.",
            ".ooo.......ooo..",
            "................",
            "................"
        )
        WeaponId.Tubig -> listOf(
            ".....oooooo.....",
            ".....ougguo.....",
            "......oooo......",
            "....ooSSSSoo....",
            "....oSwSSwSo....",
            "...oSSwwwwSSo...",
            "..oSSccccccSSo..",
            ".oSSccwwwccCSSo.",
            ".oSSccwwccCCSSo.",
            ".oSSccccccCCSSo.",
            "..oSScCCCCCCSSo.",
            "...ooCCCCCCSoo..",
            "....oooooooo....",
            "................",
            "................",
            "................"
        )
        WeaponId.AnitoSpirit -> listOf(
            ".....oooooo.....",
            "...ooccccccoo...",
            "..occcwwwwccco..",
            "..ocggyyyyggco..",
            ".occwwccwwccCCo.",
            ".occwoocwoocCCo.",
            ".occcoooccoCCCo.",
            ".occcccccccCCCo.",
            "..occcCCCCCCCoo.",
            "..occooCCCooCCo.",
            "...oco.oCo..oCo.",
            "...oo..ooo...oo.",
            "................",
            "................",
            "................",
            "................"
        )
        WeaponId.AncestralFlame -> listOf(
            ".......oo.......",
            "......oyyo......",
            ".....oFyyFo.....",
            "....ofFyyFfo....",
            "...orfFyyFfro...",
            "..oorffyyffroo..",
            "..offffyyffffo..",
            "..orrffffffrro..",
            "..oorrrrrrrroo..",
            ".oodggggggggdoo.",
            ".oUUUUrrrrUUUUo.",
            "..oUUUUUUUUUUo..",
            "...oooooooooo...",
            "................",
            "................",
            "................"
        )
        WeaponId.Sumpit -> listOf(
            "............ooo.",
            "...........oLwo.",
            "..........olLo..",
            ".........oo.....",
            ".......oollo....",
            "......oGLLlo....",
            ".....oudGlo.....",
            "....oGLLlo......",
            "...oGLLlo.......",
            "..oudGlo........",
            ".oGLLlo.........",
            "oGLLlo..........",
            "oudGo...........",
            ".ooo............",
            "................",
            "................"
        )
        WeaponId.Sibat -> listOf(
            "..........ooooo.",
            ".........oSSwwo.",
            "........oSSwSSo.",
            ".......oSSwSSso.",
            "......ogSSSSsso.",
            ".....orggsssso..",
            "....orrrggooo...",
            "...ouuorgo......",
            "..ouUo.oro......",
            ".ouUo..oro......",
            "ouUo....o.......",
            "ouo.............",
            "oo..............",
            "................",
            "................",
            "................"
        )
        WeaponId.Kampilan -> listOf(
            ".......oooo.....",
            "......oggggo....",
            ".....ogyyyygo...",
            "....ogyyyyyygo..",
            "...ogyyyyyyyygo.",
            "..ogyyyyyyyyygo.",
            ".ogyyyyyyyyygo..",
            "ogyyyyyyyyygo...",
            "oggggggggggo....",
            "...ouuuuuo......",
            "....ouUuo.......",
            ".....ouuo.......",
            "......ouo.......",
            ".......oo.......",
            "................",
            "................"
        )
        WeaponId.Pana -> listOf(
            "......oooo......",
            ".....ogyygo.....",
            "....og...ygo....",
            "...og.....ygo...",
            "..og.......ygo..",
            ".og.........ygo.",
            "og...........ygo",
            "og.....ou....ygo",
            ".og...ouUo...ygo.",
            "..og..ouUo..ygo..",
            "...og.ouUo.ygo...",
            "....ogouUoygo....",
            ".....oggggo......",
            "......oooo.......",
            "................",
            "................"
        )
        WeaponId.Latigo -> listOf(
            "...........oooo.",
            "..........ouuUo.",
            ".........ouUuo..",
            "........ouUuo...",
            ".......ouUuo....",
            "......ouUuo.....",
            ".....ouUuo......",
            "....ouUuo.......",
            "...ouUuo........",
            "..ouUuo.........",
            ".ouUuo..........",
            "ouUuo...........",
            "ouuo............",
            ".oo.............",
            "................",
            "................"
        )
        WeaponId.Kalasag -> listOf(
            "......oooo......",
            "....oobBBboo....",
            "...obBBBBBBbo...",
            "..obBBwwwwBBbo..",
            ".obBBwwggwwBBbo.",
            ".obBBwwggwwBBbo.",
            "..obBBwwwwBBbo..",
            "...obBBBBBBbo...",
            "....obBBBBbo....",
            ".....obBBbo.....",
            "......obbo......",
            ".......oo.......",
            "................",
            "................",
            "................",
            "................"
        )
    }

    fun flightPattern(weapon: WeaponId): List<String> = when (weapon) {
        WeaponId.Asin -> listOf(
            "......oo......",
            ".....owbo.....",
            "....owwibo....",
            "...owwwibbo...",
            "..owwwiibbBo..",
            ".owwwiiibbBBo.",
            "owwwiiibbbBBBo",
            "owwiiibbbBBBBo",
            ".oiiibbbBBBBo.",
            "..oiibbBBBBo..",
            "...obbBBBBo...",
            "....obBBBo....",
            ".....oBBo.....",
            "......oo......"
        )
        WeaponId.Sumpit -> listOf(
            "........oooo",
            ".......oLwwo",
            "......oLlLlo",
            ".....ooGGlo.",
            "....oSSsoo..",
            "...oSSso....",
            "..ouSSo.....",
            ".orruo......",
            "oorro.......",
            "oroo........",
            "ooo.........",
            "............"
        )
        WeaponId.Pana -> listOf(
            "............oo",
            "...........oSw",
            "..........oSSs",
            ".........oSSs.",
            "........oSSs..",
            ".......oSSs...",
            "......oSSs....",
            ".....oSSs.....",
            "....oSSs......",
            "...oSSs.......",
            "..oSSs........",
            ".oSSs.........",
            "oSSs..........",
            "oooo.........."
        )
        else -> uiPattern(weapon)
    }

    fun passivePattern(passive: PassiveId): List<String> = when (passive) {
        PassiveId.Lakas -> listOf(
            "................",
            "....oooooooo....",
            "...orrrrrrrro...",
            "..orwrrwrrwrro..",
            "..orrrrrrrrrro..",
            "..oorrgggggrmo..",
            "..orrrgggggrmo..",
            "..orrrrrrrrrro..",
            "...orrmmmmrmo...",
            "...oommmmmmoo...",
            "....oggddggo....",
            "....orrmmrro....",
            "....orrmmrro....",
            "....oooooooo....",
            "................",
            "................"
        )
        PassiveId.Bilis -> listOf(
            "..........oooo..",
            "........ooiwwbo.",
            "......ooiiwbbBo.",
            "....ooiiwbbBBo..",
            "..ooiiwbbBBo....",
            ".owiiwbbBoooo...",
            ".owwwbbBiiwbo...",
            "..oowwbBBbBBo...",
            "...oiwbbBooo....",
            "...oibBBbbbo....",
            "....ogggggo.....",
            ".....ogddo......",
            "......ooo.......",
            "................",
            "................",
            "................"
        )
        PassiveId.Buhay -> listOf(
            "................",
            "..oooo....oooo..",
            ".orwwro..orrrro.",
            "orwwrrroorrrrrro",
            "orwrrrrrrrrrrmmo",
            "orrrrrrrrrrrmmmo",
            "orrrrrrrrrrmmmmo",
            ".orrrrrrrrmmmmo.",
            "..orrrrrrmmmmo..",
            "...orrrrmmmmo...",
            "....orrmmmmo....",
            ".....ormmmo.....",
            "......orro......",
            ".......oo.......",
            "................",
            "................"
        )
        PassiveId.Kamay -> listOf(
            "..oooooooooooo..",
            "..ogggggggggdo..",
            "...oooooooooo...",
            "...oSSiiiibSo...",
            "....oSiiiibSo...",
            ".....oSyybSo....",
            "......oSyo......",
            "......oyyo......",
            ".....oSyySo.....",
            "....oSyyyySo....",
            "...oSgyyyggSo...",
            "...oooooooooo...",
            "..ogggggggggdo..",
            "..oooooooooooo..",
            "................",
            "................"
        )
        PassiveId.Mata -> listOf(
            "................",
            "......oooo......",
            "...oooggggoo....",
            "..oSSwwccwwSSo..",
            ".oSSwwccccwwSSo.",
            "oSSwccCooCccwSSo",
            "oSwccCooooCccwSo",
            "oSSwccCooCccwSSo",
            ".oSSwwccccwwSSo.",
            "..oSSwwccwwSSo..",
            "...oooggggooo...",
            "......oooo......",
            ".......oo.......",
            "................",
            "................",
            "................"
        )
        PassiveId.Kambal -> listOf(
            "...oo......oo...",
            "..oyyo....oyyo..",
            ".oyggo....oyggo.",
            ".oggdo....oggdo.",
            "oyggdo....oyggdo",
            "oggddo....oggddo",
            "oggddo....oggddo",
            ".oggdo....oggdo.",
            ".ogddo....ogddo.",
            "..oddo....oddo..",
            "...oo......oo...",
            "..ocoo....ocoo..",
            "...oo......oo...",
            "................",
            "................",
            "................"
        )
        PassiveId.Batobalani -> listOf(
            "..oooo....oooo..",
            ".oSSwSo..oSSwSo.",
            ".oSDDDo..oSDDDo.",
            ".orrrro..orrrro.",
            ".orrrmo..orrrmo.",
            ".orrrmo..orrrmo.",
            ".orrrmo..orrrmo.",
            "..orrmmoormmmo..",
            "..oorrrmmmrroo..",
            "...oorrmmmrro...",
            "....oooooooo....",
            "................",
            "................",
            "................",
            "................",
            "................"
        )
        PassiveId.Kalasag -> listOf(
            "..oooooooooooo..",
            ".oSSggggggggSSo.",
            ".oSwwSSggSSwwSo.",
            ".oSSSSSggSSSSSo.",
            ".oSSggggggggSSo.",
            ".oSDDssggssDDSo.",
            "..oSDssddssDSo..",
            "..oSDDsddsDDSo..",
            "...oSDDssDDSo...",
            "....oSDDDSSo....",
            ".....oSDDSo.....",
            "......oSSo......",
            ".......oo.......",
            "................",
            "................",
            "................"
        )
        PassiveId.Sigla -> listOf(
            ".......oo.......",
            "......oyyo......",
            "..oo..oFFo..oo..",
            ".oyyo.oFFo.oyyo.",
            "..oFfoFFFFofFo..",
            "...oFFyyyyFFo...",
            "oo.oFFywwyFFo.oo",
            "oyFFyywwwwyyFFyo",
            "oo.oFFywwyFFo.oo",
            "...oFFyyyyFFo...",
            "..oFfoFFFFofFo..",
            ".oyyo.oFFo.oyyo.",
            "..oo..oFFo..oo..",
            "......oyyo......",
            ".......oo.......",
            "................"
        )
        PassiveId.Aral -> listOf(
            "..oooooooooooo..",
            ".oBBBBBBBBBBgdo.",
            ".oBbbiiibbBBgdo.",
            ".oBbiwwccibBgdo.",
            ".oBbbbbbbbbBgdo.",
            ".oBbiSSSSibBgdo.",
            ".oBbbbbbbbbBgdo.",
            ".oBbiSSSSibBgdo.",
            ".oBbbbbbbbbBgdo.",
            ".oBBBBBBBBBBgdo.",
            ".ogggggggggggdo.",
            ".oSSSSSSSSSSSSo.",
            "..oooooooooooo..",
            "................",
            "................",
            "................"
        )
    }

    fun skillPattern(skill: ActiveSkillId): List<String> = when (skill) {
        ActiveSkillId.AgimatShield -> listOf(
            ".......oo.......",
            ".....oobboo.....",
            "...oobiiiiboo...",
            "..obiiiggiiibo..",
            ".obiiggyyggiiBo.",
            ".obbigywwygibBo.",
            ".obbiggyyggibBo.",
            ".oBbbiggggibbBo.",
            "..oBbbiiiiibBo..",
            "...oBbbbbbbBo...",
            "....oBBBBBBBo...",
            ".....oBBBBBo....",
            "......oBBBo.....",
            ".......ooo......",
            "................",
            "................"
        )
        ActiveSkillId.BakunawaWrath -> listOf(
            "....oooooooo....",
            "..ooggggggggoo..",
            ".oggyyyyyyyggro.",
            "oggorrrrrrrooogo",
            "ogorrrrrrrrrrro.",
            "ogorrrrrmmmmro..",
            "ogorrrmmmmo.....",
            "ogorrrrrmmo.....",
            "ogorrrrrrrrrrro.",
            "oggorrrrrrrroogo",
            ".oggyyrrrrrggro.",
            "..ooggggggggoo..",
            "...oorro..orro..",
            "....ooo....ooo..",
            "................",
            "................"
        )
        ActiveSkillId.DiwataBlessing -> listOf(
            ".......oo.......",
            "......oLLo......",
            ".....oLwwLo.....",
            ".oo..oLccLo..oo.",
            "oLLooLccccLooLLo",
            "olLLoLcyycLoLLlo",
            ".olLLLcwwcLLllo.",
            ".oGlllcccccllGo.",
            "..oGlllllllllGo.",
            "...oGGGGGGGGGo..",
            "....ooccccooo...",
            ".....oggggo.....",
            "......oooo......",
            "................",
            "................",
            "................"
        )
        ActiveSkillId.AnitoSurge -> listOf(
            "......oooo......",
            "....ooccccoo....",
            "..oocwwccwwcoo..",
            ".oocwCCccCCwcoo.",
            ".occCCCCCCCCcco.",
            "occcwgyyyygwccCo",
            "occwgywwwwygwcCo",
            "occcwgyyyygwccCo",
            ".occCCCCCCCCcco.",
            ".oocCCccccCCcoo.",
            "..oocccccccCCo..",
            "....oocCCccoo...",
            "......oooo......",
            "................",
            "................",
            "................"
        )
        ActiveSkillId.ApolakiDash -> listOf(
            "..........ooooo.",
            ".........oFwwwo.",
            "........oFFwwyo.",
            ".......oFFFyyyo.",
            "......offFFyggo.",
            "....oorffFFggo..",
            "..oorrffFFggo...",
            ".oorrfFFygoo....",
            ".orffFFggo......",
            "..orrfggo.......",
            "...orrgo........",
            "....ooo.........",
            "................",
            "................",
            "................",
            "................"
        )
    }

    fun miscPattern(kind: Int): List<String> = when (kind) {
        4 -> listOf( // Suman leaf-wrapped rice cake
            "................",
            "....oooooooo....",
            "..oolLLLLLLloo..",
            ".olLLkkkkkklllo.",
            "olLkyygkkgyykLlo",
            "olLkyygkkgyykLlo",
            "ollLLLLkkLLLLllo",
            ".olGGGGGGGGGGlo.",
            "..oolllllllloo..",
            "....oooooooo....",
            "................",
            "................",
            "................",
            "................",
            "................",
            "................"
        )
        5 -> listOf( // Gold Barya coin stack
            ".....oooooo.....",
            "...ooyyyyyyoo...",
            "..oyyggggggddo..",
            "..oygyywwyygdo..",
            "..oggddddddgdo..",
            ".ooyggggggggddo.",
            ".oyyggggggggddo.",
            ".oyggyywwyyggdo.",
            ".oggddddddddgdo.",
            "..ogggggggggdo..",
            "...oodddddddo...",
            ".....oooooo.....",
            "................",
            "................",
            "................",
            "................"
        )
        else -> listOf( // Radiant evolution star
            ".......oo.......",
            "......oyyo......",
            "......oyyo......",
            ".....ogyygo.....",
            "....oggyyggo....",
            ".oooggwwwwggooo.",
            "oyyyyywwwwyyyyyo",
            "oyyyyywwwwyyyyyo",
            ".oooggwwwwggooo.",
            "....oggyyggo....",
            ".....ogyygo.....",
            "......oyyo......",
            "......oyyo......",
            ".......oo.......",
            "................",
            "................"
        )
    }
}

internal class SpritePair(
    val a: ImageBitmap,
    val b: ImageBitmap,
    val flashA: ImageBitmap,
    val flashB: ImageBitmap,
    val w: Int,
    val h: Int
)

internal class SpriteBlueprint(
    val frameA: List<String>,
    val frameB: List<String>,
    val palette: Map<Char, Color>,
    val eyeChars: Set<Char> = setOf('e'),
    val coreChars: Set<Char> = setOf('s', 'b', 'l', 'w', 'g', 'p', 'd')
)

internal class FolkloreAtlas {
    val realmGroundTiles: Map<RealmTheme, List<ImageBitmap>>
    val groundTiles: List<ImageBitmap> get() = realmGroundTiles.getValue(RealmTheme.EnchantedForest)

    val bamboo: ImageBitmap
    val bambooB: ImageBitmap
    val balete: ImageBitmap
    val stone: ImageBitmap
    val torchA: ImageBitmap
    val torchB: ImageBitmap
    val bahayKubo: ImageBitmap
    val anitoIdol: ImageBitmap
    val mangroveRoot: ImageBitmap
    val volcanicVent: ImageBitmap
    val riceTerraceRidge: ImageBitmap

    val salt: ImageBitmap
    val anting: ImageBitmap
    val bolo: ImageBitmap
    val bawang: ImageBitmap
    val kidlat: ImageBitmap
    val balisong: ImageBitmap
    val tubig: ImageBitmap
    val anitoSpirit: ImageBitmap
    val ancestralFlame: ImageBitmap
    val sumpit: ImageBitmap
    val sibat: ImageBitmap
    val kampilan: ImageBitmap
    val pana: ImageBitmap
    val panaArrow: ImageBitmap
    val latigo: ImageBitmap
    val kalasag: ImageBitmap
    val spiritBolt: ImageBitmap
    val bossOrb: ImageBitmap

    val diwaCyan: ImageBitmap
    val diwaGold: ImageBitmap
    val coin: ImageBitmap
    val fragmentIcon: ImageBitmap
    val suman: ImageBitmap
    val banga: ImageBitmap
    val chest: ImageBitmap
    val chestUncommon: ImageBitmap
    val chestRare: ImageBitmap
    val chestEpic: ImageBitmap
    val chestLegendary: ImageBitmap
    val chestOpen: ImageBitmap
    val magnet: ImageBitmap
    val rosary: ImageBitmap
    val clock: ImageBitmap

    val lakasIcon: ImageBitmap
    val bilisIcon: ImageBitmap
    val buhayIcon: ImageBitmap
    val kamayIcon: ImageBitmap
    val mataIcon: ImageBitmap
    val kambalIcon: ImageBitmap
    val kalasagIcon: ImageBitmap
    val siglaIcon: ImageBitmap
    val aralIcon: ImageBitmap
    val activeSkillIcon: ImageBitmap

    val enemyBlueprints: Map<EnemyType, SpriteBlueprint>
    val enemies: Map<EnemyType, SpritePair>
    private val variantCache = HashMap<String, SpritePair>()

    val bakunawaBody: ImageBitmap
    val bakunawaTail: ImageBitmap
    val eliteCrown: ImageBitmap

    val mistA: ImageBitmap
    val mistB: ImageBitmap
    val shadowSmall: ImageBitmap
    val shadowMed: ImageBitmap
    val shadowLarge: ImageBitmap
    val frostFlake: ImageBitmap

    val pauseIcon: ImageBitmap
    val soundOnIcon: ImageBitmap
    val soundOffIcon: ImageBitmap
    val heartIcon: ImageBitmap
    val xpIcon: ImageBitmap
    val starIcon: ImageBitmap
    val skullIcon: ImageBitmap
    val lockIcon: ImageBitmap

    init {
        realmGroundTiles = RealmTheme.entries.associateWith { realm -> buildGroundTilesForRealm(realm) }

        // Hue-shifted 16-bit environment palette (cool deep shadows -> emerald mids -> warm highlights)
        val envPal = mapOf(
            'o' to Color(0xFF0B1214),
            'k' to Color(0xFF153629),
            'g' to Color(0xFF235939),
            'l' to Color(0xFF3A8249),
            'h' to Color(0xFF63AD5C),
            's' to Color(0xFF252E38),
            'r' to Color(0xFF404E5C),
            't' to Color(0xFF677885),
            'w' to Color(0xFF452820),
            'u' to Color(0xFF6E432C),
            'n' to Color(0xFFA17843),
            'N' to Color(0xFFD4AC66),
            'f' to Color(0xFFFF6A1A),
            'y' to Color(0xFFFFC947),
            'p' to Color(0xFFFFF4B8),
            'a' to Color(0xFF1C454A),
            'v' to Color(0xFF408C86)
        )

        // 26x36 multi-stalk bamboo grove with clustered foliage & nodes
        bamboo = bake(listOf(
            ".......ooo...oo...........",
            "......olhho.olho..........",
            ".....olggglolgglo.........",
            "....oklggloolggl.ooo......",
            ".....oogl..oogl.olhho.....",
            "...oo.ogl..ogl..olgglo....",
            "..olhoolhoolgl..okggl.....",
            "..olgglggl.okl...ogl......",
            "...ooklogl.ogl..olho......",
            "......ogl..ogl..oggl......",
            ".....olho..ogl..okl.......",
            ".....oggl.olho..ogl.......",
            "......okl.oggl..ogl.......",
            "......ogl..okl..ogl.......",
            "......ogl..ogl.olho.......",
            "......okl..ogl.oggl.......",
            "......ogl..okl..okl.......",
            "......ogl..ogl..ogl.......",
            "......okl..ogl..ogl.......",
            "......ogl..okl..okl.......",
            "......ogl..ogl..ogl.......",
            "......okl..ogl..ogl.......",
            "......ogl..okl..okl.......",
            "......ogl..ogl..ogl.......",
            "......okl..ogl..ogl.......",
            "......ogl..okl..okl.......",
            "......ogl..ogl..ogl.......",
            "......okl..ogl..ogl.......",
            "......ogl..okl..okl.......",
            "......ogl..ogl..ogl.......",
            ".....ookloookloooklo......"
        ), envPal)

        bambooB = bake(listOf(
            "........ooo...oo..........",
            ".......olhho.olho.........",
            "......olggglolgglo........",
            ".....oklggloolggl.ooo.....",
            "......oogl..oogl.olhho....",
            "....oo.ogl..ogl..olgglo...",
            "...olhoolhoolgl..okggl....",
            "...olgglggl.okl...ogl.....",
            "....ooklogl.ogl..olho.....",
            ".......ogl..ogl..oggl.....",
            "......olho..ogl..okl......",
            ".....oggl.olho..ogl.......",
            "......okl.oggl..ogl.......",
            "......ogl..okl..ogl.......",
            "......ogl..ogl.olho.......",
            "......okl..ogl.oggl.......",
            "......ogl..okl..okl.......",
            "......ogl..ogl..ogl.......",
            "......okl..ogl..ogl.......",
            "......ogl..okl..okl.......",
            "......ogl..ogl..ogl.......",
            "......okl..ogl..ogl.......",
            "......ogl..okl..okl.......",
            "......ogl..ogl..ogl.......",
            "......okl..ogl..ogl.......",
            "......ogl..okl..okl.......",
            "......ogl..ogl..ogl.......",
            "......okl..ogl..ogl.......",
            "......ogl..okl..okl.......",
            "......ogl..ogl..ogl.......",
            ".....ookloookloooklo......"
        ), envPal)

        // 36x42 ancient gnarled Balete tree with aerial roots & layered emerald canopy
        balete = bake(listOf(
            "..........oooooooooooooo............",
            ".......ooollhhhhhhllllggoo..........",
            ".....oogllhhhhhhhhhhllllggoo........",
            "....oggllllhhhhhhhlllllgggggo.......",
            "...ogggllllllhhhllllgggggggglo......",
            "..oggkggggllllllllggggggkkkkggo.....",
            ".oogkkkgggggggggggggggkkkkkkkggo....",
            ".ogkkkkgggggllllllggggkkkggkkkggo...",
            ".okkkkkkgglllhhhhllggkkggllgggkkgo..",
            ".okkkkkkggllhhhhhhllgkggllllgggkkgo.",
            "..ookkkkkggggllllggggggggggggkkggo..",
            "...oookkkggggggggggggggkkkkkkkggo...",
            ".....oooowwuuuuuuuuuuwwooookkooo....",
            ".......oowwuuuuuuuuuuwwoo...........",
            "......owwwuuuwwwwuuuuwwwo...........",
            "......oww.wuuw..wuuuw.wwo...........",
            ".....oww..wuuw..wuuuw..wwo..........",
            ".....oww..wuuw..wuuuw..wwo..........",
            "....oow...uuuu..uuuuu...woo.........",
            "....ow....uuuu..uuuuu....wo.........",
            "....o.....wuuu..uuuuw.....o.........",
            "..........wuuu..uuuuw...............",
            ".........owuuu..uuuuwo..............",
            ".........owwuu..uuuwwo..............",
            "........oowwuu..uuuwwoo.............",
            "........owwwuu..uuuuwwo.............",
            ".......oowwwuuuuuuuuwwoo............",
            "......oowwwuuuuuuuuuuwwoo...........",
            ".....oowwwuuuuwoowuuuuwwoo..........",
            "....oowwwuuuwwo..owwuuuwwoo.........",
            "....owwwuuuwwo....owwuuuwwo.........",
            "...oowwuuuwwo......owwuuuwwoo.......",
            "...oooowwwoo........ooowwwooo.......",
            "......ooooo...........oooooo........"
        ), envPal)

        // 22x14 sculpted mossy boulder trio
        stone = bake(listOf(
            "......oooooooo........",
            "....oottttttrroo......",
            "...ortttttrrrrrrro....",
            "..orrttggggllrrrrro...",
            ".oorrrggllllgrrrrrro..",
            ".orrssggggggrrrsssrro.",
            "oorssssssrrrrsssssssso",
            "orssssssssssrsssssssso",
            "orssssssssssssssssssro",
            ".oooooooooooooooooooo."
        ), envPal)

        // 16x24 woven bamboo torch stand (sulo) with flickering roaring flame
        torchA = bake(listOf(
            ".......p........",
            "......pyp.......",
            ".....pyfyp......",
            "....pyfffyp.....",
            "....pfyyyfp.....",
            ".....pfffp......",
            "....oofffoo.....",
            "....osssso......",
            "....orrrro......",
            ".....owuo.......",
            ".....ouwo.......",
            ".....owuo.......",
            ".....ouwo.......",
            ".....owuo.......",
            ".....ouwo.......",
            ".....owuo.......",
            ".....ouwo.......",
            "....oowuoo......",
            "....oooooo......"
        ), envPal)

        torchB = bake(listOf(
            "......p.........",
            ".......yp.......",
            "....ppyfyp......",
            ".....pyffyp.....",
            "....pfyyyfpo....",
            "....pffffp......",
            "....oofffoo.....",
            "....osssso......",
            "....orrrro......",
            ".....owuo.......",
            ".....ouwo.......",
            ".....owuo.......",
            ".....ouwo.......",
            ".....owuo.......",
            ".....ouwo.......",
            ".....owuo.......",
            ".....ouwo.......",
            "....oowuoo......",
            "....oooooo......"
        ), envPal)

        // 34x34 traditional Philippine Bahay Kubo on bamboo stilts with warm window light
        bahayKubo = bake(listOf(
            "...............oooo...............",
            ".............ooNNNNoo.............",
            "...........ooNNNNnnnNoo...........",
            ".........ooNNNNnnnnnnnNoo.........",
            ".......ooNNNnnnnnnnnnnnnNoo.......",
            ".....ooNNNnnnnnNNNNnnnnnnnNoo.....",
            "...ooNNNnnnnnnnnnnnnnnnnnnnnNoo...",
            ".ooNNNnnnnnnnNNNNnnnnnnnnnnnnnNoo.",
            "ooNNNNnnnnnnnnnnnnnnnnnnnnnnnnnNoo",
            "oooooooooooooooooooooooooooooooooo",
            "...owwuuuuuuuunnNnnuuuuuuuuuwwo...",
            "...owuuuuuuuunnnnnnnuuuuuuuuwwo...",
            "...owuuooooouuuuuuuuooooouuuwwo...",
            "...owuuofyyfouuuuuuofyyfouuuwwo...",
            "...owuuoyppyouuuuuuoyppyouuuwwo...",
            "...owuuooooouuuuuuuuooooouuuwwo...",
            "...owwuuuuuuuuuuuuuuuuuuuuuuwwo...",
            "...oowwuuuuuuuuuuuuuuuuuuuuwwoo...",
            "....oowwoooooooowwoooooooowwoo....",
            "....ooww........ww........wwoo....",
            "....ooww....oo..ww..oo....wwoo....",
            "....ooww....ouo.ww.ouo....wwoo....",
            "....ooww....ouo.ww.ouo....wwoo....",
            "....ooww....ouo.ww.ouo....wwoo....",
            "....ooww....ouo.ww.ouo....wwoo....",
            "....oooo....ooo.oo.ooo....oooo...."
        ), envPal)

        // 24x30 carved moss-draped stone Anito / Bulul guardian totem
        anitoIdol = bake(listOf(
            ".......oooooooooo.......",
            "......orttttttttto......",
            ".....ortttrrrrrrtto.....",
            "....ortttrrrrrrrrtto....",
            "....ortevrrrvvrrrveto...",
            "....orrrrrrrrrrrrrrro...",
            ".....orrrssssssrrrro....",
            "......oossssssssoo......",
            ".....oorsvvvvsrrroo.....",
            "....orrsvvvvvvsrrro.....",
            "....orrrssssssrrrrro....",
            "....orssggggggssssro....",
            "....orrsggllggssrrro....",
            "....orrsssssssssssrro...",
            "....orsssssvvssssssro...",
            "....orssssvvvvsssssro...",
            "...oorrrrrrrrrrrrrrroo..",
            "...ossssssssssssssssso..",
            "..oosssssssssssssssssoo.",
            "..oooooooooooooooooooo.."
        ), envPal)

        // 28x22 arched tidal mangrove roots dipping into teal marsh water
        mangroveRoot = bake(listOf(
            "......oooooooooooooooo......",
            "....oowuuuuuuuuuuuuuuwoo....",
            "...owwuuunnnnuuuuuuuuuwwo...",
            "..owwuuunnuuuunnuuuwuuuwwo..",
            "..owuuuwwo....owwuuuwuuwwo..",
            ".oowuwwwo......owwuuwuuwwoo.",
            ".owwwwwo...oo...owwwuuuuwwo.",
            "oowwwwo...owwo...owwwuuuwwoo",
            "owwwwo....owwo....owwwuuuwwo",
            "ooooo.....owwo.....ooooooooo",
            ".....aaaaavvvvaaaaa.........",
            "..aaaavvvvvvvvvvvvaaaaa.....",
            ".aaavvvaaaaaaaaaaavvvaaa...."
        ), envPal)

        // 28x16 cracked volcanic caldera vent with molten core
        volcanicVent = bake(listOf(
            ".......oooooooooooooo.......",
            ".....oossssssssssssssoo.....",
            "....ossrrrrffffffrrrrsso....",
            "...osrrfffyyppppyyfffrrso...",
            "..osrrffyyppppppppyyffrrso..",
            ".oosssfffyyyyyyyyyyfffsssoo.",
            "ossssssssffffffffffssssssssso",
            ".oossssssrrrrrrrrrrsssssssoo.",
            "...ooooooooooooooooooooooo.."
        ), envPal)

        // 32x14 rice terrace stone embankment with lush rice shoots & water shimmer
        riceTerraceRidge = bake(listOf(
            "oooooooooooooooooooooooooooooooo",
            "ggllhhggllhhggllhhggllhhggllhhgg",
            "kkggggkkggggkkggggkkggggkkggggkk",
            "aaavvaaaavvaaaavvaaaavvaaaavvaaa",
            "rrrrttttssrrrrttttssrrrrttttssrr",
            "ssssrrrrssssssrrrrssssssrrrrssss",
            "oooooooooooooooooooooooooooooooo"
        ), envPal)

        salt = bake(WeaponPixelArt.flightPattern(WeaponId.Asin), WeaponPixelArt.PALETTE)
        anting = bake(WeaponPixelArt.uiPattern(WeaponId.Anting), WeaponPixelArt.PALETTE)
        bolo = bake(WeaponPixelArt.uiPattern(WeaponId.Bolo), WeaponPixelArt.PALETTE)
        bawang = bake(WeaponPixelArt.uiPattern(WeaponId.Bawang), WeaponPixelArt.PALETTE)
        kidlat = bake(WeaponPixelArt.uiPattern(WeaponId.Kidlat), WeaponPixelArt.PALETTE)
        balisong = bake(WeaponPixelArt.uiPattern(WeaponId.Balisong), WeaponPixelArt.PALETTE)
        tubig = bake(WeaponPixelArt.uiPattern(WeaponId.Tubig), WeaponPixelArt.PALETTE)
        anitoSpirit = bake(WeaponPixelArt.uiPattern(WeaponId.AnitoSpirit), WeaponPixelArt.PALETTE)
        ancestralFlame = bake(WeaponPixelArt.uiPattern(WeaponId.AncestralFlame), WeaponPixelArt.PALETTE)
        sumpit = bake(WeaponPixelArt.flightPattern(WeaponId.Sumpit), WeaponPixelArt.PALETTE)
        sibat = bake(WeaponPixelArt.uiPattern(WeaponId.Sibat), WeaponPixelArt.PALETTE)
        kampilan = bake(WeaponPixelArt.uiPattern(WeaponId.Kampilan), WeaponPixelArt.PALETTE)
        pana = bake(WeaponPixelArt.uiPattern(WeaponId.Pana), WeaponPixelArt.PALETTE)
        panaArrow = bake(WeaponPixelArt.flightPattern(WeaponId.Pana), WeaponPixelArt.PALETTE)
        latigo = bake(WeaponPixelArt.uiPattern(WeaponId.Latigo), WeaponPixelArt.PALETTE)
        kalasag = bake(WeaponPixelArt.uiPattern(WeaponId.Kalasag), WeaponPixelArt.PALETTE)

        val itemPal = mapOf(
            'o' to Color(0xFF0E131A),
            'w' to Color(0xFFFFFFFF),
            'i' to Color(0xFFCDEEFF),
            'b' to Color(0xFF79C6F2),
            'g' to Color(0xFFFFCF4A),
            'd' to Color(0xFFB87814),
            'y' to Color(0xFFFFF3A8),
            'r' to Color(0xFFE03C3C),
            'm' to Color(0xFF8C1D1D),
            's' to Color(0xFF9FB0C2),
            'S' to Color(0xFFDDE7F0),
            'u' to Color(0xFF6B4226),
            'v' to Color(0xFFD9C7E8),
            'p' to Color(0xFF9B7CB8),
            'c' to Color(0xFF4AF2D8),
            'C' to Color(0xFF179C8C),
            'l' to Color(0xFF439448),
            'L' to Color(0xFF67C268),
            'k' to Color(0xFFE8DCA8),
            'q' to Color(0xFFD87BFF),
            'Q' to Color(0xFF7822B8),
            'f' to Color(0xFFFF6E38)
        )

        spiritBolt = bake(listOf(
            "...oooooo...",
            "..oQQqqQQo..",
            ".oQqwwwwqQo.",
            "oQqwWWWWwqQo".lowercase(),
            "oQqwWWWWwqQo".lowercase(),
            ".oQqwwwwqQo.",
            "..oQQqqQQo..",
            "...oooooo..."
        ), itemPal)

        diwaCyan = bake(listOf(
            "....oo....",
            "...owco...",
            "..owwcco..",
            ".owwcccCo.",
            "owwccccCCo",
            ".occccCCo.",
            "..occCCo..",
            "...oCCo...",
            "....oo...."
        ), itemPal)

        diwaGold = bake(listOf(
            "....oo....",
            "...oygo...",
            "..oyyggo..",
            ".oyygggdo.",
            "oyyggggddo",
            ".oggggddo.",
            "..oggddo..",
            "...oddo...",
            "....oo...."
        ), itemPal)

        coin = bake(WeaponPixelArt.miscPattern(5), WeaponPixelArt.PALETTE)

        fragmentIcon = bake(listOf(
            "....oo....",
            "...oqQo...",
            "..oqqwQo..",
            ".oqqwwQQo.",
            ".oQQqqQQo.",
            "..oQqqQo..",
            "...oQQo...",
            "....oo...."
        ), itemPal)

        suman = bake(WeaponPixelArt.miscPattern(4), WeaponPixelArt.PALETTE)

        // 16x14 ornate terracotta banga jar with tribal diamond rim
        banga = bake(listOf(
            "....oooooooo....",
            "...ouuuuuuuuo...",
            "....ooudduoo....",
            "..ooouuuuuuooo..",
            ".ouuuudddduuuuo.",
            "ouuggguuuuuggguo",
            "ouudddddddddduuo",
            "ouudddddddddduuo",
            ".ouddddddddddoo.",
            "..oddddddddddo..",
            "...oooooooooo..."
        ), mapOf(
            'o' to Color(0xFF140B06),
            'u' to Color(0xFFAD6238),
            'd' to Color(0xFF6B391E),
            'g' to Color(0xFFE0B45A)
        ))

        chest = bake(listOf(
            "..oooooooooo..",
            ".ogddddddddgo.",
            "oggyyyyyyyyggo",
            "ogddddrddddggo",
            "oogggrrrgggooo",
            "ouudddgdddduuo",
            "ouudddddddduuo",
            "ogddddddddgggo",
            ".oooooooooooo."
        ), itemPal)

        chestUncommon = bake(listOf(
            "..oooooooooo..",
            ".olLLLLLLLLlo.",
            "olLyyyyyyyyLlo",
            "olLLLLcLLLLLlo",
            "oolllccclllooo",
            "ouulllglllluuo",
            "ouulllllllluuo",
            "olLLLLLLLLLLlo",
            ".oooooooooooo."
        ), itemPal)

        chestRare = bake(listOf(
            "..oooooooooo..",
            ".obbbbbbbbbbo.",
            "obbwwwwwwwwbbo",
            "obbbbicibbbbbo",
            "oobbbcccbboooo",
            "ouubbbgbbbuuuo",
            "ouubbbbbbbuuuo",
            "obbbbbbbbbbbbo",
            ".oooooooooooo."
        ), itemPal)

        chestEpic = bake(listOf(
            "..oooooooooo..",
            ".oQQQQQQQQQQo.",
            "oQQqqqqqqqqQQo",
            "oQQQQqwyqQQQQo",
            "ooQQQqqqQQQooo",
            "ouuQQQgQQQQuuo",
            "ouuQQQQQQQQuuo",
            "oQQQQQQQQQQQQo",
            ".oooooooooooo."
        ), itemPal)

        chestLegendary = bake(listOf(
            "..oooooooooo..",
            ".orrrrrrrrrro.",
            "orgyyyyyyyygro",
            "orrrrryrrrrrro",
            "oogggrrrgggooo",
            "ommmmmgmmmmrmo",
            "ommmmmmmmmmmmo",
            "orrrrrrrrrrrro",
            ".oooooooooooo."
        ), itemPal)

        chestOpen = bake(listOf(
            ".oooooooooooo.",
            "oggyyyyyyyyggo",
            "ogddddddddddgo",
            ".oooooooooooo.",
            "ogggyywwyygggo",
            "ouuuyyyyyyuuuo",
            "ouudddddddduuo",
            "ogddddddddgggo",
            ".oooooooooooo."
        ), itemPal)

        bossOrb = bake(listOf(
            "..oooo..",
            ".orrrro.",
            "orywwyro",
            "orywwyro",
            ".orrrro.",
            "..oooo.."
        ), itemPal)

        lakasIcon = bake(WeaponPixelArt.passivePattern(PassiveId.Lakas), WeaponPixelArt.PALETTE)
        bilisIcon = bake(WeaponPixelArt.passivePattern(PassiveId.Bilis), WeaponPixelArt.PALETTE)
        buhayIcon = bake(WeaponPixelArt.passivePattern(PassiveId.Buhay), WeaponPixelArt.PALETTE)
        kamayIcon = bake(WeaponPixelArt.passivePattern(PassiveId.Kamay), WeaponPixelArt.PALETTE)
        mataIcon = bake(WeaponPixelArt.passivePattern(PassiveId.Mata), WeaponPixelArt.PALETTE)
        kambalIcon = bake(WeaponPixelArt.passivePattern(PassiveId.Kambal), WeaponPixelArt.PALETTE)
        kalasagIcon = bake(WeaponPixelArt.passivePattern(PassiveId.Kalasag), WeaponPixelArt.PALETTE)
        siglaIcon = bake(WeaponPixelArt.passivePattern(PassiveId.Sigla), WeaponPixelArt.PALETTE)
        aralIcon = bake(WeaponPixelArt.passivePattern(PassiveId.Aral), WeaponPixelArt.PALETTE)
        activeSkillIcon = bake(WeaponPixelArt.skillPattern(ActiveSkillId.ApolakiDash), WeaponPixelArt.PALETTE)

        magnet = bake(WeaponPixelArt.passivePattern(PassiveId.Batobalani), WeaponPixelArt.PALETTE)

        rosary = bake(listOf(
            ".....oooo.....",
            "...ooyggyyo...",
            "..oyggrrggyo..",
            ".oyggrwwrggyo.",
            "..oyggrrggyo..",
            "...ooyggyyo...",
            ".....oggo.....",
            "....oggggo....",
            ".....oooo....."
        ), itemPal)

        clock = bake(listOf(
            "....oooooo....",
            "...oyggggyo...",
            "..oibbbbbbio..",
            ".oibbbwbbbbio.",
            ".oibbbwbbbbio.",
            ".oibbbwwbbbio.",
            "..oibbbbbbio..",
            "...oooooooo..."
        ), itemPal)

        // 24x16 scaled armored Bakunawa serpent coil with dorsal gold spine ridge
        bakunawaBody = bake(listOf(
            "........oooooooo........",
            "......oogyyyyyygoo......",
            "....ooggggggggggggoo....",
            "..ooolllrrrrrrrrlllooo..",
            ".oollrrrrrrrrrrrrrrlloo.",
            "oorrrrrrrrrrrrrrrrrrrroo",
            "oorrRRRRrrrrrrrrRRRRrroo",
            "oorRRRRRRrrrrrrRRRRRRroo",
            ".oorrRRRRRRRRRRRRRRrroo.",
            "..ooorrRRRRRRRRRRrrooo..",
            "....oooorrrrrrrroooo....",
            "........oooooooo........"
        ), mapOf(
            'o' to Color(0xFF190814),
            'g' to Color(0xFFFFC13B),
            'y' to Color(0xFFFFF3B0),
            'l' to Color(0xFFE03C60),
            'r' to Color(0xFF9E1838),
            'R' to Color(0xFF520B24)
        ))

        bakunawaTail = bake(listOf(
            "......ooo.............",
            "....ooggro............",
            "...oggrrrgoo..........",
            "..ogrrrrrrrroo........",
            ".orrrrrrrrrrrroo......",
            "orrrRRRRRRRRrrrro.....",
            ".orrrrrrrrrrrroo......",
            "..ogrrrrrrrroo........",
            "...oggrrrgoo..........",
            "....ooggro............",
            "......ooo............."
        ), mapOf(
            'o' to Color(0xFF190814),
            'g' to Color(0xFFFFC13B),
            'r' to Color(0xFF9E1838),
            'R' to Color(0xFF520B24)
        ))

        eliteCrown = bake(listOf(
            ".o....oo....o.",
            "oyo..oyyo..oyo",
            "ogoooggggooogo",
            "oggggggggggggo",
            ".oooooooooooo."
        ), mapOf(
            'o' to Color(0xFF14050C),
            'g' to Color(0xFFFFC13B),
            'y' to Color(0xFFFFF4B8)
        ))

        val fxPal = mapOf(
            'm' to Color(0x0F9CD4BE),
            'M' to Color(0x189CD4BE),
            'd' to Color(0x9C040806),
            's' to Color(0x5C040806),
            'w' to Color(0xFFFFFFFF),
            'a' to Color(0xFFCED8DE),
            'r' to Color(0xFFE53935),
            'p' to Color(0xFFFF9A9E),
            'c' to Color(0xFF4AF2D8),
            'C' to Color(0xFF179C8C),
            'g' to Color(0xFFFFCF4A),
            'y' to Color(0xFFFFF4B8),
            'o' to Color(0xFF0A100E),
            'i' to Color(0xFFDFF8FF),
            'b' to Color(0xFF69D7FF)
        )

        mistA = bake(listOf(
            "......m.m.m.m.m.........",
            "...m.mMMMMMMmMm.m.......",
            ".m.MMMMMMMMMMMMm.m......",
            "...m.mMMMMMm.m.m........",
            "......m...m............."
        ), fxPal)

        mistB = bake(listOf(
            ".......m.m.m............",
            "...m.mMMMMMMMm.m........",
            ".m.mMMMMMMMMMMm.m.......",
            "...m.mMMMMm.m.m.........",
            ".......m................"
        ), fxPal)

        shadowSmall = bake(listOf(
            "..ssssss..",
            ".sddddddds",
            "..ssssss.."
        ), fxPal)

        shadowMed = bake(listOf(
            "...ssssssss...",
            ".ssddddddddss.",
            "sdddddddddddds",
            ".ssssssssssss."
        ), fxPal)

        shadowLarge = bake(listOf(
            "....ssssssssssssss....",
            "..ssddddddddddddddss..",
            ".sddddddddddddddddddds",
            "sdddddddddddddddddddds",
            ".ssdddddddddddddddddss",
            "....ssssssssssssss...."
        ), fxPal)

        frostFlake = bake(listOf(
            "..i..",
            "b.w.b",
            "iwwbi",
            "b.w.b",
            "..b.."
        ), fxPal)

        pauseIcon = bake(listOf(
            ".ww...ww.",
            ".ww...ww.",
            ".ww...ww.",
            ".ww...ww.",
            ".ww...ww.",
            ".ww...ww.",
            ".ww...ww.",
            ".ww...ww.",
            ".ww...ww."
        ), fxPal)

        soundOnIcon = bake(listOf(
            "....ww.....",
            "...www..c..",
            ".wwwww...c.",
            "wwwwww.c.c.",
            "wwwwww.c.c.",
            "wwwwww.c.c.",
            ".wwwww...c.",
            "...www..c..",
            "....ww....."
        ), fxPal)

        soundOffIcon = bake(listOf(
            "....aa.....",
            "...aaa.r.r.",
            ".aaaaa..r..",
            "aaaaaa.r.r.",
            "aaaaaa.....",
            "aaaaaa.r.r.",
            ".aaaaa..r..",
            "...aaa.r.r.",
            "....aa....."
        ), fxPal)

        heartIcon = bake(listOf(
            ".oo...oo.",
            "oppo.orro",
            "oprrrrrro",
            "orrrrrrro",
            ".orrrrro.",
            "..orrro..",
            "...oro...",
            "....o...."
        ), fxPal)

        xpIcon = bake(listOf(
            "...o...",
            "..owo..",
            ".owcco.",
            "owccCCo",
            ".ocCCo.",
            "..oCo..",
            "...o..."
        ), fxPal)

        starIcon = bake(WeaponPixelArt.miscPattern(6), WeaponPixelArt.PALETTE)

        skullIcon = bake(listOf(
            "..ooooo..",
            ".owwwwwo.",
            "owowwwowo",
            "owowwwowo",
            "owwwwwwo.",
            ".oowowoo.",
            "..oowoo..",
            "...ooo..."
        ), fxPal)

        lockIcon = bake(listOf(
            "..aaaaa..",
            ".a.....a.",
            ".a.....a.",
            "ooooooooo",
            "oaaaaaaao",
            "oaaoooaao",
            "oaaaoaaao",
            "oaaaaaaao",
            "ooooooooo"
        ), fxPal)

        enemyBlueprints = FolkloreBlueprints.all
        enemies = enemyBlueprints.mapValues { (_, bp) -> pair(bp.frameA, bp.frameB, bp.palette) }
    }

    /** Returns a distinct baked SpritePair for a specific EnemySkinDef or Elite variant, cached cleanly. */
    fun spriteFor(type: EnemyType, skin: EnemySkinDef?, elite: Boolean): SpritePair {
        if (skin == null && !elite) return enemies.getValue(type)
        val key = "${type.name}:${skin?.id ?: "base"}:$elite"
        variantCache[key]?.let { return it }

        val bp = enemyBlueprints.getValue(type)
        val transformedPal = HashMap<Char, Color>(bp.palette.size + 4)
        val tintCol = skin?.let { Color(it.primaryTintHex) } ?: Color(0xFFFFC13B)
        val accCol = skin?.let { Color(it.accentHex) } ?: Color(0xFFFF5566)

        for ((ch, col) in bp.palette) {
            transformedPal[ch] = when {
                ch == 'o' -> col
                ch in bp.eyeChars -> accCol
                skin != null -> {
                    val mixAmt = when (skin.hornOrWingStyle) {
                        2 -> 0.56f
                        1 -> 0.50f
                        else -> 0.38f
                    }
                    lerp(col, tintCol, mixAmt)
                }
                elite -> lerp(col, Color(0xFFFF4D6D), 0.28f)
                else -> col
            }
        }

        // Transform sprite grid meaningfully for skin/elite silhouettes using non-colliding palette keys
        fun mutateGrid(rows: List<String>): List<String> {
            val w = rows.maxOf { it.length }
            val pad = rows.map { it.padEnd(w, '.') }.toMutableList()
            val style = skin?.hornOrWingStyle ?: if (elite) 1 else 0
            if (style == 2) {
                val mid = w / 2
                val topRow = CharArray(w) { '.' }
                for (dx in -4..4) {
                    val x = (mid + dx).coerceIn(0, w - 1)
                    topRow[x] = if ((dx and 1) == 0) 'G' else 'Y'
                }
                transformedPal['G'] = accCol
                transformedPal['Y'] = Color.White
                pad.add(0, topRow.concatToString())
            } else if (style == 1) {
                val q1 = (w * 0.26f).toInt().coerceIn(0, w - 1)
                val q3 = (w * 0.74f).toInt().coerceIn(0, w - 1)
                val topRow = CharArray(w) { '.' }
                topRow[q1] = 'H'; topRow[q3] = 'H'
                transformedPal['H'] = accCol
                pad.add(0, topRow.concatToString())
            }
            return pad
        }

        val created = pair(mutateGrid(bp.frameA), mutateGrid(bp.frameB), transformedPal)
        variantCache[key] = created
        return created
    }

    /**
     * Generates 8 calm, low-contrast 32x32 pixel-art terrain tiles per realm.
     * Tiles 0..3 (~80% of ground) use subtle ~8-12% value deltas & tiny 2-3px blade wisps so
     * actors, gems, and projectiles read clearly; tiles 4..7 (~20%) add small asymmetric <=6px accents.
     */
    private fun buildGroundTilesForRealm(realm: RealmTheme): List<ImageBitmap> {
        val c = realm.groundPalette.map { Color(it) }
        val isVolcanic = realm == RealmTheme.VolcanicWasteland
        val gPal = mapOf(
            'a' to c[0],
            'm' to lerp(c[0], c[1], 0.55f),
            'b' to c[1],
            'c' to lerp(c[1], c[2], 0.55f),
            'u' to lerp(c[0], c[4], 0.42f),
            'e' to lerp(c[0], c[4], 0.72f),
            's' to lerp(c[0], c[6], 0.68f),
            't' to if (isVolcanic) lerp(c[6], c[7], 0.65f) else lerp(c[1], c[7], 0.48f)
        )

        fun buildTile(draw: (Array<CharArray>) -> Unit): ImageBitmap {
            val g = Array(32) { CharArray(32) { 'a' } }
            draw(g)
            return bake(g.map { it.concatToString() }, gPal)
        }

        fun put(g: Array<CharArray>, x: Int, y: Int, ch: Char) {
            if (x in 0..31 && y in 0..31) g[y][x] = ch
        }

        // Gentle horizontal/diagonal organic moss weave (no circles or ovals)
        fun mossWisp(g: Array<CharArray>, x: Int, y: Int, len: Int, ch: Char = 'm') {
            for (i in 0 until len) {
                val py = y + if ((i % 4) == 2) 1 else 0
                put(g, x + i, py, ch)
            }
        }

        // Delicate 2-3px clustered grass blade sprig without dark cutout holes
        fun bladeSprig(g: Array<CharArray>, x: Int, y: Int, tall: Boolean = false) {
            put(g, x, y, 'b')
            put(g, x + 1, y, 'b')
            put(g, x, y - 1, 'c')
            if (tall) {
                put(g, x - 1, y - 1, 'b')
                put(g, x + 1, y - 2, 'c')
            }
        }

        // Small asymmetric <=5px stone chip
        fun pebbleChip(g: Array<CharArray>, x: Int, y: Int, w: Int = 5, h: Int = 3) {
            for (dy in 0 until h) for (dx in 0 until w) {
                if ((dx == 0 && dy == 0) || (dx == w - 1 && dy == h - 1)) continue
                val ch = if (dy == 0 || dx == 0) 't' else 's'
                put(g, x + dx, y + dy, ch)
            }
        }

        // Thin curved twig / root filament <=6px
        fun fineRoot(g: Array<CharArray>, x: Int, y: Int, len: Int = 6) {
            for (i in 0 until len) {
                val dy = if (i >= 3) 1 else 0
                put(g, x + i, y + dy, if (i % 2 == 0) 'u' else 'e')
            }
        }

        // Subtle water ripple glint <=6px
        fun fineRipple(g: Array<CharArray>, x: Int, y: Int, len: Int = 6) {
            for (i in 0 until len) {
                put(g, x + i, y, if (i in 1..len - 2) 't' else 's')
            }
        }

        return List(8) { idx ->
            buildTile { g ->
                // Calm organic weave on every tile so boundaries disappear seamlessly
                when (idx % 4) {
                    0 -> {
                        mossWisp(g, 3, 9, 6); mossWisp(g, 19, 22, 5)
                    }
                    1 -> {
                        mossWisp(g, 12, 6, 5); mossWisp(g, 4, 24, 7); mossWisp(g, 22, 14, 5)
                    }
                    2 -> {
                        mossWisp(g, 7, 15, 6, 'u'); mossWisp(g, 18, 8, 5); mossWisp(g, 15, 26, 5, 'u')
                    }
                    else -> {
                        mossWisp(g, 2, 18, 6); mossWisp(g, 16, 11, 6, 'u'); mossWisp(g, 23, 25, 4)
                    }
                }

                // Tiles 0..3 remain calm open turf/earth; tiles 4..7 carry sparse <=6px asymmetric details
                when (realm) {
                    RealmTheme.EnchantedForest, RealmTheme.MistMountain -> when (idx) {
                        0 -> bladeSprig(g, 14, 18, false)
                        1 -> { bladeSprig(g, 8, 12, true); bladeSprig(g, 25, 23, false) }
                        2 -> bladeSprig(g, 21, 20, true)
                        3 -> { bladeSprig(g, 11, 26, false); bladeSprig(g, 24, 8, false) }
                        4 -> { pebbleChip(g, 12, 14, 5, 3); bladeSprig(g, 11, 16, false) }
                        5 -> { fineRoot(g, 9, 19, 6); bladeSprig(g, 22, 9, true) }
                        6 -> { bladeSprig(g, 18, 13, true); put(g, 17, 12, 't'); put(g, 18, 11, 't') }
                        else -> { pebbleChip(g, 20, 21, 4, 3); put(g, 8, 9, 'e'); put(g, 9, 10, 'e') }
                    }
                    RealmTheme.AncientBarangay -> when (idx) {
                        0 -> mossWisp(g, 11, 18, 5, 'u')
                        1 -> bladeSprig(g, 9, 22, false)
                        2 -> mossWisp(g, 16, 12, 4, 'u')
                        3 -> { bladeSprig(g, 22, 14, false); mossWisp(g, 6, 25, 5, 'u') }
                        4 -> { pebbleChip(g, 13, 15, 5, 3); pebbleChip(g, 19, 18, 3, 2) }
                        5 -> { fineRoot(g, 8, 11, 5); bladeSprig(g, 21, 24, false) }
                        6 -> { put(g, 14, 16, 's'); put(g, 15, 16, 's'); put(g, 16, 17, 's'); put(g, 16, 18, 's') }
                        else -> { pebbleChip(g, 9, 22, 4, 3); put(g, 23, 10, 'e'); put(g, 24, 10, 'e') }
                    }
                    RealmTheme.CursedTerraces, RealmTheme.MoonlitMangrove -> when (idx) {
                        0 -> mossWisp(g, 10, 14, 5)
                        1 -> bladeSprig(g, 22, 19, false)
                        2 -> mossWisp(g, 6, 21, 6, 'u')
                        3 -> bladeSprig(g, 12, 10, true)
                        4 -> { fineRipple(g, 9, 15, 6); bladeSprig(g, 23, 11, false) }
                        5 -> { fineRipple(g, 16, 22, 5); fineRoot(g, 7, 9, 5) }
                        6 -> { pebbleChip(g, 14, 18, 4, 3); fineRipple(g, 18, 10, 5) }
                        else -> { fineRipple(g, 11, 24, 6); bladeSprig(g, 8, 13, true) }
                    }
                    RealmTheme.TempleRuins -> when (idx) {
                        0 -> { mossWisp(g, 4, 15, 5, 'u'); put(g, 15, 6, 'm'); put(g, 15, 7, 'm') }
                        1 -> { put(g, 6, 20, 'm'); put(g, 7, 20, 'm'); put(g, 8, 20, 'm') }
                        2 -> bladeSprig(g, 21, 13, false)
                        3 -> mossWisp(g, 13, 24, 5, 'u')
                        4 -> { pebbleChip(g, 11, 13, 5, 3); bladeSprig(g, 16, 15, false) }
                        5 -> { put(g, 16, 8, 's'); put(g, 16, 9, 's'); put(g, 17, 10, 's'); put(g, 18, 10, 's') }
                        6 -> { bladeSprig(g, 9, 23, true); put(g, 21, 12, 't'); put(g, 22, 12, 't') }
                        else -> { pebbleChip(g, 20, 20, 4, 3); fineRoot(g, 7, 11, 5) }
                    }
                    RealmTheme.VolcanicWasteland -> when (idx) {
                        0 -> mossWisp(g, 8, 12, 5, 'u')
                        1 -> mossWisp(g, 17, 21, 6, 'u')
                        2 -> mossWisp(g, 11, 24, 5)
                        3 -> mossWisp(g, 20, 9, 4, 'u')
                        4 -> pebbleChip(g, 12, 15, 5, 3)
                        5 -> { pebbleChip(g, 19, 21, 4, 3); mossWisp(g, 6, 9, 5, 'u') }
                        6 -> { put(g, 11, 16, 's'); put(g, 12, 16, 't'); put(g, 13, 17, 't'); put(g, 14, 17, 's') }
                        else -> { put(g, 20, 12, 's'); put(g, 21, 12, 't'); put(g, 22, 13, 's'); pebbleChip(g, 8, 22, 4, 2) }
                    }
                }
            }
        }
    }

    private fun pair(a: List<String>, b: List<String>, pal: Map<Char, Color>): SpritePair {
        val w = max(a.maxOf { it.length }, b.maxOf { it.length })
        val h = max(a.size, b.size)
        return SpritePair(
            bake(a, pal, false),
            bake(b, pal, false),
            bake(a, pal, true),
            bake(b, pal, true),
            w, h
        )
    }

    private fun bake(rows: List<String>, pal: Map<Char, Color>, flashWhite: Boolean = false): ImageBitmap {
        val w = rows.maxOf { it.length }.coerceAtLeast(1)
        val h = rows.size.coerceAtLeast(1)
        val bmp = ImageBitmap(w, h)
        val canvas = Canvas(bmp)
        val paint = Paint().apply { isAntiAlias = false }
        for (y in rows.indices) {
            val row = rows[y]
            var x = 0
            while (x < row.length) {
                val ch = row[x]
                if (ch == '.' || ch == ' ') { x++; continue }
                val c = if (flashWhite) Color.White else (pal[ch] ?: Color.Magenta)
                var end = x + 1
                if (flashWhite) {
                    while (end < row.length && row[end] != '.' && row[end] != ' ') end++
                } else {
                    while (end < row.length && row[end] == ch) end++
                }
                paint.color = c
                canvas.drawRect(x.toFloat(), y.toFloat(), end.toFloat(), (y + 1).toFloat(), paint)
                x = end
            }
        }
        return bmp
    }
}

/**
 * Handcrafted 16-bit creature & boss blueprints.
 * Every frameA and frameB row is padded/normalized identically, every non-'.' character is present in [palette],
 * and [eyeChars] isolates emissive eyes/runes so skin/elite variants keep clothing/scale colors crisp.
 */
internal object FolkloreBlueprints {
    val all: Map<EnemyType, SpriteBlueprint> by lazy { buildBlueprints() }

    private fun uniform(vararg rows: String): List<String> {
        val w = rows.maxOf { it.length }
        return rows.map { it.padEnd(w, '.') }
    }

    private fun buildBlueprints(): Map<EnemyType, SpriteBlueprint> {
        val m = HashMap<EnemyType, SpriteBlueprint>()

        // 1. Tiyanak (20x18): feral hunched forest imp with pointed ears, leaf loincloth & reaching claws
        m[EnemyType.Tiyanak] = SpriteBlueprint(
            frameA = uniform(
                "..ko............ok..",
                ".okko..........okko.",
                ".osko.oooooooo.okso.",
                "..ossossllllssosso..",
                "..osssllllllllssso..",
                "..ossesssssssesso...",
                "..ossmwwwwwwwwmsso..",
                "...odmmwwwwwwmmdo...",
                "...ooddddddddddoo...",
                "..osddggggggggddso..",
                ".os.odggkggkggdo.so.",
                ".oo.oddddddddddo.oo.",
                ".....oddo..oddo.....",
                "....odddo..odddo....",
                "....oddo....oddo....",
                "...oooo......oooo..."
            ),
            frameB = uniform(
                "...ko..........ko...",
                "..okko........okko..",
                "..oskoooooooooosk...",
                "..ossossllllssosso..",
                "..osssllllllllssso..",
                "..ossesssssssesso...",
                "..ossmwwwwwwwwmsso..",
                "...odmmwwwwwwmmdo...",
                "..osddddddddddddso..",
                ".os.odggggggggdo.so.",
                ".oo..dggkggkggd..oo.",
                ".....odddddddddo....",
                "....odddo..oddo.....",
                "....oddo....odddo...",
                "...oooo......oddo...",
                ".............oooo..."
            ),
            palette = mapOf(
                'o' to Color(0xFF1A1016),
                'k' to Color(0xFF7A3832),
                'l' to Color(0xFFF2D6B8),
                's' to Color(0xFFCFA586),
                'd' to Color(0xFF8C5D4B),
                'e' to Color(0xFFFF2E43),
                'w' to Color(0xFFFFF8EC),
                'm' to Color(0xFF6B1B28),
                'g' to Color(0xFF3A7542)
            ),
            eyeChars = setOf('e')
        )

        // 2. Duwende (18x18): bearded mound folk in tall pointed crimson cap carrying swaying lantern
        m[EnemyType.Duwende] = SpriteBlueprint(
            frameA = uniform(
                ".......oooo.......",
                "......orrrro......",
                ".....orrlllrro....",
                "....oorrrrrrroo...",
                "...orrrrrrrrrrro..",
                "..oooooooooooooo..",
                "...ossswwwwssso...",
                "...ossessssesso...",
                "...owwwwwwwwwwo...",
                "....owwwwwwwwo....",
                "...occcccccccco...",
                "..occddddddddcco..",
                ".oyy.oddddddoddo..",
                ".oyw.oddddddo.oo..",
                "..oo..odooddo.....",
                ".....oddo.oddo....",
                "....oooo...oooo..."
            ),
            frameB = uniform(
                "........oooo......",
                ".......orrrro.....",
                "......orrlllrro...",
                ".....oorrrrrrroo..",
                "...oorrrrrrrrrro..",
                "..oooooooooooooo..",
                "...ossswwwwssso...",
                "...ossessssesso...",
                "...owwwwwwwwwwo...",
                "....owwwwwwwwo....",
                "...occcccccccco...",
                "..occddddddddcco..",
                "..oyyoddddddoddo..",
                "..oywoddddddo.oo..",
                "...oo.odooddo.....",
                "....odddo.oddo....",
                "....oooo...oooo..."
            ),
            palette = mapOf(
                'o' to Color(0xFF17111A),
                'r' to Color(0xFFD63B32),
                'l' to Color(0xFFFF7A59),
                's' to Color(0xFFE8C9A4),
                'e' to Color(0xFF191926),
                'w' to Color(0xFFF6F2E9),
                'c' to Color(0xFF2B7A4B),
                'd' to Color(0xFF194B38),
                'y' to Color(0xFFFFD84A)
            ),
            eyeChars = setOf('e')
        )

        // 3. Nuno sa Punso (20x18): ancient mossy earth-spirit emerging from cracked termite mound
        m[EnemyType.Nuno] = SpriteBlueprint(
            frameA = uniform(
                ".....oooooooooo.....",
                "....ogggllllgggo....",
                "...oggllhhhhllggo...",
                "...oggggggggggggo...",
                "...ossssoooosssso...",
                "...ossewoooowesso...",
                "..oowwwwwwwwwwwwoo..",
                "..owwwwwwwwwwwwwwo..",
                ".oouuuuuuuuuuuuuuoo.",
                ".ouuudddddddddduuuo.",
                "ouuudddddddddddduuuo",
                "ouuddduuudddduuudduo",
                "oddddddddddddddddddo",
                ".oooooooooooooooooo."
            ),
            frameB = uniform(
                ".....oooooooooo.....",
                "...oogggllllgggoo...",
                "...oggllhhhhllggo...",
                "...oggggggggggggo...",
                "...ossssoooosssso...",
                "...ossewoooowesso...",
                "..owwwwwwwwwwwwwwo..",
                "..oowwwwwwwwwwwwoo..",
                ".oouuuuuuuuuuuuuuoo.",
                "ouuudddddddddddduuuo",
                "ouuddduuudddduuudduo",
                "oddddddddddddddddddo",
                "odddddduuuuddddddddo",
                ".oooooooooooooooooo."
            ),
            palette = mapOf(
                'o' to Color(0xFF181112),
                'g' to Color(0xFF33693D),
                'l' to Color(0xFF5FA354),
                'h' to Color(0xFF8FD473),
                's' to Color(0xFFD6B48F),
                'e' to Color(0xFFFFC13B),
                'w' to Color(0xFFEBE4D8),
                'u' to Color(0xFF8A5432),
                'd' to Color(0xFF4F2B1D)
            ),
            eyeChars = setOf('e')
        )

        // 4. Mangkukulam's Familiar (22x18): dark cursed crow/hex doll with beating violet wings & glowing rune
        m[EnemyType.MangkukulamFamiliar] = SpriteBlueprint(
            frameA = uniform(
                "ooo................ooo",
                "oqqoo...oooooo...ooqqo",
                ".oqppo.oppppppo.oppoq.",
                "..ooppppppwwppppppoo..",
                "...ooppppewweppppoo...",
                "....ooppppppppppoo....",
                ".....opddqqqqddpo.....",
                ".....odddqwwqdddo.....",
                "......oddddddddo......",
                "......odd.dd.ddo......",
                ".......o..oo..o.......",
                "......................"
            ),
            frameB = uniform(
                "........oooooo........",
                ".......oppppppo.......",
                "......opppwwpppo......",
                ".....opppewwepppo.....",
                "..ooooppppppppppoooo..",
                ".oqqppppddddddddpppqqo",
                "oqpppo.odqwwqddo.opppq",
                ".oooo..odddddddo..oooo",
                ".......odd.dd.do......",
                "........o..oo..o......",
                "......................",
                "......................"
            ),
            palette = mapOf(
                'o' to Color(0xFF160E21),
                'p' to Color(0xFF583878),
                'd' to Color(0xFF331E4F),
                'q' to Color(0xFFC973FF),
                'e' to Color(0xFFFF3864),
                'w' to Color(0xFFFFEAF2)
            ),
            eyeChars = setOf('e')
        )

        // 5. Bungisngis (24x22): broad grinning cyclops ogre with curved tusks & heavy fists
        m[EnemyType.Bungisngis] = SpriteBlueprint(
            frameA = uniform(
                "......oooooooooooo......",
                ".....obbbllllllbbbo.....",
                "....obbllwwwwwwllbbbo...",
                "....obblwweeewwllbbbo...",
                "....obbllllllllllbbbo...",
                "...oobbbwwwwwwwwbbbboo..",
                "..oobwwwwwwwwwwwwwwbboo.",
                "..obbddddddddddddddbbbo.",
                ".oodddbbbbbbbbbbbbdddoo.",
                "odddbbbbbbbbbbbbbbbbdddo",
                "oddbbbbbddddddddbbbbdddo",
                "ooddddddddddddddddddddoo",
                ".o.oddddooooooooodddo.o.",
                "...odddo........odddo...",
                "...odddo........odddo...",
                "..ooooo..........ooooo.."
            ),
            frameB = uniform(
                "........................",
                "......oooooooooooo......",
                ".....obbbllllllbbbo.....",
                "....obbllwwwwwwllbbbo...",
                "....obblwweeewwllbbbo...",
                "....obbllllllllllbbbo...",
                "..ooobbbwwwwwwwwbbbbooo.",
                ".oobwwwwwwwwwwwwwwwwbbo.",
                ".oobbddddddddddddddbbbo.",
                ".oodddbbbbbbbbbbbbdddoo.",
                "odddbbbbbbbbbbbbbbbbdddo",
                ".ooddddddddddddddddddoo.",
                "...oddddooooooooodddo...",
                "..odddo..........odddo..",
                "..ooooo..........ooooo..",
                "........................"
            ),
            palette = mapOf(
                'o' to Color(0xFF1A1014),
                'l' to Color(0xFFB36348),
                'b' to Color(0xFF8C4635),
                'd' to Color(0xFF522726),
                'w' to Color(0xFFFFF5E6),
                'e' to Color(0xFFFF3B42)
            ),
            eyeChars = setOf('e')
        )

        // 6. Tikbalang (24x24): tall horse-headed forest trickster with wild flowing mane & hoof stride
        m[EnemyType.Tikbalang] = SpriteBlueprint(
            frameA = uniform(
                ".....ooo....ooo.........",
                "....ommmbo.ommbo........",
                "....ombbbbbbbbbo........",
                "...ommbbbeeeebbbo.......",
                "...ommbbbbbbbbbbbo......",
                "....ommmddbbbbddbo......",
                "....oooombbbbbbbo.......",
                "...olllbbbbbbllloo......",
                "..olllbbbbbbbblllo......",
                "..olbbbbddddddbbbo......",
                "..odbbbbddddddbbdo......",
                "...oddddddddddddo.......",
                "...oddddooooodddo.......",
                "....oddo....odddo.......",
                "...oddo......odddo......",
                "...ohho.......ohho......",
                "...oooo.......oooo......"
            ),
            frameB = uniform(
                "......ooo....ooo........",
                ".....ommmbo.ommbo.......",
                ".....ombbbbbbbbbo.......",
                "....ommbbbeeeebbbo......",
                "...oommbbbbbbbbbbbo.....",
                "....ommmddbbbbddbo......",
                "....oooombbbbbbbo.......",
                "...olllbbbbbbllloo......",
                "..olllbbbbbbbblllo......",
                "..olbbbbddddddbbbo......",
                "...odbbbddddddbbdo......",
                "...oddddddddddddo.......",
                "...oddddooooodddo.......",
                "....odddo..oddo.........",
                ".....oddo..oddo.........",
                ".....ohho..ohho.........",
                ".....oooo..oooo........."
            ),
            palette = mapOf(
                'o' to Color(0xFF1A1014),
                'm' to Color(0xFF2F1A24),
                'l' to Color(0xFFA86B40),
                'b' to Color(0xFF754328),
                'd' to Color(0xFF472520),
                'e' to Color(0xFFFFC13B),
                'h' to Color(0xFF241E28)
            ),
            eyeChars = setOf('e')
        )

        // 7. Kapre (28x26): massive bark-fur balete titan with glowing embers, tabako & animated smoke curls
        m[EnemyType.Kapre] = SpriteBlueprint(
            frameA = uniform(
                "......................ss....",
                ".......oooooooooo.....s.....",
                "......obbbbbbbbbbo...s......",
                ".....obbbllllllbbbo.........",
                "....obbllelllllebbbo........",
                "....obbbllllllllbbbo........",
                "...oobbbbbbbbbbbbbboo.......",
                "..odbbbbbllllllbbbbbdo......",
                ".odbbbbbbddddddbbbbbbdo.....",
                ".odbbbbddddddddddbbbbdo.....",
                ".odbbbddddddddddddbbucccfy..",
                ".odbbbddddddddddddbbucccfw..",
                "..odbbddddddddddddbbooooo...",
                "..oodddddddddddddddoo.......",
                "...odddddddddddddddo........",
                "...odddddooooooddddo........",
                "...oddddo......odddo........",
                "..oodddo........odddoo......",
                "..oooooo........oooooo......"
            ),
            frameB = uniform(
                ".....................ss.....",
                "......................s.....",
                ".......oooooooooo....s......",
                "......obbbbbbbbbbo..........",
                ".....obbbllllllbbbo.........",
                "....obbllelllllebbbo........",
                "...oobbbbbbbbbbbbbboo.......",
                "..odbbbbbllllllbbbbbdo......",
                ".odbbbbbbddddddbbbbbbdo.....",
                ".odbbbbddddddddddbbbbdo.....",
                ".odbbbddddddddddddbbucccfw..",
                ".odbbbddddddddddddbbucccfy..",
                "..odbbddddddddddddbbooooo...",
                "..oodddddddddddddddoo.......",
                "...odddddddddddddddo........",
                "....oddddooooooddddo........",
                "....odddo......odddo........",
                "....odddo......odddo........",
                "....ooooo......ooooo........"
            ),
            palette = mapOf(
                'o' to Color(0xFF14111B),
                'd' to Color(0xFF282030),
                'b' to Color(0xFF423234),
                'l' to Color(0xFF6B4E42),
                'e' to Color(0xFFFF6624),
                'u' to Color(0xFF8C5832),
                'c' to Color(0xFF593522),
                'f' to Color(0xFFFF8824),
                'y' to Color(0xFFFFD84A),
                'w' to Color(0xFFFFF7D6),
                's' to Color(0xFFA8B8C8)
            ),
            eyeChars = setOf('e')
        )

        // 8. Manananggal (28x20): winged severed torso with sweeping bat wings & trailing entrails
        m[EnemyType.Manananggal] = SpriteBlueprint(
            frameA = uniform(
                "oooo....................oooo",
                "oWWooo.....oooooo.....oooWWo",
                ".owwWWoo..ohhhhhho..ooWWwwo.",
                "..owwwWWoohsssssshoowWWwwo..",
                "...owwwWohskesskeshWWwwwo...",
                "....ooowohssrrrrsshooo......",
                ".......ooosttttttooo........",
                ".........otttttttto.........",
                "..........oggogggo..........",
                ".........ogg.o..ggo.........",
                "........ogg..g...go.........",
                "........oo...o....o........."
            ),
            frameB = uniform(
                "...........oooooo...........",
                "..........ohhhhhho..........",
                ".........ohssssssho.........",
                "...oooooohskesskeshhooooo...",
                "..owwWWWohssrrrrsshoWWWwwo..",
                ".owwWWwwooottttttoooowWWwwo.",
                "owwwooo...otttttto....ooowwo",
                "ooo.......oggogggo.......ooo",
                "..........ogg.o.ggo.........",
                "...........o..g..o..........",
                "..............o.............",
                "............................"
            ),
            palette = mapOf(
                'o' to Color(0xFF170B1A),
                'w' to Color(0xFF3A1845),
                'W' to Color(0xFF632B70),
                'h' to Color(0xFF211829),
                's' to Color(0xFFEBC5C5),
                'e' to Color(0xFFFF2E4C),
                'r' to Color(0xFFD92B45),
                't' to Color(0xFF8C2144),
                'g' to Color(0xFFC2325C),
                'k' to Color(0xFF1C0E18)
            ),
            eyeChars = setOf('e')
        )

        // 9. Sigbin (24x20): horned crimson-plum shadow beast with curled tail & pounce stance
        m[EnemyType.Sigbin] = SpriteBlueprint(
            frameA = uniform(
                ".....gg.......oo........",
                "....oggo.....oggo.......",
                "....ogdro...ogdro.......",
                ".....oorrooorro.........",
                ".....orrrrrrrrro........",
                ".....orewrrrrewro.......",
                "....oorrrrrrrrrrro......",
                "...orrrwwwwrrrrrrro.....",
                "..orrrddrrddddddrrro....",
                ".oddddddrrdddddddddrr...",
                ".oodddddddddddddddddro..",
                "...oodddoooooodddddoo...",
                "...oddo........odddo....",
                "..odddo........odddo....",
                "..oggdo........oggdo....",
                "..oooo..........oooo...."
            ),
            frameB = uniform(
                "........................",
                ".....gg.......oo........",
                "....oggo.....oggo.......",
                "....ogdro...ogdro.......",
                ".....oorrooorro.........",
                ".....orrrrrrrrro........",
                ".....orewrrrrewro.......",
                "....oorrrrrrrrrrro......",
                "...orrrwwwwrrrrrrro.....",
                "..orrrddrrddddddrrro....",
                ".oddddddrrdddddddddrr...",
                ".oodddddddddddddddddro..",
                "...oodddooooooddddoo....",
                "....odddo....odddo......",
                "....oggdo....oggdo......",
                "....oooo......oooo......"
            ),
            palette = mapOf(
                'o' to Color(0xFF160B18),
                'd' to Color(0xFF4D1A34),
                'r' to Color(0xFF9E2147),
                'g' to Color(0xFFFFC13B),
                'w' to Color(0xFFFFEFE6),
                'e' to Color(0xFFFF4258)
            ),
            eyeChars = setOf('e')
        )

        // 10. Batibat (24x22): hulking nightmare hag shrouded in swirling cyan sleep miasma
        m[EnemyType.Batibat] = SpriteBlueprint(
            frameA = uniform(
                "......oooooooooooo......",
                "....oobbbbbbbbbbbboo....",
                "...obbbccccccccccbbbo...",
                "..obbcddddddddddddcbbo..",
                "..obbcdccccccccccdcbbo..",
                ".oobbcdddgeeeegdddcbboo.",
                ".obbbdddddddddddddddbbo.",
                ".obbbdddddddddddddddbbo.",
                "..obbdddddddddddddddbbo.",
                "...oobddddddddddddbboo..",
                "....ooccccccccccccoo....",
                "...occc..cc..cc..ccco...",
                "...ooo...oo..oo...ooo..."
            ),
            frameB = uniform(
                "......oooooooooooo......",
                "....oobbbbbbbbbbbboo....",
                "...obbbccccccccccbbbo...",
                "..obbcddddddddddddcbbo..",
                "..obbcdccccccccccdcbbo..",
                ".oobbcdddgeeeegdddcbboo.",
                ".obbbdddddddddddddddbbo.",
                "..obbdddddddddddddddbbo.",
                "...oobddddddddddddbboo..",
                "....ooccccccccccccoo....",
                "..oocc...cc..cc...ccoo..",
                "..ooo....oo..oo....ooo..",
                "........................"
            ),
            palette = mapOf(
                'o' to Color(0xFF121022),
                'b' to Color(0xFF2B3252),
                'd' to Color(0xFF1A1E36),
                'c' to Color(0xFF5C82B8),
                'g' to Color(0xFF9DF7FF),
                'e' to Color(0xFF4AF2E0)
            ),
            eyeChars = setOf('e')
        )

        // 11. Aswang (22x22): crouched bloodline shapeshifter with ragged dusk mantle & slashing claws
        m[EnemyType.Aswang] = SpriteBlueprint(
            frameA = uniform(
                "......ooooooooo.......",
                "....oohhhhhhhhhoo.....",
                "...ohhhssssssshhho....",
                "...ohhsrewwersshho....",
                "...ohhhsssssssshoo....",
                "....oohswwwwwwshoo....",
                "...ooooddddddddoooo...",
                "..ocddddddddddddddco..",
                ".occc.dddddddddd.ccco.",
                ".ow...dddddddddd...wo.",
                "......ddt....tdd......",
                ".....oddo....oddo.....",
                "....oddo......oddo....",
                "....ooo........ooo...."
            ),
            frameB = uniform(
                "......ooooooooo.......",
                "....oohhhhhhhhhoo.....",
                "...ohhhssssssshhho....",
                "...ohhsrewwersshho....",
                "...ohhhsssssssshoo....",
                "....oohswwwwwwshoo....",
                "...ooooddddddddoooo...",
                "..occcddddddddddccco..",
                "..ow..dddddddddd..wo..",
                "......dddddddddd......",
                "......ddt....tdd......",
                ".....odddo..odddo.....",
                ".....oooo....oooo.....",
                "......................"
            ),
            palette = mapOf(
                'o' to Color(0xFF180E22),
                'h' to Color(0xFF28183B),
                's' to Color(0xFF6B3C91),
                'd' to Color(0xFF432161),
                'c' to Color(0xFFA074C4),
                'e' to Color(0xFFFF384A),
                'r' to Color(0xFFD92B3E),
                'w' to Color(0xFFF7F0E8),
                't' to Color(0xFF2B183B)
            ),
            eyeChars = setOf('e')
        )

        // 12. Balbal (22x20): gaunt undead prowler with bone ribs & razor talons
        m[EnemyType.Balbal] = SpriteBlueprint(
            frameA = uniform(
                "......ooooooooo.......",
                ".....ossssssssso......",
                "....osssewwesssso.....",
                "....ossswwwwsssso.....",
                ".....osssrrsssso......",
                "...ooobbbbbbbbbooo....",
                "..obbdddddddddddbbo...",
                ".obbs.ddddwdddd.sbbo..",
                ".oww..ddwwdwwdd..wwo..",
                "......dddddddddo......",
                ".....oddo...oddo......",
                "....oddo.....oddo.....",
                "....ooo.......ooo....."
            ),
            frameB = uniform(
                "......ooooooooo.......",
                ".....ossssssssso......",
                "....osssewwesssso.....",
                "....ossswwwwsssso.....",
                ".....osssrrsssso......",
                "...ooobbbbbbbbbooo....",
                "..obbdddddddddddbbo...",
                "..obbsddwwdwwddsbbo...",
                "..oww.ddddwdddd.wwo...",
                "......dddddddddo......",
                ".....odddo.odddo......",
                ".....oooo...oooo......",
                "......................"
            ),
            palette = mapOf(
                'o' to Color(0xFF111816),
                's' to Color(0xFF9DB8AB),
                'e' to Color(0xFFFF384C),
                'r' to Color(0xFFB52B3E),
                'w' to Color(0xFFFFFFFF),
                'b' to Color(0xFF475C53),
                'd' to Color(0xFF283630)
            ),
            eyeChars = setOf('e')
        )

        // 13. Berbalang (24x20): astral phantom with bioluminescent cyan wing arcs
        m[EnemyType.Berbalang] = SpriteBlueprint(
            frameA = uniform(
                "ooo..................ooo",
                "occooo...oooooo...ooocco",
                ".occcoo.oddddddo.ooccco.",
                "..ooooddssssssssddoooo..",
                "....oossceeeeeccssoo....",
                ".....osssssssssssso.....",
                "....ooddddddddddddoo....",
                "...occddddddddddddcco...",
                "...oo..dddddddddd..oo...",
                ".......dddd..dddd.......",
                "......ccc......ccc......"
            ),
            frameB = uniform(
                ".........oooooo.........",
                "........oddddddo........",
                ".......odssssssdo.......",
                "..oooooossceeccssooooo..",
                ".occccoossssssssoocccco.",
                "occoooooddddddddooooccco",
                ".oo...ocddddddddco...oo.",
                ".......dddddddddd.......",
                ".......dddd..dddd.......",
                "........cc....cc........",
                "........................"
            ),
            palette = mapOf(
                'o' to Color(0xFF101526),
                'd' to Color(0xFF263159),
                's' to Color(0xFFC8DCFA),
                'c' to Color(0xFF4AF2D8),
                'e' to Color(0xFFFFFFFF)
            ),
            eyeChars = setOf('e')
        )

        // 14. Engkanto (22x22): radiant forest noble with golden crown & swirling emerald robes
        m[EnemyType.Engkanto] = SpriteBlueprint(
            frameA = uniform(
                "......ogggggggo.......",
                ".....oggyyyyyggo......",
                ".....ooooooooooo......",
                ".....osssssssssso.....",
                ".....osseesssesso.....",
                ".....osssssssssso.....",
                "....ooccccccccccoo....",
                "...occccddddddcccco...",
                "...occcddddddddccco...",
                "...ocdddddddddddcdo...",
                "....ooddddddddddoo....",
                "....oddddkkkkddddo....",
                "...ooddddkkkkddddoo...",
                "...odddkkddddkkdddo...",
                "...oo..oo....oo..oo..."
            ),
            frameB = uniform(
                "......ogggggggo.......",
                ".....oggyyyyyggo......",
                ".....ooooooooooo......",
                ".....osssssssssso.....",
                ".....osseesssesso.....",
                ".....osssssssssso.....",
                "....ooccccccccccoo....",
                "..ooccccddddddccccoo..",
                "..occcddddddddddccco..",
                "...ocddddddddddddco...",
                "....ooddddddddddoo....",
                "....oddddkkkkddddo....",
                "....oodddkkkkdddoo....",
                "....oddkkddddkkddo....",
                ".....oo..oooo..oo....."
            ),
            palette = mapOf(
                'o' to Color(0xFF0F1E20),
                'g' to Color(0xFFFFCF4A),
                'y' to Color(0xFFFFF4B8),
                's' to Color(0xFFDDF7F0),
                'e' to Color(0xFF4AF2E0),
                'c' to Color(0xFF2CB3A5),
                'd' to Color(0xFF196E67),
                'k' to Color(0xFF114744)
            ),
            eyeChars = setOf('e')
        )

        // 15. Sarangay (28x24): massive crimson bull-headed titan with huge ivory horns & brass nose ring
        m[EnemyType.Sarangay] = SpriteBlueprint(
            frameA = uniform(
                "ooo......................ooo",
                "owwwo..................owwwo",
                ".owwhho...oooooooo...ohhwwo.",
                "..owwhhoobbbbbbbbbboohhwwo..",
                "...ooooobllllllllllbooooo...",
                "......ooblllelllellboo......",
                ".....oobllllllllllllboo.....",
                "....oobbbllllggllllbbboo....",
                "....oobbbbbggggggbbbbboo....",
                "...oobllbbbbbbbbbbbbllboo...",
                "..oollbbddddddddddddbblloo..",
                "..oobbddddddddddddddddbboo..",
                "..oobbddddggggggggddddbboo..",
                "...ooo.dddddddddddddd.ooo...",
                ".......dddddooooodddd.......",
                "......oddddo....oddddo......",
                "......okkko......okkko......",
                "......ooooo......ooooo......"
            ),
            frameB = uniform(
                "............................",
                "ooo......................ooo",
                "owwwo..................owwwo",
                ".owwhho...oooooooo...ohhwwo.",
                "..owwhhoobbbbbbbbbboohhwwo..",
                "...ooooobllllllllllbooooo...",
                "......ooblllelllellboo......",
                ".....oobllllllllllllboo.....",
                "....oobbbllllggllllbbboo....",
                "....oobbbbbggggggbbbbboo....",
                "...oobllbbbbbbbbbbbbllboo...",
                "..oollbbddddddddddddbblloo..",
                "..oobbddddddddddddddddbboo..",
                "..oobbddddggggggggddddbboo..",
                "...ooo.dddddddddddddd.ooo...",
                ".......dddddooooodddd.......",
                ".......okkko....okkko.......",
                ".......ooooo....ooooo......."
            ),
            palette = mapOf(
                'o' to Color(0xFF1A0B10),
                'w' to Color(0xFFF5ECD8),
                'h' to Color(0xFFBFA888),
                'b' to Color(0xFF6B2624),
                'l' to Color(0xFFA33E36),
                'd' to Color(0xFF42161A),
                'g' to Color(0xFFFFC94A),
                'e' to Color(0xFFFF4224),
                'k' to Color(0xFF291D21)
            ),
            eyeChars = setOf('e')
        )

        // 16. Berberoka (28x24): wide swamp giant with webbed claws & gaping maw
        m[EnemyType.Berberoka] = SpriteBlueprint(
            frameA = uniform(
                "........oooooooooooo........",
                ".....oommmhhhhhhhhmmmoo.....",
                "....ommmllllllllllllmmmo....",
                "...ommlssllggllggllsslmmo...",
                "...omllssssssssssssssllmo...",
                "..oolsswweesssssseewssloo...",
                "..oohsswwsssssssssswwsshoo..",
                ".oohlsssssssssssssssssslhoo.",
                ".oohlssddddddddddddddsslhoo.",
                ".oollllddddddddddddddlllloo.",
                "..ollllddddddddddddddllllo..",
                "...ooooddddddddddddddoooo...",
                ".....ooddddooooooddddo......",
                "....oodddo........odddo.....",
                "....ollllo........ollllo....",
                "....oooooo........oooooo...."
            ),
            frameB = uniform(
                "........oooooooooooo........",
                ".....oommmhhhhhhhhmmmoo.....",
                "....ommmllllllllllllmmmo....",
                "...ommlssllggllggllsslmmo...",
                "...omllssssssssssssssllmo...",
                "..oolsswweesssssseewssloo...",
                "..oohsswwsssssssssswwsshoo..",
                ".oohlssdddddddddddddsslhoo..",
                ".oolllldddwwwwwwwwdddlllloo.",
                "..ollllddddddddddddddllllo..",
                "...ooooddddddddddddddoooo...",
                ".....ooddddooooooddddo......",
                ".....ollllo......ollllo.....",
                ".....oooooo......oooooo.....",
                "............................",
                "............................"
            ),
            palette = mapOf(
                'o' to Color(0xFF0B1A18),
                's' to Color(0xFF1D5950),
                'l' to Color(0xFF319180),
                'h' to Color(0xFF52C2AB),
                'm' to Color(0xFF366E36),
                'g' to Color(0xFFFFCF4A),
                'w' to Color(0xFFF5EED8),
                'd' to Color(0xFF113833),
                'e' to Color(0xFFFF4238)
            ),
            eyeChars = setOf('e')
        )

        // BOSS 1: Bakunawa (44x32): towering horned sea-serpent dragon with lunar horns, cyan whiskers & snapping jaws
        m[EnemyType.Bakunawa] = SpriteBlueprint(
            frameA = uniform(
                "..gg....................................gg..",
                ".oggyo............oooooooo............oyggo.",
                "..oggro..........oggggggggo..........orrgo..",
                "...ogrrooo......oggyyyyyyggo......oooorrro..",
                "....orrrrrroooooorrrrrrrrrrroooooorrrrrro...",
                "...oorrlllrrrrrrrrrrrrrrrrrrrrrrrrlllrrroo..",
                "..oorrrllrrrrrrrrrrrrrrrrrrrrrrrrrrllrrroo..",
                ".ccoorrrryyerrrrrrrrrrrrrrrrrrrreyyrrrroocc.",
                "cc.oorrrryeerrrrrrrrrrrrrrrrrrrreeyrrrroo.cc",
                "...oorrrrlllrrrrrrrrrrrrrrrrrrrrlllrrroo....",
                "....orrrrrrrrrRRRRRRRRRRRRRRRRrrrrrrrro.....",
                "...oorrrrrwwwwRRRRRRRRRRRRRRRRwwwwrrrrroo...",
                "..orrrrrrww..wwwRRRRRRRRRRRRwww..wwrrrrrro..",
                "...orrrrrr.......wwwwRRRRwwww.......rrrrro..",
                "...ccoorrr...........wwww...........rrroocc.",
                ".....oorrrrrr....................rrrrrroo...",
                ".......ooooooooo..............ooooooooo.....",
                "............................................"
            ),
            frameB = uniform(
                ".gg......................................gg.",
                "oggyo.............oooooooo.............oyggo",
                ".oggro...........oggggggggo...........orrgo.",
                "..ogrrooo.......oggyyyyyyggo.......oooorrro.",
                "...orrrrrrooooooorrrrrrrrrrooooooorrrrrrro..",
                "..oorrlllrrrrrrrrrrrrrrrrrrrrrrrrrrlllrrroo.",
                ".oorrrllrrrrrrrrrrrrrrrrrrrrrrrrrrrrllrrroo.",
                "ccorrrrryyeerrrrrrrrrrrrrrrrrrrreeyyrrrrrocc",
                "..oorrrryeerrrrrrrrrrrrrrrrrrrreeyrrrrroo...",
                "...oorrrrlllrrrrrrrrrrrrrrrrrrrrlllrrroo....",
                "....orrrrrrrrrRRRRRRRRRRRRRRRRrrrrrrrro.....",
                "...oorrrrrwwwwRRRRRRRRRRRRRRRRwwwwrrrrroo...",
                "..orrrrrrwwwwwwwRRRRRRRRRRRRwwwwwwwrrrrrro..",
                "...orrrrrrrRRRRRRyyyyyyyyyyRRRRRRrrrrrrro...",
                "...ccoorrrrRRRRyyyyyyyyyyyyyyRRRRrrrroocc...",
                ".....oorrrrrrroooooooooooooooooorrrrrrroo...",
                ".......oooooooooooooooooooooooooooooooo.....",
                "............................................"
            ),
            palette = mapOf(
                'o' to Color(0xFF1A0814),
                'r' to Color(0xFFAB1B3E),
                'R' to Color(0xFF5C0B24),
                'l' to Color(0xFFE63960),
                'g' to Color(0xFFFFC13B),
                'y' to Color(0xFFFFF4B8),
                'w' to Color(0xFFFFF8EE),
                'e' to Color(0xFFFF4258),
                'c' to Color(0xFF4AF2D8)
            ),
            eyeChars = setOf('e')
        )

        // BOSS 2: Maria Makiling (34x34): mountain sovereign with blooming vine-antler crown & flowing emerald robe
        m[EnemyType.MariaMakiling] = SpriteBlueprint(
            frameA = uniform(
                "....gg......................gg....",
                "...olgo......oooooooo......oglo...",
                "....olloo...ohhhhhhhho...oollo....",
                ".....oooollohhhhhhhhhholloooo.....",
                ".......oohhhhhhhhhhhhhhhhoo.......",
                "........ohssssssssssssssho........",
                "........ohsseeessssseessho........",
                ".......oohsssssssssssssshoo.......",
                "......oggggllllllllllllggggo......",
                ".....ollllgggddddddddgggllllo.....",
                "....ollgggddddddddddddddgggllo....",
                "...oggddddddddggggggddddddddggo...",
                "...o.ddddddddggggggggdddddddd.o...",
                "....dddddddddddddddddddddddddd....",
                "...oddddddddddddddddddddddddddo...",
                "..oddddddddddo......oddddddddddo..",
                "..ooooooooooo........ooooooooooo.."
            ),
            frameB = uniform(
                "....gg......................gg....",
                "...olgo......oooooooo......oglo...",
                "....olloo...ohhhhhhhho...oollo....",
                ".....oooollohhhhhhhhhholloooo.....",
                ".......oohhhhhhhhhhhhhhhhoo.......",
                "........ohssssssssssssssho........",
                "........ohsseeessssseessho........",
                ".......oohsssssssssssssshoo.......",
                ".....ooggggllllllllllllggggoo.....",
                "....olllllgggddddddddggglllllo....",
                "...oollgggddddddddddddddggglloo...",
                "..ooggddddddddggggggddddddddggoo..",
                "...o.ddddddddggggggggdddddddd.o...",
                "...oddddddddddddddddddddddddddo...",
                "..oddddddddddddddddddddddddddddo..",
                "..oooooooooo..........oooooooooo..",
                ".................................."
            ),
            palette = mapOf(
                'o' to Color(0xFF0E1B16),
                'g' to Color(0xFFFFCF4A),
                'l' to Color(0xFF47B86E),
                'h' to Color(0xFF1D2E24),
                's' to Color(0xFFF5D8C0),
                'e' to Color(0xFF4AF2D8),
                'd' to Color(0xFF1E633D)
            ),
            eyeChars = setOf('e')
        )

        // BOSS 3: Sarimanok Guardian (40x30): iridescent Maranao sky-bird with wide layered plumes
        m[EnemyType.SarimanokGuardian] = SpriteBlueprint(
            frameA = uniform(
                "ooo.............oooo.............ooo",
                "orroo..........oggggo..........oorro",
                ".orrroo.......oggyyggo.......oorrro.",
                "..obrrrooo...oggggggggo...ooorrrbo..",
                "...obbbbrroooggrwwwwrggooorrbbbbo...",
                "....oobbggggggrrrrrrrrgggggbbooo....",
                ".....ooocccccggggggggggcccccooo.....",
                "......occccccddddddddddccccccco.....",
                ".......ooccccddddddddddccccoo.......",
                "........oorrrddddddddddrrroo........",
                ".......orrrggddddddddddggrrro.......",
                "......ogg....dddd..dddd....ggo......",
                ".............oooo..oooo............."
            ),
            frameB = uniform(
                "...............oooo.................",
                "..............oggggo................",
                ".............oggyyggo...............",
                "ooo.........oggggggggo.........ooo..",
                "orrooo.....oggrwwwwrggo.....ooorro..",
                ".obrrroo..oggrrrrrrrrggo..oorrrbo...",
                "..obbbggooccccggggggggcccooggbbbo...",
                "...oooccccccccddddddddccccccccooo...",
                "......oocccccddddddddddcccccoo......",
                ".......oorrrrddddddddddrrrroo.......",
                ".......orr...dddddddddd...rro.......",
                ".............dddd..dddd.............",
                ".............oooo..oooo............."
            ),
            palette = mapOf(
                'o' to Color(0xFF1A0A12),
                'g' to Color(0xFFFFCF4A),
                'y' to Color(0xFFFFF4B8),
                'r' to Color(0xFFE63946),
                'b' to Color(0xFF4FB3FF),
                'c' to Color(0xFF4AF2D8),
                'd' to Color(0xFF941F45),
                'w' to Color(0xFFFFFFFF)
            ),
            eyeChars = setOf('w')
        )

        // BOSS 4: Apolaki's Trial (36x34): radiant solar war god with segmented sunburst crown & burning spear
        m[EnemyType.ApolakiTrial] = SpriteBlueprint(
            frameA = uniform(
                "......gg.....oooooooo.....gg......",
                "....oyyggooooooooooooooooggyyo....",
                ".....ogggyyyyyyyyyyyyyyyygggo.....",
                "......ooossssssssssssssssooo......",
                ".......osseesssssssssseesso.......",
                ".....oooogggssssssssssgggoooo.....",
                "...oorrrrgggggggggggggggggrrrroo..",
                "..orrrgggggddddddddddddgggggrrro..",
                "yyyrrggggddddddddddddddddggggrrrro",
                "..oorrgggddddddddddddddddgggrrroo.",
                "....ooooddddddddddddddddddoooo....",
                ".....ooddddoooooooooooddddoo......",
                "....oddddo.............oddddo.....",
                "....ogggo...............ogggo.....",
                "....ooooo...............ooooo....."
            ),
            frameB = uniform(
                ".......gg....oooooooo....gg.......",
                ".....oyyggooooooooooooooggyyo.....",
                "......ogggyyyyyyyyyyyyyygggo......",
                "......ooossssssssssssssssooo......",
                ".......osseesssssssssseesso.......",
                ".....oooogggssssssssssgggoooo.....",
                "...oorrrrgggggggggggggggggrrrroo..",
                "..orrrgggggddddddddddddgggggrrro..",
                "yyyrrrgggddddddddddddddddggggrrrro",
                "..oorrgggddddddddddddddddgggrrroo.",
                "....ooooddddddddddddddddddoooo....",
                ".....ooddddoooooooooooddddoo......",
                ".....odddo.............odddo......",
                ".....ogggo.............ogggo......",
                ".....ooooo.............ooooo......"
            ),
            palette = mapOf(
                'o' to Color(0xFF1A0D0A),
                'g' to Color(0xFFFFC13B),
                'y' to Color(0xFFFFF4B8),
                's' to Color(0xFFD4936A),
                'e' to Color(0xFFFFF8E8),
                'r' to Color(0xFFD71921),
                'd' to Color(0xFF631618)
            ),
            eyeChars = setOf('e')
        )

        // BOSS 5: The Ancient Aswang (40x32): primordial eclipse horror with colossal wings & glowing chest sigil
        m[EnemyType.AncientAswang] = SpriteBlueprint(
            frameA = uniform(
                "ooo......gg..........gg......ooo",
                "oWWoo....ogoooooooooogo....ooWWo",
                ".oWWWoo..ohhhhhhhhhhhho..ooWWWo.",
                "..oWWWWoohsssseeeesssshoooWWWwo.",
                "...owWWwohsswwwwwwwwsshoWWwwwo..",
                "....oooohhhddddddddddhhhoooo....",
                ".....oorrrrddddddddddrrrroo.....",
                "....oorrddddggggggggddddrroo....",
                "....oo.dddddddddddddddddd.oo....",
                ".......ddddddoooooooodddd.......",
                "......odddddo......odddddo......",
                ".....odddddo........odddddo.....",
                ".....oooooo..........oooooo....."
            ),
            frameB = uniform(
                ".........gg..........gg.........",
                "ooo......ogoooooooooogo......ooo",
                "oWWooo...ohhhhhhhhhhhho...oooWWo",
                ".oWWWwooohsssseeeesssshooowWWWo.",
                "..oWWWWwohsswwwwwwwwsshoWWWWwo..",
                "...oooohhhhddddddddddhhhhoooo...",
                ".....oorrrrddddddddddrrrroo.....",
                "....oorrddddggggggggddddrroo....",
                ".....r.dddddddddddddddddd.r.....",
                ".......ddddddoooooooodddd.......",
                "......oddddo........oddddo......",
                ".....odddddo........odddddo.....",
                ".....oooooo..........oooooo....."
            ),
            palette = mapOf(
                'o' to Color(0xFF130817),
                'w' to Color(0xFF3E164A),
                'W' to Color(0xFF662478),
                'h' to Color(0xFF21102B),
                's' to Color(0xFF874EB8),
                'd' to Color(0xFF3B154A),
                'e' to Color(0xFFFF2442),
                'r' to Color(0xFFD42042),
                'g' to Color(0xFFFFCF4A)
            ),
            eyeChars = setOf('e')
        )

        return m
    }
}
