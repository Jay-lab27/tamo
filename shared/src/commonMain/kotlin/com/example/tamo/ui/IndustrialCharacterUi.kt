package com.example.tamo.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min

/** Shared visual language; changing the demonstrator never edits profile gender. */
@Composable
internal fun IndustrialGenderPicker(male:Boolean,modifier:Modifier=Modifier,label:String="character",onSelect:(Boolean)->Unit) {
    FlowRow(modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFF121214))
        .border(1.dp,Color.White.copy(alpha=.20f),RoundedCornerShape(20.dp)).padding(4.dp).selectableGroup()) {
        listOf(true to "MALE",false to "FEMALE").forEach{(isMale,title)->
            val chosen=male==isMale
            Box(Modifier.widthIn(min=76.dp).heightIn(min=48.dp).clip(RoundedCornerShape(50))
                .background(if(chosen)Color.White else Color.Transparent)
                .border(if(chosen)1.dp else 0.dp,if(chosen)Color(0xFFD71921) else Color.Transparent,RoundedCornerShape(50))
                .selectable(chosen,role=Role.RadioButton,onClick={onSelect(isMale)})
                .semantics{contentDescription="${if(isMale)"Male" else "Female"} $label"}
                .padding(horizontal=10.dp,vertical=5.dp),contentAlignment=androidx.compose.ui.Alignment.Center) {
                Text(title,fontFamily=LocalTamoType.current.dots,fontSize=12.sp,softWrap=false,color=if(chosen)Color.Black else Color(0xFF9E9EA6))
            }
        }
    }
}

/** Static cached stage; no blur, shadow maps, live telemetry or extra GL context. */
internal fun Modifier.industrialCharacterStage():Modifier=clip(RoundedCornerShape(20.dp)).drawWithCache {
    val scale=min(size.width/1.55f,size.height/2.18f)
    val center=Offset(size.width/2,size.height/2+1.04f*scale)
    val radius=min(size.width*.40f,scale*.55f)
    onDrawBehind {
        drawRect(Color.Black)
        for(i in -6..6) {
            val x=center.x+i*radius*.30f;val y=center.y+i*radius*.045f
            drawLine(Color.White.copy(alpha=.055f),Offset(x-radius*.65f,center.y-radius*.32f),Offset(x+radius*.65f,center.y+radius*.32f),.5.dp.toPx())
            drawLine(Color.White.copy(alpha=.055f),Offset(center.x-radius*1.6f,y),Offset(center.x+radius*1.6f,y),.5.dp.toPx())
        }
        for(ring in listOf(1f,.86f)) {
            val rx=radius*ring;val ry=rx*.16f
            drawOval(Color.White.copy(alpha=if(ring==1f).24f else .10f),Offset(center.x-rx,center.y-ry),Size(rx*2,ry*2),style=Stroke(.8.dp.toPx()))
        }
        for(x in -5..5)for(z in -3..3) {
            val px=center.x+x*radius/5.5f;val py=center.y+z*radius*.045f
            if((x*x/30.25f+z*z/12.25f)<1)drawCircle(Color.White.copy(alpha=.19f),.65.dp.toPx(),Offset(px,py))
        }
        drawCircle(Color(0xFFD71921),1.8.dp.toPx(),Offset(center.x,center.y+radius*.16f))
        drawLine(Color(0xFFD71921).copy(alpha=.30f),center,Offset(center.x,center.y-.94f*scale),.65.dp.toPx())
    }
}
