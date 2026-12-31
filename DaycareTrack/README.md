# DaycareTrack

DaycareTrack is a native Android starter app for a daycare team. This standalone
Android Studio project uses Java, XML layouts, AndroidX, and Material Design 3.
The dashboard demonstrates daily attendance totals, child check-in/check-out
actions, a daily note prompt, and bottom navigation.

The sample roster and summary counts are demonstration data kept in memory; no
backend or persistent child records are configured.

## Open and run

1. Open the `DaycareTrack` folder in Android Studio.
2. Use JDK 17 and install Android SDK Platform 36 when prompted.
3. Sync the Gradle project, then run the `app` configuration on an emulator or device.

From a terminal with the Android SDK configured:

```powershell
.\gradlew.bat :app:assembleDebug
```

The application ID is `com.daycaretrack.app`.
