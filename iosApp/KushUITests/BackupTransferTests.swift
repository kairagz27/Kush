import XCTest

final class BackupTransferTests: XCTestCase {
    @MainActor
    func testImportsAndroidBackupAndExportsReturnCopy() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-kush_language", "EN", "-kush_profile_seen", "YES", "-kush-backup-transfer-test"]
        app.launch()

        tap("Settings menu", in: app)
        tap("Data", in: app)
        tap("Restore from file", in: app)
        waitFor("Workouts · 1", in: app)
        tap("Restore", in: app)
        waitFor("Data restored.", in: app)

        tap("Restore from file", in: app)
        waitFor("Workouts · 1", in: app)
        tap("Back up current data", in: app)
        waitFor("Backup saved.", in: app)
        tap("Replace data", in: app)
        waitFor("Data restored.", in: app)
        tap("Close", in: app)

        app.terminate()
        app.launch()
        waitFor("480 kg", in: app)
        tap("history-from-workout", in: app)
        waitFor("Workouts saved: 1", in: app)
        waitFor("60 × 6", in: app)
    }

    @MainActor
    @discardableResult
    private func waitFor(_ title: String, in app: XCUIApplication) -> XCUIElement {
        let match = app.descendants(matching: .any).matching(NSPredicate(
            format: "identifier == %@ OR label == %@ OR label BEGINSWITH %@ OR label BEGINSWITH %@",
            title, title, title + ",", title + "\n")).firstMatch
        XCTAssertTrue(match.waitForExistence(timeout: 12), "Missing '\(title)' in \(app.debugDescription)")
        return match
    }

    @MainActor
    private func tap(_ title: String, in app: XCUIApplication) {
        let element = waitFor(title, in: app)
        for _ in 0..<3 where !element.isHittable { app.swipeUp() }
        XCTAssertTrue(element.isHittable, "Element '\(title)' is not tappable")
        element.tap()
    }

}
