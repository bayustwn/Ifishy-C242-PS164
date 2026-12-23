# Architecture Mobile Development
<img src="https://github.com/SandyAryadika/Ifishy-C242-PS164/blob/main/MobileDevelopment/architec.png" />

# Technology Stack
- Android Studio:  the official Integrated Development Environment (IDE) for Android app development.
- Kotlin: is a cross-platform, statically typed, general-purpose high-level programming language with type inference.
- Lottiefiles: Library to integrate lottie file to android applcation.
- Glide: Glide is a fast and efficient open source media management and image loading framework for Android that wraps media decoding, memory and disk caching, and resource pooling into a simple and easy to use interface.
- Retrofit: A type-safe HTTP client for Android and Java.
- Dagger-Hilt: Hilt is a tool for Android app development that uses dependency injection to streamline tasks and provide tools to different parts of code.

# Build & Run App from android studio
Here are the steps to build & run the IFISHY application to apk

### Step 1: Load Project with VCS 
load this repository first with VCS
<img src="https://github.com/SandyAryadika/Ifishy-C242-PS164/blob/main/MobileDevelopment/load%20vcs.jpg" />
<img src="https://github.com/SandyAryadika/Ifishy-C242-PS164/blob/main/MobileDevelopment/github%20url.jpg" />

# Wait for gradle build finish
First time opening project will take quite long, please wait

<img src="https://github.com/SandyAryadika/Ifishy-C242-PS164/blob/main/MobileDevelopment/gradle%20build.jpg"/>

# Run the app
Finally run the app, but make sure you have emulator or real device connected with android studio
<img src="https://github.com/SandyAryadika/Ifishy-C242-PS164/blob/main/MobileDevelopment/run%20.jpg" />

# Release Build
Release builds enable R8 minification and resource shrinking. To sign the release APK:

1. Copy `Ifishy/keystore.properties.example` to `Ifishy/keystore.properties`.
2. Fill in the release keystore path, passwords, and alias. The file is gitignored, so never commit it or the keystore.
3. Build from `MobileDevelopment/Ifishy`:

```bash
./gradlew assembleRelease
```

The APK is generated at `app/build/outputs/apk/release/app-release.apk`. Without `keystore.properties`, Gradle still builds an unsigned release APK.
