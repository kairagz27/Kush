# Kush

**Offline strength-training tracker for Android.** Stop guessing what you lifted last week. Kush puts the previous weight and reps next to each working set, so you can decide what to lift today. Plan the week, log your lifts, and see what you actually completed. The workout log stays on the device.

Kotlin Multiplatform · Compose Multiplatform · Material 3 · Kotlin Coroutines

[Try the workout flow](#try-the-workout-flow) · [My contribution](#my-contribution) · [Architecture](#architecture) · [Build and test](#build-and-test) · [Русский](README.ru.md)

<p>
  <a href="docs/screenshots/weekly-plan.png"><img src="docs/screenshots/weekly-plan.png" width="220" alt="Weekly plan with Full Body A assigned to today"></a>
  <a href="docs/screenshots/workout.png"><img src="docs/screenshots/workout.png" width="220" alt="Restored workout with a completed 60 kg by 8 reps squat set"></a>
  <a href="docs/screenshots/history.png"><img src="docs/screenshots/history.png" width="220" alt="History with one completed Full Body A workout"></a>
</p>

Android preview: assign a routine to a weekday, return to a saved in-progress set, then review the finished session in History.

## My contribution

I'm **[Agzam Kairbek](https://github.com/kairagz27)**, the developer and maintainer of Kush. I started this project because I wanted a faster way to look up my last working sets at the gym.

- **Weekly plan and routines.** Connected preset and custom routines to recurring weekdays. Starting a planned workout opens the routine for that day. [Weekly plan logic](composeApp/src/commonMain/kotlin/kz/kush/WeeklyPlan.kt)
- **Logging during a workout.** Put previous results alongside editable weight and reps, added drag reordering and per-exercise rest periods, and made sure unchecked sets stay out of the final summary. [Workout screen](composeApp/src/commonMain/kotlin/kz/kush/WorkoutSession.kt)
- **Recovery and local history.** Persisted the in-progress session separately from completed workouts. On Android, finishing a workout saves the history and clears the draft in one storage commit. The tests cover restart, repeated finish, and retry after a failed write. [Android storage](composeApp/src/androidMain/kotlin/kz/kush/MainActivity.kt) · [Regression tests](composeApp/src/commonTest/kotlin/kz/kush/ActiveWorkoutStorageTest.kt)

Kush also has an exercise catalog with muscle and equipment filters, favorites, custom exercises, and 13 bundled technique videos for offline playback on Android. The interface supports English, Kazakh and Russian, with light and dark themes.

## Try the workout flow

1. Open **Weekly plan** and assign a routine to today. Return home and tap **Start planned workout**.
2. Enter the weight and reps for a set and check it off. On a repeat workout, see the previous result in the **Previous** column.
3. Close and reopen Kush. The **Workout** tab restores the active session and its logged set.
4. Tap **Finish** and open **History**. Only checked sets count towards the workout totals.

## Architecture

```mermaid
flowchart LR
    subgraph common["Shared Kotlin / Compose"]
        Plan["Weekly plan + routines"] --> UI["Compose workout and history screens"]
        UI --> Log["WorkoutLog: active draft + completed history"]
        Log --> Codec["Draft serialization + storage contracts"]
    end
    subgraph android["Android"]
        Codec --> Adapter["Storage adapter in MainActivity"]
        Adapter --> Store[("SharedPreferences")]
    end
```

The shared code owns weekday assignments, set editing, training volume and the transition from draft to history. Android provides local storage; there is no server or account required for the workout flow. [Shared domain](composeApp/src/commonMain/kotlin/kz/kush/Domain.kt) · [Draft format and storage contract](composeApp/src/commonMain/kotlin/kz/kush/WorkoutDraftStorage.kt)

## Build and test

Use JDK 17 or 21 and Android SDK 35. From the repository root:

```sh
./gradlew :composeApp:assembleDebug :composeApp:testDebugUnitTest :composeApp:desktopTest
./gradlew :composeApp:installDebug
```

On Windows, use `gradlew.bat` with the same tasks. The debug APK is at `composeApp/build/outputs/apk/debug/composeApp-debug.apk`; Android 8.0+ is required. The preview uses `kz.kush.preview`. To retain existing preview data, update in place with the same signing key. [Build configuration](composeApp/build.gradle.kts)

**Verification:** The documented 0.2.10 preview passed 64 tests on Android JVM and 64 on Desktop JVM. See the [storage tests](composeApp/src/commonTest/kotlin/kz/kush/ActiveWorkoutStorageTest.kt) and [draft tests](composeApp/src/commonTest/kotlin/kz/kush/WorkoutDraftTest.kt) for what is covered.

**Scope:** This branch is the Android portfolio preview (`0.2.10-preview`). Desktop (`./gradlew :composeApp:run`) and iOS targets are available for development; iOS requires macOS and Xcode. The [newer 0.2.13 preview](https://github.com/kairagz27/Kush/pull/5) is a separate draft PR, not part of this branch or a public store release.

## License

Kush's original source code is available under the [MIT License](LICENSE). The bundled exercise videos, thumbnails, fonts, and third-party tooling are subject to their own terms.

## Credits and release notes

Exercise technique videos are provided by Your Move and credited next to the player and previews. Android bundles 13 videos for offline playback inside the app. The media catalog pins the original sources to commit `81c4c84c66ddbcf96731e74b14c55c267ab04cc3`. [Media catalog](composeApp/src/commonMain/kotlin/kz/kush/ExerciseMediaCatalog.kt) · [Your Move Exercise API](https://ymove.app/exercise-api) · [Video license](https://ymove.app/free-exercise-videos#license)

Inter, Lora, and Bodoni Moda are bundled unchanged under the SIL Open Font License 1.1. [Bundled font licenses](composeApp/src/commonMain/composeResources/files/font-licenses/) · [Font sources and attributions](https://github.com/kairagz27/TamaqAI-Portfolio/blob/7fc21d23a674bf82479520953463a6c12fdadd51/docs/licenses/fonts.json)

See the [changelog](CHANGELOG.md) for previous Preview releases.
