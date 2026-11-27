import { doc, serverTimestamp, updateDoc } from "firebase/firestore";
import { db } from "./firebase/firebase";

export function updateMemberLocation(uid, { dormitory, room }) {
  return updateDoc(doc(db, "users", uid), {
    dormitory,
    room,
  });
}

export function updateMemberStatus(uid, active, updatedBy) {
  return updateDoc(doc(db, "users", uid), {
    active,
    updatedAt: serverTimestamp(),
    updatedBy,
  });
}
