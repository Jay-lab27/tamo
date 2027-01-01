package com.example.tamo.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.FontResource
import tamo.shared.generated.resources.*

/** Shared motion specification modeled after Nothing OS: crisp deceleration, zero overshoot. */
object TamoMotion {
    val Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    const val FastMs = 110
    const val MediumMs = 200
    const val SlowMs = 280
    fun duration(ms: Int, reducedMotion: Boolean): Int = if (reducedMotion) 0 else ms
}

object TamoSpace {
    val PageHorizontal = 16.dp
    val SectionGap = 14.dp
    val CardPadding = 16.dp
    val CompactCardPadding = 14.dp
    val CardRadius = 18.dp
    val TileRadius = 14.dp
}

data class TamoType(val body:FontFamily,val heading:FontFamily,val mono:FontFamily,val dots:FontFamily)
val LocalTamoType=staticCompositionLocalOf{TamoType(FontFamily.SansSerif,FontFamily.SansSerif,FontFamily.Monospace,FontFamily.Monospace)}
@Composable fun tamoType():TamoType {
    val body=FontFamily(variableTamoFont(Res.font.inter,FontWeight.Normal),variableTamoFont(Res.font.inter,FontWeight.Medium),variableTamoFont(Res.font.inter,FontWeight.SemiBold),variableTamoFont(Res.font.inter,FontWeight.Bold))
    return TamoType(body,FontFamily(variableTamoFont(Res.font.space_grotesk,FontWeight.Normal),variableTamoFont(Res.font.space_grotesk,FontWeight.Bold)),FontFamily(Font(Res.font.plex_mono)),FontFamily(variableTamoFont(Res.font.doto,FontWeight.Bold)))
}
@Composable private fun variableTamoFont(resource:FontResource,weight:FontWeight)=Font(resource,weight=weight,variationSettings=FontVariation.Settings(FontVariation.weight(weight.weight)))
fun tamoTypography(f:TamoType)=Typography(
    displaySmall=TextStyle(fontFamily=f.heading,fontWeight=FontWeight.Bold,fontSize=32.sp,lineHeight=36.sp,letterSpacing=(-1.0).sp,fontFeatureSettings="tnum"),
    bodyLarge=TextStyle(fontFamily=f.body,fontSize=15.sp,lineHeight=22.sp),
    bodyMedium=TextStyle(fontFamily=f.body,fontSize=13.5.sp,lineHeight=20.sp),
    bodySmall=TextStyle(fontFamily=f.body,fontSize=12.sp,lineHeight=17.sp),
    labelLarge=TextStyle(fontFamily=f.body,fontWeight=FontWeight.SemiBold,fontSize=14.sp,lineHeight=19.sp),
    labelMedium=TextStyle(fontFamily=f.body,fontSize=12.sp,lineHeight=16.sp),
    labelSmall=TextStyle(fontFamily=f.mono,fontSize=10.5.sp,lineHeight=15.sp,letterSpacing=0.8.sp),
    titleLarge=TextStyle(fontFamily=f.heading,fontWeight=FontWeight.Bold,fontSize=22.sp,lineHeight=28.sp),
    titleMedium=TextStyle(fontFamily=f.heading,fontWeight=FontWeight.SemiBold,fontSize=16.sp,lineHeight=22.sp),
    titleSmall=TextStyle(fontFamily=f.body,fontWeight=FontWeight.SemiBold,fontSize=13.5.sp,lineHeight=19.sp)
)
@Composable fun DotLabel(text:String,modifier:Modifier=Modifier,color:Color=LocalContentColor.current,size:TextUnit=13.sp){
    Text(text,modifier,fontFamily=LocalTamoType.current.dots,fontSize=size,fontWeight=FontWeight.Bold,letterSpacing=1.6.sp,color=color)
}
@Composable fun DotValue(text:String,modifier:Modifier=Modifier,fontSize:TextUnit=36.sp,color:Color=LocalContentColor.current){
    Text(text,modifier,fontFamily=LocalTamoType.current.dots,fontSize=fontSize,fontWeight=FontWeight.Bold,letterSpacing=(-0.5).sp,style=TextStyle(fontFeatureSettings="tnum"),color=color)
}
@Composable fun StatusPill(text:String,modifier:Modifier=Modifier,active:Boolean=false){
    val reduced=LocalReducedMotion.current
    val border by animateColorAsState(if(active) MaterialTheme.colorScheme.primary.copy(alpha=0.55f) else MaterialTheme.colorScheme.outlineVariant, tween(TamoMotion.duration(TamoMotion.FastMs, reduced)))
    val bg by animateColorAsState(if(active) MaterialTheme.colorScheme.primary.copy(alpha=0.12f) else MaterialTheme.colorScheme.surfaceContainerLow, tween(TamoMotion.duration(TamoMotion.FastMs, reduced)))
    val dotAlpha = if (active && !reduced) {
        val inf = rememberInfiniteTransition(label = "status_pulse")
        inf.animateFloat(
            initialValue = 1f,
            targetValue = 0.35f,
            animationSpec = infiniteRepeatable(tween(900, easing = TamoMotion.Easing), RepeatMode.Reverse),
            label = "dot_alpha"
        ).value
    } else 1f
    Row(
        modifier.clip(CircleShape).background(bg).border(1.dp,border,CircleShape).padding(horizontal=10.dp,vertical=4.dp),
        verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(6.dp)
    ){
        Box(Modifier.size(6.dp).clip(CircleShape).background((if(active) LocalTamoFlexTheme.current.accentFill else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha=0.6f)).copy(alpha=dotAlpha)))
        Text(text.uppercase(),fontFamily=LocalTamoType.current.mono,fontSize=10.sp,letterSpacing=1.2.sp,maxLines=1,softWrap=false,color=if(active) signalInk() else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable fun Disclosure(title:String,detail:String="",content:@Composable ColumnScope.()->Unit){
    var open by remember{mutableStateOf(false)}
    val reduced=LocalReducedMotion.current
    val dur = TamoMotion.duration(TamoMotion.MediumMs, reduced)
    val rotation by animateFloatAsState(if (open) 90f else 0f, tween(dur, easing = TamoMotion.Easing), label = "disc_rot")
    val borderColor by animateColorAsState(if (open) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant, tween(dur))
    val shape = RoundedCornerShape(LocalTamoFlexTheme.current.cardRadius)
    Column(
        Modifier.fillMaxWidth().clip(shape).border(LocalTamoFlexTheme.current.borderWidth,borderColor,shape).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal=16.dp,vertical=6.dp),
        verticalArrangement=Arrangement.spacedBy(6.dp)
    ){
        TextButton(
            onClick={open=!open},
            shape=RoundedCornerShape(12.dp),
            contentPadding=PaddingValues(horizontal=4.dp,vertical=10.dp),
            modifier=Modifier.fillMaxWidth().semantics { stateDescription = if (open) "Expanded" else "Collapsed" }
        ){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
                Text(title,Modifier.weight(1f),fontFamily=LocalTamoType.current.mono,fontSize=12.sp,letterSpacing=0.8.sp,color=MaterialTheme.colorScheme.onSurface)
                Text(if(open)"−" else "+",Modifier.clearAndSetSemantics { }.rotate(rotation),fontFamily=LocalTamoType.current.mono,fontSize=15.sp,fontWeight=FontWeight.Bold,color=signalInk())
            }
        }
        AnimatedVisibility(
            visible = open,
            enter = fadeIn(tween(dur)) + expandVertically(tween(dur, easing = TamoMotion.Easing)),
            exit = fadeOut(tween(dur / 2)) + shrinkVertically(tween(dur, easing = TamoMotion.Easing))
        ) {
            Column(Modifier.padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if(detail.isNotBlank()) Text(detail,fontSize=12.sp,lineHeight=17.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                content()
            }
        }
    }
}
@OptIn(ExperimentalResourceApi::class)
@Composable fun FontLicenses(){
    Heading("Type, with credit.","The font licenses bundled with TAMO.")
    listOf("inter","space_grotesk","doto","plex_mono").forEach{name->
        var text by remember(name){mutableStateOf("")}
        LaunchedEffect(name){text=Res.readBytes("files/licenses/$name-OFL.txt").decodeToString()}
        Section(name.replace('_',' ').uppercase());Text(text,fontSize=12.sp,lineHeight=18.sp)
    }
}
