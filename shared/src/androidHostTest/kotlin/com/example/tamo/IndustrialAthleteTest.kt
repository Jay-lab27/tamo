package com.example.tamo

import com.example.tamo.character.*
import com.example.tamo.ui.*
import java.io.File
import kotlin.math.*
import kotlin.test.*

class IndustrialAthleteTest {
    private fun atlas()=CharacterAtlas.decode(File("src/commonMain/composeResources/files/character.atlas").readBytes())
    private fun faces(type:CharacterType):List<Face> {
        val look=CharacterAppearance.starter(type)
        return MeshBuilder(economical=true).also{b->buildRoundedExerciseAthlete(b,DemoExercises.first{it.name=="Bodyweight squat"},industrialRestPose,0f,Y,Z,false,
            if(type==CharacterType.Male)ExerciseAthleteVariant.Male else ExerciseAthleteVariant.Female,wardrobe=industrialWardrobe(look))}.faces
    }

    @Test fun referenceBodiesUseFlatPlanesAndAttachedTechnicalGuides() {
        for(type in CharacterType.entries) {
            val mesh=faces(type)
            assertTrue(mesh.any{it.technical})
            assertTrue(mesh.filterNot{it.technical}.all{f->val n=f.normals; f.vertices.size==3 && n!=null && n.all{it==n.first()}})
            assertTrue(mesh.filter{it.technical}.all{it.attachment in 0..11})
            val head=mesh.filter{it.attachment==0&&it.group==0}.flatMap{it.vertices}
            assertTrue(head.maxOf{it.x}-head.minOf{it.x}<.24f,"Reference head must keep adult proportions")
            val starter=CharacterAppearance.starter(type)
            val bare=buildIndustrialCharacterMesh(starter,atlas())
            val glasses=buildIndustrialCharacterMesh(starter.copy(faceWear=FaceWear.RoundFrames),atlas()).vertices
            assertTrue(glasses.size>bare.vertices.size)
            for(i in bare.vertices.size until glasses.size step 10) {
                assertTrue(glasses[i+2] in .09f.. .115f,"Facewear must follow the smaller facial planes")
                assertTrue(abs(glasses[i])<.14f,"Facewear must fit the reference head width")
            }
        }
        val custom=CharacterAppearance.starter(CharacterType.Male).copy(skin=CharacterTone.Clay)
        assertEquals(CharacterTone.Clay,custom.withType(CharacterType.Female).skin)
    }

    @Test fun exportCameraEnvelopesForOfflineLoading() {
        val values=DemoExercises.map{e->
            val bounds=calculateModelBounds(e)
            if(System.getenv("TAMO_REGENERATE_BOUNDS")!="1")BakedExerciseBounds.forExercise(e.name)?.let{assertEquals(bounds,it,"${e.name}: regenerate baked envelope after geometry changes")}
            val floats=listOf(bounds.minimum.x,bounds.minimum.y,bounds.minimum.z,bounds.maximum.x,bounds.maximum.y,bounds.maximum.z)
            "{\"exercise\":\""+e.name.replace("\"","\\\"")+"\",\"bounds\":"+floats.joinToString(",","[","]")+"}"
        }
        File("../output/industrial/authoring").apply{mkdirs()}.resolve("camera-bounds.json").writeText(values.joinToString(",","[","]"))
    }

    @Test fun bundledCameraEnvelopesCoverEveryBuiltInExercise() {
        DemoExercises.forEach{e->assertNotNull(BakedExerciseBounds.forExercise(e.name),e.name)}
    }

    @Test fun everyExistingHairstyleKeepsADistinctThreeDimensionalSilhouette() {
        val atlas=atlas()
        for(type in CharacterType.entries) {
            val meshes=HairStyle.availableFor(type).map{hair->
                buildIndustrialCharacterMesh(CharacterAppearance.starter(type).copy(hair=hair),atlas).vertices
            }
            for(i in meshes.indices)for(j in i+1 until meshes.size)
                assertFalse(meshes[i].contentEquals(meshes[j]),"$type hairstyles $i and $j became identical")
        }
    }

    @Test fun newHaircutsHaveValidRiggedGeometryAndFitUnderCaps() {
        val atlas=atlas()
        val additions=mapOf(
            CharacterType.Male to listOf(HairStyle.Buzz,HairStyle.Quiff,HairStyle.Mohawk,HairStyle.CurlyTop,HairStyle.TopKnot,HairStyle.Curtains),
            CharacterType.Female to listOf(HairStyle.SpaceBuns,HairStyle.TwinBraids,HairStyle.WavyLob,HairStyle.HighPuff,HairStyle.SideBraid),
        )
        for((type,styles) in additions)for(hair in styles) {
            val look=CharacterAppearance.starter(type).copy(hair=hair)
            for(fit in listOf(look,look.copy(headwear=Headwear.Cap),look.copy(headwear=Headwear.RustedHelm))) {
                val mesh=buildIndustrialCharacterMesh(fit,atlas)
                assertTrue(mesh.bytes<1_500_000,"$type $hair mesh budget")
                assertTrue(mesh.vertices.all{it.isFinite()},"$type $hair finite geometry")
                for(i in mesh.vertices.indices step 10) {
                    val normal=V3(mesh.vertices[i+3],mesh.vertices[i+4],mesh.vertices[i+5])
                    assertTrue(abs(normal.length()-1f)<.002f,"$type $hair normal")
                    assertTrue(mesh.vertices[i+9].toInt() in 0 until IndustrialBoneCount)
                }
            }
        }
        val capped=CharacterAppearance.starter(CharacterType.Female).copy(hair=HairStyle.SpaceBuns,headwear=Headwear.Cap)
        assertEquals("buzz",industrialWardrobe(capped).hairMode)
        assertEquals("coveredBraids",industrialWardrobe(capped.copy(hair=HairStyle.TwinBraids)).hairMode)
        assertEquals("coveredWavy",industrialWardrobe(capped.copy(hair=HairStyle.WavyLob)).hairMode)
    }

    @Test fun bothBodiesShareTopologySkinningAndFootContacts() {
        val male=faces(CharacterType.Male).filter{it.group==0};val female=faces(CharacterType.Female).filter{it.group==0}
        assertEquals(male.map{it.vertices.size},female.map{it.vertices.size})
        assertEquals(male.map{it.attachment},female.map{it.attachment})
        assertNotEquals(male.filter{it.attachment==1}.flatMap{it.vertices},female.filter{it.attachment==1}.flatMap{it.vertices})
        assertEquals(male.filter{it.attachment in 10..11},female.filter{it.attachment in 10..11})
        assertTrue(male.sumOf{it.vertices.size-2}<8_000)
    }

    @Test fun completeWardrobeRemainsFiniteBoundedAndAttachedToTheSharedRig() {
        val atlas=atlas();val report=StringBuilder("type\tlook\ttriangles\tbytes\n")
        for(type in CharacterType.entries) {
            val starter=CharacterAppearance.starter(type)
            val looks=listOf("Starter" to starter)+CosmeticCatalog.map{it.name to it.look(starter)}+
                listOf("Mixed" to starter.copy(headwear=Headwear.Crown,faceWear=FaceWear.RoundFrames,backWear=BackWear.AngelWings,shopTop=ShopTop.Tech,shopBottom=ShopBottom.Cargo,shopShoes=ShopShoes.Boots))
            for((name,look) in looks) {
                val mesh=buildIndustrialCharacterMesh(look,atlas)
                assertTrue(mesh.industrial)
                assertTrue(mesh.bytes<1_500_000,"$type $name mesh budget ${mesh.bytes}")
                assertTrue(mesh.vertices.all{it.isFinite()},"$type $name nonfinite")
                for(j in mesh.vertices.indices step 10) {
                    assertTrue(mesh.vertices[j+9].toInt() in 0 until IndustrialBoneCount)
                    assertTrue(mesh.vertices[j+1] in -.002f..2.15f,"$type $name y=${mesh.vertices[j+1]}")
                    assertTrue(abs(mesh.vertices[j])<.75f,"$type $name x=${mesh.vertices[j]}")
                    val n=V3(mesh.vertices[j+3],mesh.vertices[j+4],mesh.vertices[j+5])
                    assertTrue(abs(n.length()-1)<.002f,"$type $name normal $n")
                }
                report.append("$type\t$name\t${mesh.vertexCount/3}\t${mesh.bytes}\n")
            }
        }
        File("build/reports/industrial").apply{mkdirs()}.resolve("wardrobe.tsv").writeText(report.toString())
    }

    @Test fun stanceFeetStayPlantedAndMatricesStayRigidAtThirtyAndSixtyHz() {
        for(motion in CharacterMotion.entries)for(fps in listOf(30,60)) {
            val animator=IndustrialCharacterAnimator();var previous:FloatArray?=null
            repeat(fps*8){frame->
                val pose=animator.sample(frame.toFloat()/fps,1f/fps,motion,frame.toFloat()/fps,false)
                assertEquals(192,pose.size)
                for(b in 0 until IndustrialBoneCount)for(c in 0..2) {
                    val j=b*16+c*4
                    assertTrue(abs(sqrt(pose[j].pow(2)+pose[j+1].pow(2)+pose[j+2].pow(2))-1)<.0001f)
                }
                for(i in 0..1) {
                    val bone=pose.copyOfRange((10+i)*16,(11+i)*16)
                    val foot=transformCharacterPoint(bone,industrialRestPose.feet[i])
                    assertTrue(foot.y>=.06999f,"$motion/$fps foot under floor: $foot")
                    if(abs(foot.y-.07f)<.00001f) {
                        assertTrue(abs(foot.x-industrialRestPose.feet[i].x)<.00001f)
                        assertTrue(abs(foot.z-industrialRestPose.feet[i].z)<.00001f)
                    }
                }
                previous?.let{assertTrue(pose.indices.maxOf{j->abs(pose[j]-it[j])}<.45f,"$motion/$fps transition snap")}
                previous=pose
            }
        }
    }

    @Test fun reducedMotionIsStaticAndJointNormalsRemainFinite() {
        assertContentEquals(IndustrialCharacterAnimator().sample(0f,1f,CharacterMotion.Run,0f,true),IndustrialCharacterAnimator().sample(100f,1f,CharacterMotion.Celebrate,2f,true))
        val animator=IndustrialCharacterAnimator()
        for(frame in 0..180) {
            val pose=animator.sample(frame/60f,1f/60,CharacterMotion.Celebrate,frame/60f,false)
            for(bone in listOf(2,3,6,7,8,9)) {
                val p=industrialPivots[bone]+V3(.025f,-.04f,.025f)
                val (point,n)=skinIndustrialVertex(p,Z,bone,pose)
                assertTrue(listOf(point.x,point.y,point.z,n.x,n.y,n.z).all{it.isFinite()})
                assertTrue(abs(n.length()-1)<.0001f)
            }
        }
    }

    @Test fun exportTheActualAppTopologyAndRigForBlenderAuthoring() {
        val out=File("../output/industrial/authoring").apply{mkdirs()}
        fun quoted(s:String)="\""+s.replace("\\","\\\\").replace("\"","\\\"")+"\""
        fun floats(v:List<Float>)=v.joinToString(",","[","]")
        fun packed(faces:List<Face>):String {
            val values=ArrayList<Float>()
            for(f in faces)for(i in 1 until f.vertices.lastIndex)for(j in intArrayOf(0,i,i+1)) {
                val p=f.vertices[j];val n=f.normals?.get(j)?:polygonNormal(f.vertices)
                values.addAll(listOf(p.x,p.y,p.z,n.x,n.y,n.z,f.color.red,f.color.green,f.color.blue,industrialVertexBone(f.attachment,p).toFloat()))
            }
            return floats(values)
        }
        val names=listOf("head","root","upper_arm.L","upper_arm.R","upper_leg.L","upper_leg.R","forearm.L","forearm.R","lower_leg.L","lower_leg.R","foot.L","foot.R")
        fun muscleIds(faces:List<Face>)=faces.flatMap{f->List((f.vertices.size-2)*3){f.muscle?.ordinal?:-1}}.joinToString(",","[","]")
        val models=CharacterType.entries.joinToString(","){type->val f=faces(type);val body=f.filter{it.group==0};quoted(type.name)+":{\"body\":"+packed(body)+",\"muscle_ids\":"+muscleIds(body)+",\"hair\":"+packed(f.filter{it.group==1})+"}"}
        val clips=CharacterMotion.entries.joinToString(","){motion->
            val animator=IndustrialCharacterAnimator()
            // Warm the damped motion at the capture rate. Switching from 60 Hz
            // pre-roll to 30 Hz capture leaves a small filter transient in a loop.
            if(motion!=CharacterMotion.Celebrate)repeat(120){animator.sample(it/30f,1f/30,motion,10f,false)}
            val seconds=when(motion){CharacterMotion.Idle->3.8f;CharacterMotion.Walk->3.2f;CharacterMotion.Run->2.5f;CharacterMotion.Wave->3.0f;CharacterMotion.Flex->3.0f;CharacterMotion.Stretch->3.2f;CharacterMotion.Jump->2.4f;CharacterMotion.Celebrate->3.2f}
            val frames=(0..(seconds*30).roundToInt()).map{i->animator.sample(4+i/30f,1f/30,motion,if(motion==CharacterMotion.Celebrate)i/30f else 10f,false).toList()}
            if(motion!=CharacterMotion.Celebrate)
                assertTrue(frames.first().indices.maxOf{abs(frames.first()[it]-frames.last()[it])}<.001f,"$motion exported loop boundary")
            quoted(motion.name)+":{\"fps\":30,\"loop\":"+(motion!=CharacterMotion.Celebrate)+",\"matrices\":["+frames.joinToString(","){floats(it)}+"]}"
        }
        val json="{\"schema\":1,\"vertex_stride\":10,\"coordinates\":\"X right, Y up, Z front; metres\",\"bone_names\":["+names.joinToString(","){quoted(it)}+"],\"parents\":"+industrialParents.joinToString(",","[","]")+",\"pivots\":"+floats(industrialPivotValues.toList())+",\"muscle_names\":["+Muscle.entries.joinToString(","){quoted(it.name)}+"],\"models\":{"+models+"},\"clips\":{"+clips+"}}"
        out.resolve("athlete-source.json").writeText(json)
        assertTrue(json.length>100_000)
        println("Industrial authoring source: ${out.canonicalPath}; ${json.length} characters")
    }
}
