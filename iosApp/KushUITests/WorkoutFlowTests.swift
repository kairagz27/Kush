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

        replaceText(in: visible("Weight, set 1", in: app), with: "60")
        replaceText(in: visible("Reps, set 1", in: app), with: "8")
        tap("Check set 1", in: app)
        _ = visible("Uncheck set 1", in: app)

        XCUIDevice.shared.press(.home)
        app.activate()
        _ = visible("Uncheck set 1", in: app)
        app.terminate()
        XCTAssertTrue(app.wait(for: .notRunning, timeout: 10))
        app.launch()
        _ = visible("Full Body A", in: app)
        _ = visible("Uncheck set 1", in: app)

        visible("Finish", in: app).doubleTap()
        tap("History", in: app)
        _ = visible("Workouts saved: 1", in: app)
        _ = visible("Full Body A", in: app)
        _ = visible("60 × 8", in: app)

        app.terminate()
        app.launch()
        tap("History", in: app)
        _ = visible("Workouts saved: 1", in: app)
        _ = visible("60 × 8", in: app)
    }

    @MainActor
    private func replaceText(in field: XCUIElement, with value: String) {
        field.tap()
        let oldValue = (field.value as? String) ?? ""
        if !oldValue.isEmpty && oldValue.allSatisfy(\.isNumber) {
            field.typeText(String(repeating: XCUIKeyboardKey.delete.rawValue, count: oldValue.count))
        }
        field.typeText(value)
    }

    @MainActor
    private func tap(_ label: String, in app: XCUIApplication, partial: Bool = false) {
        visible(label, in: app, partial: partial).tap()
    }

    @MainActor
    private func visible(_ label: String, in app: XCUIApplication, partial: Bool = false) -> XCUIElement {
        let predicate = partial
            ? NSPredicate(format: "label CONTAINS %@", label)
            : NSPredicate(format: "label == %@ OR label BEGINSWITH %@ OR label BEGINSWITH %@", label, label + ",", label + "\n")
        let matches = app.descendants(matching: .any).matching(predicate)
        _ = matches.firstMatch.waitForExistence(timeout: 5)
        for _ in 0..<4 {
            if let match = matches.allElementsBoundByIndex.first(where: \.isHittable) {
                return match
            }
            app.swipeUp()
        }
        XCTFail("Missing visible element '\(label)'. \(app.debugDescription)")
        return matches.firstMatch
    }
}
