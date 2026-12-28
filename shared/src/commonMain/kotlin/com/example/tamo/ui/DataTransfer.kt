package com.example.tamo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable

@Stable
interface DataTransferController {
    val supported: Boolean
    fun exportTextFile(fileName: String, mimeType: String, content: String, onResult: (Boolean, String) -> Unit)
    fun importTextFile(mimeType: String, onResult: (String?) -> Unit)
}

object NoOpDataTransferController : DataTransferController {
    override val supported: Boolean = false
    override fun exportTextFile(fileName: String, mimeType: String, content: String, onResult: (Boolean, String) -> Unit) {
        onResult(false, "File export is not supported on this platform")
    }
    override fun importTextFile(mimeType: String, onResult: (String?) -> Unit) {
        onResult(null)
    }
}

@Composable
internal expect fun rememberDataTransferController(): DataTransferController

internal fun PrototypeState.exportWorkoutsCsv(): String {
    val sb = StringBuilder("id,title,duration_sec,volume_kg,xp,exercise,set_number,kind,weight_kg,reps,done\n")
    fun esc(v: String) = "\"${v.replace("\"", "\"\"")}\""
    savedWorkouts.forEach { w ->
        if (w.sets.isEmpty()) {
            sb.append("${esc(w.id)},${esc(w.title)},${w.duration},${w.volumeKg},${w.rewardXp},,,,,,\n")
        } else {
            w.sets.forEach { (ex, rows) ->
                rows.forEachIndexed { idx, row ->
                    sb.append("${esc(w.id)},${esc(w.title)},${w.duration},${w.volumeKg},${w.rewardXp},${esc(ex)},${idx + 1},${row.kind.name},${esc(row.kg)},${esc(row.reps)},${row.done}\n")
                }
            }
        }
    }
    return sb.toString()
}

internal fun PrototypeState.exportActivitiesCsv(): String {
    val sb = StringBuilder("id,type,duration_sec,metric,unit,gps_points,xp,notes\n")
    fun esc(v: String) = "\"${v.replace("\"", "\"\"")}\""
    savedActivities.forEach { a ->
        val def = activityDefinition(a.type)
        sb.append("${esc(a.id)},${esc(a.type)},${a.duration},${a.metric ?: ""},${esc(def.metric.unit)},${a.routePoints.size},${a.rewardXp},${esc(a.notes)}\n")
    }
    return sb.toString()
}

internal fun PrototypeState.exportActivitiesGpx(): String {
    val sb = StringBuilder()
    sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
    sb.append("<gpx version=\"1.1\" creator=\"TaMo Fitness\" xmlns=\"http://www.topografix.com/GPX/1/1\">\n")
    savedActivities.filter { it.routePoints.isNotEmpty() }.forEach { a ->
        sb.append("  <trk>\n")
        sb.append("    <name>${a.type.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")}</name>\n")
        sb.append("    <trkseg>\n")
        a.routePoints.forEach { pt ->
            if (pt.eleM != null) {
                sb.append("      <trkpt lat=\"${pt.lat}\" lon=\"${pt.lon}\"><ele>${pt.eleM}</ele></trkpt>\n")
            } else {
                sb.append("      <trkpt lat=\"${pt.lat}\" lon=\"${pt.lon}\"></trkpt>\n")
            }
        }
        sb.append("    </trkseg>\n")
        sb.append("  </trk>\n")
    }
    sb.append("</gpx>\n")
    return sb.toString()
}
