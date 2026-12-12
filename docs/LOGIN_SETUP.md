# AirWatch UM: Step 1 (Login and Roles), Java + XML

Replace `com.example.airwatchum` with YOUR package name everywhere.

## 1. Firebase console (Backend does this once)
- Build > Authentication > Get started > turn on **Email/Password**
- Build > Firestore Database > Create database (start in production mode)
- Firestore > Rules > paste the rules below > Publish

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{uid} {
      allow read: if request.auth != null && request.auth.uid == uid;
      allow create: if request.auth != null && request.auth.uid == uid
                    && request.resource.data.role == 'student';
      allow update, delete: if false;
    }
    match /reports/{id} {
      allow read, create, update: if request.auth != null;
    }
  }
}
```

## 2. Gradle
Easiest: Android Studio > Tools > Firebase > Authentication > "Email and password
authentication" > click both setup steps. It adds everything for you.

Then ALSO add Firestore the same way (Tools > Firebase > Cloud Firestore).

If you add it by hand, you need: the `com.google.gms.google-services` plugin,
`implementation(platform("com.google.firebase:firebase-bom:<version Android Studio suggests>"))`,
`implementation("com.google.firebase:firebase-auth")` and
`implementation("com.google.firebase:firebase-firestore")`.

Make sure `google-services.json` is inside the `app/` folder, then Sync Gradle.

## 3. AndroidManifest.xml
- Add `<uses-permission android:name="android.permission.INTERNET" />` above `<application>`
- Make LoginActivity the launcher (move the MAIN/LAUNCHER intent-filter from
  MainActivity to LoginActivity) and register StaffQueueActivity:

```
<activity android:name=".LoginActivity" android:exported="true">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
</activity>
<activity android:name=".MainActivity" android:exported="false" />
<activity android:name=".StaffQueueActivity" android:exported="false" />
```

## 4. Files
- `activity_login.xml` goes in `res/layout/`
- `LoginActivity.java` goes next to MainActivity
- Create an empty Activity called `StaffQueueActivity` (placeholder; Lead builds it later)
- MainActivity is the student home (placeholder; Mobile builds it later)

## 5. How staff accounts work
Everyone who registers in the app becomes a **student**. To make a staff account,
register it in the app, then in Firebase console > Firestore > users > that user's
document, change `role` to `staff`. (Rules block changing it from the app, on purpose.)

## 6. Test it
Register > check Firestore shows users/{uid} with role=student > you land on MainActivity.
Change role to staff in console, log in again > you land on StaffQueueActivity.
