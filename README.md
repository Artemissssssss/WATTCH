# WATTCH

WATTCH is a dormitory electricity-management ecosystem for tracking member attendance, appliances, estimated and recorded consumption, and monthly billing.

The repository contains two connected applications:

| Component | Technology | Purpose |
| --- | --- | --- |
| [Android member app](./WATTCH/) | Kotlin, Jetpack Compose, Firebase | Member authentication, appliance management, usage charts, attendance, and billing |
| [React admin portal](./wattch-admin/) | React 19, Vite, Firebase | Household administration, member and room management, invitations, reports, and billing operations |

Both applications share Firebase Authentication and Cloud Firestore data.

## Features

### Android app

- Email/password registration and login
- Email verification and remembered-email support
- Household and room assignment through invitation codes or room details
- Account activation/deactivation checks
- Dashboard with estimated usage and billing totals
- Personal and shared appliance management
- Appliance wattage, quantity, daily usage, and active-day calculations
- 14-day, weekly, monthly, and yearly consumption views
- Attendance check-in and history
- Monthly bills with other charges, due dates, and payment status
- Member profile and application settings
- Animated Material 3 navigation and reduced-motion support

### Admin portal

- Administrator login with mandatory first-login password change
- Overview and household summary dashboards
- Member activation management and room reassignment
- Room and household administration
- Attendance filtering and historical reports
- Household invitation management
- Appliance and consumption visibility by room
- Billing review and management
- Reports and consumption history
- Household administrator creation and transfer
- Super-admin tools for household and administrator management
- Responsive layouts and loading/error states

## Mobile computing concepts used

WATTCH relies on internet connectivity to exchange data with Firebase. The specific network (Wi-Fi or cellular) is provided by the user's device and carrier; the application does not select or distinguish between network types.

### 1. Wi-Fi communication

Tenants can use the Android app over an internet-connected Wi-Fi network to access and synchronize their WATTCH records. Administrators can use the web dashboard over Wi-Fi to manage household records. The project configures Firebase SDKs, which perform the backend communication, but does not contain code that detects Wi-Fi or measures its power consumption or throughput (Fallis & Spachos, 2018).

**Exact Android dependencies - [WATTCH/app/build.gradle.kts](./WATTCH/app/build.gradle.kts#L50-L53), lines 50-53**

```kotlin
// Firebase
implementation(platform("com.google.firebase:firebase-bom:35.2.0"))
implementation("com.google.firebase:firebase-auth")
implementation("com.google.firebase:firebase-firestore")
```

**Exact web Firebase initialization - [wattch-admin/src/services/firebase/firebase.js](./wattch-admin/src/services/firebase/firebase.js#L1-L20), lines 1-20**

```javascript
import { initializeApp } from "firebase/app";
import { getAuth } from "firebase/auth";
import { getFirestore } from "firebase/firestore";
import { getFunctions } from "firebase/functions";

const firebaseConfig = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY,
  authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN,
  projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID,
  storageBucket: import.meta.env.VITE_FIREBASE_STORAGE_BUCKET,
  messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID,
  appId: import.meta.env.VITE_FIREBASE_APP_ID,
};

const app = initializeApp(firebaseConfig);

export const auth = getAuth(app);
export const db = getFirestore(app);
export const functions = getFunctions(app);
```

**Exact personal-record live listener - [wattch-admin/src/services/dashboardService.js](./wattch-admin/src/services/dashboardService.js#L222-L232), lines 222-232**

```javascript
personalCollectionNames.forEach((collectionName) => {
  const recordsRef = collection(
    db,
    "users",
    uid,
    collectionName
  );

  const unsubscribe = onSnapshot(
    recordsRef,
    (snapshot) => {
```

**Exact room-record live listener - [wattch-admin/src/services/dashboardService.js](./wattch-admin/src/services/dashboardService.js#L281-L293), lines 281-293**

```javascript
roomCollectionNames.forEach((collectionName) => {
  const recordsRef = collection(
    db,
    "households",
    householdId,
    "rooms",
    roomId,
    collectionName
  );

  const unsubscribe = onSnapshot(
    recordsRef,
    (snapshot) => {
```

### 2. Cellular communication (4G LTE/5G)

When a device has internet access through mobile data, tenants can use the Android app and administrators can access the web dashboard without Wi-Fi. This depends on the device, carrier, and network availability; WATTCH does not implement cellular-radio controls or identify whether a connection is 4G LTE or 5G. Switching between Wi-Fi and cellular is managed by the operating system, and network choice can affect device energy use (Deng, 2015).

**Exact Android mobile-data-compatible Firebase dependencies - [WATTCH/app/build.gradle.kts](./WATTCH/app/build.gradle.kts#L50-L53), lines 50-53**

```kotlin
implementation(platform("com.google.firebase:firebase-bom:35.2.0"))
implementation("com.google.firebase:firebase-auth")
implementation("com.google.firebase:firebase-firestore")
```

**Exact web Firebase exports - [wattch-admin/src/services/firebase/firebase.js](./wattch-admin/src/services/firebase/firebase.js#L16-L20), lines 16-20**

```javascript
const app = initializeApp(firebaseConfig);

export const auth = getAuth(app);
export const db = getFirestore(app);
export const functions = getFunctions(app);
```

### 3. Internet communication

The Android app and web dashboard communicate with Firebase services over the internet. Firebase Authentication handles user identity, and Cloud Firestore stores and synchronizes application data. Firestore snapshot listeners in both clients provide updated records while connected (Firebase, n.d.-a, n.d.-b).

**Exact Android Firestore listener - [WATTCH/app/src/main/java/com/wattch/app/data/ApplianceRepository.kt](./WATTCH/app/src/main/java/com/wattch/app/data/ApplianceRepository.kt#L391-L398), lines 391-398**

```kotlin
            .addSnapshotListener { snapshot, error ->

                if (auth.currentUser?.uid != uid) {
                    return@addSnapshotListener
                }

                // A failed profile read must NOT mark the repository ready.
                if (error != null) {
```

**Exact web Firebase exports - [wattch-admin/src/services/firebase/firebase.js](./wattch-admin/src/services/firebase/firebase.js#L16-L20), lines 16-20**

```javascript
const app = initializeApp(firebaseConfig);

export const auth = getAuth(app);
export const db = getFirestore(app);
export const functions = getFunctions(app);
```

**Exact web personal and room synchronization - [wattch-admin/src/services/dashboardService.js](./wattch-admin/src/services/dashboardService.js#L222-L232) and [wattch-admin/src/services/dashboardService.js](./wattch-admin/src/services/dashboardService.js#L281-L293), lines 222-232 and 281-293**

```javascript
const unsubscribe = onSnapshot(
  recordsRef,
  (snapshot) => {
```

### 4. Cloud computing

WATTCH uses Firebase Authentication, Cloud Firestore, and Firebase Cloud Functions as cloud services shared by the Android app and admin portal. Authentication identifies users, Firestore stores and synchronizes household information, and callable Cloud Functions perform privileged administrator operations.

**Exact Android dependencies - [WATTCH/app/build.gradle.kts](./WATTCH/app/build.gradle.kts#L50-L53), lines 50-53**

```kotlin
implementation(platform("com.google.firebase:firebase-bom:35.2.0"))
implementation("com.google.firebase:firebase-auth")
implementation("com.google.firebase:firebase-firestore")
```

**Exact admin Firebase setup - [wattch-admin/src/services/firebase/firebase.js](./wattch-admin/src/services/firebase/firebase.js#L16-L20), lines 16-20**

```javascript
const app = initializeApp(firebaseConfig);

export const auth = getAuth(app);
export const db = getFirestore(app);
export const functions = getFunctions(app);
```

**Exact Cloud Functions initialization - [wattch-admin/functions/index.js](./wattch-admin/functions/index.js#L1-L14), lines 1-14**

```javascript
const { setGlobalOptions } = require("firebase-functions");
const { defineSecret } = require("firebase-functions/params");
const { onCall, HttpsError } = require("firebase-functions/v2/https");

const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

setGlobalOptions({ maxInstances: 10 });

initializeApp();

const auth = getAuth();
const db = getFirestore();
```

**Exact callable privileged operation - [wattch-admin/functions/index.js](./wattch-admin/functions/index.js#L153-L198), lines 153-198**

```javascript
exports.bootstrapSuperAdmin = onCall(async (request) => {
  const uid = requireAuthentication(request);
  requireRecentLogin(request);

  if (uid !== SUPER_ADMIN_UID) {
    throw new HttpsError(
      "permission-denied",
      "You are not authorized to initialize the Super Admin account.",
    );
  }

  const userRef = db.collection(USERS_COLLECTION).doc(uid);
  const snapshot = await userRef.get();

  if (!snapshot.exists) {
    throw new HttpsError(
      "not-found",
      "Your user profile does not exist. Create the user profile before continuing.",
    );
  }

  const currentProfile = snapshot.data();

  if (currentProfile.role === "superadmin") {
    return {
      success: true,
      message: "Your account is already the Super Admin.",
    };
  }

  await userRef.update({
    role: "superadmin",
    superAdminInitializedAt: FieldValue.serverTimestamp(),
  });

  return {
    success: true,
    message: "Super Admin access initialized successfully.",
  };
});

/* =========================================
   LIST HOUSEHOLDS
========================================= */

exports.listHouseholds = onCall(async (request) => {
```

## Repository structure

```text
WATTCH/
|-- WATTCH/                         # Android project
|   `-- app/
|       `-- src/
|           |-- main/java/com/wattch/app/
|           |   |-- data/           # Firebase repositories
|           |   |-- model/          # Domain models and calculations
|           |   |-- navigation/      # Compose navigation and bottom tabs
|           |   |-- ui/             # Screens, components, and theme
|           |   `-- util/           # Formatting helpers
|           `-- test/               # Local unit tests
|-- wattch-admin/                   # React + Vite admin portal
|   |-- functions/                  # Firebase callable Cloud Functions
|   |-- public/
|   `-- src/
|       |-- components/
|       |-- hooks/
|       |-- pages/
|       |-- services/
|       `-- utils/
`-- README.md
```

## Technology stack

### Android

- Kotlin
- Android SDK 34
- Minimum Android SDK 26
- Jetpack Compose and Material 3
- Navigation Compose
- Lifecycle and ViewModel Compose
- Firebase Authentication
- Cloud Firestore
- Kotlin Coroutines
- JUnit

### Admin portal

- React 19
- Vite
- Firebase JavaScript SDK
- Firebase Authentication
- Cloud Firestore
- Firebase Callable Functions
- Recharts
- Lucide React
- ESLint

### Backend

- Firebase Authentication
- Cloud Firestore
- Firebase Cloud Functions, Node.js 22
- Firebase Admin SDK

## Prerequisites

Install the following before setup:

- Android Studio with Android SDK 34
- JDK 17
- Node.js 22 and npm
- Firebase CLI
- A configured Firebase project
- A physical Android device or emulator running Android 8.0 (API 26) or newer

Verify Node and npm:

```powershell
node --version
npm --version
```

Install the Firebase CLI if needed:

```powershell
npm install -g firebase-tools
firebase login
```

## Firebase setup

The Android app and admin portal require the same Firebase project.

### 1. Create or select a Firebase project

Enable:

1. **Authentication** and the **Email/Password** provider.
2. **Cloud Firestore** in an appropriate region.
3. **Cloud Functions** if administrator operations will be used.

Create the required Firestore collections and data through your application or Firebase Console. The application primarily uses:

- `users`
- `householdInvites`
- `households`
- `households/{householdId}/rooms`
- `households/{householdId}/rooms/{roomId}/appliances`
- `households/{householdId}/rooms/{roomId}/attendance`
- `households/{householdId}/rooms/{roomId}/bills`
- `users/{uid}/appliances`
- `users/{uid}/attendance`
- `users/{uid}/bills`
- `users/{uid}/consumption`
- `users/{uid}/metadata`

The exact nesting and data generated depend on the household, room, and account setup flow.

### 2. Configure the Android app

In Firebase Console:

1. Add an Android app with package name `com.wattch.app`.
2. Download `google-services.json`.
3. Place it in:

```text
WATTCH/app/google-services.json
```

The file is intentionally excluded by `.gitignore` and must not be committed.

If Android Studio cannot resolve Firebase resources, sync the Gradle project and verify that the package name matches `com.wattch.app`.

### 3. Configure the admin portal

Create `wattch-admin/.env.local`:

```dotenv
VITE_FIREBASE_API_KEY=your_api_key
VITE_FIREBASE_AUTH_DOMAIN=your_project.firebaseapp.com
VITE_FIREBASE_PROJECT_ID=your_project_id
VITE_FIREBASE_STORAGE_BUCKET=your_project.appspot.com
VITE_FIREBASE_MESSAGING_SENDER_ID=your_sender_id
VITE_FIREBASE_APP_ID=your_app_id
```

Use values from Firebase Console under **Project settings > General > Your apps > Web app**.

The portal reads these variables in `src/services/firebase/firebase.js`. Do not add real credentials to source-controlled files.

### 4. Connect the Firebase CLI

From `wattch-admin/`:

```powershell
firebase use --add
```

Set the Firebase project alias and confirm the project is selected:

```powershell
firebase projects:list
firebase use your_project_id
```

## Run the Android app

Open `WATTCH/` in Android Studio and allow Gradle sync to finish.

Alternatively, build and install from PowerShell:

```powershell
cd ".\WATTCH"
.\gradlew.bat assembleDebug
.\gradlew.bat installDebug
```

Run the unit tests:

```powershell
cd ".\WATTCH"
.\gradlew.bat test
```

The test suite covers consumption and billing calculations, payment statuses, bar-chart data, appliance validation, authentication validation, and invite-code handling.

## Run the admin portal

Install dependencies:

```powershell
cd ".\wattch-admin"
npm install
```

Start the development server:

```powershell
npm run dev
```

Vite will print the local URL, usually `http://localhost:5173`.

Create a production build:

```powershell
npm run build
```

Preview the production build:

```powershell
npm run preview
```

Run lint checks:

```powershell
npm run lint
```

## Cloud Functions

The callable functions support:

- Super-admin bootstrap and household listing
- Administrator listing and creation
- Member promotion and administrator revocation
- Household administrator transfer
- Household member removal
- Admin account deletion and password changes

Install function dependencies:

```powershell
cd ".\wattch-admin\functions"
npm install
```

Start local functions emulators:

```powershell
cd ".."
firebase emulators:start --only functions
```

Deploy functions:

```powershell
cd ".\wattch-admin"
firebase deploy --only functions
```

## Admin and super-admin setup

The portal uses role fields stored in Firestore user profiles.

The callable functions recognize:

- `member` for regular users
- `admin` for household administrators
- `superadmin` for cross-household administration

Super-admin setup is controlled by `bootstrapSuperAdmin` and a UID allowlist in `functions/index.js`. Before deployment, review and update both the UID allowlist and `src/utils/constants.js` so they identify the same Firebase account:

- `SUPER_ADMIN_UID` in `wattch-admin/functions/index.js`
- `SUPER_ADMIN_UID` in `wattch-admin/src/utils/constants.js`

Only complete super-admin setup with a verified, intended account.

## Security and Firebase rules

This repository assumes appropriate Firebase Authentication and Firestore security rules are configured. Rules should enforce that:

- Members can read and modify only their permitted household, room, and user data.
- Shared appliances are managed according to the household role model.
- Only active admins can manage household users and room data.
- Only the super admin can list or create cross-household administrator accounts.
- Administrative password and account operations require recent authentication.
- Secrets and service-account files are never committed.

The root `.gitignore` excludes `.env` files, `google-services.json`, local properties, keystores, service-account JSON, and runtime configuration.

## Development notes

- Firebase configuration is environment-specific and is not included by default.
- The Android project uses Gradle 8.7 and Java compatibility 17.
- The Android app targets API 34 and requires a Firebase project configured with `com.wattch.app`.
- Local app unit tests do not require a running emulator.
- Admin and Android functionality that reads or writes Firestore requires valid credentials and usable rules.
- Keep the Android and web Firebase projects synchronized: account UIDs and Firestore profile documents must correspond across both clients.

## Troubleshooting

### Android: `google-services.json` not found

Download the correct Android app configuration from Firebase and place it at:

```text
WATTCH/app/google-services.json
```

Then sync Gradle.

### Android: package-name mismatch

Confirm the application ID in `WATTCH/app/build.gradle.kts` is:

```text
com.wattch.app
```

The package name registered in Firebase must match.

### Admin: Firebase environment variables are undefined

- Ensure the file is named `.env.local` inside `wattch-admin/`.
- Restart the Vite development server after changing variables.
- Confirm each variable starts with `VITE_`.

### Cloud Functions cannot deploy

- Upgrade and authenticate Firebase CLI.
- Select the correct project with `firebase use`.
- Confirm billing is enabled for the Firebase project if required by the function runtime.
- Set any required secrets, including `FIREBASE_WEB_API_KEY`, in the Firebase Functions environment.

### Login or account operations fail

- Confirm Email/Password authentication is enabled.
- Verify the user profile exists in the `users` collection.
- Confirm `active` and role fields are set as intended.
- Sign out and sign in again for operations that require recent authentication.
- Check Cloud Functions logs:

```powershell
firebase functions:log
```
