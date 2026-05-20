// swift-tools-version: 5.9

import PackageDescription

let package = Package(
    name: "VirtualActionMac",
    platforms: [
        .macOS(.v13)
    ],
    products: [
        .executable(name: "VirtualActionMac", targets: ["VirtualActionMac"])
    ],
    targets: [
        .executableTarget(
            name: "VirtualActionMac",
            linkerSettings: [
                .linkedFramework("AppKit"),
                .linkedFramework("Carbon")
            ]
        )
    ]
)
