
import {
  signInWithEmailAndPassword,
  signOut,
  EmailAuthProvider,
  reauthenticateWithCredential,
  updatePassword,
} from "firebase/auth";

import {
  doc,
  getDoc,
  updateDoc,
  serverTimestamp,
} from "firebase/firestore";

import { auth, db } from "./firebase/firebase";

// Sign in administrator
export async function signInAdmin(email, password) {
  const userCredential = await signInWithEmailAndPassword(
    auth,
    email,
    password
  );

  return userCredential.user;
}

// Sign out current user
export async function signOutCurrentUser() {
  await signOut(auth);
}

// Get user profile from Firestore
export async function getUserProfile(uid) {
  const userRef = doc(db, "users", uid);
  const userSnapshot = await getDoc(userRef);

  if (!userSnapshot.exists()) {
    return null;
  }

  return {
    uid: userSnapshot.id,
    ...userSnapshot.data(),
  };
}

// Change administrator password with recovery support
export async function changeAdminPassword(
  currentPassword,
  newPassword
) {
  const user = auth.currentUser;

  if (!user) {
    throw new Error("Your session has expired. Please sign in again.");
  }

  if (!user.email) {
    throw new Error("Your account does not have a valid email address.");
  }

  if (!currentPassword || !newPassword) {
    throw new Error("Please complete all password fields.");
  }

  if (newPassword.length < 6) {
    throw new Error(
      "Your new password must be at least 6 characters."
    );
  }

  if (currentPassword === newPassword) {
    throw new Error(
      "Your new password must be different from your current password."
    );
  }

  const userRef = doc(db, "users", user.uid);

  const currentCredential = EmailAuthProvider.credential(
    user.email,
    currentPassword
  );

  const recoveryCredential = EmailAuthProvider.credential(
    user.email,
    newPassword
  );

  let passwordAlreadyChanged = false;

  try {
    // First attempt: verify the temporary/current password.
    try {
      await reauthenticateWithCredential(user, currentCredential);

      // Change the Firebase Authentication password.
      await updatePassword(user, newPassword);
    } catch (error) {
      const isInvalidCurrentPassword =
        error.code === "auth/wrong-password" ||
        error.code === "auth/invalid-credential";

      if (!isInvalidCurrentPassword) {
        throw error;
      }

      // Recovery attempt:
      // The password may already have changed during a previous attempt.
      try {
        await reauthenticateWithCredential(user, recoveryCredential);

        // The new password is already active.
        passwordAlreadyChanged = true;
      } catch {
        throw new Error("Your current password is incorrect.");
      }
    }

    // Update Firestore only after Authentication succeeds.
    try {
      await updateDoc(userRef, {
        mustChangePassword: false,
        passwordChangedAt: serverTimestamp(),
      });
    } catch (error) {
      console.error("Firestore password status update failed:", error);

      const recoveryError = new Error(
        "Your password is already updated in Firebase Authentication, but your WATTCH profile could not be updated. Please try again using your new password. If the problem continues, contact the Super Admin."
      );

      recoveryError.code = error.code || "firestore/update-failed";
      recoveryError.passwordAlreadyChanged = true;

      throw recoveryError;
    }

    return {
      success: true,
      message: passwordAlreadyChanged
        ? "Password change recovery completed successfully."
        : "Password changed successfully.",
      recovered: passwordAlreadyChanged,
    };
  } catch (error) {
    console.error("Password change failed:", error);

    if (error.message === "Your current password is incorrect.") {
      throw error;
    }

    if (error.code === "auth/weak-password") {
      throw new Error(
        "Your new password is too weak. Use at least 6 characters."
      );
    }

    if (error.code === "auth/requires-recent-login") {
      throw new Error(
        "Please sign in again before changing your password."
      );
    }

    if (error.code === "auth/network-request-failed") {
      throw new Error(
        "Network error. Please check your internet connection."
      );
    }

    throw error;
  }
}
