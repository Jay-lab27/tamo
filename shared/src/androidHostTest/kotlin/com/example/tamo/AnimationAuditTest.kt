package com.example.tamo

import com.example.tamo.ui.*
import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.geom.Path2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.*
import kotlin.test.*

class AnimationAuditTest {
    @Test fun everyMovementFitsAllFourCameraViewsThroughoutTheCycle() {
        DemoExercises.forEach{e->listOf(0f,35f,90f,180f).forEach{angle->
            (0..8).forEach{sample->
                projectModel(e,sample/8f,angle,true,500f,360f).faces.forEach{face->face.vertices.forEach{v->
                    assertTrue(v.x.isFinite()&&v.y.isFinite(),"${e.name}: invalid projection")
                    assertTrue(v.x in 0f..500f&&v.y in 0f..360f,"${e.name}: clipped at $angle degrees, position ${sample/8f}: $v")
                }}
            }
        }}
    }
    @Test fun auditFullMovementCycles() {
        val out=File("build/reports/animation-review").apply{mkdirs()}
        val report=StringBuilder("exercise\tsegment\tminimum\tmaximum\tvariation\n")
        DemoExercises.forEach{e->
            val samples=(0..32).map{poseFor(e,it/32f)}
            val segments=linkedMapOf<String,MutableList<Float>>()
            samples.forEach{p->
                fun record(name:String,a:V3,b:V3){segments.getOrPut(name){mutableListOf()}.add((b-a).length())}
                record("torso",p.hips,p.shoulders)
                for(i in 0..1){val side=if(i==0)-1f else 1f
                    record("upper-arm-$i",p.shoulder(i),p.elbows[i]);record("forearm-$i",p.elbows[i],p.hands[i])
                    record("thigh-$i",p.hips+p.right*(side*p.hipWidth),p.knees[i]);record("shin-$i",p.knees[i],p.feet[i])
                }
            }
            segments.forEach{(name,values)->report.append("${e.name}\t$name\t${values.min()}\t${values.max()}\t${values.max()-values.min()}\n")}
        }
        File(out,"bone-lengths.tsv").writeText(report.toString())
        DemoExercises.chunked(8).forEachIndexed{page,exercises->
            val sheet=BufferedImage(1200,exercises.size*270,BufferedImage.TYPE_INT_RGB);val g=sheet.createGraphics()
            g.color=Color(236,236,236);g.fillRect(0,0,sheet.width,sheet.height);g.font=Font(Font.SANS_SERIF,Font.PLAIN,13)
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON)
            exercises.forEachIndexed{row,e->
                g.color=Color.BLACK;g.drawString(e.name,5,row*270+15)
                listOf(0f,.25f,.5f,.75f,1f).forEachIndexed{col,p->
                    projectModel(e,p,45f,true,240f,240f).faces.forEach{face->
                        val path=Path2D.Float();face.vertices.forEachIndexed{i,v->val x=v.x+col*240;val y=v.y+row*270+25;if(i==0)path.moveTo(x.toDouble(),y.toDouble()) else path.lineTo(x.toDouble(),y.toDouble())};path.closePath()
                        g.color=Color(face.color.red,face.color.green,face.color.blue);g.fill(path)
                    }
                }
            }
            g.dispose();ImageIO.write(sheet,"png",File(out,"cycle-${page+1}.png"))
        }
    }
}
