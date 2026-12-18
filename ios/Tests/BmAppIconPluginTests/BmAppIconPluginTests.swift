import XCTest
@testable import BmAppIconPlugin

class BmAppIconPluginTests: XCTestCase {
    func testAvailableIconsAlwaysContainsDefault() {
        let implementation = BmAppIcon()
        XCTAssertEqual(implementation.availableIcons().first, "default")
    }
}
