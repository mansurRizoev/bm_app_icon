// swift-tools-version: 5.9
import PackageDescription

let package = Package(
    name: "BmAppIcon",
    platforms: [.iOS(.v15)],
    products: [
        .library(
            name: "BmAppIcon",
            targets: ["BmAppIconPlugin"])
    ],
    dependencies: [
        .package(url: "https://github.com/ionic-team/capacitor-swift-pm.git", from: "8.0.0")
    ],
    targets: [
        .target(
            name: "BmAppIconPlugin",
            dependencies: [
                .product(name: "Capacitor", package: "capacitor-swift-pm"),
                .product(name: "Cordova", package: "capacitor-swift-pm")
            ],
            path: "ios/Sources/BmAppIconPlugin"),
        .testTarget(
            name: "BmAppIconPluginTests",
            dependencies: ["BmAppIconPlugin"],
            path: "ios/Tests/BmAppIconPluginTests")
    ]
)
