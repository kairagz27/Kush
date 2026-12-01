package kz.kush

// Provider-published free MP4s, pinned so a rename cannot silently swap a technique.
private const val YMoveMedia =
    "https://raw.githubusercontent.com/ymove-app/exercise-api/81c4c84c66ddbcf96731e74b14c55c267ab04cc3/free-videos/"
private const val YMoveCredit = "Exercise video by Your Move"
private const val YMoveCreditUrl = "https://ymove.app/exercise-api"

internal fun exerciseVideoFor(exerciseId: String): ExerciseVideo? {
    val name = when (exerciseId) {
        "bench" -> "barbell-bench-press-122b71.mp4"
        "squat" -> "barbell-back-squat.mp4"
        "deadlift" -> "barbell-deadlift.mp4"
        "db-lateral-raise" -> "dumbbell-lateral-raise-27a4de.mp4"
        "hammer-curl" -> "hammer-curls.mp4"
        "goblet-squat" -> "dumbbell-goblet-squat-202e4f.mp4"
        "kb-swing" -> "kettlebell-swing.mp4"
        "lat-pulldown" -> "lat-pulldown.mp4"
        "machine-chest-press" -> "seated-machine-chest-press.mp4"
        "cable-lateral-raise" -> "cable-lateral-raise.mp4"
        "face-pull" -> "cable-rope-face-pull.mp4"
        "leg-extension" -> "leg-extension.mp4"
        "leg-press" -> "leg-press.mp4"
        else -> return null
    }
    return ExerciseVideo(YMoveMedia + name, YMoveCredit, YMoveCreditUrl)
}
