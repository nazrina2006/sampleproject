# DaycareTrack

DaycareTrack is a native Android starter app for a daycare team. This standalone
Android Studio project uses Java, XML layouts, AndroidX, and Material Design 3.
The app opens with an animated branded splash and transitions to a responsive
login screen, followed by a dashboard, searchable child roster, interactive
attendance, and a family-friendly moments feed. The UI uses a soft pastel
palette, rounded cards, custom icons, adaptive spacing, and light/dark themes.

Email/password sign-in, registration, and password reset use Firebase
Authentication. Child roster, attendance changes, and posted updates remain
in-memory demo data.

## Shared account access

Daycare administrators and staff use the same login and registration flow in
the same app. There are no separate admin, staff, or parent login screens and
the current Firebase Authentication setup does not split users by role.

## Open and run

1. Open the `DaycareTrack` folder in Android Studio.
2. Use JDK 17 and install Android SDK Platform 37 when prompted.
3. Use Android 7.0 (API 24) or newer; Firebase Authentication requires API 24+.
4. Sync the Gradle project, then run the `app` configuration on an emulator or device.

From a terminal with the Android SDK configured:

```powershell
.\gradlew.bat :app:assembleDebug
```

The application ID is `com.daycaretrack.app`.

## Firebase Authentication setup

1. Register an Android app in Firebase with package name `com.daycaretrack.app`.
2. Enable **Email/Password** in Firebase Console → Authentication → Sign-in method.
3. Download that app's `google-services.json` into `DaycareTrack/app/`.
4. Enable Cloud Firestore, then sync Gradle and run the app. The Google Services
   plugin is applied when this file is present; without it, the project still
   builds and Firebase-backed actions display a setup notice.

## Firestore dashboard data

The dashboard uses real-time snapshot listeners and expects these collections:

| Collection | Document meaning |
|---|---|
| `children` | One document per registered child |
| `parents` | One document per registered parent |
| `staff` | One document per daycare staff member |
| `attendance` | One document per child per day |

Each `attendance` document must include `date` as a local-day string in
`yyyy-MM-dd` format and `childId`. Set `dropOffAt` and `pickUpAt` to Firestore
timestamps when those events occur. The dashboard counts non-null drop-offs
and pickups for today; a child is currently present when `dropOffAt` is set and
`pickUpAt` is not. Keep Firestore security rules restricted to authorized
daycare accounts; the app displays an access error if rules deny a listener.
