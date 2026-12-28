package com.example.tamo.character

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.tamo.ui.*
import kotlin.math.*

/** The same metre-scale bind pose is used by Blender, the coach and the companion. */
internal val industrialRestPose:BodyPose by lazy {
    val hips=V3(0f,.94f,0f);val shoulders=V3(0f,1.45f,0f)
    val hands=listOf(V3(-.34f,.94f,.04f),V3(.34f,.94f,.04f))
    val feet=listOf(V3(-.18f,.07f,.04f),V3(.18f,.07f,.04f))
    BodyPose(hips,shoulders,V3(0f,1.7f,0f),
        (0..1).map{i->joint(shoulders+X*(if(i==0)-.25f else .25f),hands[i],.26f,.26f,Z*-1f)},hands,
        (0..1).map{i->joint(hips+X*(if(i==0)-.15f else .15f),feet[i],.45f,.45f,Z)},feet)
}

internal fun industrialFinish(color:Color):Color {
    // Preserve the signal hue; all other wardrobe patterns become neutral finishes.
    if(color.red>color.green*1.65f&&color.red>color.blue*1.55f&&color.red>.25f) {
        val light=(color.red/.843f).coerceIn(.30f,1f)
        return Color(.843f*light,.098f*light,.129f*light,color.alpha)
    }
    val value=(color.red*.2126f+color.green*.7152f+color.blue*.0722f).coerceIn(.035f,.94f)
    return Color(value,value,value,color.alpha)
}

/** Shared boundary vertices must choose the same skinning pair on both faces. */
internal fun industrialVertexBone(part:Int,point:V3):Int=when(part) {
    2,6->if(point.y<=industrialPivots[6].y+.05f)6 else 2
    3,7->if(point.y<=industrialPivots[7].y+.05f)7 else 3
    4,8->if(point.y<=industrialPivots[8].y+.05f)8 else 4
    5,9->if(point.y<=industrialPivots[9].y+.05f)9 else 5
    else->part
}

internal fun industrialWardrobe(look:CharacterAppearance):AthleteWardrobe {
    val fullCostume=look.costume!=CostumeStyle.None
    val covered=look.hasCoveredHair()
    return AthleteWardrobe(
        skin=industrialFinish(look.skin.color),top=industrialFinish(look.topColor.color),
        bottom=industrialFinish(look.bottomColor.color),hair=industrialFinish(look.hairColor.color),
        shoe=industrialFinish(look.shoeColor.color),sole=AthleteMaterials.sole,ink=industrialFinish(look.eyes.color),
        sleeveCoverage=if(fullCostume||look.top==TopStyle.Hoodie||look.top==TopStyle.Sweatshirt)1f else if(look.top==TopStyle.Tee).32f else 0f,
        legCoverage=if(fullCostume||look.bottom!=BottomStyle.Shorts)1f else .48f,
        midriff=!fullCostume&&look.type==CharacterType.Female&&look.top==TopStyle.Tank,
        hairMode=if(look.headwear==Headwear.RustedHelm || look.headwear==Headwear.None&&look.costume.isArmor()&&look.helmetVisible)"short" else when(look.hair){
            HairStyle.Ponytail->"ponytail";HairStyle.Bun->"bun";HairStyle.Bob->"bob";HairStyle.Long->"long"
            HairStyle.Crop->"crop";HairStyle.Swept->"swept";HairStyle.Fade->"short"
            HairStyle.Buzz->"buzz";HairStyle.Quiff->if(covered)"buzz" else "quiff"
            HairStyle.Mohawk->if(covered)"buzz" else "mohawk"
            HairStyle.SpaceBuns->if(covered)"buzz" else "spacebuns"
            HairStyle.TwinBraids->if(covered)"coveredBraids" else "braids"
            HairStyle.WavyLob->if(covered)"coveredWavy" else "wavy"
            HairStyle.CurlyTop->if(covered)"buzz" else "curlytop"
            HairStyle.TopKnot->if(covered)"buzz" else "topknot"
            HairStyle.HighPuff->if(covered)"buzz" else "highpuff"
            HairStyle.SideBraid->if(covered)"coveredSideBraid" else "sidebraid"
            HairStyle.Curtains->if(covered)"coveredCurtains" else "curtains"
        },skinning=true,
    )
}

/** Offline 3D wardrobe adapter. Atlas patterns remain the source of owned cosmetic
 * identity, but they are applied to the full-volume shared mannequin instead of
 * replacing its anatomy with a flat pixel relief. Accessories are closed solids.
 */
internal fun buildIndustrialCharacterMesh(appearance:CharacterAppearance,atlas:CharacterAtlas):CharacterMesh {
    val look=appearance.withType(appearance.type)
    val style=industrialWardrobe(look)
    val variant=if(look.type==CharacterType.Male)ExerciseAthleteVariant.Male else ExerciseAthleteVariant.Female
    val b=MeshBuilder(economical=true)
    val e=DemoExercises.first{it.name=="Bodyweight squat"}
    buildRoundedExerciseAthlete(b,e,industrialRestPose,0f,Y,Z,false,variant,wardrobe=style)
    if(look.top==TopStyle.Hoodie&&look.costume==CostumeStyle.None) {
        val start=b.faces.size
        b.ball(V3(0f,1.48f,-.085f),V3(.12f,.115f,.065f),style.top,rings=5,sides=12)
        for(i in start until b.faces.size)b.faces[i]=b.faces[i].copy(attachment=1)
    }
    val pixels=atlas.pixels(characterSlices(look)).colors
    val patterned=look.costume!=CostumeStyle.None||look.shopTop!=ShopTop.None||look.shopBottom!=ShopBottom.None||look.shopShoes!=ShopShoes.None
    fun sample(point:V3,bone:Int,fallback:Color):Color {
        val freeDetail = look.costume==CostumeStyle.None &&
            ((bone==1 && look.shopTop==ShopTop.None && look.top==TopStyle.ZipVest && point.z>0f) ||
                (bone in setOf(4,5,8,9) && look.shopBottom==ShopBottom.None && look.bottom==BottomStyle.TrackPants))
        if(!patterned && !freeDetail)return fallback
        val side=if(bone in setOf(2,4,6,8,10))-1 else 1
        val (px,py)=when(bone) {
            1 -> (40f+point.x/.25f*14f) to (56f+(1.45f-point.y)/.51f*33f)
            2,3,6,7 -> (40f+side*16f+(point.x-side*.32f)*25f) to (64f+(1.45f-point.y)/.51f*30f)
            4,5,8,9,10,11 -> (if(look.bottom==BottomStyle.TrackPants && look.shopBottom==ShopBottom.None)
                40f+point.x/.24f*13f else 40f+side*7f+(point.x-side*.18f)*35f) to (89f+(.94f-point.y)/.87f*20f)
            else->return fallback
        }
        val x=px.roundToInt().coerceIn(0,79);val y=py.roundToInt().coerceIn(0,111)
        val color=pixels[y*80+x]
        return if(color==0)fallback else industrialFinish(Color(color))
    }
    val values=ArrayList<Float>(160_000)
    fun vertex(v:V3,n:V3,c:Color,bone:Int) {
        values.add(v.x);values.add(v.y);values.add(v.z)
        values.add(n.x);values.add(n.y);values.add(n.z)
        values.add(c.red);values.add(c.green);values.add(c.blue);values.add(bone.toFloat())
    }
    for(f in b.faces) {
        val bone=f.attachment.coerceIn(0,11)
        val garment=f.color==style.top||f.color==style.bottom||bone in 10..11&&f.color==style.shoe
        for(i in 1 until f.vertices.lastIndex)for(j in intArrayOf(0,i,i+1)) {
            val v=f.vertices[j];val n=f.normals?.get(j)?:polygonNormal(f.vertices)
            vertex(v,n,if(garment)sample(v,bone,f.color) else f.color,industrialVertexBone(bone,v))
        }
    }
    val accessoryGroups=characterSlices(look).groupBy {
        val key=characterAtlasKeys.getValue(it.resource)
        when {
            key.startsWith("cos_hat_")||key.startsWith("cos_armorhelm_")->"headwear"
            key.startsWith("cos_face_")||key.startsWith("character_accessory_")->"facewear"
            key.startsWith("cos_back_")||key.startsWith("cos_armorback_")->"back"
            else->"none"
        }
    }.filterKeys{it!="none"}
    for((group,slices) in accessoryGroups) {
        val source=atlas.pixels(slices)
        val legacy=buildCharacterMesh(source.colors,source.attachments)
        val v=legacy.vertices
        val bone=if(group=="back")1 else 0
        fun mapped(x:Float,y:Float,z:Float):V3 {
            val px=x*56+40;val py=112-y*56
            val headWidth=if(look.type==CharacterType.Male).71f else .65f
            return when(group) {
                "headwear"->V3((px-40.5f)*.0055f*headWidth,1.67f+(42.3f-py)*.0068f,z*1.47f)
                "facewear"->V3((px-40.5f)*.0055f*headWidth,1.689f+(39.5f-py)*.0062f,.103f+z*.07f)
                else->V3((px-40)*.012f,1.45f+(64-py)*(if(py<64).009f else .024f),-.17f-z*.65f)
            }
        }
        for(i in v.indices step 30) {
            val normal=V3(v[i+3],v[i+4],if(bone==1)-v[i+5] else v[i+5]).unit()
            val color=industrialFinish(Color(v[i+6],v[i+7],v[i+8]))
            for(k in 0..2) {val j=i+k*10;vertex(mapped(v[j],v[j+1],v[j+2]),normal,color,bone)}
            if(v[i+5]>.5f)for(k in intArrayOf(2,1,0)) {
                val j=i+k*10
                vertex(mapped(v[j],v[j+1],-v[j+2]),normal*-1f,color,bone)
            }
        }
    }
    return CharacterMesh(values.toFloatArray(),industrial=true)
}
