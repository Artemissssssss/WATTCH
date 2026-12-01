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

The following concepts are implemented in the project. The file and line references identify the code that demonstrates each concept.

### 1. Mobile application and user-interface computing

The Android member app uses Jetpack Compose and lifecycle-aware UI state instead of a traditional XML-driven activity interface.

- Jetpack Compose screens and navigation: [WATTCH/app/src/main/java/com/wattch/app/navigation/WattchApp.kt](./WATTCH/app/src/main/java/com/wattch/app/navigation/WattchApp.kt#L68-L145)
- Lifecycle-aware reactive UI collection: [WATTCH/app/src/main/java/com/wattch/app/navigation/WattchApp.kt](./WATTCH/app/src/main/java/com/wattch/app/navigation/WattchApp.kt#L70-L83)
- Compose Material 3 components and bottom navigation: [WATTCH/app/src/main/java/com/wattch/app/navigation/PillNavBar.kt](./WATTCH/app/src/main/java/com/wattch/app/navigation/PillNavBar.kt)

### 2. State management and reactive programming

Android repositories and ViewModels publish observable `StateFlow` values. Compose screens collect those values and automatically update when data, authentication, or processing state changes.

- Authentication state: [WATTCH/app/src/main/java/com/wattch/app/data/AuthRepository.kt](./WATTCH/app/src/main/java/com/wattch/app/data/AuthRepository.kt#L87-L90)
- Appliance state: [WATTCH/app/src/main/java/com/wattch/app/data/ApplianceRepository.kt](./WATTCH/app/src/main/java/com/wattch/app/data/ApplianceRepository.kt#L43-L56)
- Billing ViewModel state: [WATTCH/app/src/main/java/com/wattch/app/ui/screens/billing/BillingViewModel.kt](./WATTCH/app/src/main/java/com/wattch/app/ui/screens/billing/BillingViewModel.kt#L35-L44)
- Lifecycle-aware screen collection: [WATTCH/app/src/main/java/com/wattch/app/ui/screens/billing/BillDetailScreen.kt](./WATTCH/app/src/main/java/com/wattch/app/ui/screens/billing/BillDetailScreen.kt#L85-L87)

### 3. Cloud computing and mobile backend services

WATTCH uses Firebase as the shared cloud backend for authentication, databases, role checks, and administrative operations.

- Firebase configuration for Android and web: [WATTCH/app/src/main/java/com/wattch/app/WattchApplication.kt](./WATTCH/app/src/main/java/com/wattch/app/WattchApplication.kt#L15-L27)
- Firebase web initialization: [wattch-admin/src/services/firebase/firebase.js](./wattch-admin/src/services/firebase/firebase.js#L1-L20)
- Authenticated callable Cloud Functions: [wattch-admin/functions/index.js](./wattch-admin/functions/index.js#L24-L100)
- Super-admin and household administration functions: [wattch-admin/functions/index.js](./wattch-admin/functions/index.js#L153-L198)

### 4. Real-time mobile data synchronization

The Android app and React portal listen to Firestore changes. Relevant screen and dashboard values are updated without manually restarting the application.

- Android appliance profile and household listeners: [WATTCH/app/src/main/java/com/wattch/app/data/ApplianceRepository.kt](./WATTCH/app/src/main/java/com/wattch/app/data/ApplianceRepository.kt#L391-L513)
- Android attendance listener: [WATTCH/app/src/main/java/com/wattch/app/data/AttendanceRepository.kt](./WATTCH/app/src/main/java/com/wattch/app/data/AttendanceRepository.kt#L404-L420)
- Android consumption history listener: [WATTCH/app/src/main/java/com/wattch/app/data/ConsumptionRepository.kt](./WATTCH/app/src/main/java/com/wattch/app/data/ConsumptionRepository.kt#L242-L257)
- Web personal, room, building-bill, and user listeners: [wattch-admin/src/services/dashboardService.js](./wattch-admin/src/services/dashboardService.js#L220-L356)
- Web authentication-state synchronization: [wattch-admin/src/hooks/useAuth.js](./wattch-admin/src/hooks/useAuth.js#L15-L50)

### 5. Distributed systems and multi-user collaboration

Data is partitioned by household, room, and signed-in user. The shared portal and Android client operate on the same distributed cloud records.

- Profile-based household and room selection: [WATTCH/app/src/main/java/com/wattch/app/data/ApplianceRepository.kt](./WATTCH/app/src/main/java/com/wattch/app/data/ApplianceRepository.kt#L410-L454)
- Room and personal collection structure: [wattch-admin/src/services/dashboardService.js](./wattch-admin/src/services/dashboardService.js#L222-L312)
- Role and account-state authorization: [wattch-admin/functions/index.js](./wattch-admin/functions/index.js#L70-L100)

### 6. Context-aware and adaptive mobile behavior

The app detects whether the Android system has removed animations and adapts motion behavior for accessibility. Navigation also selects the appropriate route from authentication context.

- Reduced-motion detection: [WATTCH/app/src/main/java/com/wattch/app/navigation/NavMotion.kt](./WATTCH/app/src/main/java/com/wattch/app/navigation/NavMotion.kt#L28-L42)
- Motion preference applied to navigation transitions: [WATTCH/app/src/main/java/com/wattch/app/navigation/WattchApp.kt](./WATTCH/app/src/main/java/com/wattch/app/navigation/WattchApp.kt#L83-L84)
- Authentication-based route selection: [WATTCH/app/src/main/java/com/wattch/app/navigation/WattchApp.kt](./WATTCH/app/src/main/java/com/wattch/app/navigation/WattchApp.kt#L94-L113)

### 7. Mobile-local data and personalization

Android `SharedPreferences` retains the remembered login email. Local settings also allow app behavior to persist on the device.

- Login preference storage: [WATTCH/app/src/main/java/com/wattch/app/data/AuthRepository.kt](./WATTCH/app/src/main/java/com/wattch/app/data/AuthRepository.kt#L81-L96)
- Remember-me write/remove behavior: [WATTCH/app/src/main/java/com/wattch/app/data/AuthRepository.kt](./WATTCH/app/src/main/java/com/wattch/app/data/AuthRepository.kt#L487-L490)
- Remember-me UI state: [WATTCH/app/src/main/java/com/wattch/app/ui/screens/auth/LoginViewModel.kt](./WATTCH/app/src/main/java/com/wattch/app/ui/screens/auth/LoginViewModel.kt#L32-L48)
- Local settings repository: [WATTCH/app/src/main/java/com/wattch/app/data/SettingsRepository.kt](./WATTCH/app/src/main/java/com/wattch/app/data/SettingsRepository.kt#L24-L30)

### 8. Mobile concurrency and asynchronous processing

The application uses coroutines and application-scoped work for repository initialization and background state maintenance. Firestore and Firebase operations do not block Compose UI state directly.

- Application coroutine scope: [WATTCH/app/src/main/java/com/wattch/app/WattchApplication.kt](./WATTCH/app/src/main/java/com/wattch/app/WattchApplication.kt#L10-L27)
- Consumption repository initialization: [WATTCH/app/src/main/java/com/wattch/app/data/ConsumptionRepository.kt](./WATTCH/app/src/main/java/com/wattch/app/data/ConsumptionRepository.kt#L65-L85)
- Billing repository initialization: [WATTCH/app/src/main/java/com/wattch/app/data/BillingRepository.kt](./WATTCH/app/src/main/java/com/wattch/app/data/BillingRepository.kt#L235-L277)

### 9. Mobile data processing and resource-usage estimation

The app processes appliance wattage, quantity, daily hours, and active days to estimate consumption and billing. This demonstrates mobile-side modeling and computation.

- Appliance monthly kWh formula: [WATTCH/app/src/main/java/com/wattch/app/model/Appliance.kt](./WATTCH/app/src/main/java/com/wattch/app/model/Appliance.kt#L10-L27)
- Daily, weekly, monthly, and yearly consumption calculations: [WATTCH/app/src/main/java/com/wattch/app/model/ConsumptionCalculations.kt](./WATTCH/app/src/main/java/com/wattch/app/model/ConsumptionCalculations.kt#L46-L60)
- Electricity and other-charge billing calculations: [WATTCH/app/src/main/java/com/wattch/app/model/BillingCalculations.kt](./WATTCH/app/src/main/java/com/wattch/app/model/BillingCalculations.kt#L26-L48)

### 10. Secure mobile access and identity management

Firebase Authentication identifies users and role checks restrict household and administrative operations.

- Active-user and role/profile loading: [WATTCH/app/src/main/java/com/wattch/app/data/AuthRepository.kt](./WATTCH/app/src/main/java/com/wattch/app/data/AuthRepository.kt#L95-L110)
- Recent-login security checks: [wattch-admin/functions/index.js](./wattch-admin/functions/index.js#L28-L52)
- Household administrator authorization: [wattch-admin/functions/index.js](./wattch-admin/functions/index.js#L70-L100)
- Mandatory password-change handling in the React portal: [wattch-admin/src/hooks/useAuth.js](./wattch-admin/src/hooks/useAuth.js#L15-L50)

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
