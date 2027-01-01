package com.example.tamo

import kotlin.test.Test
import kotlin.test.assertTrue

class AndroidProductionPolishTest {

    @Test
    fun monochromeNotificationSmallIconResourceExists() {
        val resId = com.example.tamo.shared.R.drawable.ic_stat_tamo
        assertTrue(resId != 0, "Expected ic_stat_tamo drawable resource id to be generated")
    }
}
