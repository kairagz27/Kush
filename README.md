# Kush

Kush is a strength-training tracker for Android and iPhone. Plan your training week, log weights and reps, and review completed sessions and training volume. Your workout data stays on your device.

## What you can do

- Schedule a preset routine or your own template on a repeating weekly plan. Open **Weekly plan** from the home screen or **Library → Programs**.
- Log weight and reps for each set, mark completed sets, and pick up an active workout after reopening the app. Add notes, set rest periods, and reorder exercises by dragging their cards.
- Review completed workouts, sets, and training volume in **History**. Only checked sets count toward the workout summary and history.
- Search the built-in exercise catalog, filter by muscle group and equipment, and save favorites. Kush includes four preset programs, custom programs and exercises, and offline technique videos on Android.
- Use the app in English, Kazakh, or Russian, with light and dark themes, an optional local profile, and training goals.

## Try the workout flow

1. Open **Weekly plan**, select today, and assign a preset routine or a saved template.
2. Return to the home screen and tap **Start planned workout**.
3. Enter a weight and rep count on an exercise row, then check off the set.
4. Close and relaunch Kush. The **Workout** tab opens with the active session and the logged set.
5. Tap **Finish**, then open **History** to view the workout.

To test recovery after process death, run `adb shell am force-stop kz.kush.preview` between logging a set and reopening Kush.

## Android screenshots

<p>
  <a href="docs/screenshots/weekly-plan.png"><img src="docs/screenshots/weekly-plan.png" width="220" alt="Weekly plan with Full Body A assigned to today"></a>
  <a href="docs/screenshots/workout.png"><img src="docs/screenshots/workout.png" width="220" alt="Restored workout with a completed 60 kg by 8 reps squat set"></a>
  <a href="docs/screenshots/history.png"><img src="docs/screenshots/history.png" width="220" alt="History with one completed Full Body A workout"></a>
</p>

## Android build and tests

The `:composeApp` module uses Kotlin 2.4.10, Compose Multiplatform 1.8.2, Material 3, and Kotlin coroutines. Local Android storage uses `SharedPreferences`. The Gradle wrapper uses Gradle 8.10.2 and the Android Gradle Plugin is 8.7.3. [Build configuration](composeApp/build.gradle.kts)

Install JDK 17 or 21 and Android SDK 35. Open the repository in Android Studio and run the **composeApp** configuration on an emulator or connected device, or use the wrapper from the repository root.

```sh
./gradlew :composeApp:assembleDebug :composeApp:testDebugUnitTest :composeApp:desktopTest
./gradlew :composeApp:installDebug
```

On Windows, use `.\gradlew.bat` with the same tasks. `installDebug` requires an attached Android device or a running emulator.

`testDebugUnitTest` runs the shared tests as Android JVM unit tests. `desktopTest` runs them on the Desktop JVM. The suite covers draft restoration, repeated completion, failed writes and retries, and compatibility with existing history. [Workout storage regression tests](composeApp/src/commonTest/kotlin/kz/kush/ActiveWorkoutStorageTest.kt)

- This checkout builds `0.2.10-preview` (version code 30) to `composeApp/build/outputs/apk/debug/composeApp-debug.apk`. Android 8.0 (API 26) or later is required.
- Preview uses the application ID `kz.kush.preview`. Keep an existing Preview installation in place to preserve its app data. Android requires its original signing key for an in-place upgrade. Ordinary Kush uses its own application ID, `kz.kush`.
- The default debug signing key is for local testing. A store release requires a separate signing key.

## iPhone diary beta

GitHub Actions builds the shared Xcode scheme `Kush`, launches it on iPhone Simulator, and tests workout recovery. The manual TestFlight workflow requires an Apple team and signing setup. [iPhone beta guide for Windows](docs/ios-beta.md)

You can run Desktop with `./gradlew :composeApp:run`. Desktop and iOS technique videos use online media. Written exercise cues remain available offline.

## Workout flow in the code

| Step | Where to look |
| --- | --- |
| Plan and start a session | [WeeklyPlan.kt](composeApp/src/commonMain/kotlin/kz/kush/WeeklyPlan.kt) defines weekday assignments. [App.kt](composeApp/src/commonMain/kotlin/kz/kush/App.kt) resolves today's routine and starts the session. |
| Edit and save the draft | [WorkoutSession.kt](composeApp/src/commonMain/kotlin/kz/kush/WorkoutSession.kt) sends set edits and completion changes. [WorkoutDraftStorage.kt](composeApp/src/commonMain/kotlin/kz/kush/WorkoutDraftStorage.kt) encodes the draft and [MainActivity.kt](composeApp/src/androidMain/kotlin/kz/kush/MainActivity.kt) persists it in Android `SharedPreferences`. |
| Restore the draft | [Domain.kt](composeApp/src/commonMain/kotlin/kz/kush/Domain.kt) loads the saved draft when `WorkoutLog` is created. [App.kt](composeApp/src/commonMain/kotlin/kz/kush/App.kt) uses it to reopen the active workout. |
| Save and display the completed workout | [Domain.kt](composeApp/src/commonMain/kotlin/kz/kush/Domain.kt) completes the draft through `WorkoutLog.finishDraft`. [MainActivity.kt](composeApp/src/androidMain/kotlin/kz/kush/MainActivity.kt) writes the history entry and clears the draft together. [App.kt](composeApp/src/commonMain/kotlin/kz/kush/App.kt) refreshes **History**. |

## License

Kush's original source code is available under the [MIT License](LICENSE). The bundled exercise videos, thumbnails, fonts, and third-party tooling are subject to their own terms.

## Credits and release notes

Exercise technique videos are provided by Your Move and credited next to the player and previews. Android bundles 13 videos for offline playback inside the app. The media catalog pins the original sources to commit `81c4c84c66ddbcf96731e74b14c55c267ab04cc3`. [Media catalog](composeApp/src/commonMain/kotlin/kz/kush/ExerciseMediaCatalog.kt) · [Your Move Exercise API](https://ymove.app/exercise-api) · [Video license](https://ymove.app/free-exercise-videos#license)

Inter, Lora, and Bodoni Moda are bundled unchanged under the SIL Open Font License 1.1. [Bundled font licenses](composeApp/src/commonMain/composeResources/files/font-licenses/) · [Font sources and attributions](https://github.com/kairagz27/TamaqAI-Portfolio/blob/7fc21d23a674bf82479520953463a6c12fdadd51/docs/licenses/fonts.json)

See the [changelog](CHANGELOG.md) for previous Preview releases.
