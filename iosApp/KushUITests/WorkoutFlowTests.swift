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
            : NSPredicate(format: "label == %@ OR label BEGINSWITH %@ OR label BEGINSWITH %@", label, label + ",", label + "\n")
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
