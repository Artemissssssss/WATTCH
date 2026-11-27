
import {
  collection,
  onSnapshot,
  query,
  where,
} from "firebase/firestore";

import { db } from "./firebase/firebase";

export function subscribeHouseholdDashboard(
  householdId,
  onData,
  onError
) {
  if (!householdId) {
    onError(new Error("Household ID is required."));
    return () => {};
  }

  const personalCollectionNames = [
    "appliances",
    "consumption",
    "bills",
  ];

  const roomCollectionNames = [
    "appliances",
    "attendance",
    "bills",
  ];

  const memberListeners = new Map();
  const memberRecords = new Map();
  const memberReady = new Map();

  const roomListeners = new Map();
  const roomRecords = new Map();
  const roomReady = new Map();

  let currentMembers = [];
  let buildingBills = [];
  let buildingBillsReady = false;
  let active = true;
  let failed = false;

  function reportError(error) {
    if (!active || failed) return;

    failed = true;
    console.error("Household dashboard subscription failed:", error);
    onError(error);
  }

  function stopMemberListeners(uid) {
    const listeners = memberListeners.get(uid);

    if (listeners) {
      listeners.forEach((unsubscribe) => unsubscribe());
    }

    memberListeners.delete(uid);
    memberRecords.delete(uid);
    memberReady.delete(uid);
  }

  function stopRoomListeners(roomId) {
    const listeners = roomListeners.get(roomId);

    if (listeners) {
      listeners.forEach((unsubscribe) => unsubscribe());
    }

    roomListeners.delete(roomId);
    roomRecords.delete(roomId);
    roomReady.delete(roomId);
  }

  function getCurrentRooms() {
    const rooms = new Map();

    currentMembers
      .filter((member) => member.role === "member")
      .forEach((member) => {
        const roomId = String(member.room || "").trim();

        if (!roomId) return;

        if (!rooms.has(roomId)) {
          rooms.set(roomId, {
            roomId,
            dormitory: member.dormitory || "",
            room: roomId,
          });
        }
      });

    return Array.from(rooms.values());
  }

  function publishDashboard() {
    if (!active || failed || !buildingBillsReady) return;

    const tenantMembers = currentMembers.filter(
      (member) => member.role === "member"
    );

    const allMembersReady = tenantMembers.every((member) => {
      const readyCollections = memberReady.get(member.uid);

      return readyCollections?.size === personalCollectionNames.length;
    });

    if (!allMembersReady) return;

    const currentRooms = getCurrentRooms();

    const allRoomsReady = currentRooms.every((room) => {
      const readyCollections = roomReady.get(room.roomId);

      return readyCollections?.size === roomCollectionNames.length;
    });

    if (!allRoomsReady) return;

    const personalData = tenantMembers.map((member) => {
      const records = memberRecords.get(member.uid) || {};

      const attachOwner = (record) => ({
        ...record,
        ownerUid: member.uid,
        ownerName: member.fullName || "Unknown member",
        ownerEmail: member.email || "",
        ownerDormitory: member.dormitory || "",
        ownerRoom: member.room || "",
      });

      return {
        appliances: (records.appliances || []).map(attachOwner),
        consumption: (records.consumption || []).map(attachOwner),
        bills: (records.bills || []).map(attachOwner),
      };
    });

    const roomData = currentRooms.map((room) => {
      const records = roomRecords.get(room.roomId) || {};

      return {
        appliances: (records.appliances || []).map((record) => ({
          ...record,
          ownership: record.ownership || "SHARED",
          roomId: room.roomId,
          room: room.room,
          dormitory: room.dormitory,
          ownerUid: null,
          ownerName: "Shared room appliance",
        })),

        attendance: (records.attendance || []).map((record) => ({
          ...record,
          roomId: room.roomId,
          room: room.room,
          dormitory: room.dormitory,
        })),

        bills: (records.bills || []).map((record) => ({
          ...record,
          billScope: "room",
          roomId: room.roomId,
          room: room.room,
          dormitory: room.dormitory,
        })),
      };
    });

    onData({
      members: currentMembers,

      appliances: [
        ...personalData.flatMap((account) => account.appliances),
        ...roomData.flatMap((room) => room.appliances),
      ],

      consumption: personalData.flatMap(
        (account) => account.consumption
      ),

      bills: personalData.flatMap(
        (account) => account.bills
      ),

      roomBills: roomData.flatMap(
        (room) => room.bills
      ),

      attendance: roomData.flatMap(
        (room) => room.attendance
      ),

      buildingBills,
    });
  }

  function startMemberListeners(member) {
    if (!active || failed) return;

    const uid = member.uid;

    if (memberListeners.has(uid)) return;

    memberRecords.set(uid, {
      appliances: [],
      consumption: [],
      bills: [],
    });

    memberReady.set(uid, new Set());

    const unsubscribers = [];
    memberListeners.set(uid, unsubscribers);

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
          if (!active || failed) return;

          const records = snapshot.docs.map((document) => ({
            id: document.id,
            ...document.data(),
          }));

          const currentRecords = memberRecords.get(uid);

          if (!currentRecords) return;

          currentRecords[collectionName] = records;
          memberReady.get(uid)?.add(collectionName);

          publishDashboard();
        },
        (error) => {
          console.error(
            `Personal ${collectionName} listener failed for ${uid}:`,
            error
          );

          reportError(error);
        }
      );

      unsubscribers.push(unsubscribe);
    });
  }

  function startRoomListeners(room) {
    if (!active || failed) return;

    const { roomId } = room;

    if (roomListeners.has(roomId)) return;

    roomRecords.set(roomId, {
      appliances: [],
      attendance: [],
      bills: [],
    });

    roomReady.set(roomId, new Set());

    const unsubscribers = [];
    roomListeners.set(roomId, unsubscribers);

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
          if (!active || failed) return;

          const records = snapshot.docs.map((document) => ({
            id: document.id,
            ...document.data(),
          }));

          const currentRecords = roomRecords.get(roomId);

          if (!currentRecords) return;

          currentRecords[collectionName] = records;
          roomReady.get(roomId)?.add(collectionName);

          publishDashboard();
        },
        (error) => {
          console.error(
            `Room ${collectionName} listener failed for ${roomId}:`,
            error
          );

          reportError(error);
        }
      );

      unsubscribers.push(unsubscribe);
    });
  }

  // Listen for the complete building-level monthly bills.
  const buildingBillsRef = collection(
    db,
    "households",
    householdId,
    "buildingBills"
  );

  const unsubscribeBuildingBills = onSnapshot(
    buildingBillsRef,
    (snapshot) => {
      if (!active || failed) return;

      buildingBills = snapshot.docs.map((document) => ({
        id: document.id,
        ...document.data(),
      }));

      buildingBillsReady = true;
      publishDashboard();
    },
    (error) => {
      console.error("Building bills listener failed:", error);
      reportError(error);
    }
  );

  const usersQuery = query(
    collection(db, "users"),
    where("householdId", "==", householdId)
  );

  const unsubscribeUsers = onSnapshot(
    usersQuery,
    (snapshot) => {
      if (!active || failed) return;

      currentMembers = snapshot.docs.map((document) => ({
        uid: document.id,
        ...document.data(),
      }));

      const tenantUids = new Set(
        currentMembers
          .filter((member) => member.role === "member")
          .map((member) => member.uid)
      );

      for (const uid of memberListeners.keys()) {
        if (!tenantUids.has(uid)) {
          stopMemberListeners(uid);
        }
      }

      tenantUids.forEach((uid) => {
        const member = currentMembers.find(
          (item) => item.uid === uid
        );

        if (member) {
          startMemberListeners(member);
        }
      });

      const currentRooms = getCurrentRooms();

      const roomIds = new Set(
        currentRooms.map((room) => room.roomId)
      );

      for (const roomId of roomListeners.keys()) {
        if (!roomIds.has(roomId)) {
          stopRoomListeners(roomId);
        }
      }

      currentRooms.forEach((room) => {
        startRoomListeners(room);
      });

      publishDashboard();
    },
    (error) => {
      console.error("Household users listener failed:", error);
      reportError(error);
    }
  );

  return () => {
    if (!active) return;

    active = false;

    unsubscribeUsers();
    unsubscribeBuildingBills();

    for (const uid of [...memberListeners.keys()]) {
      stopMemberListeners(uid);
    }

    for (const roomId of [...roomListeners.keys()]) {
      stopRoomListeners(roomId);
    }

    memberListeners.clear();
    memberRecords.clear();
    memberReady.clear();

    roomListeners.clear();
    roomRecords.clear();
    roomReady.clear();
  };
}
