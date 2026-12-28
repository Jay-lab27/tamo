package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*

class StepCounterTest {
    @Test
    fun manualAndSensorStepsCombineAndClampCleanly() {
        val state = PrototypeState(false)
        assertEquals(8000, state.dailyStepGoal)
        assertEquals(1200, state.effectiveStepsToday(1200))

        state.addManualSteps(500)
        state.addManualSteps(1000)
        assertEquals(1500, state.manualStepsToday)
        assertEquals(2700, state.effectiveStepsToday(1200))

        state.addManualSteps(-2000)
        assertEquals(0, state.manualStepsToday)
        assertEquals(1200, state.effectiveStepsToday(1200))
    }

    @Test
    fun staleDayManualStepsDoNotCarryIntoToday() {
        val state = PrototypeState(false)
        state.addManualSteps(2500)
        state.manualStepsDay = "1999-01-01"
        assertEquals(500, state.effectiveStepsToday(500))
    }
}
