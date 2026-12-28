package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*

class ExerciseAthleteSelectionTest {
    @Test fun defaultsMatchUserGenderAndPreserveManualOverrides() {
        val state = PrototypeState(false)
        assertEquals(ExerciseAthleteVariant.Male, state.exerciseAthlete)

        state.updateGender("Female")
        assertEquals(ExerciseAthleteVariant.Female, state.exerciseAthlete)

        state.updateGender("Male")
        assertEquals(ExerciseAthleteVariant.Male, state.exerciseAthlete)

        // Manual override persists across same-gender profile updates and save/restore
        state.selectExerciseAthlete(ExerciseAthleteVariant.Female)
        assertEquals(ExerciseAthleteVariant.Female, state.exerciseAthlete)
        assertTrue(state.exerciseAthleteCustom)
        state.updateGender("Male")
        assertEquals(ExerciseAthleteVariant.Female, state.exerciseAthlete)

        val restored = PrototypeState(false)
        assertTrue(restored.restoreText(state.savedText()))
        assertEquals(ExerciseAthleteVariant.Female, restored.exerciseAthlete)
        assertTrue(restored.exerciseAthleteCustom)

        // Changing gender to Female and back resets default to match the user
        restored.updateGender("Female")
        assertEquals(ExerciseAthleteVariant.Female, restored.exerciseAthlete)
        assertFalse(restored.exerciseAthleteCustom)
        restored.updateGender("Male")
        assertEquals(ExerciseAthleteVariant.Male, restored.exerciseAthlete)
    }

    @Test fun eachSelectionSurvivesRepeatedSaveRestoreWithoutChangingProfileOrProgress() {
        for(variant in ExerciseAthleteVariant.entries) {
            var state=PrototypeState(false).apply {selectExerciseAthlete(variant);gender="Prefer not to say";coins=77;favorites.add("Push-up")}
            repeat(3) {
                val restored=PrototypeState(false)
                assertTrue(restored.restoreText(state.savedText()))
                assertEquals(variant,restored.exerciseAthlete)
                assertEquals("Prefer not to say",restored.gender)
                assertEquals(77,restored.coins)
                assertTrue("Push-up" in restored.favorites)
                assertEquals(state.appearance,restored.appearance)
                assertEquals(1,decodeRecords(restored.savedText()).count{it.firstOrNull()=="exerciseAthlete"})
                state=restored
            }
        }
    }

    @Test fun oldSavesWithoutSelectionRemainCompatibleAndRespectGender() {
        val oldMale=PrototypeState(false).apply{gender="Male";coins=91}
        val legacyMale=encodeRecords(decodeRecords(oldMale.savedText()).filterNot{it.firstOrNull()=="exerciseAthlete"||it.firstOrNull()=="exerciseAthleteCustom"})
        val stateMale=PrototypeState(false).apply{exerciseAthlete=ExerciseAthleteVariant.Female}
        assertTrue(stateMale.restoreText(legacyMale))
        assertEquals(ExerciseAthleteVariant.Male,stateMale.exerciseAthlete)
        assertEquals("Male",stateMale.gender)
        assertEquals(91,stateMale.coins)

        val oldFemale=PrototypeState(false).apply{gender="Female";coins=93}
        val legacyFemale=encodeRecords(decodeRecords(oldFemale.savedText()).filterNot{it.firstOrNull()=="exerciseAthlete"||it.firstOrNull()=="exerciseAthleteCustom"})
        val stateFemale=PrototypeState(false).apply{exerciseAthlete=ExerciseAthleteVariant.Male}
        assertTrue(stateFemale.restoreText(legacyFemale))
        assertEquals(ExerciseAthleteVariant.Female,stateFemale.exerciseAthlete)

        // Old builds stored Female unconditionally without exerciseAthleteCustom; migrate Male profiles to Male
        val oldDefaultRows=decodeRecords(oldMale.savedText())
            .filterNot{it.firstOrNull()=="exerciseAthlete"||it.firstOrNull()=="exerciseAthleteCustom"}
            .plusElement(listOf("exerciseAthlete","Female"))
        val migratedMale=PrototypeState(false)
        assertTrue(migratedMale.restoreText(encodeRecords(oldDefaultRows)))
        assertEquals(ExerciseAthleteVariant.Male,migratedMale.exerciseAthlete)

        val oldDefaultNeutralRows=decodeRecords(PrototypeState(false).apply{gender="Prefer not to say"}.savedText())
            .filterNot{it.firstOrNull()=="exerciseAthlete"||it.firstOrNull()=="exerciseAthleteCustom"}
            .plusElement(listOf("exerciseAthlete","Female"))
        val migratedNeutral=PrototypeState(false)
        assertTrue(migratedNeutral.restoreText(encodeRecords(oldDefaultNeutralRows)))
        assertEquals(ExerciseAthleteVariant.Male,migratedNeutral.exerciseAthlete)
    }

    @Test fun unknownFutureSelectionFallsBackToGenderWithoutLosingSavedData() {
        val original=PrototypeState(false).apply{gender="Female";coins=92}
        val rows=decodeRecords(original.savedText()).map{if(it.firstOrNull()=="exerciseAthlete")listOf("exerciseAthlete","FutureVariant") else it}
        val restored=PrototypeState(false)
        assertTrue(restored.restoreText(encodeRecords(rows)))
        assertEquals(ExerciseAthleteVariant.Female,restored.exerciseAthlete)
        assertEquals(92,restored.coins)
    }

    @Test fun malformedSelectionDoesNotPartiallyReplaceExistingState() {
        val state=PrototypeState(false).apply{selectExerciseAthlete(ExerciseAthleteVariant.Male);coins=103}
        val before=state.savedText()
        val bad=decodeRecords(before).map{if(it.firstOrNull()=="exerciseAthlete")listOf("exerciseAthlete","Female","unexpected") else it}
        assertFalse(state.restoreText(encodeRecords(bad)))
        assertEquals(before,state.savedText())
    }
}
