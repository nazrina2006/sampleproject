# DaycareTrack

DaycareTrack is a native Android starter app for a daycare team. This standalone
Android Studio project uses Java, XML layouts, AndroidX, and Material Design 3.
The app opens with an animated branded splash and transitions to a responsive
login screen, followed by a dashboard, searchable child roster, interactive
attendance, and a family-friendly moments feed. The UI uses a soft pastel
palette, rounded cards, custom icons, adaptive spacing, and light/dark themes.

The sample roster, attendance changes, and posted updates are kept in memory;
no backend or persistent child records are configured. The demo login validates
the email/password fields but does not authenticate against a service.

## Open and run

1. Open the `DaycareTrack` folder in Android Studio.
2. Use JDK 17 and install Android SDK Platform 37 when prompted.
3. Sync the Gradle project, then run the `app` configuration on an emulator or device.

From a terminal with the Android SDK configured:

```powershell
.\gradlew.bat :app:assembleDebug
```

The application ID is `com.daycaretrack.app`.
