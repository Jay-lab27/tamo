package com.example.tamo.character

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier

/** Same local 3D mesh/rig; one triangle batch prepared off the UI thread. */
@Composable
internal actual fun CharacterDepthViewport(mesh:CharacterMesh,pose:FloatArray,yaw:Float,active:Boolean,modifier:Modifier,onReady:()->Unit,onFailure:()->Unit,onFrameBudget:(Int)->Unit,previous:CharacterMesh?,blend:Float) {
    SideEffect{onFrameBudget(30)}
    AnimatedCharacterCanvas(mesh,pose,yaw,modifier,active,onReady,previous,blend)
}
