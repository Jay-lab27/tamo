package com.example.tamo.game

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.lerp
import kotlin.math.max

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
    val eyeChars: Set<Char> = setOf('r', 'y', 'e', 'c', 't'),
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

        val envPal = mapOf(
            'o' to Color(0xFF0A120E),
            'k' to Color(0xFF1A3A24),
            'g' to Color(0xFF285735),
            'l' to Color(0xFF3C7A47),
            'h' to Color(0xFF5A9E5B),
            's' to Color(0xFF2B3036),
            'r' to Color(0xFF424A52),
            't' to Color(0xFF5B6670),
            'w' to Color(0xFF4A3121),
            'u' to Color(0xFF6B4830),
            'n' to Color(0xFF9C7948),
            'N' to Color(0xFFC29B61),
            'f' to Color(0xFFFF6A1A),
            'y' to Color(0xFFFFC947),
            'p' to Color(0xFFFFF4B8),
            'a' to Color(0xFF214A47),
            'v' to Color(0xFF3D7D78)
        )
        bamboo = bake(listOf(
            ".....oo..oo.......",
            "....olhoogl.......",
            "...olggl.glho.....",
            "..ooggl..oggl.....",
            "....ogl..ogl..oo..",
            "....ogl.olhoolgo..",
            "...olho.oggl.ogl..",
            "....okl..okl..oo..",
            "....ogl..ogl......",
            "....ogl..ogl......",
            "...olho..ogl......",
            "....okl..okl......",
            "....ogl..ogl......",
            "....ogl..ogl......",
            "....okl..okl......",
            "....ogl..ogl......",
            "....ogl..ogl......",
            "....okl..okl......",
            "....ogl..ogl......",
            "...ookloooklo....."
        ), envPal)

        bambooB = bake(listOf(
            "......oo..oo......",
            ".....olhoogl......",
            "....olggl.glho....",
            "...ooggl..oggl....",
            ".....ogl..ogl..oo.",
            "....ogl.olhoolgo..",
            "...olho.oggl.ogl..",
            "....okl..okl..oo..",
            "....ogl..ogl......",
            "....ogl..ogl......",
            "...olho..ogl......",
            "....okl..okl......",
            "....ogl..ogl......",
            "....ogl..ogl......",
            "....okl..okl......",
            "....ogl..ogl......",
            "....ogl..ogl......",
            "....okl..okl......",
            "....ogl..ogl......",
            "...ookloooklo....."
        ), envPal)

        balete = bake(listOf(
            "....oooooooooo....",
            "..ooggllhhllggoo..",
            ".ogglllhhhhlllggo.",
            ".oglgggllllgggllo.",
            "oogkkggggggggkkgoo",
            ".oooowwuuuuwwoooo.",
            "....owwuuuuwwo....",
            "...owuwuuwuwuwo...",
            "...ow.wuuwuw.wo...",
            "..oow.wuuwuw.woo..",
            "..o...uuuuuu...o..",
            ".....oouuuuoo.....",
            "....oowwuuwwoo....",
            "...oowwo..owwoo...",
            "..oooo......oooo.."
        ), envPal)

        stone = bake(listOf(
            "....oooooo......",
            "..oorrtttrro....",
            ".ortttrrrrssso..",
            ".orrrggggssssso.",
            "oorrgllgrsssssoo",
            "orrrggggssssssro",
            "orsssssssssssrro",
            ".oooooooooooooo."
        ), envPal)

        torchA = bake(listOf(
            "....p.....",
            "...pyp....",
            "..pyfyp...",
            "..pfyfp...",
            "...fff....",
            "...ooo....",
            "...owo....",
            "...ouo....",
            "...owo....",
            "...ouo....",
            "...owo....",
            "...ouo....",
            "...ooo...."
        ), envPal)
        torchB = bake(listOf(
            "...p......",
            "...yp.....",
            "..pyfyp...",
            "...fyfp...",
            "..pfff....",
            "...ooo....",
            "...owo....",
            "...ouo....",
            "...owo....",
            "...ouo....",
            "...owo....",
            "...ouo....",
            "...ooo...."
        ), envPal)

        bahayKubo = bake(listOf(
            "........oo........",
            "......ooNNoo......",
            "....ooNNnnNNoo....",
            "..ooNNnnnnnnNNoo..",
            ".oNNnnnnnnnnnnNNo.",
            "ooonnnnnnnnnnnnooo",
            "..owwuuuuuuuuwwo..",
            "..owuooouuooouwo..",
            "..owuooouuooouwo..",
            "..owwuuuuuuuuwwo..",
            "..oowwoooooowwoo..",
            "..oow........woo..",
            "..oow........woo..",
            "..ooo........ooo.."
        ), envPal)

        anitoIdol = bake(listOf(
            ".....oooooo.....",
            "....orrrrrro....",
            "...ortttttrro...",
            "...oryrrrrryo...",
            "...orrrrrrrro...",
            "....orssssro....",
            "...oorswwsroo...",
            "...orrssssrro...",
            "...orssssssro...",
            "...ossggggsso...",
            "...orssssssro...",
            "..oorssssssroo..",
            "..oooooooooooo.."
        ), envPal)

        mangroveRoot = bake(listOf(
            "....oooooooo....",
            "..oowuuuuuuwoo..",
            ".owwuuw..wuuwwo.",
            ".owuwo....owuwo.",
            "oowwo..oo..owwoo",
            "owwo..owwo..owwo",
            "ooo...owwo...ooo",
            "......owwo......",
            ".....aavvaa.....",
            "....aaaaaaaa...."
        ), envPal)

        volcanicVent = bake(listOf(
            "....oooooooo....",
            "..oossssssssoo..",
            ".ossrrffffrrsso.",
            "osrrffyppyyffrso",
            "ossrffyyyyffrsso",
            ".oosssffffsssoo.",
            "...oooooooooo..."
        ), envPal)

        riceTerraceRidge = bake(listOf(
            "oooooooooooooooo",
            "ggggllhhhhllgggg",
            "kkkkggggggggkkkk",
            "aaaavvaaaavvaaaa",
            "ssssssssssssssss",
            "oooooooooooooooo"
        ), envPal)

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

        salt = bake(listOf(
            "......oo......",
            ".....owwo.....",
            "....owwiwo....",
            "...owwwwibo...",
            "..oowwiiiboo..",
            ".owwwwiiibbbo.",
            ".oiwwwiibbbbo.",
            "..ooiiibbbbo..",
            "...ooibbbbo...",
            "....oooooo...."
        ), itemPal)

        anting = bake(listOf(
            "......mm......",
            ".....m..m.....",
            ".....oooo.....",
            "....oggygo....",
            "...oggyygdo...",
            "..oggyrryddo..",
            "..oggyrryddo..",
            ".ogggyddgdddo.",
            ".ogggddddggdo.",
            "oooddddddddooo",
            ".oooooooooooo."
        ), itemPal)

        bolo = bake(listOf(
            "............ooo",
            "...........oSSo",
            "..........oSSSo",
            ".........oSSsso",
            "........oSSsso.",
            ".......oSSsso..",
            "......oSSsso...",
            ".....oSSsso....",
            "....oSSsso.....",
            "...oSSsso......",
            "..oggSso.......",
            ".ouddoo........",
            "ouudo..........",
            "oooo..........."
        ), itemPal)

        bawang = bake(listOf(
            ".....oooo.....",
            ".....ovvo.....",
            "....ovwwvo....",
            "...oovwwvoo...",
            "..ovvwwwwvvo..",
            ".ovwwpvvpwwvo.",
            ".ovwwpvvpwwvo.",
            ".ovwppvvppwvo.",
            "..oppppppppo..",
            "...oooooooo..."
        ), itemPal)

        kidlat = bake(listOf(
            ".......oooo.",
            "......oyygo.",
            ".....oyywgo.",
            "....oyywgo..",
            "...oyyygo...",
            "..oyyyyoooo.",
            ".oyyyyyyggo.",
            "..ooooyygo..",
            ".....oygo...",
            "....oygo....",
            "...oygo.....",
            "...ogo......",
            "...oo......."
        ), itemPal)

        anitoSpirit = bake(listOf(
            "....oooooo....",
            "...owccccwo...",
            "..owccwwccwo..",
            "..occcwwccco..",
            ".occCooccCcco.",
            ".owccccccccwo.",
            ".owcccCCcccwo.",
            "..occcCCccco..",
            "...occCCcco...",
            "..occ.cc.cco..",
            "..oo..oo..oo.."
        ), itemPal)

        ancestralFlame = bake(listOf(
            "......oo......",
            ".....oyyo.....",
            "....oyffyo....",
            "...oyffffyo...",
            "..ooffyyffoo..",
            ".ooffyyyyffoo.",
            ".offrgyyygrfo.",
            ".ofrrgggggrfo.",
            ".ofrrrrrrrrrfo",
            "..oorrrrrrroo.",
            "....ooooooo..."
        ), itemPal)

        sumpit = bake(listOf(
            "..........ooo",
            ".........oLwo",
            "........olLLo",
            ".......olLlo.",
            "......oudlo..",
            ".....olLlo...",
            "....olLlo....",
            "...oudlo.....",
            "..olLlo......",
            ".ouudo.......",
            "oudo.........",
            "ooo.........."
        ), itemPal)

        sibat = bake(listOf(
            "..........oooo",
            ".........oSSSo",
            "........oSSwwo",
            ".......oSSwSso",
            "......ogSSSSo.",
            ".....orggooo..",
            "....oudoo.....",
            "...oudo.......",
            "..oudo........",
            ".oudo.........",
            "oudo..........",
            "ooo..........."
        ), itemPal)

        spiritBolt = bake(listOf(
            "...oooooo...",
            "..oQQqqQQo..",
            ".oQqwwwwqQo.",
            "oQqwWWWWwqQo",
            "oQqwWWWWwqQo",
            ".oQqwwwwqQo.",
            "..oQQqqQQo..",
            "...oooooo..."
        ), itemPal)

        diwaCyan = bake(listOf(
            "...oo...",
            "..owco..",
            ".owwcco.",
            "owwcccCo",
            "occcCCCo",
            ".ocCCCo.",
            "..oCCo..",
            "...oo..."
        ), itemPal)

        diwaGold = bake(listOf(
            "...oo...",
            "..oygo..",
            ".oyyggo.",
            "oyygggdo",
            "ogggdddo",
            ".ogdddo.",
            "..oddo..",
            "...oo..."
        ), itemPal)

        coin = bake(listOf(
            "..ooooo..",
            ".oyggggo.",
            "oygydgddo",
            "oggydgddo",
            "oggydgddo",
            "ogggggddo",
            ".ogddddo.",
            "..ooooo.."
        ), itemPal)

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

        suman = bake(listOf(
            "...oooooo...",
            "..olLLlllo..",
            ".olLkkkkllo.",
            "oolukkkulooo",
            "olllkkkklllo",
            ".ollllllllo.",
            "..oooooooo.."
        ), itemPal)

        balisong = bake(listOf(
            "...........ooo",
            "..........oSSo",
            ".........oSSSo",
            "........oSSswo",
            ".......oSSsso.",
            "......oSSsso..",
            ".....oggsoo...",
            "...oouuuddo...",
            "..ouudoo......",
            ".ouudoo.......",
            "ouuuo.........",
            "oooo.........."
        ), itemPal)

        tubig = bake(listOf(
            ".....oooo.....",
            ".....ouuo.....",
            ".....oggo.....",
            "....ooccoo....",
            "...occcccco...",
            "..occcwwccco..",
            ".occcwwwwccCo.",
            ".occcccccCCCo.",
            ".occcCCCCccCo.",
            "..ocCCCCCCco..",
            "...oooooooo..."
        ), itemPal)

        banga = bake(listOf(
            "...oooooo...",
            "..ouuuuuuo..",
            "...ouuuuo...",
            ".oouuuuuuoo.",
            "ouuudddduuuo",
            "ouudddddduuo",
            "ouudddddduuo",
            ".ouddddddoo.",
            "..oooooooo.."
        ), mapOf(
            'o' to Color(0xFF140B06),
            'u' to Color(0xFF9C5B34),
            'd' to Color(0xFF6B391E)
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

        lakasIcon = bake(listOf(
            "...oooo...",
            "..orrrro..",
            ".oorrrroo.",
            "orrwrrwrro",
            "orrrrrrrro",
            ".oorrrroo.",
            "..oommoo..",
            "...oooo..."
        ), itemPal)

        bilisIcon = bake(listOf(
            ".....oooo.",
            "...oowwbo.",
            "..owwbbbo.",
            ".owwbbboo.",
            ".oobbbbo..",
            "..obbbo...",
            "...ooo...."
        ), itemPal)

        buhayIcon = bake(listOf(
            ".ooo..ooo.",
            "orwroorwro",
            "orrrrrrrro",
            "orrrrrrrro",
            ".orrrrrro.",
            "..orrrro..",
            "...oro...",
            "....oo...."
        ), itemPal)

        kamayIcon = bake(listOf(
            "...oooo...",
            "..oggggo..",
            ".ogwggwgo.",
            ".oggggggo.",
            "..ogddgo..",
            "...oggo...",
            "..oggggo..",
            "...oooo..."
        ), itemPal)

        mataIcon = bake(listOf(
            "..........",
            "..oooooo..",
            ".owwccwwo.",
            "owwcCCcwwo",
            ".owwccwwo.",
            "..oooooo..",
            ".........."
        ), itemPal)

        kambalIcon = bake(listOf(
            ".ooo..ooo.",
            "oygyooygyo",
            "ogggoogggo",
            "oygyooygyo",
            ".ooo..ooo.",
            ".........."
        ), itemPal)

        kalasagIcon = bake(listOf(
            ".oooooooo.",
            "osssssssso",
            "osSggggSso",
            "osSgddgSso",
            "ossggggsso",
            ".osssssso.",
            "..osssso..",
            "...oooo..."
        ), itemPal)

        siglaIcon = bake(listOf(
            "....oo....",
            "...oyyo...",
            "..oyffyo..",
            ".oorgyrro.",
            "..orrrro..",
            "...orro...",
            "....oo...."
        ), itemPal)

        aralIcon = bake(listOf(
            ".oooooooo.",
            "obbbwwbbbo",
            "obwwccwwbo",
            "obbbccbbbo",
            "obbbccbbbo",
            "oggggggggo",
            ".oooooooo."
        ), itemPal)

        activeSkillIcon = bake(listOf(
            "....oo....",
            "...oggO...".lowercase(),
            "..oggygo..",
            ".oggyyygo.",
            ".oggryggo.",
            "..oggggo..",
            "...oooo..."
        ), itemPal)

        magnet = bake(listOf(
            "..ooo....ooo..",
            ".ossso..ossso.",
            ".orrrroorrrro.",
            ".orrrroorrrro.",
            ".orrrroorrrro.",
            "..orrrrrrrro..",
            "...orrrrrro...",
            "....oooooo...."
        ), itemPal)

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

        bakunawaBody = bake(listOf(
            "......oooo......",
            "....ooggggoo....",
            "..ooorrrrrrroo..",
            ".oorrrRRRRrrroo.",
            "oorrrRRRRRRrrroo",
            "oorrRRRRRRRRrroo",
            "oorrRRRRRRRRrroo",
            ".oorrRRRRRRrroo.",
            "..ooorrrrrrroo..",
            "....ooooooooo..."
        ), mapOf(
            'o' to Color(0xFF14050C),
            'g' to Color(0xFFFFC13B),
            'r' to Color(0xFF8C1935),
            'R' to Color(0xFF520B1E)
        ))

        bakunawaTail = bake(listOf(
            "....oo........",
            "...oggo.......",
            "..ogrrgoo.....",
            ".ogrrrrrro....",
            "ogrrrrrrrrro..",
            ".ogrrrrrro....",
            "..ogrrgoo.....",
            "...oggo.......",
            "....oo........"
        ), mapOf(
            'o' to Color(0xFF14050C),
            'g' to Color(0xFFFFC13B),
            'r' to Color(0xFF8C1935)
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
            'm' to Color(0x0D9CD4BE),
            'M' to Color(0x169CD4BE),
            'd' to Color(0x70040907),
            's' to Color(0x3D040907),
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

        starIcon = bake(listOf(
            "....g....",
            "....y....",
            "..ggyg...",
            "ggyyyyygg",
            ".ggyyyg..",
            "..ggygg..",
            ".gg...gg.",
            "g.......g"
        ), fxPal)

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
        val transformedPal = HashMap<Char, Color>(bp.palette.size)
        val tintCol = skin?.let { Color(it.primaryTintHex) } ?: Color(0xFFFFC13B)
        val accCol = skin?.let { Color(it.accentHex) } ?: Color(0xFFFF5566)

        for ((ch, col) in bp.palette) {
            transformedPal[ch] = when {
                ch == 'o' -> col
                ch in bp.eyeChars -> accCol
                skin != null -> {
                    val mixAmt = when (skin.hornOrWingStyle) {
                        2 -> 0.58f
                        1 -> 0.52f
                        else -> 0.40f
                    }
                    lerp(col, tintCol, mixAmt)
                }
                elite -> lerp(col, Color(0xFFFF4D6D), 0.30f)
                else -> col
            }
        }

        // Transform sprite grid meaningfully for skin/elite silhouettes (horns, halo, crown, shoulder spikes)
        fun mutateGrid(rows: List<String>): List<String> {
            val w = rows.maxOf { it.length }
            val pad = rows.map { it.padEnd(w, '.') }.toMutableList()
            val style = skin?.hornOrWingStyle ?: if (elite) 1 else 0
            if (style == 2) {
                // Celestial/Golden halo crown row added cleanly on top
                val mid = w / 2
                val topRow = CharArray(w) { '.' }
                for (dx in -3..3) {
                    val x = (mid + dx).coerceIn(0, w - 1)
                    topRow[x] = if (dx % 2 == 0) 'g' else 'y'
                }
                transformedPal['g'] = accCol
                transformedPal['y'] = Color.White
                pad.add(0, topRow.concatToString())
            } else if (style == 1) {
                // Cursed/Corrupted extra jagged horn tips
                val q1 = (w * 0.25f).toInt().coerceIn(0, w - 1)
                val q3 = (w * 0.75f).toInt().coerceIn(0, w - 1)
                val topRow = CharArray(w) { '.' }
                topRow[q1] = 'r'; topRow[q3] = 'r'
                transformedPal['r'] = accCol
                pad.add(0, topRow.concatToString())
            }
            return pad
        }

        val created = pair(mutateGrid(bp.frameA), mutateGrid(bp.frameB), transformedPal)
        variantCache[key] = created
        return created
    }

    private fun buildGroundTilesForRealm(realm: RealmTheme): List<ImageBitmap> {
        val c = realm.groundPalette.map { Color(it) }
        val gPal = mapOf(
            'a' to c[0], 'b' to c[1], 'c' to c[2], 'd' to c[3],
            'e' to c[4], 'f' to c[5], 's' to c[6], 't' to c[7]
        )
        return listOf(
            bake(listOf(
                "aaaaaaaaaaaaaaaa", "aaabaaaaaaaaaaaa", "aabaacaaaaaaaaaa", "aaaaaaaaaaaaaaaa",
                "aaaaaaaaaaabaaaa", "aaaaaaaaaaaaaaaa", "aaeeaaaaaaaaaaaa", "aaaaaaaaaaaaaaaa",
                "aaaaaaaaaabaaaaa", "aaaaaaaaaacaabaa", "aaaaaaaaaaaaaaaa", "aaaabaaaaaaaaaaa",
                "aaaaaaaaaaaaaaaa", "aaaaaaaaaaaaebaa", "aaaaaaaaaaaaaaaa", "aaaaaaaaaaaaaaaa"
            ), gPal),
            bake(listOf(
                "aaaaaaaaaaaaaaaa", "aaaaaaaaaaaaaaaa", "aaaaaaabaaaaaaaa", "aaaaaabcbaaaaaaa",
                "aaaaaaaaaaaaaaaa", "aabaaaaaaaaaaaaa", "aaaaaaaaaaaaaaaa", "aaaaaaaaaaaabaaa",
                "aaaaaaaaaaaeaaaa", "aaaaaaaaaaaaaaaa", "aaaaaabaaaaaaaaa", "aaaaaaaaaaaaaaaa",
                "aaaaaaaaaaaaabaa", "aaaaaaaaaaaaaaaa", "aaebaaaaaaaaaaaa", "aaaaaaaaaaaaaaaa"
            ), gPal),
            bake(listOf(
                "aaaaaaaaaaaaaaaa", "aaaeaaaaaaaaaaaa", "aaaaaaaaaaaaaaaa", "aaaaaaaaaaabaaaa",
                "aaaaaaaaaabcaaaa", "aaaaaaaaaaaaaaaa", "aaaaabaaaaaaaaaa", "aaaaaaaaaaaaaaaa",
                "aaaaaaaaaabdaaaa", "aaaaaaaaaaabaaaa", "aaaaaaaaaaaaaaaa", "aaabaaaaaaaaaaaa",
                "aaaebaaaaaaaaaaa", "aaaaaaaaaaaaaaaa", "aaaaaaaaaaaeaaaa", "aaaaaaaaaaaaaaaa"
            ), gPal),
            bake(listOf(
                "aaaaaaaaaaaaaaaa", "aaaaaaaaaaaaabaa", "aaaaaaaaaaaaaaaa", "aaaaeaaaaaaaaaaa",
                "aaabfaaaaaaaaaaa", "aaaaaaaaaaaaaaaa", "aaaaaaaaabaaaaaa", "aaaaaaaaaaaaaaaa",
                "aaabaaaaaaaaaaaa", "aaacbaaaaaaaaaaa", "aaaaaaaaaaaaaaaa", "aaaaaaaaaaaeaaaa",
                "aaaaaaaaaaabaaaa", "aaaaaaaaaaaaaaaa", "aaaaabaaaaaaaaaa", "aaaaaaaaaaaaaaaa"
            ), gPal),
            bake(listOf(
                "aaaaaaaaaaaaaaaa", "aaaaaaaaaaaaaaaa", "aaassaaaaaaaaaaa", "aaastaaaaaaaaaaa",
                "aaaaaaaaaaaaaaaa", "aaaaaaaaaaabaaaa", "aaaaaaaaaaaaaaaa", "aaaeaaaaaaaaaaaa",
                "aaaaaaaaaaaaaaaa", "aaaaaaaaaabcbaaa", "aaaaaaaaaaaaaaaa", "aaaaebaaaaaaaaaa",
                "aaaaaaaaaaaaaaaa", "aaaaaaaaaaaeaaaa", "aaaaaaaaaaaaaaaa", "aaaaaaaaaaaaaaaa"
            ), gPal),
            bake(listOf(
                "aaaaaaaaaaaaaaaa", "aaaaaaaeaaaaaaaa", "aaaaaabfaaaaaaaa", "aaaaaaaaaaaaaaaa",
                "aaaaaaaaaaaabaaa", "aaaaaaaaaaaaaaaa", "aaabaaaaaaaaaaaa", "aaaaaaaaaaaaaaaa",
                "aaaaaaaaaaassaaa", "aaaaaaaaaaaataaa", "aaaaaaaaaaaaaaaa", "aaaaaabaaaaaaaaa",
                "aaaaaacaabaaaaaa", "aaaaaaaaaaaaaaaa", "aaaeaaaaaaaaaaaa", "aaaaaaaaaaaaaaaa"
            ), gPal)
        )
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

internal object FolkloreBlueprints {
    val all: Map<EnemyType, SpriteBlueprint> by lazy { buildBlueprints() }

    private fun buildBlueprints(): Map<EnemyType, SpriteBlueprint> {
        val m = HashMap<EnemyType, SpriteBlueprint>()

        // Tiyanak: small horned feral imp
        m[EnemyType.Tiyanak] = SpriteBlueprint(
            frameA = listOf(
                "..ko......ok..", "..oko....oko..", "..osoooooooso.", ".osssssssssso.",
                ".ossrssssrsso.", ".ossmwwwwmsso.", "..oddddddddo..", ".osddmmmmddso.",
                ".o.dddddddd.o.", "...ddo..odd...", "..ddo....odd..", "..oo......oo.."
            ),
            frameB = listOf(
                "..............", "..ko......ok..", "..oko....oko..", "..osoooooooso.",
                ".osssssssssso.", ".ossrssssrsso.", ".ossmwwwwmsso.", "..oddddddddo..",
                "..sddmmmmdds..", "..oddddddddo..", "...ddo..ddo...", "...oo....oo..."
            ),
            palette = mapOf(
                'o' to Color(0xFF140B0B), 'k' to Color(0xFF692B24), 's' to Color(0xFFD9BC9E),
                'd' to Color(0xFFA6866A), 'r' to Color(0xFFFF2635), 'w' to Color(0xFFFFF5EA), 'm' to Color(0xFF7D232A)
            )
        )

        // Duwende: tiny pointed-hat mound folk with glowing lantern
        m[EnemyType.Duwende] = SpriteBlueprint(
            frameA = listOf(
                ".....oooo.....", "....orrrro....", "...orrRRrro...", "..oorrrrrroo..",
                "..ossswwssso..", "..ossrwwrsso..", "..occcccccco..", ".occddddddcco.",
                ".oy.dddddd.co.", "....ddoodd....", "...ddo..odd...", "...oo....oo..."
            ),
            frameB = listOf(
                "..............", ".....oooo.....", "....orrrro....", "...orrRRrro...",
                "..oorrrrrroo..", "..ossswwssso..", "..ossrwwrsso..", "..occcccccco..",
                "..yccddddddco.", "...dddddddd...", "....ddoodd....", "...oo....oo..."
            ),
            palette = mapOf(
                'o' to Color(0xFF100E0C), 'r' to Color(0xFFD14536), 'R' to Color(0xFF91251B),
                's' to Color(0xFFE6CBA8), 'w' to Color(0xFFFFFFFF), 'c' to Color(0xFF2D6B48),
                'd' to Color(0xFF1E4730), 'y' to Color(0xFFFFD84A)
            )
        )

        // Nuno sa Punso: bearded ancient anthill spirit emerging from earthen punso
        m[EnemyType.Nuno] = SpriteBlueprint(
            frameA = listOf(
                "....oooooo....", "...oggggggo...", "..ogggllgggo..", "..osssoooosso.",
                "..osrsooosrso.", "..owwwwwwwwwo.", ".oowwwwwwwwwoo", ".ouuuuuuuuuuuo",
                "ouudddoooodddo", "ouddddddddduuo", ".oooooooooooo."
            ),
            frameB = listOf(
                "..............", "....oooooo....", "...oggggggo...", "..ogggllgggo..",
                "..osssoooosso.", "..osrsooosrso.", ".oowwwwwwwwwoo", ".ouuuuuuuuuuuo",
                "ouudddoooodddo", "ouddddddddduuo", ".oooooooooooo."
            ),
            palette = mapOf(
                'o' to Color(0xFF120C08), 'g' to Color(0xFF3E6E3B), 'l' to Color(0xFF67A858),
                's' to Color(0xFFC9AA88), 'r' to Color(0xFFFFC13B), 'w' to Color(0xFFE8E2D5),
                'u' to Color(0xFF7A4B2B), 'd' to Color(0xFF4F2E19)
            )
        )

        // Mangkukulam's Familiar: dark hovering stitched doll / spirit crow with glowing hex rune
        m[EnemyType.MangkukulamFamiliar] = SpriteBlueprint(
            frameA = listOf(
                "oo..........oo", "oqoo.oooo.ooqo", ".oqqoppppoqqo.", "..ooppwwppoo..",
                "...opprrppo...", "..ooppppppood.", "..opddqqddpo..", "...oddddddo...",
                "...od.dd.do...", "....o....o...."
            ),
            frameB = listOf(
                "..............", "oo..oooooo..oo", "oqqoppppppoqqo", ".oooppwwppooo.",
                "...opprrppo...", "..ooppppppood.", "...opddqqddpo.", "...oddddddo...",
                "....od.dd.do..", ".....o...o...."
            ),
            palette = mapOf(
                'o' to Color(0xFF0E0814), 'p' to Color(0xFF4C3366), 'd' to Color(0xFF2D1C40),
                'q' to Color(0xFFC06EFF), 'r' to Color(0xFFFF4066), 'w' to Color(0xFFFFE6EE)
            )
        )

        // Bungisngis: broad one-eyed grinning giant with twin tusks
        m[EnemyType.Bungisngis] = SpriteBlueprint(
            frameA = listOf(
                ".....oooooooo.....", "....obbbbbbbbo....", "...obbbwyywbbbo...", "...obbbwrrwbbbo...",
                "...obbbbbbbbbbo...", "..oobwwwbbwwwboo..", "..obwwwwwwwwwbbo..", ".ooddddddddddddoo.",
                "odddbbbbbbbbbbdddo", "oddbbbbbbbbbbbbddo", ".ooddddddddddddoo.", "...odddo..odddo...",
                "...odddo..odddo...", "..ooooo....ooooo.."
            ),
            frameB = listOf(
                "..................", ".....oooooooo.....", "....obbbbbbbbo....", "...obbbwyywbbbo...",
                "...obbbwrrwbbbo...", "...obbbbbbbbbbo...", "..oobwwwbbwwwboo..", "..obwwwwwwwwwbbo..",
                ".ooddddddddddddoo.", "odddbbbbbbbbbbdddo", "oddbbbbbbbbbbbbddo", ".ooddddddddddddoo.",
                "....oddo..oddo....", "....oooo..oooo...."
            ),
            palette = mapOf(
                'o' to Color(0xFF140B08), 'b' to Color(0xFF8C4C38), 'd' to Color(0xFF5C2F21),
                'w' to Color(0xFFFFF5E6), 'y' to Color(0xFFFFCF4A), 'r' to Color(0xFFFF3838)
            )
        )

        // Tikbalang: tall horse-headed beast
        m[EnemyType.Tikbalang] = SpriteBlueprint(
            frameA = listOf(
                "....oo...oo.......", "...ombo.ombo......", "...ombbbbbbo......", "...ombbbybbbbo....",
                "...ommbbbbbbbbo...", "....omddbbbbddo...", "...ooobbbbbbbo....", "..olllbbbbbblllo..",
                "..olbbbbbbbbbbllo.", "..odbbbbbbbbbbddo.", "...oddddddddddo...", "...odddoooooodo...",
                "...oddo....oddo...", "..oddo......oddo..", "..ohho......ohho..", "..oooo......oooo.."
            ),
            frameB = listOf(
                "..................", "....oo...oo.......", "...ombo.ombo......", "...ombbbbbbo......",
                "...ombbbybbbbo....", "...ommbbbbbbbbo...", "....omddbbbbddo...", "...ooobbbbbbbo....",
                "..olllbbbbbblllo..", "..olbbbbbbbbbbllo.", "..odbbbbbbbbbbddo.", "...oddddddddddo...",
                "...odddoooooodo...", "....oddo..oddo....", "....ohho..ohho....", "....oooo..oooo...."
            ),
            palette = mapOf(
                'o' to Color(0xFF140B06), 'm' to Color(0xFF29170E), 'b' to Color(0xFF6E4326),
                'l' to Color(0xFF945E39), 'd' to Color(0xFF472916), 'y' to Color(0xFFFFB82E), 'h' to Color(0xFF1F1B1A)
            )
        )

        // Kapre: massive shadowy giant with glowing eyes & tabako
        m[EnemyType.Kapre] = SpriteBlueprint(
            frameA = listOf(
                "....................ss..", "......oooooooo......s...", ".....obbbbbbbbo....s....",
                "....obbllllllbbo........", "....obblwllwlbbo........", "....obbrllllrbbo........",
                "...oobbbbbbbbbbooo......", "..odbbbbbbbbbbbbddo.....", ".odbbbbbddddbbbbbddo....",
                ".odbbbbddddddbbbbddo....", ".odbbbddddddddbbbcccff..", ".odbbbddddddddbbbcccfy..",
                ".oobbbddddddddbbboooo...", "..ooddddddddddddoo......", "...oddddddddddddo.......",
                "...oddddooooodddo.......", "...odddo....odddo.......", "..oodddo....odddoo......",
                "..oooooo....oooooo......"
            ),
            frameB = listOf(
                "...................s....", "......oooooooo......s...", ".....obbbbbbbbo.....s...",
                "....obbllllllbbo........", "....obblwllwlbbo........", "....obbrllllrbbo........",
                "...oobbbbbbbbbbooo......", "..odbbbbbbbbbbbbddo.....", ".odbbbbbddddbbbbbddo....",
                ".odbbbbddddddbbbbddo....", ".odbbbddddddddbbbcccfy..", ".odbbbddddddddbbbcccff..",
                ".oobbbddddddddbbboooo...", "..ooddddddddddddoo......", "...oddddddddddddo.......",
                "...oddddooooodddo.......", "....odddo..odddo........", "....odddo..odddo........",
                "....ooooo..ooooo........"
            ),
            palette = mapOf(
                'o' to Color(0xFF0A0908), 'd' to Color(0xFF211C18), 'b' to Color(0xFF362E27),
                'l' to Color(0xFF4D4239), 'r' to Color(0xFFFF6624), 'w' to Color(0xFFFFE1A8),
                'c' to Color(0xFF7A4B2A), 'f' to Color(0xFFFF961F), 'y' to Color(0xFFFFE875), 's' to Color(0xFF8C96A0)
            )
        )

        // Manananggal: winged severed torso
        m[EnemyType.Manananggal] = SpriteBlueprint(
            frameA = listOf(
                "ooo................ooo", "owWooo...oooo...oooWwo", ".owwWwoohhhhhhoowWwwwo",
                ".owwwWohsssssshoWwwwo.", "..owwwhskssskshwwwo...", "...ooohssrrrsshooo....",
                "......ottttttto.......", "......ottttttto.......", ".......oggoggo........",
                ".......og.o.go........", "......og..g..o........", "......o...o..........."
            ),
            frameB = listOf(
                ".........oooo.........", "........ohhhho........", ".......ohssssho.......",
                "...ooooohsksskhhooo...", "..owwWwwhssrrrswwWwo..", ".owwWwwwottttttwwWwwo.",
                ".owwooo.otttttt.ooowwo", ".oo.....oggoggo.....oo", "........og.o.go.......",
                "........o..g..o.......", "...........o..........", "......................"
            ),
            palette = mapOf(
                'o' to Color(0xFF120612), 'w' to Color(0xFF331438), 'W' to Color(0xFF522359),
                'h' to Color(0xFF1B141E), 's' to Color(0xFFE5BEBE), 'r' to Color(0xFFD92B3E),
                't' to Color(0xFF8C2140), 'g' to Color(0xFFB52B52), 'k' to Color(0xFF1A0E14)
            )
        )

        // Sigbin: horned crimson-black shadow hound
        m[EnemyType.Sigbin] = SpriteBlueprint(
            frameA = listOf(
                "....gg......oo........", "...oggo....oggo.......", "...ogdro..ogdro.......",
                "....oorrooorro........", "....orrrrrrrrro.......", "....orycrrrrryco......",
                "...oorrrrrrrrrrro.....", "..orrrwwwwrrrrrrro....", ".orrrddrrddddddrrro...",
                "oddddddrrdddddddddrr..", "oodddddddddddddddddro.", "..oodddoooooodddddoo..",
                "..oddo........odddo...", ".odddo........odddo...", ".oggdo........oggdo...",
                ".oooo..........oooo..."
            ),
            frameB = listOf(
                "......................", "....gg......oo........", "...oggo....oggo.......",
                "...ogdro..ogdro.......", "....oorrooorro........", "....orrrrrrrrro.......",
                "....orycrrrrryco......", "...oorrrrrrrrrrro.....", "..orrrwwwwrrrrrrro....",
                ".orrrddrrddddddrrro...", "oddddddrrdddddddddrr..", "oodddddddddddddddddro.",
                "...oodddoooooddddoo...", "...odddo....odddo.....", "...oggdo....oggdo.....",
                "...oooo......oooo....."
            ),
            palette = mapOf(
                'o' to Color(0xFF0A050B), 'k' to Color(0xFF211020), 'd' to Color(0xFF47152B),
                'r' to Color(0xFF8C1E3F), 'g' to Color(0xFFFFC13B), 'y' to Color(0xFFFFF099),
                'w' to Color(0xFFFFEFE6), 'c' to Color(0xFFFF4252)
            )
        )

        // Batibat: wide nightmare spirit shrouded in heavy dark mist
        m[EnemyType.Batibat] = SpriteBlueprint(
            frameA = listOf(
                "....oooooooooo....", "..oobbbbbbbbbboo..", ".obbbccccccccbbbo.",
                ".obbcddddddddcbbo.", ".obbcdccccccdcbbo.", "oobbcddggggddcbboo",
                "obbbddddddddddddbo", "obbbddddddddddddbo", ".obbdddddddddddbbo",
                "..oobddddddddbboo.", "...ooccccccccoo...", "..occ.cc..cc.cco..",
                "..oo..oo..oo..oo.."
            ),
            frameB = listOf(
                "..................", "....oooooooooo....", "..oobbbbbbbbbboo..",
                ".obbbccccccccbbbo.", ".obbcddddddddcbbo.", ".obbcdccccccdcbbo.",
                "oobbcddggggddcbboo", "obbbddddddddddddbo", ".obbdddddddddddbbo",
                "..oobddddddddbboo.", "...ooccccccccoo...", "...oc.cc..cc.co...",
                "...o..oo..oo..o..."
            ),
            palette = mapOf(
                'o' to Color(0xFF0B0A14), 'b' to Color(0xFF262B45), 'd' to Color(0xFF171A2B),
                'c' to Color(0xFF5674A6), 'g' to Color(0xFF9DF7FF)
            )
        )

        // Aswang: hunched dark ghoul
        m[EnemyType.Aswang] = SpriteBlueprint(
            frameA = listOf(
                "....ooooooo.....", "...ohhhhhhho....", "..ohhhssshhho...", "..ohhsrwsrwho...",
                "..ohhssssssho...", "...ohswwwwsho...", "..ooooddddoooo..", ".ocdddddddddc...",
                ".oc.ddddddd.co..", ".o..ddddddd..o..", "....ddt.tdd.....", "...odd...ddo....",
                "...ddo...odd....", "..ooo.....ooo..."
            ),
            frameB = listOf(
                "................", "....ooooooo.....", "...ohhhhhhho....", "..ohhhssshhho...",
                "..ohhsrwsrwho...", "..ohhssssssho...", "...ohswwwwsho...", "..ooooddddoooo..",
                "..cddddddddcco..", "..o.ddddddd..o..", "....ddddddd.....", "....ddt.tdd.....",
                "...ddo...ddo....", "...ooo...ooo...."
            ),
            palette = mapOf(
                'o' to Color(0xFF0E0814), 'h' to Color(0xFF1E132B), 's' to Color(0xFF5C347D),
                'd' to Color(0xFF3A1D52), 'c' to Color(0xFF8F66B0), 'r' to Color(0xFFFF3842),
                'w' to Color(0xFFF5EFE6), 't' to Color(0xFF281736)
            )
        )

        // Balbal: clawed gaunt undead prowler
        m[EnemyType.Balbal] = SpriteBlueprint(
            frameA = listOf(
                "....oooooo....", "...osssssso...", "..ossrwwrsso..", "..ossswwssso..",
                "...ossrrsso...", "..oobbbbbbboo.", ".obbdddddddbbo", "obb.ddddddd.bo",
                "ow..ddddddd.wo", "....ddo.odd...", "...ddo...odd..", "..ooo.....ooo."
            ),
            frameB = listOf(
                "..............", "....oooooo....", "...osssssso...", "..ossrwwrsso..",
                "..ossswwssso..", "...ossrrsso...", "..oobbbbbbboo.", ".obbdddddddbbo",
                "..b.ddddddd.b.", "..w.ddddddd.w.", "....ddo.odd...", "...ooo...ooo.."
            ),
            palette = mapOf(
                'o' to Color(0xFF0B100E), 's' to Color(0xFF8DA69B), 'r' to Color(0xFFFF384C),
                'w' to Color(0xFFFFFFFF), 'b' to Color(0xFF42544D), 'd' to Color(0xFF25302C)
            )
        )

        // Berbalang: astral teleporting phantom with spirit wings
        m[EnemyType.Berbalang] = SpriteBlueprint(
            frameA = listOf(
                "oo..........oo", "ocoo.oooo.ooco", ".occoddddocco.", "..oodsssssdoo.",
                "...osccccso...", "...osssssso...", "..ooddddddoo..", ".ocddddddddco.",
                ".o..dddddd..o.", "....dd..dd....", "...cc....cc..."
            ),
            frameB = listOf(
                "..............", "oo..oooooo..oo", "occo.dddd.occo", ".ooodsssssdooo",
                "...osccccso...", "...osssssso...", "..ooddddddoo..", "..cddddddddc..",
                "..o.dddddd.o..", "....dd..dd....", "....cc..cc...."
            ),
            palette = mapOf(
                'o' to Color(0xFF080D16), 'd' to Color(0xFF222A4A), 's' to Color(0xFFC2D4F2),
                'c' to Color(0xFF4AF2D8)
            )
        )

        // Engkanto
        m[EnemyType.Engkanto] = SpriteBlueprint(
            frameA = listOf(
                ".....oggggo.....", "....oggyyggo....", "....oooooooo....", "....osssssso....",
                "....osesesso....", "....osssssso....", "...ooccccccoo...", "..occcddddccco..",
                "..occddddddcco..", "..ocddddddddco..", "...ooddddddoo...", "...odddkkdddo...",
                "..oodddkkdddoo..", "..oddkkddkkddo..", "..o..o....o..o.."
            ),
            frameB = listOf(
                "................", ".....oggggo.....", "....oggyyggo....", "....oooooooo....",
                "....osssssso....", "....osesesso....", "....osssssso....", "...ooccccccoo...",
                "..occcddddccco..", "..occddddddcco..", "..ocddddddddco..", "...ooddddddoo...",
                "...odddkkdddo...", "...oddkddkddo...", "...o..o..o..o..."
            ),
            palette = mapOf(
                'o' to Color(0xFF0A1718), 'g' to Color(0xFFFFCF4A), 'y' to Color(0xFFFFF2A6),
                's' to Color(0xFFD8F5EE), 'e' to Color(0xFF4AF2E0), 'c' to Color(0xFF28A699),
                'd' to Color(0xFF16615B), 'k' to Color(0xFF0F403D)
            )
        )

        // Sarangay
        m[EnemyType.Sarangay] = SpriteBlueprint(
            frameA = listOf(
                "oo..................oo", "owwo..............owwo", ".owhho..oooooo..ohhwwo",
                "..owwhhobbbbbboohwwwo.", "...oooobllllllbooooo..", ".....oobllrrllboo.....",
                "....oobllllllllboo....", "...oobbbllllllbbboo...", "...oobbbbbggbbbbboo...",
                "..oobllbbbbbbbbllboo..", ".oollbbddddddddbblloo.", ".oobbddddddddddddbboo.",
                ".oobbddddggggddddbboo.", "..oo.dddddddddddd.oo..", ".....ddddooooooddd....",
                "....odddo.....odddo...", "....okkko.....okkko...", "....ooooo.....ooooo..."
            ),
            frameB = listOf(
                "......................", "oo..................oo", "owwo..............owwo",
                ".owhho..oooooo..ohhwwo", "..owwhhobbbbbboohwwwo.", "...oooobllllllbooooo..",
                ".....oobllrrllboo.....", "....oobllllllllboo....", "...oobbbllllllbbboo...",
                "...oobbbbbggbbbbboo...", "..oobllbbbbbbbbllboo..", ".oollbbddddddddbblloo.",
                ".oobbddddddddddddbboo.", ".oobbddddggggddddbboo.", "..oo.dddddddddddd.oo..",
                ".....ddddooooooddd....", ".....okko.....okko....", ".....oooo.....oooo...."
            ),
            palette = mapOf(
                'o' to Color(0xFF120608), 'w' to Color(0xFFF5ECD8), 'h' to Color(0xFFBFA888),
                'b' to Color(0xFF5E221E), 'l' to Color(0xFF8C352E), 'd' to Color(0xFF3B1312),
                'g' to Color(0xFFFFC94A), 'r' to Color(0xFFFF4224), 'k' to Color(0xFF211717)
            )
        )

        // Berberoka
        m[EnemyType.Berberoka] = SpriteBlueprint(
            frameA = listOf(
                "......oooooooooo......", "....oommmhhhhmmmoo....", "...ommmllllllllmmmo...",
                "..ommlssllggllsslrmo..", "..omllssssssssssllmo..", ".oolsswwsssssswwssloo.",
                ".oohsswwsssssswwsshoo.", "oohlsssssssssssssslhoo", "oohlssddddddddddsslhoo",
                "oollllddddddddddlllloo", ".ollllddddddddddllllo.", "..ooooddddddddddoooo..",
                "....oodddooooodddo....", "...oodddo.....odddo...", "...ollllo.....ollllo..",
                "...oooooo.....oooooo.."
            ),
            frameB = listOf(
                "......................", "......oooooooooo......", "....oommmhhhhmmmoo....",
                "...ommmllllllllmmmo...", "..ommlssllggllsslrmo..", "..omllssssssssssllmo..",
                ".oolsswwsssssswwssloo.", ".oohsswwsssssswwsshoo.", "oohlsssssssssssssslhoo",
                "oohlssddddddddddsslhoo", "oollllddddddddddlllloo", ".ollllddddddddddllllo.",
                "..ooooddddddddddoooo..", "....oodddooooddddo....", "....ollllo..ollllo....",
                "....oooooo..oooooo...."
            ),
            palette = mapOf(
                'o' to Color(0xFF071210), 's' to Color(0xFF174A43), 'l' to Color(0xFF287A6D),
                'h' to Color(0xFF45A894), 'm' to Color(0xFF2E5E2E), 'g' to Color(0xFFFFCF4A),
                'w' to Color(0xFFF5EED8), 'd' to Color(0xFF0F302B), 'r' to Color(0xFFFF4238)
            )
        )

        // BOSS 1: Bakunawa
        m[EnemyType.Bakunawa] = SpriteBlueprint(
            frameA = listOf(
                ".gg..........................gg.", "oggyo........oooo..........oyggo",
                ".oggro......ogyygo........orrgo.", "..ogrrooo..ooggggoo...oooorrro..",
                "...orrrrrroorrrrrrrooorrrrrro...", "..oorrllrrrrrrrrrrrrrrrrllrrroo.",
                ".oorrrlrrrrrrrrrrrrrrrrrrlrrroo.", "ccorrrryygrrrrrrrrrrrrgryyrrrocc",
                ".oorrrryttrrrrrrrrrrrrttyrrrroo.", "..oorrrllllrrrrrrrrrrllllrrroo..",
                "...orrrrrrrRRRRRRRRRRrrrrrrro...", "..oorrrrwwwwRRRRRRRRwwwwrrrroo..",
                "..orrrrrw..wwRRRRRRww..wrrrrro..", "...orrrr.....wwRRww.....rrrro...",
                "...ccorrr..............rrrocc...", ".....oorrrooooooooooorrroo......",
                ".......ooooooooooooooooo........"
            ),
            frameB = listOf(
                "gg............................gg", "oggyo........oooo..........oyggo",
                ".oggro......ogyygo........orrgo.", "..ogrrooo..ooggggoo...oooorrro..",
                "...orrrrrroorrrrrrrooorrrrrro...", "..oorrllrrrrrrrrrrrrrrrrllrrroo.",
                ".oorrrlrrrrrrrrrrrrrrrrrrlrrroo.", "ccorrrryygrrrrrrrrrrrrgryyrrrocc",
                ".oorrrryttrrrrrrrrrrrrttyrrrroo.", "..oorrrllllrrrrrrrrrrllllrrroo..",
                "...orrrrrrrRRRRRRRRRRrrrrrrro...", "..oorrrrwwwwRRRRRRRRwwwwrrrroo..",
                "..orrrrrwwwwRRRRRRRRwwwwrrrrro..", "..oorrrrrRRRRRyyRRRRRrrrrrrroo..",
                "...ccoorrrRRyyyyyyRRrrroocc.....", ".....oorrrroooooooooorrroo......",
                ".......ooooooooooooooooo........"
            ),
            palette = mapOf(
                'o' to Color(0xFF14050C), 'r' to Color(0xFF9E1838), 'R' to Color(0xFF590B20),
                'l' to Color(0xFFD92E54), 'g' to Color(0xFFFFC13B), 'y' to Color(0xFFFFF3B0),
                'w' to Color(0xFFFFF6E6), 't' to Color(0xFFFF4252), 'c' to Color(0xFF4AF2D8)
            )
        )

        // BOSS 2: Maria Makiling (Mountain Guardian Diwata with antler vine crown & emerald robes)
        m[EnemyType.MariaMakiling] = SpriteBlueprint(
            frameA = listOf(
                "...gg............gg...", "..olgo...oooo...oglo..", "...ollooohhhhooollo...",
                "....oohhhhhhhhhhoo....", ".....ohssssssssho.....", ".....ohsscsssssho.....",
                "....oohsssssssshoo....", "...ogggllllllllgggo...", "..olllggddddddgglllo..",
                ".ollggddddddddddggllo.", ".oggddddddddddddddggo.", ".o.dddddddddddddddd.o.",
                "...dddddddggddddddd...", "..oddddddddddddddddo..", "..oddddddo..oddddddo..",
                "..ooooooo....ooooooo.."
            ),
            frameB = listOf(
                "......................", "...gg............gg...", "..olgo...oooo...oglo..",
                "...ollooohhhhooollo...", "....oohhhhhhhhhhoo....", ".....ohssssssssho.....",
                ".....ohsscsssssho.....", "....oohsssssssshoo....", "...ogggllllllllgggo...",
                "..olllggddddddgglllo..", ".ollggddddddddddggllo.", "..ogddddddddddddddgo..",
                "...dddddddggddddddd...", "...dddddddddddddddd...", "..oddddddo..oddddddo..",
                "..ooooooo....ooooooo.."
            ),
            palette = mapOf(
                'o' to Color(0xFF0A140F), 'g' to Color(0xFFFFCF4A), 'l' to Color(0xFF43A867),
                'h' to Color(0xFF1A2920), 's' to Color(0xFFF5D7BE), 'c' to Color(0xFF4AF2D8),
                'd' to Color(0xFF1E5C3A)
            )
        )

        // BOSS 3: Sarimanok Guardian (Iridescent mythical sky-bird with wide wings & rainbow tail crest)
        m[EnemyType.SarimanokGuardian] = SpriteBlueprint(
            frameA = listOf(
                "oo........oo........oo", "oroo.....oggo.....ooro", ".orroo..oggygo..oorro.",
                "..orrrooggggggoorrro..", "..obbboggrwwrggobbbo..", "...obbgggrrrrrgggbo...",
                "....ooogggggggggooo...", "....occccggggcccco....", "...occcccddddccccco...",
                "....oocccddddcccoo....", ".....orrddddddrrro....", "....orrgddddddgrrro...",
                "....og..dd..dd..go....", "........oo..oo........"
            ),
            frameB = listOf(
                "......................", ".........oooo.........", "oo......oggggo......oo",
                "orroo...oggygo...oorro", ".orrroooggggggooorrro.", "..obbboggrwwrggobbbo..",
                "...obbgggrrrrrgggbo...", "....occccggggcccco....", "...occcccddddccccco...",
                "....oocccddddcccoo....", ".....orrddddddrrro....", ".....or.dddddd.ro.....",
                "........dd..dd........", "........oo..oo........"
            ),
            palette = mapOf(
                'o' to Color(0xFF14080C), 'g' to Color(0xFFFFCF4A), 'y' to Color(0xFFFFF4B8),
                'r' to Color(0xFFE63946), 'b' to Color(0xFF4FB3FF), 'c' to Color(0xFF4AF2D8),
                'd' to Color(0xFF8C1D40), 'w' to Color(0xFFFFFFFF)
            )
        )

        // BOSS 4: Apolaki's Trial (Solar Warrior God with radiant crown & blazing spear)
        m[EnemyType.ApolakiTrial] = SpriteBlueprint(
            frameA = listOf(
                "....gg...oooo...gg....", "...oyygoooooooogyyo...", "....ogggyyyyyygggo....",
                ".....oossssssssoo.....", ".....ossyyssyysso.....", "...oooggssssssggooo...",
                "..orrrgggggggggggrro..", ".orrggggddddddggggrro.", "yyyrgggddddddddgggrrro",
                ".oorggddddddddddggroo.", "...oooddddddddddooo...", "....oodddoooodddo.....",
                "...odddo......odddo...", "...ogggo......ogggo...", "...oooo........oooo..."
            ),
            frameB = listOf(
                ".....gg..oooo..gg.....", "...oyygoooooooogyyo...", "....ogggyyyyyygggo....",
                ".....oossssssssoo.....", ".....ossyyssyysso.....", "...oooggssssssggooo...",
                "..orrrgggggggggggrro..", ".orrggggddddddggggrro.", "yyyrgggddddddddgggrrro",
                ".oorggddddddddddggroo.", "...oooddddddddddooo...", "....oodddoooodddo.....",
                "....oddo......oddo....", "....oggo......oggo....", "....oooo......oooo...."
            ),
            palette = mapOf(
                'o' to Color(0xFF140A05), 'g' to Color(0xFFFFC13B), 'y' to Color(0xFFFFF4B8),
                's' to Color(0xFFC98A63), 'r' to Color(0xFFD71921), 'd' to Color(0xFF591414)
            )
        )

        // BOSS 5: The Ancient Aswang (Primordial Eclipse Horror with huge wings, horns & shadow shroud)
        m[EnemyType.AncientAswang] = SpriteBlueprint(
            frameA = listOf(
                "oo.....gg....gg.....oo", "owoo...ogooooogo..oowo", ".owwo..ohhhhhhho.owwo.",
                ".owwwoohssrrssshoowwo.", "..owwwhsswwwwsshhwwo..", "...ooohddddddddhooo...",
                "...oorrddddddddrroo...", "..orrddddggggddddrro..", "..or.dddddddddddd.ro..",
                ".....ddddoooooodd.....", "....odddo....odddo....", "...odddo......odddo...",
                "...oooo........oooo..."
            ),
            frameB = listOf(
                ".......gg....gg.......", "oo.....ogooooogo....oo", "owoo...ohhhhhhho..oowo",
                ".owwwoohssrrssshoowwo.", "..owwwhsswwwwsshhwwo..", "...ooohddddddddhooo...",
                "...oorrddddddddrroo...", "..orrddddggggddddrro..", "...r.dddddddddddd.r...",
                ".....ddddoooooodd.....", ".....oddo....oddo.....", "....odddo....odddo....",
                "....oooo......oooo...."
            ),
            palette = mapOf(
                'o' to Color(0xFF0A030B), 'w' to Color(0xFF3A1242), 'h' to Color(0xFF1C0C24),
                's' to Color(0xFF7B44A8), 'd' to Color(0xFF361242), 'r' to Color(0xFFFF2442),
                'g' to Color(0xFFFFCF4A)
            )
        )

        return m
    }
}
