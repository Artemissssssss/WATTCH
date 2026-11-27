import { signInWithEmailAndPassword, signOut } from "firebase/auth";
import { doc, getDoc } from "firebase/firestore";
import { auth, db } from "./firebase/firebase";

export function signInAdmin(email, password) {
  return signInWithEmailAndPassword(auth, email, password);
}

export function signOutCurrentUser() {
  return signOut(auth);
}

export async function getUserProfile(uid) {
  const profileSnapshot = await getDoc(doc(db, "users", uid));

  if (!profileSnapshot.exists()) {
    return null;
  }

  return profileSnapshot.data();
}
