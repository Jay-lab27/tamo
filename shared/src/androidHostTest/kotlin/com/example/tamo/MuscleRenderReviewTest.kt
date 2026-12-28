package com.example.tamo

import com.example.tamo.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.toArgb
import java.awt.Color
import java.awt.Font
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.*

/** Uses the same meshes, lighting, projection and depth test as the Canvas previews.
 * Contact sheets are build artifacts for reviewing all catalog maps, not app assets. */
class MuscleRenderReviewTest {
    private fun render(e:Exercise,angle:Float,phase:Float=0f,atlas:Boolean=true,on:Boolean=true): BufferedImage {
        val image=BufferedImage(240,240,BufferedImage.TYPE_INT_RGB);val g=image.createGraphics()
        g.color=Color(233,233,233);g.fillRect(0,0,240,240)
        val projected=projectModel(e,phase,angle,on,240f,240f,atlas,depthTest=true)
        val pixels=ExerciseDepthRaster(240,240).rasterize(projected)
        val layer=BufferedImage(240,240,BufferedImage.TYPE_INT_ARGB)
        layer.setRGB(0,0,240,240,pixels,0,240)
        g.drawImage(layer,0,0,null)
        g.dispose();return image
    }

    @Test fun foregroundEquipmentOccludesTargetsEvenWhenTheTrianglesIntersectInDepth() {
        val vertices = listOf(Offset(1f, 1f), Offset(9f, 1f), Offset(1f, 9f))
        val body = ProjectedFace(vertices, PrimaryMuscleColor, reciprocalDepth = listOf(.20f, .20f, .20f))
        val gear = ProjectedFace(vertices, ComposeColor.Gray, reciprocalDepth = listOf(.27f, .18f, .18f))
        val raster = ExerciseDepthRaster(10, 10)
        for (order in listOf(listOf(body, gear), listOf(gear, body))) {
            val pixels = raster.rasterize(ProjectedModel(order, Offset.Zero))
            assertEquals(ComposeColor.Gray.toArgb(), pixels[2 * 10 + 2])
            assertEquals(PrimaryMuscleColor.toArgb(), pixels[1 * 10 + 7])
            assertEquals(0, pixels[8 * 10 + 8])
        }
    }
    private fun redPixels(image:BufferedImage):Int {
        var count=0
        for(y in 0 until image.height)for(x in 0 until image.width){val c=Color(image.getRGB(x,y));if(c.red>45&&c.green<c.red*.55&&c.blue<c.red*.65)count++}
        return count
    }
    @Test fun allCatalogMapsHaveVisibleTargetsAndNoColorWhenDisabled() {
        val out=File("build/reports/muscle-review").apply{mkdirs()}
        File(out,"targets.tsv").writeText(DemoExercises.joinToString("\n"){e->val t=muscleTargetsFor(e.name)!!;"${e.name}\t${t.primaryLabel()}\t${t.supportingLabel()}\t${t.emphasis}"})
        DemoExercises.chunked(8).forEachIndexed{page,exercises->
            val sheet=BufferedImage(1200,exercises.size*280,BufferedImage.TYPE_INT_RGB);val g=sheet.createGraphics();g.color=Color.WHITE;g.fillRect(0,0,sheet.width,sheet.height);g.font=Font(Font.SANS_SERIF,Font.PLAIN,13)
            exercises.forEachIndexed{row,e->
                val front=render(e,0f);val back=render(e,180f);val off=render(e,180f,on=false)
                assertTrue(redPixels(front)+redPixels(back)>5,"${e.name} has no visible primary region")
                assertEquals(0,redPixels(off),"${e.name} retained highlights when off")
                val frames=listOf(front,back,render(e,65f,0f,atlas=false),render(e,65f,1f,atlas=false),off)
                frames.forEachIndexed{col,frame->g.drawImage(frame,col*240,row*280+30,null)}
                g.color=Color.BLACK;g.drawString(e.name,6,row*280+14)
                listOf("FRONT","BACK","POSE START","POSE END","OFF").forEachIndexed{i,label->g.drawString(label,i*240+6,row*280+28)}
            }
            g.dispose();ImageIO.write(sheet,"png",File(out,"muscles-${page+1}.png"))
        }
    }
}
