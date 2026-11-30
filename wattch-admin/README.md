# WATTCH Admin Portal

The WATTCH Admin Portal is a React and Vite web application for managing dormitory members, rooms, invitations, attendance, appliances, consumption, billing, and reports.

It is part of the [WATTCH ecosystem](../README.md) and shares Firebase Authentication and Cloud Firestore with the Android application.

## Features

- Administrator authentication and mandatory password change
- Household overview and room summaries
- Member listing, activation management, and room reassignment
- Attendance review and filtering
- Household invitation management
- Appliance and consumption review
- Billing and payment review
- Historical reports
- Household administrator creation and transfer
- Super-admin household management
- Reusable dashboard, table, modal, badge, and skeleton components

## Requirements

- Node.js 22
- npm
- Firebase CLI
- A Firebase project with Email/Password Authentication and Cloud Firestore enabled
- A valid Firebase Web App configuration

## Environment configuration

Create `.env.local` in this directory:

```dotenv
VITE_FIREBASE_API_KEY=your_api_key
VITE_FIREBASE_AUTH_DOMAIN=your_project.firebaseapp.com
VITE_FIREBASE_PROJECT_ID=your_project_id
VITE_FIREBASE_STORAGE_BUCKET=your_project.appspot.com
VITE_FIREBASE_MESSAGING_SENDER_ID=your_sender_id
VITE_FIREBASE_APP_ID=your_app_id
```

These values are read by `src/services/firebase/firebase.js`.

Restart Vite after adding or changing environment variables.

## Installation

```powershell
npm install
```

## Development

```powershell
npm run dev
```

Open the URL printed by Vite, normally `http://localhost:5173`.

## Production build

```powershell
npm run build
npm run preview
```

The build output is written to `dist/`.

## Linting

```powershell
npm run lint
```

## Firebase project selection

Authenticate and select the project:

```powershell
firebase login
firebase use --add
firebase use your_project_id
```

The Firebase resources used by this portal are declared in `firebase.json`.

## Cloud Functions

`functions/index.js` contains administrator and super-admin callable operations.

Install function dependencies:

```powershell
cd functions
npm install
cd ..
```

Start local function emulators:

```powershell
firebase emulators:start --only functions
```

Deploy functions:

```powershell
firebase deploy --only functions
```

The functions use Node.js 22 and require `firebase-admin` privileges in the deployed Firebase project.

## Available admin areas

The dashboard is organized through `src/components/layout/navigation.js`:

- Overview
- Members
- Rooms
- Attendance
- Invitations
- Appliances and consumption
- Billing
- Reports and history
- Settings

## Authentication and roles

The portal loads a user profile from Firestore and requires an active administrator profile.

Supported roles are:

- `member`
- `admin`
- `superadmin`

Administrators with `mustChangePassword` set to `true` are sent to the mandatory password-change flow before dashboard access.

The super-admin UID is duplicated in:

- `functions/index.js`
- `src/utils/constants.js`

Review both values before configuring super-admin access.

## Project structure

```text
wattch-admin/
|-- functions/               # Firebase callable Cloud Functions
|-- public/                  # Static public assets
`-- src/
    |-- components/          # Layout and reusable UI components
    |-- hooks/               # Authentication and dashboard data hooks
    |-- pages/               # Dashboard feature pages
    |-- services/            # Firebase and domain services
    |-- styles/              # Global and dashboard styles
    `-- utils/               # Formatting and validation helpers
```

## Security

- Never commit `.env.local`, Firebase private keys, or service-account credentials.
- Configure Firestore security rules so members, administrators, and super administrators have only their intended access.
- Administrative callable functions require authentication and role checks.
- Password-changing and account-management operations require a recent login.
- Keep the `SUPER_ADMIN_UID` values synchronized and restricted to trusted accounts.

## Troubleshooting

### Firebase configuration is missing

Confirm `.env.local` exists in `wattch-admin/` and restart Vite.

### The app shows an authentication or verification error

Confirm:

- Email/Password Authentication is enabled.
- The Firebase project ID matches all environment variables.
- The user profile exists in the `users` collection.
- The profile has the correct role and is active.

### Dashboard data cannot be loaded

Confirm the deployed Firestore rules allow the signed-in administrator to read the household data and that Cloud Functions are deployed when using callable operations.
