# Endless Rain

A tiny Android app that plays one bundled low-rumble rain loop until you stop it, with optional timer presets.

## Build

This repo includes a Gradle wrapper. On this machine, Android Studio's bundled JBR works:

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
$env:GRADLE_USER_HOME="$PWD\.gradle-home"
$env:ANDROID_HOME="$PWD\.android-sdk"
$env:ANDROID_SDK_ROOT="$PWD\.android-sdk"
$env:ANDROID_USER_HOME="$PWD\.android-home"
.\gradlew.bat assembleDebug
```

The debug APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Replace the Rain Sound

Replace `app/src/main/res/raw/rain_loop_placeholder.wav` with your final loopable rain audio file.

Keep the same base filename, `rain_loop_placeholder`, so the app code does not need to change. Android supports common formats such as WAV, MP3, and OGG in `res/raw`.
