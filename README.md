# Table Runner AR

Cross-platform tabletop AR prototype. The original iOS/ARKit Xcode source is preserved in `TableRunnerAR_iOS_project.zip`; an Android/ARCore app is in `android/`.

## Android

Open `android/` in Android Studio, let Gradle sync, then run the `app` configuration on an ARCore-supported Android phone. The app detects horizontal surfaces; tap a detected table to place the runner, use the lower-left joystick to move it, and tap **Заново** to place it again. The runner is anchored to the detected plane, animates while moving, and has a stationary stylized shadow that follows its position.

ARCore requires a supported device, Google Play Services for AR, and camera permission. Emulator and non-ARCore devices are not supported. The Android app uses native Kotlin + ARCore/Sceneform; the existing iOS project uses ARKit/SceneKit.

## iOS

See `TableRunnerAR_iOS_project.zip` for the existing Xcode project and `README_RU.txt` inside the archive for setup instructions. Building/signing the iOS app requires macOS and Xcode.
