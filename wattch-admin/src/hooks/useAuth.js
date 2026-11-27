import { useEffect, useState } from "react";
import { onAuthStateChanged } from "firebase/auth";
import { auth } from "../services/firebase/firebase";
import {
  getUserProfile,
  signOutCurrentUser,
} from "../services/authService";
import { SUPER_ADMIN_UID } from "../utils/constants";

export function useAuth() {
  const [admin, setAdmin] = useState(null);
  const [authLoading, setAuthLoading] = useState(true);
  const [message, setMessage] = useState("");
  const [sessionVersion, setSessionVersion] = useState(0);

  useEffect(() => {
    let active = true;

    const unsubscribe = onAuthStateChanged(auth, async (user) => {
      if (!active) return;

      setSessionVersion((current) => current + 1);
      setAuthLoading(true);
      setAdmin(null);

      if (!user) {
        setAdmin(null);
        setAuthLoading(false);
        return;
      }

      try {
        const profile = await getUserProfile(user.uid);
        if (!active) return;

        if (!profile) {
          await signOutCurrentUser();
          if (!active) return;

          setAdmin(null);
          setMessage("Your WATTCH profile could not be found.");
          setAuthLoading(false);
          return;
        }

        const isSuperAdmin = user.uid === SUPER_ADMIN_UID;
        if (
          (!isSuperAdmin && profile.role !== "admin") ||
          typeof profile.householdId !== "string" ||
          !profile.householdId.trim()
        ) {
          await signOutCurrentUser();
          if (!active) return;

          setAdmin(null);
          setMessage(
            "This account does not have WATTCH administrator access."
          );
          setAuthLoading(false);
          return;
        }

        setAdmin({
          uid: user.uid,
          name: profile.fullName || user.email || "Administrator",
          email: user.email || "",
          householdId: profile.householdId,
          isSuperAdmin,
        });

        setMessage("");
        setAuthLoading(false);
      } catch (error) {
        console.error("Admin verification failed:", error);

        await signOutCurrentUser();
        if (!active) return;

        setAdmin(null);
        setMessage(
          error.code === "permission-denied"
            ? "Permission denied while verifying your administrator profile. Check your Firestore security rules."
            : `Unable to verify administrator access: ${error.message || "Please try again."}`
        );
        setAuthLoading(false);
      }
    });

    return () => {
      active = false;
      unsubscribe();
    };
  }, []);

  return {
    admin,
    authLoading,
    message,
    setMessage,
    sessionVersion,
  };
}
