import {
  collection,
  doc,
  onSnapshot,
  query,
  runTransaction,
  serverTimestamp,
  Timestamp,
  where,
} from "firebase/firestore";
import { db } from "./firebase/firebase";

export function subscribeHouseholdInvitations(
  householdId,
  onInvitations,
  onError
) {
  const invitesQuery = query(
    collection(db, "householdInvites"),
    where("householdId", "==", householdId)
  );

  return onSnapshot(
    invitesQuery,
    (snapshot) => {
      const invitations = snapshot.docs.map((item) => ({
        id: item.id,
        ...item.data(),
      }));

      invitations.sort((a, b) => {
        const dateA = a.createdAt?.toMillis?.() ?? 0;
        const dateB = b.createdAt?.toMillis?.() ?? 0;
        return dateB - dateA;
      });

      onInvitations(invitations);
    },
    onError
  );
}

export async function createHouseholdInvitation({
  householdId,
  dormitory,
  room,
  expiryDays,
  createdBy,
}) {
  const characters = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

  for (let attempt = 0; attempt < 10; attempt++) {
    const randomValues = new Uint32Array(8);
    crypto.getRandomValues(randomValues);

    const code = Array.from(
      randomValues,
      (value) => characters[value % characters.length]
    ).join("");
    const inviteRef = doc(db, "householdInvites", code);
    const expiryDate = new Date();
    expiryDate.setDate(expiryDate.getDate() + Number(expiryDays));

    try {
      await runTransaction(db, async (transaction) => {
        const existingInvite = await transaction.get(inviteRef);

        if (existingInvite.exists()) {
          throw new Error("CODE_COLLISION");
        }

        transaction.set(inviteRef, {
          householdId,
          dormitory,
          room,
          used: false,
          expiresAt: Timestamp.fromDate(expiryDate),
          createdBy,
          createdAt: serverTimestamp(),
        });
      });

      return code;
    } catch (error) {
      if (error.message !== "CODE_COLLISION") {
        throw error;
      }
    }
  }

  return null;
}
