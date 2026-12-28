package com.example.tamo.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import com.example.tamo.character.CharacterType

/** Exercise demonstrator preference, defaulting to the user's gender unless manually overridden. */
enum class ExerciseAthleteVariant(val label:String) { Male("Male"), Female("Female") }

internal fun defaultExerciseAthleteFor(
    gender: String,
    appearanceType: CharacterType = CharacterType.Male
): ExerciseAthleteVariant = when {
    gender.equals("Male", ignoreCase = true) -> ExerciseAthleteVariant.Male
    gender.equals("Female", ignoreCase = true) -> ExerciseAthleteVariant.Female
    appearanceType == CharacterType.Female -> ExerciseAthleteVariant.Female
    else -> ExerciseAthleteVariant.Male
}

internal val LocalExerciseAthleteVariant=compositionLocalOf { ExerciseAthleteVariant.Male }
internal val LocalExerciseAthleteChange=staticCompositionLocalOf<(ExerciseAthleteVariant)->Unit> { {} }

@Composable
internal fun ExerciseAthletePicker() {
    val selected=LocalExerciseAthleteVariant.current
    val select=LocalExerciseAthleteChange.current
    IndustrialGenderPicker(selected==ExerciseAthleteVariant.Male,label="exercise character") {male->
        select(if(male)ExerciseAthleteVariant.Male else ExerciseAthleteVariant.Female)
    }
}
