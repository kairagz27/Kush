import XCTest

final class WorkoutFlowTests: XCTestCase {
    @MainActor
    func testScheduledSetSurvivesTerminationAndFinishesOnce() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-kush_language", "EN", "-kush_profile_seen", "YES"]
        app.launch()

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
        tap("History", in: app)
        _ = visible("Workouts saved: 1", in: app)
        _ = visible("Full Body A", in: app)
        _ = visible("Barbell squat", in: app)
        _ = visible("60 × 8", in: app)

        app.terminate()
        app.launch()
        tap("History", in: app)
        _ = visible("Workouts saved: 1", in: app)
        _ = visible("60 × 8", in: app)

        verifyShazmWithMixedWeights(in: app)
    }

    @MainActor
    private func verifyShazmWithMixedWeights(in app: XCUIApplication) {
        tap("Train", in: app)
        tap("Start planned workout", in: app)
        let pastSets = [(weight: "24", reps: "10"), (weight: "24", reps: "8"), (weight: "16", reps: "10")]
        for (offset, set) in pastSets.enumerated() {
            let row = offset + 1
            enter(set.weight, in: visible("workout-squat-\(row)-weight", in: app), replacingCharacters: row == 1 ? 2 : 0)
            enter(set.reps, in: visible("workout-squat-\(row)-reps", in: app), replacingCharacters: 1)
            tap("workout-squat-\(row)-check", in: app)
        }
        _ = visible("592 kg", in: app, towardsTop: true)
        tap("Finish", in: app)

        tap("Enable", in: app)
        enter("8", in: visible("shazm-sleep-hours", in: app))
        for choice in ["rested-2", "energy-2", "soreness-0", "mood-2", "meal-0"] {
            tap("shazm-\(choice)", in: app)
        }
        tap("See advice", in: app)
        _ = visible("Ready for a small step", in: app, towardsTop: true)
        tap("Close", in: app)

        tap("Start planned workout", in: app)
        _ = visible("Ready for a small step", in: app)
        tap("Close", in: app)
        tap("workout-squat-1-check", in: app)
        _ = visible("144 kg", in: app, towardsTop: true)
        tap("Shazm · Today's advice", in: app)
        _ = visible("24 × 9", in: app, partial: true)
        _ = visible("16 × 10", in: app, partial: true)
        tap("Apply", in: app)

        _ = visible("144 kg", in: app, towardsTop: true)
        tap("workout-squat-2-check", in: app)
        tap("workout-squat-3-check", in: app)
        _ = visible("520 kg", in: app, towardsTop: true)
        visible("Finish", in: app).doubleTap()
        tap("History", in: app)
        _ = visible("Workouts saved: 3", in: app)
        _ = visible("24 × 6", in: app)
        _ = visible("24 × 9", in: app)
        _ = visible("16 × 10", in: app)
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
    private func tap(_ label: String, in app: XCUIApplication, partial: Bool = false) {
        visible(label, in: app, partial: partial).tap()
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
