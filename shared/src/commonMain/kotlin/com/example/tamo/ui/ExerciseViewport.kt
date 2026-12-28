package com.example.tamo.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
internal expect fun ExerciseViewport(e:Exercise,p:Float,angle:Float,highlight:Boolean,modifier:Modifier,active:Boolean,onFrameBudget:(Int)->Unit,mirrored:Boolean=false,cyclePhase:Float?=null,athlete:ExerciseAthleteVariant=ExerciseAthleteVariant.Female,athleteBlend:Float=if(athlete==ExerciseAthleteVariant.Male)1f else 0f)
