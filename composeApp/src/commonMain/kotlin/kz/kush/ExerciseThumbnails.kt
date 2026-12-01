package kz.kush

import kz.kush.resources.Res
import kz.kush.resources.thumb_bench
import kz.kush.resources.thumb_cable_lateral_raise
import kz.kush.resources.thumb_db_lateral_raise
import kz.kush.resources.thumb_deadlift
import kz.kush.resources.thumb_face_pull
import kz.kush.resources.thumb_goblet_squat
import kz.kush.resources.thumb_hammer_curl
import kz.kush.resources.thumb_kb_swing
import kz.kush.resources.thumb_lat_pulldown
import kz.kush.resources.thumb_leg_extension
import kz.kush.resources.thumb_leg_press
import kz.kush.resources.thumb_machine_chest_press
import kz.kush.resources.thumb_squat
import org.jetbrains.compose.resources.DrawableResource

// Stills from the same exact provider clips as the bundled technique videos.
internal fun exerciseThumbnail(id: String): DrawableResource? = when (id) {
    "bench" -> Res.drawable.thumb_bench
    "cable-lateral-raise" -> Res.drawable.thumb_cable_lateral_raise
    "db-lateral-raise" -> Res.drawable.thumb_db_lateral_raise
    "deadlift" -> Res.drawable.thumb_deadlift
    "face-pull" -> Res.drawable.thumb_face_pull
    "goblet-squat" -> Res.drawable.thumb_goblet_squat
    "hammer-curl" -> Res.drawable.thumb_hammer_curl
    "kb-swing" -> Res.drawable.thumb_kb_swing
    "lat-pulldown" -> Res.drawable.thumb_lat_pulldown
    "leg-extension" -> Res.drawable.thumb_leg_extension
    "leg-press" -> Res.drawable.thumb_leg_press
    "machine-chest-press" -> Res.drawable.thumb_machine_chest_press
    "squat" -> Res.drawable.thumb_squat
    else -> null
}
