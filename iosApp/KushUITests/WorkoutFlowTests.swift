import XCTest

final class WorkoutFlowTests: XCTestCase {
    @MainActor
    func testScheduledSetSurvivesTerminationAndFinishesOnce() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-kush_language", "EN", "-kush_profile_seen", "YES"]
        app.launch()

        tap("Quick start", in: app)
        _ = visible("Full Body A", in: app, partial: true)
        tap("start-starter-workout", in: app)
        _ = visible("Enter your first working set's weight and reps", in: app, partial: true)
        _ = visible("workout-squat-1-weight", in: app)
        tap("Leave workout", in: app)
        tap("Discard workout", in: app)
        tap("lift-goal-edit", in: app)
        tap("lift-goal-exercise-squat", in: app)
        enter("80", in: visible("lift-goal-weight", in: app))
        tap("lift-goal-save", in: app)
        _ = visible("Barbell squat · 80 kg × 1", in: app)

        tap("Weekly plan", in: app)
        tap("· Today", in: app, partial: true)
        tap("Full Body", in: app)
        tap("Full Body A", in: app)
        tap("Done", in: app)
        tap("Start planned workout", in: app)

        enter("60", in: visible("Weight, set 1", in: app))
        // The first squat set is prefilled with six reps by Full Body A.
        enter("8", in: visible("Reps, set 1", in: app), replacingCharacters: 1)
        tap("Check set 1", in: app)
        _ = visible("Uncheck set 1", in: app)
        _ = visible("480 kg", in: app, towardsTop: true)

        XCUIDevice.shared.press(.home)
        app.activate()
        _ = visible("Uncheck set 1", in: app)
        app.terminate()
        XCTAssertTrue(app.wait(for: .notRunning, timeout: 10))
        app.launch()
        _ = visible("Full Body A", in: app)
        _ = visible("Uncheck set 1", in: app)
        _ = visible("480 kg", in: app, towardsTop: true)

        visible("Finish", in: app).doubleTap()
        _ = visible("first-workout-saved", in: app)
        _ = visible("Last workout · 60 kg × 8", in: app)
        tap("History", in: app)
        _ = visible("Workouts saved: 1", in: app)
        _ = visible("Full Body A", in: app)
        _ = visible("Barbell squat", in: app)
        _ = visible("60 × 8", in: app)

        app.terminate()
        app.launch()
        _ = visible("Barbell squat · 80 kg × 1", in: app)
        tap("History", in: app)
        _ = visible("Workouts saved: 1", in: app)
        _ = visible("60 × 8", in: app)

        verifyShazmWithMixedWeights(in: app)
    }

    @MainActor
    private func verifyShazmWithMixedWeights(in app: XCUIApplication) {
        startFullBodyFromLibrary(in: app)
        let pastSets = [(weight: "24", reps: "10"), (weight: "24", reps: "8"), (weight: "16", reps: "10")]
        for (offset, set) in pastSets.enumerated() {
            let row = offset + 1
            enter(set.weight, in: visible("workout-squat-\(row)-weight", in: app), replacingCharacters: row == 1 ? 2 : 0)
            enter(set.reps, in: visible("workout-squat-\(row)-reps", in: app), replacingCharacters: 1)
            tap("workout-squat-\(row)-check", in: app)
        }
        _ = visible("592 kg", in: app, towardsTop: true)
        tap("Finish", in: app)

        completeReadyCheckIn(in: app)
        tap("Close", in: app)

        startFullBodyFromLibrary(in: app)
        tap("workout-squat-1-check", in: app)
        _ = visible("144 kg", in: app, towardsTop: true)
        tap("Shazm · Today's advice", in: app)
        _ = visible("24 × 9", in: app, partial: true)
        _ = visible("16 × 10", in: app, partial: true)
        tap("Apply", in: app)
        _ = visible("Progression applied to your current workout.", in: app, towardsTop: true)
        tap("Close", in: app)

        _ = visible("144 kg", in: app, towardsTop: true)
        tap("workout-squat-2-check", in: app)
        tap("workout-squat-3-check", in: app)
        _ = visible("520 kg", in: app, towardsTop: true)
        visible("Finish", in: app).doubleTap()
        tap("History", in: app)
        _ = visible("Workouts saved: 3", in: app)
        _ = visible("24 × 6 · 24 × 9 · 16 × 10", in: app)
    }

    @MainActor
    func testPlannedProgressionOnRestDaySurvivesTerminationAndCanBeUndone() {
        continueAfterFailure = false
        let app = launchForPlannedShazm()
        _ = visible("Today is a scheduled rest day.", in: app)
        completeReadyCheckIn(in: app)
        _ = visible("Arm day", in: app)
        _ = visible("tomorrow ·", in: app, partial: true)
        verifyArmDayChanges(in: app)

        visible("shazm-save-planned-progression", in: app).doubleTap()
        _ = visible("Added to Arm day · tomorrow", in: app, towardsTop: true)
        verifyArmDayChanges(in: app)
        tap("shazm-view-in-plan", in: app)
        _ = visible("Scheduled: Arm day", in: app)
        _ = visible("Shazm progression", in: app)
        verifyArmDayChanges(in: app)

        app.terminate()
        XCTAssertTrue(app.wait(for: .notRunning, timeout: 10))
        app.launch()
        tap("shazm-home-open", in: app)
        _ = visible("Added to Arm day · tomorrow", in: app)
        verifyArmDayChanges(in: app)
        tap("shazm-cancel-planned-progression", in: app)
        _ = visible("shazm-save-planned-progression", in: app, towardsTop: true)
        XCTAssertFalse(app.descendants(matching: .any)["shazm-planned-progression-added"].exists)
    }

    @MainActor
    func testSavedProgressionWithTodaysReadyCheckInStartsAndFinishesOnce() {
        continueAfterFailure = false
        let app = launchForPlannedShazm()
        _ = visible("Start planned workout", in: app)
        completeReadyCheckIn(in: app)
        verifyArmDayChanges(in: app)
        tap("shazm-save-planned-progression", in: app)
        _ = visible("Added to Arm day · today", in: app, towardsTop: true)
        tap("Close", in: app)

        tap("Start planned workout", in: app, towardsTop: true)
        tap("workout-preacher-curl-1-check", in: app)
        tap("workout-preacher-curl-2-check", in: app)
        _ = visible("480 kg", in: app, towardsTop: true)
        visible("Finish", in: app).doubleTap()
        _ = visible("shazm-workout-result", in: app)
        _ = visible("24 kg × 11 → 24 kg × 11", in: app)
        tap("shazm-effort-right", in: app)
        _ = visible("✓ About right", in: app)
        tap("History", in: app)
        _ = visible("Workouts saved: 2", in: app)
        _ = visible("24 × 11 · 24 × 9", in: app)
    }

    @MainActor
    private func launchForPlannedShazm() -> XCUIApplication {
        let app = XCUIApplication()
        app.launchArguments = ["-kush_language", "EN", "-kush_profile_seen", "YES"]
        app.launch()
        return app
    }

    @MainActor
    private func startFullBodyFromLibrary(in app: XCUIApplication) {
        tap("Library", in: app)
        tap("Full Body", in: app)
        tap("Full Body A", in: app)
        tap("Start workout", in: app)
        // READY can open the existing active-workout advice automatically.
        let advice = app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", "Ready for a small step"))
        if advice.firstMatch.waitForExistence(timeout: 3) { tap("Close", in: app) }
    }

    @MainActor
    private func completeReadyCheckIn(in app: XCUIApplication) {
        tap("shazm-home-open", in: app)
        enter("8", in: visible("shazm-sleep-hours", in: app))
        for choice in ["rested-2", "energy-2", "soreness-0", "mood-2", "meal-0"] {
            tap("shazm-\(choice)", in: app)
        }
        tap("shazm-see-advice", in: app)
        _ = visible("Ready for a small step", in: app, towardsTop: true)
    }

    @MainActor
    private func verifyArmDayChanges(in app: XCUIApplication) {
        _ = visible("24 kg × 10 → 24 kg × 11", in: app, partial: true)
        _ = visible("24 kg × 8 → 24 kg × 9", in: app, partial: true)
    }

    @MainActor
    private func enter(_ value: String, in field: XCUIElement, replacingCharacters: Int = 0) {
        field.coordinate(withNormalizedOffset: CGVector(dx: 0.85, dy: 0.5)).tap()
        if replacingCharacters > 0 {
            field.typeText(String(repeating: XCUIKeyboardKey.delete.rawValue, count: replacingCharacters))
        }
        field.typeText(value)
    }

    @MainActor
    private func tap(_ label: String, in app: XCUIApplication, partial: Bool = false, towardsTop: Bool = false) {
        visible(label, in: app, partial: partial, towardsTop: towardsTop).tap()
    }

    @MainActor
    private func visible(
        _ label: String,
        in app: XCUIApplication,
        partial: Bool = false,
        towardsTop: Bool = false
    ) -> XCUIElement {
        let predicate = partial
            ? NSPredicate(format: "label CONTAINS %@", label)
            : NSPredicate(format: "identifier == %@ OR label == %@ OR label BEGINSWITH %@ OR label BEGINSWITH %@",
                          label, label, label + ",", label + "\n")
        let matches = app.descendants(matching: .any).matching(predicate)
        _ = matches.firstMatch.waitForExistence(timeout: 5)
        for _ in 0..<4 {
            if let match = matches.allElementsBoundByIndex.first(where: \.isHittable) {
                return match
            }
            if towardsTop {
                app.swipeDown()
            } else {
                app.swipeUp()
            }
        }
        XCTFail("Missing visible element '\(label)'. \(app.debugDescription)")
        return matches.firstMatch
    }
}
