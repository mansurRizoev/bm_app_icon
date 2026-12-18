import Foundation
import Capacitor

@objc(BmAppIconPlugin)
public class BmAppIconPlugin: CAPPlugin, CAPBridgedPlugin {
    public let identifier = "BmAppIconPlugin"
    public let jsName = "BmAppIcon"
    public let pluginMethods: [CAPPluginMethod] = [
        CAPPluginMethod(name: "isSupported", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "getName", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "getAvailableIcons", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "change", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "reset", returnType: CAPPluginReturnPromise)
    ]

    private let implementation = BmAppIcon()

    @objc func isSupported(_ call: CAPPluginCall) {
        DispatchQueue.main.async {
            call.resolve(["value": self.implementation.isSupported])
        }
    }

    @objc func getName(_ call: CAPPluginCall) {
        DispatchQueue.main.async {
            call.resolve([
                "value": self.implementation.currentIcon(),
                "pending": NSNull()
            ])
        }
    }

    @objc func getAvailableIcons(_ call: CAPPluginCall) {
        call.resolve(["icons": implementation.availableIcons()])
    }

    @objc func change(_ call: CAPPluginCall) {
        guard let name = call.getString("name"), !name.isEmpty else {
            call.reject("Option 'name' is required", "UNKNOWN_ICON")
            return
        }
        doChange(call, name: name)
    }

    @objc func reset(_ call: CAPPluginCall) {
        doChange(call, name: BmAppIcon.defaultIcon)
    }

    // `immediate` is ignored: on iOS the change is always applied right away.
    private func doChange(_ call: CAPPluginCall, name: String) {
        DispatchQueue.main.async {
            self.implementation.change(to: name) { result in
                switch result {
                case .success:
                    call.resolve(["applied": true, "pending": false])
                case .failure(.unsupported):
                    call.reject("Alternate icons are not supported on this device", "UNSUPPORTED")
                case .failure(.unknownIcon(let icon)):
                    call.reject("Icon '\(icon)' is not bundled in the app", "UNKNOWN_ICON")
                case .failure(.notActive):
                    call.reject("The app must be in the foreground to change the icon", "NOT_ACTIVE")
                case .failure(.failed(let error)):
                    call.reject("Failed to change icon: \(error.localizedDescription)", "FAILED", error)
                }
            }
        }
    }
}
