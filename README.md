# Encryptor

Encryptor is a Compose Multiplatform encryption app targeting Android, iOS, and desktop (macOS, Windows, and Linux).

## Features

- AES-256 text encryption and decryption.
- RSA public-key exchange with RSA-2048/OAEP for new messages.
- Image encryption to a shareable text file and image decryption.
- English, Chinese, and German UI.
- Legacy AES-CBC ciphertext decryption and legacy RSA-1024/PKCS#1 message decryption.

New AES ciphertexts use the versioned `ENC1.AESGCM` envelope, and new RSA messages use `RSA2.OAEP` with OAEP/SHA-256. These new formats are intentionally not interoperable with the legacy Android app for new messages; the legacy formats remain readable for migration.

## Build and run

- Desktop: `bash gradlew :app:run`
- Crypto tests: `bash gradlew :app:desktopTest`
- Android: open the project in Android Studio with Android SDK 36 installed, then run the `app` configuration.
- iOS: open `iosApp/iosApp.xcodeproj` in Xcode on macOS and run the `iosApp` scheme. Xcode builds and embeds the shared Compose framework through the Gradle wrapper.

The project uses Gradle 8.14.3 and requires a supported JDK (17 through 24). The existing Android-only Java sources and layouts are retained in `app/src/main` as migration reference. The original launcher icon has been carried into the new Android source set. New multiplatform source sets are under `app/src/commonMain`, `app/src/androidMain`, `app/src/iosMain`, and `app/src/desktopMain`.

Android stores the shared key and RSA key pair encrypted with an Android Keystore key, and iOS uses Keychain. Desktop persists these values in the current OS user's Java Preferences store; protect the desktop account because those preferences are not encrypted by the app.

The previous Android release remains available on [Google Play](https://play.google.com/store/apps/details?id=com.yangdai.encryptor).
