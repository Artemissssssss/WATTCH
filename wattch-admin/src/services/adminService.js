import {
  createUserWithEmailAndPassword,
  deleteUser,
  getAuth,
  signOut,
} from "firebase/auth";
import { getApp, getApps, initializeApp } from "firebase/app";
import {
  collection,
  doc,
  getDocs,
  serverTimestamp,
  setDoc,
  updateDoc,
} from "firebase/firestore";
import { db } from "./firebase/firebase";

const secondaryAppName = "WATTCH_ADMIN_CREATION";

function getSecondaryAuth() {
  const existingApp = getApps().find(
    (app) => app.name === secondaryAppName
  );
  const secondaryApp =
    existingApp || initializeApp(getApp().options, secondaryAppName);

  return getAuth(secondaryApp);
}

export async function createAdminAccount({
  fullName,
  email,
  password,
  householdId,
  createdBy,
}) {
  const secondaryAuth = getSecondaryAuth();
  let createdUser = null;

  try {
    const credential = await createUserWithEmailAndPassword(
      secondaryAuth,
      email,
      password
    );
    createdUser = credential.user;

    await setDoc(doc(db, "users", createdUser.uid), {
      uid: createdUser.uid,
      fullName,
      email,
      role: "admin",
      householdId,
      dormitory: "",
      room: "",
      active: true,
      createdAt: serverTimestamp(),
      createdBy,
    });

    await signOut(secondaryAuth);
  } catch (error) {
    console.error("Admin account creation failed:", error);

    if (createdUser && secondaryAuth.currentUser) {
      try {
        await deleteUser(secondaryAuth.currentUser);
      } catch (cleanupError) {
        console.error(
          "Unable to clean up incomplete Auth account:",
          cleanupError
        );
      }
    }

    if (secondaryAuth.currentUser) {
      try {
        await signOut(secondaryAuth);
      } catch (signOutError) {
        console.error("Secondary sign-out failed:", signOutError);
      }
    }

    throw error;
  }
}

export async function getAdminAccounts() {
  const snapshot = await getDocs(collection(db, "users"));

  return snapshot.docs
    .map((item) => ({
      id: item.id,
      ...item.data(),
    }))
    .filter((user) => user.role === "admin")
    .sort((a, b) =>
      (a.fullName || "").localeCompare(b.fullName || "")
    );
}

export function updateAdminProfile(uid, { fullName, householdId, updatedBy }) {
  return updateDoc(doc(db, "users", uid), {
    fullName,
    householdId,
    updatedAt: serverTimestamp(),
    updatedBy,
  });
}

export function updateAdminStatus(uid, active, updatedBy) {
  return updateDoc(doc(db, "users", uid), {
    active,
    updatedAt: serverTimestamp(),
    updatedBy,
  });
}
