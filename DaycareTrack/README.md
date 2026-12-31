# DaycareTrack

DaycareTrack is a native Android starter app for a daycare team. This standalone
Android Studio project uses Java, XML layouts, AndroidX, and Material Design 3.
The app opens with an animated branded splash and transitions to a responsive
login screen, followed by a dashboard, searchable child roster, interactive
attendance, and a family-friendly moments feed. The UI uses a soft pastel
palette, rounded cards, custom icons, adaptive spacing, and light/dark themes.

Email/password sign-in, registration, and password reset use Firebase
Authentication. Child records are stored in Cloud Firestore with optional
profile photos in Cloud Storage. Attendance changes and posted moments remain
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
4. Enable Cloud Firestore and Cloud Storage, then sync Gradle and run the app. The Google Services
   plugin is applied when this file is present; without it, the project still
   builds and Firebase-backed actions display a setup notice.

## Firestore dashboard data

The dashboard uses real-time snapshot listeners and expects these collections:

| Collection | Document meaning |
|---|---|
| `children` | One document per registered child |
| `parents` | One contact record per parent, with linked child IDs |
| `staff` | One document per daycare staff member |
| `attendance` | One document per child per day |

Each `attendance` document must include `date` as a local-day string in
`yyyy-MM-dd` format and `childId`. Set `dropOffAt` and `pickUpAt` to Firestore
timestamps when those events occur. The dashboard counts non-null drop-offs
and pickups for today; a child is currently present when `dropOffAt` is set and
`pickUpAt` is not. Keep Firestore security rules restricted to authorized
daycare accounts; the app displays an access error if rules deny a listener.

## Child records and photos

The Children screen listens to the `children` collection in real time. Add and
edit forms require a child's name and age (0–18), parent/guardian name and
phone, emergency contact name and phone, and assigned daycare or room. Parent
email and the emergency contact relationship are optional. A selected image is
uploaded through Android's system photo picker; the app does not request broad
media-library permissions.

Child document fields:

| Field | Type | Meaning |
|---|---|---|
| `name` | string | Child's full name |
| `ageYears` | number | Age in years |
| `photoUrl` | string | Firebase Storage download URL, or null |
| `photoPath` | string | Storage object path, or null |
| `parentName`, `parentEmail`, `parentPhone` | strings | Parent or guardian details |
| `emergencyContactName`, `emergencyContactPhone` | strings | Emergency contact details |
| `emergencyContactRelationship` | string | Optional relationship |
| `assignedDaycare` | string | Assigned center or room |
| `createdAt`, `updatedAt` | Firestore timestamps | Record creation and last update |

Parent documents are stored in `parents` and contain `name`, `email`, `phone`,
`childIds` (an array of child document IDs), `createdAt`, and `updatedAt`.
Managing a parent updates the selected children's `parentId` and copies the
parent's current name, email, and phone to their child records for roster
display. A child can be linked to one parent record at a time; children already
linked elsewhere are disabled in the link selector. Saving a parent and
changing links runs as a Firestore transaction. Unlinking a child removes that
parent's copied contact values from the child record.

Parent registration here creates a daycare contact record, not a Firebase
Authentication account. Parents and staff continue to use the app's single
shared sign-in system; there is no separate parent login flow.

Photos are stored under `children/{childId}/profile-{randomId}`. Replacing a
photo stores the new image before updating the child document, then attempts
to remove the previous object. Removing a child deletes its document and
attempts to remove its photo; the app reports when photo cleanup fails.

Child names, ages, family contacts, and photos are sensitive information.
Before using real records, configure Firestore and Storage rules to allow access
only to staff authorized for the matching daycare. Do not rely on the client UI
for authorization: the current shared registration flow does not assign staff
roles or daycare membership, so authorization must be provisioned and enforced
in Firebase. Avoid public read/write rules.
