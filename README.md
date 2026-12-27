# Encryptor

Encryptor is a Compose Multiplatform encryption app targeting Android, iOS, and desktop (macOS, Windows, and Linux).

## Features

- AES-256 text encryption and decryption.
- RSA public-key exchange with RSA-2048/OAEP for new messages.
- Image encryption to a shareable text file and image decryption.
- English, Chinese, and German UI.
- Legacy AES-CBC ciphertext decryption and legacy RSA-1024/PKCS#1 message decryption.

New AES ciphertexts use the versioned `ENC1.AESGCM` envelope, and new RSA messages use `RSA2.OAEP` with OAEP/SHA-256. These new formats are intentionally not interoperable with the legacy Android app for new messages; the legacy formats remain readable for migration.

## Project structure

- [/shared](./shared/src) contains the shared Compose UI and platform-specific implementations:
  - [commonMain](./shared/src/commonMain/kotlin) is shared by all targets.
  - [androidMain](./shared/src/androidMain/kotlin) contains Android file actions and keystore storage.
  - [jvmCommonMain](./shared/src/jvmCommonMain/kotlin) contains the JVM crypto engine shared by Android and Desktop.
  - [iosMain](./shared/src/iosMain/kotlin) contains the iOS Compose entry point.
- [/androidApp](./androidApp) is the Android application entry point.
- [/desktopApp](./desktopApp) is the desktop (JVM) application entry point.
- [/iosApp](./iosApp) contains the iOS application and Swift implementations of the crypto and file action interfaces.

## Build and run

- Desktop: `./gradlew :desktopApp:run`
- Crypto tests: `./gradlew :shared:jvmTest`
- Android: `./gradlew :androidApp:assembleDebug` or open the project in Android Studio and run the `androidApp` configuration.
- iOS: open `iosApp/iosApp.xcodeproj` in Xcode on macOS and run the `iosApp` scheme. Xcode builds and embeds the shared Compose framework through the Gradle wrapper.

Android stores the shared key and RSA key pair encrypted with an Android Keystore key, and iOS uses Keychain. Desktop persists these values in the current OS user's Java Preferences store; protect the desktop account because those preferences are not encrypted by the app.

The previous Android release remains available on [Google Play](https://play.google.com/store/apps/details?id=com.yangdai.encryptor).
