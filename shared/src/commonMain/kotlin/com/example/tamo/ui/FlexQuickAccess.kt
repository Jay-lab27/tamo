package com.example.tamo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class FlexRecentSession(
    val id: String,
    val title: String,
    val timestamp: Long,
    val duration: Int,
    val isWorkout: Boolean
)

@Composable
internal fun FlexQuickAccess(s: PrototypeState, n: Navigator, onJump: (FlexSection) -> Unit) {
    Section("Quick access", index = "START HERE")
    Panel(compact = true) {
        Text("Jump to your training data", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Secondary("Workouts", Modifier.weight(1f)) { onJump(FlexSection.Workouts) }
            Secondary("Activities", Modifier.weight(1f)) { onJump(FlexSection.Activities) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Secondary("Routes", Modifier.weight(1f)) { onJump(FlexSection.Routes) }
            Secondary("Body", Modifier.weight(1f)) { onJump(FlexSection.Body) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Secondary("Records", Modifier.weight(1f)) { onJump(FlexSection.Records) }
            Secondary("Achievements", Modifier.weight(1f)) { onJump(FlexSection.Achievements) }
        }
    }

    val recent = remember(s.savedWorkouts.toList(), s.savedActivities.toList()) {
        (s.savedWorkouts.map { FlexRecentSession(it.id, it.title, it.timestamp, it.duration, true) } +
            s.savedActivities.map { FlexRecentSession(it.id, it.type, it.timestamp, it.duration, false) })
            .sortedByDescending { it.timestamp }.take(3)
    }
    if (recent.isNotEmpty()) {
        Section("Recent sessions", "History", index = "LOG") { n.go(Route.History) }
        Panel(compact = true) {
            Column {
                recent.forEachIndexed { index, session ->
                    val date = if (session.timestamp > 0L) shortDay(localDay(session.timestamp)) else "Saved"
                    CompactRow(
                        title = session.title,
                        detail = "$date · ${clock(session.duration)}",
                        icon = if (session.isWorkout) "train" else "route",
                        divider = index < recent.lastIndex
                    ) { n.go(Route.HistoryDetail, session.id) }
                }
            }
        }
    }
}
