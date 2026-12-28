package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*

class ReleaseFixTest {
    @Test fun customAndLegacyPrescriptionsSurvivePersistenceAndEnterTheLogger() {
        val state = PrototypeState(false)
        val legacy = Routine("Saved before the update", "Your custom session", 20,
            listOf("Dumbbell curl"), setCount=2,repetitions=7,rest=45,template=true)
        val new = Routine("Mixed", "Your custom session", 20, listOf("Dumbbell curl","Goblet squat","Plank"),
            setCount=2,repetitions=7,rest=45,exerciseTargets=mapOf("Goblet squat" to 9,"Plank" to 18))
        state.routines.addAll(listOf(legacy,new))
        val restored=PrototypeState(false)
        assertTrue(restored.restoreText(state.savedText()))
        restored.routines.single{it.name==legacy.name}.let { restored.startWorkout(it) }
        assertEquals(listOf("7","7"),restored.rows("Dumbbell curl").map{it.reps})
        restored.routines.single{it.name==new.name}.let { restored.startWorkout(it) }
        assertEquals(listOf("7","7"),restored.rows("Dumbbell curl").map{it.reps})
        assertEquals(listOf("9","9"),restored.rows("Goblet squat").map{it.reps})
        assertEquals(listOf("18","18"),restored.rows("Plank").map{it.reps})
        assertEquals(45,restored.restFor("Goblet squat"))
        assertEquals(12,DemoRoutines.first().prescription(state.exercises.first{it.name=="Dumbbell shoulder press"}).reps)
    }

    @Test fun runningRestExpiresOfflineWhilePausedAndLegacyRestsKeepTheirRemainingTime() {
        var wall=100_000L
        var elapsed=0L
        fun state()=PrototypeState(false,wallNow={wall},now={elapsed}).apply{guidedView=false}
        val session=state()
        session.startWorkout(DemoRoutines.first())
        session.changeSet("Barbell bench press",0){it.copy(done=true)}
        session.startRest(45)
        elapsed += 5_000; wall += 5_000
        session.refreshClocks()
        assertEquals(40,session.restRemaining)
        val running=session.savedText()
        wall += 12_000
        val restored=state()
        assertTrue(restored.restoreText(running))
        assertEquals(28,restored.restRemaining)
        assertFalse(restored.restPaused)
        assertEquals(1,restored.completedSets)
        restored.adjustRest(-15)
        assertEquals(13,restored.restRemaining)
        restored.pauseRest(true)
        val paused=restored.savedText()
        wall += 60_000
        assertTrue(state().apply{assertTrue(restoreText(running))}.let{it.restRemaining==0&&it.restPaused})
        val savedPause=state()
        assertTrue(savedPause.restoreText(paused))
        assertEquals(13,savedPause.restRemaining)
        assertTrue(savedPause.restPaused)
        val legacy=decodeRecords(running).map{if(it.first()=="timers")it.take(11) else it}
        val legacyState=state()
        assertTrue(legacyState.restoreText(encodeRecords(legacy)))
        assertEquals(40,legacyState.restRemaining)
        assertTrue(legacyState.restPaused)
    }

    @Test fun coachUndoAndFollowUpReflectTheActualSetting() {
        val state=PrototypeState(false)
        fun ask(q:String):CoachReply {
            val reply=PersonalCoachEngine.converse(state,q)
            state.coachMessages.add(CoachChatMessage("test-${state.coachMessages.size}",false,reply.text,reply.tag,reply.actionLabel,reply.actionRoute,reply.actionArg))
            return reply
        }
        ask("Set my rest timer to 75 seconds")
        assertEquals(75,state.restSeconds)
        ask("Set my rest timer to 45 seconds")
        assertEquals(45,state.restSeconds)
        ask("Undo the rest timer change")
        assertEquals(75,state.restSeconds)
        assertTrue("60s" in ask("What about 60 instead").text)
        assertEquals(60,state.restSeconds)
        ask("Set my current rest timer to 30 seconds")
        assertEquals(60,state.restSeconds)
        assertFalse("STEPS" in ask("Make that advice one concrete first step for me").tag)
        assertFalse("Reverted" in PersonalCoachEngine.sanitizeGeneratedOutput("What about 60 instead","Reverted your default rest timer to 60s."))
    }

    @Test fun noEquipmentRecommendationsAndAutomaticSwapsRespectTheMovement() {
        val state=PrototypeState(false)
        state.completeQuickSetup("Stay active",TrainingMode.Home,20,"No equipment")
        val routine=requireNotNull(state.startingRoutine())
        assertTrue("Wall push-up" in routine.exercises)
        assertTrue(routine.exercises.all { name ->
            state.exercises.first{it.name==name}.requiredGymEquipment().all{it in homeEquipment("No equipment")}
        })
        val beginner=DemoRoutines.first{it.name=="Beginner Workout"}
        val result=state.autoSwapMissingExercises(beginner)
        assertTrue(result.second.isEmpty())
        assertFalse(state.exercises.first{it.name=="Bench dip"}.matches(TrainingMode.Home,"No equipment"))
    }
}
