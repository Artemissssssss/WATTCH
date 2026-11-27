
import {
  collection,
  deleteDoc,
  doc,
  setDoc,
} from "firebase/firestore";
import { db } from "./firebase/firebase";

/**
 * Generate a numeric appliance ID.
 * Android stores appliance IDs as integers.
 */
function generateApplianceId() {
  return Date.now();
}

/**
 * Get the correct Firestore document reference.
 */
function getApplianceRef({
  householdId,
  tenantId,
  roomId,
  ownership,
  id,
}) {
  if (!id) {
    throw new Error("Appliance ID is required.");
  }

  if (ownership === "PERSONAL") {
    if (!tenantId) {
      throw new Error("Please select a tenant.");
    }

    return doc(
      db,
      "users",
      tenantId,
      "appliances",
      String(id)
    );
  }

  if (ownership === "SHARED") {
    if (!householdId || !roomId) {
      throw new Error("Please select a valid room.");
    }

    return doc(
      db,
      "households",
      householdId,
      "rooms",
      roomId,
      "appliances",
      String(id)
    );
  }

  throw new Error("Invalid appliance ownership.");
}

/**
 * Prepare appliance data using the Android field names.
 */
function prepareApplianceData(input, id) {
  const ownership = input.ownership;

  if (!["PERSONAL", "SHARED"].includes(ownership)) {
    throw new Error("Invalid appliance ownership.");
  }

  const data = {
    id: Number(id),
    name: String(input.name || "").trim(),
    category: String(input.category || "").trim(),
    wattage: Number(input.wattage),
    quantity: Number(input.quantity),
    hoursPerDay: Number(input.hoursPerDay),
    daysPerMonth: Number(input.daysPerMonth),
    description: String(input.description || "").trim(),
    ownership,
    roomId: ownership === "SHARED" ? input.roomId : null,
    tenantId: ownership === "PERSONAL" ? input.tenantId : null,
    updatedAtMillis: Date.now(),
  };

  if (!data.name || !data.category) {
    throw new Error("Appliance name and category are required.");
  }

  if (
    !Number.isFinite(data.wattage) ||
    data.wattage <= 0 ||
    !Number.isInteger(data.quantity) ||
    data.quantity < 1 ||
    !Number.isFinite(data.hoursPerDay) ||
    data.hoursPerDay < 0 ||
    data.hoursPerDay > 24 ||
    !Number.isInteger(data.daysPerMonth) ||
    data.daysPerMonth < 1 ||
    data.daysPerMonth > 31
  ) {
    throw new Error("Please enter valid appliance usage details.");
  }

  return data;
}

/**
 * Add or update an appliance.
 *
 * Pass existingAppliance when editing.
 * Supports personal and shared appliance paths.
 */
export async function saveAppliance(
  householdId,
  input,
  existingAppliance = null
) {
  const id = existingAppliance?.id ?? generateApplianceId();

  const data = prepareApplianceData(input, id);

  const destinationRef = getApplianceRef({
    householdId,
    tenantId: data.tenantId,
    roomId: data.roomId,
    ownership: data.ownership,
    id,
  });

  const previousOwnership = existingAppliance?.ownership;
  const previousTenantId =
    existingAppliance?.tenantId ||
    existingAppliance?.ownerUid;

  const previousRoomId = existingAppliance?.roomId;

  let previousRef = null;

  if (existingAppliance) {
    previousRef = getApplianceRef({
      householdId,
      tenantId: previousTenantId,
      roomId: previousRoomId,
      ownership: previousOwnership,
      id: existingAppliance.id,
    });
  }

  // Save the new or updated document first.
  await setDoc(destinationRef, data);

  // Remove the old document if its location changed.
  if (
    previousRef &&
    previousRef.path !== destinationRef.path
  ) {
    await deleteDoc(previousRef);
  }

  return data;
}

/**
 * Delete an appliance.
 */
export async function deleteAppliance(
  householdId,
  appliance
) {
  if (!appliance?.id) {
    throw new Error("Invalid appliance.");
  }

  const tenantId =
    appliance.tenantId || appliance.ownerUid;

  const applianceRef = getApplianceRef({
    householdId,
    tenantId,
    roomId: appliance.roomId,
    ownership: appliance.ownership,
    id: appliance.id,
  });

  await deleteDoc(applianceRef);

  return true;
}
