import XCTest

final class BackupTransferTests: XCTestCase {
    private let fixture = "Kush-Android-transfer"

    @MainActor
    func testImportsAndroidBackupAndExportsToFiles() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-kush_language", "EN", "-kush_profile_seen", "YES"]
        app.launch()

        showData(in: app)
        openFixture(in: app)
        waitFor("Workouts · 1", in: app)
        tap("Restore", in: app)
        waitFor("Data restored.", in: app)

        openFixture(in: app)
        waitFor("Workouts · 1", in: app)
        tap("Back up current data", in: app)
        selectKushDirectoryIfNeeded(in: app)
        waitForPicker(["Save", "Copy", "Export"], in: app).tap()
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
    private func showData(in app: XCUIApplication) {
        tap("Settings menu", in: app)
        tap("Data", in: app)
    }

    @MainActor
    private func openFixture(in app: XCUIApplication) {
        tap("Restore from file", in: app)
        selectKushDirectoryIfNeeded(in: app)
        waitForPicker([fixture], in: app).tap()
    }

    @MainActor
    private func selectKushDirectoryIfNeeded(in app: XCUIApplication) {
        if pickerMatch([fixture], in: app) != nil { return }
        if let phone = pickerMatch(["On My iPhone"], in: app) {
            phone.tap()
        } else if let browse = pickerMatch(["Browse"], in: app, type: .button) {
            browse.tap()
            if let phone = pickerMatch(["On My iPhone"], in: app) { phone.tap() }
        }
        if pickerMatch([fixture], in: app) == nil,
           let folder = pickerMatch(["Kush"], in: app, exact: true, type: .cell)
            ?? pickerMatch(["Kush"], in: app, exact: true, type: .button) {
            folder.tap()
        }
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

    @MainActor
    private func waitForPicker(_ titles: [String], in app: XCUIApplication) -> XCUIElement {
        for _ in 0..<8 {
            if let match = pickerMatch(titles, in: app) { return match }
            _ = RunLoop.current.run(mode: .default, before: Date().addingTimeInterval(0.5))
        }
        XCTFail("Missing Files picker item \(titles). \(app.debugDescription)")
        return app.buttons.firstMatch
    }

    @MainActor
    private func pickerMatch(_ titles: [String], in app: XCUIApplication, exact: Bool = false,
                             type: XCUIElement.ElementType = .any) -> XCUIElement? {
        let roots = [app, XCUIApplication(bundleIdentifier: "com.apple.DocumentsApp"),
                     XCUIApplication(bundleIdentifier: "com.apple.springboard")]
        for root in roots where root.state != .notRunning {
            for title in titles {
                let predicate = NSPredicate(format: exact ? "label == %@ OR identifier == %@"
                    : "label BEGINSWITH %@ OR identifier == %@", title, title)
                let candidates = root.descendants(matching: type).matching(predicate).allElementsBoundByIndex
                if let match = candidates.first(where: { $0.isHittable && !$0.frame.isEmpty }) { return match }
            }
        }
        return nil
    }
}
