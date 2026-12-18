import Foundation
import UIKit

enum BmAppIconError: Error {
    case unsupported
    case unknownIcon(String)
    case notActive
    case failed(Error)
}

/// Thin wrapper over `UIApplication.setAlternateIconName`.
/// Icon names are the names of the alternate `.appiconset`s; `"default"` is the primary icon.
@objc public class BmAppIcon: NSObject {

    static let defaultIcon = "default"

    var isSupported: Bool {
        UIApplication.shared.supportsAlternateIcons
    }

    /// Alternate icon names Xcode wrote into Info.plist (CFBundleAlternateIcons),
    /// for iPhone and iPad, plus `"default"`.
    func availableIcons() -> [String] {
        var names: [String] = [BmAppIcon.defaultIcon]
        let info = Bundle.main.infoDictionary ?? [:]
        for key in ["CFBundleIcons", "CFBundleIcons~ipad"] {
            guard let icons = info[key] as? [String: Any],
                  let alternates = icons["CFBundleAlternateIcons"] as? [String: Any] else { continue }
            for name in alternates.keys.sorted() where !names.contains(name) {
                names.append(name)
            }
        }
        return names
    }

    func currentIcon() -> String {
        UIApplication.shared.alternateIconName ?? BmAppIcon.defaultIcon
    }

    /// Must be called on the main thread.
    /// `completion(true)` - icon was changed, `completion(false)` - it was already active.
    func change(to name: String, completion: @escaping (Result<Bool, BmAppIconError>) -> Void) {
        guard isSupported else {
            completion(.failure(.unsupported))
            return
        }
        guard availableIcons().contains(name) else {
            completion(.failure(.unknownIcon(name)))
            return
        }
        if currentIcon() == name {
            completion(.success(false)) // no call => no system alert
            return
        }
        // iOS refuses the change (and may hang the callback) when the app is not in the foreground.
        guard UIApplication.shared.applicationState == .active else {
            completion(.failure(.notActive))
            return
        }

        let iconName: String? = name == BmAppIcon.defaultIcon ? nil : name
        UIApplication.shared.setAlternateIconName(iconName) { error in
            DispatchQueue.main.async {
                if let error = error {
                    completion(.failure(.failed(error)))
                } else {
                    completion(.success(true))
                }
            }
        }
    }
}
