import { useState } from "react";
import {
  updateMemberLocation,
  updateMemberStatus,
} from "../services/memberService";

export function useMemberManagement(admin) {
  const [editingMember, setEditingMember] = useState(null);
  const [editDormitory, setEditDormitory] = useState("");
  const [editRoom, setEditRoom] = useState("");
  const [savingMember, setSavingMember] = useState(false);
  const [memberEditMessage, setMemberEditMessage] = useState("");

  const openEditMember = (member) => {
    if (member.role !== "member" || !member.uid) return;

    setEditingMember(member);
    setEditDormitory(member.dormitory || "");
    setEditRoom(member.room || "");
    setMemberEditMessage("");
  };

  const closeEditMember = () => {
    if (savingMember) return;

    setEditingMember(null);
    setEditDormitory("");
    setEditRoom("");
    setMemberEditMessage("");
  };

  const saveMemberLocation = async () => {
    if (!editingMember?.uid) {
      setMemberEditMessage("Invalid member account.");
      return;
    }

    if (editingMember.role !== "member") {
      setMemberEditMessage("Only member accounts can be edited.");
      return;
    }

    const dormitory = editDormitory.trim();
    const room = editRoom.trim();

    if (!dormitory || !room) {
      setMemberEditMessage("Please enter both the dormitory and room.");
      return;
    }

    setSavingMember(true);
    setMemberEditMessage("");

    try {
      await updateMemberLocation(editingMember.uid, {
        dormitory,
        room,
      });

      setEditingMember(null);
      setEditDormitory("");
      setEditRoom("");
      setMemberEditMessage("");
    } catch (error) {
      console.error("Member location update failed:", error);

      setMemberEditMessage(
        error.code === "permission-denied"
          ? "Permission denied. Make sure you are an administrator of this household."
          : `Unable to update the member's room: ${error.message || "Please try again."}`
      );
    } finally {
      setSavingMember(false);
    }
  };

  const handleToggleMemberStatus = async (member) => {
    if (!member?.uid || member.role !== "member") {
      alert("Invalid member account.");
      return;
    }

    if (member.uid === admin.uid) {
      alert("You cannot change your own account status here.");
      return;
    }

    if (member.householdId !== admin.householdId) {
      alert("You cannot manage members from another household.");
      return;
    }

    const currentlyActive = member.active !== false;
    const action = currentlyActive ? "deactivate" : "reactivate";

    try {
      await updateMemberStatus(member.uid, !currentlyActive, admin.uid);

      console.log(`Member ${action}d successfully:`, member.uid);
    } catch (error) {
      console.error("Member status update failed:", error);

      alert(
        error.code === "permission-denied"
          ? "Permission denied. Check your Firestore rules."
          : `Unable to ${action} member: ${error.message || "Please try again."}`
      );
    }
  };

  return {
    editingMember,
    editDormitory,
    setEditDormitory,
    editRoom,
    setEditRoom,
    savingMember,
    memberEditMessage,
    openEditMember,
    closeEditMember,
    saveMemberLocation,
    handleToggleMemberStatus,
  };
}
