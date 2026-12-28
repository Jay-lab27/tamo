package com.example.tamo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.tamo.ui.ExerciseCatalogReview
import com.example.tamo.ui.DemoExercises
import com.example.tamo.ui.ExerciseAthleteVariant
import java.io.File

/** This activity is absent from release builds. Results stay in app-private files. */
class ExerciseAuditActivity:ComponentActivity() {
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val label=intent.getStringExtra("label").orEmpty().replace(Regex("[^a-zA-Z0-9_-]"),"").take(60).ifBlank{"catalog"}
        val names=intent.getStringExtra("exercises")?.split('|')
        val selected=names?.map{name->
            if(name=="_neutral") DemoExercises.first{it.name=="Bodyweight squat"}.copy(custom=true)
            else requireNotNull(DemoExercises.find{it.name==name}){"Unknown exercise: $name"}
        } ?: DemoExercises
        val athlete=ExerciseAthleteVariant.entries.firstOrNull{it.name==intent.getStringExtra("athlete")}?:ExerciseAthleteVariant.Female
        val phases=intent.getStringExtra("phases")?.split(',')?.map { it.toFloat().also { phase -> require(phase in 0f..1f) } }.orEmpty()
        setContent { ExerciseCatalogReview(File(filesDir,"exercise-review/$label"),label,intent.getBooleanExtra("dark",false),exercises=selected,reviewViews=intent.getBooleanExtra("views",false),highlight=intent.getBooleanExtra("highlight",true),athlete=athlete,reviewPhases=phases,measurePlayback=intent.getBooleanExtra("measure",true)) }
    }
}
