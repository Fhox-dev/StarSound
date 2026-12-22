# iOS host

`IrideApp.swift` hosts the Kotlin/Compose screen exposed by `IrideSharedUi.MainViewControllerKt`.
The framework targets iOS device ARM64 and iOS Simulator ARM64. Open the root Gradle project on macOS
with Xcode installed to build the framework, then add its generated framework to a SwiftUI iOS app
target and use this file as the app entry point. The current Windows build compiles the shared iOS
sources but cannot produce an Xcode app bundle or run it in an Apple simulator.
