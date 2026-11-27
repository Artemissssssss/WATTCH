
import {
  doc,
  serverTimestamp,
  setDoc,
  writeBatch,
} from "firebase/firestore";

import { db } from "./firebase/firebase";

const toCents = (amount) =>
  Math.round((Number(amount) || 0) * 100);

const fromCents = (cents) =>
  Math.round(cents) / 100;

function validateMonth(month) {
  if (!/^\d{4}-(0[1-9]|1[0-2])$/.test(month || "")) {
    throw new Error("Please select a valid billing month.");
  }
}

function validateAmount(value, label) {
  const amount = Number(value);

  if (!Number.isFinite(amount) || amount < 0) {
    throw new Error(`Please enter a valid ${label}.`);
  }

  return amount;
}

/**
 * Distributes an exact number of cents according to weights.
 * Remaining cents go to the largest fractional remainders.
 */
function allocateCents(totalCents, weights) {
  const totalWeight = weights.reduce(
    (sum, weight) => sum + weight,
    0
  );

  if (totalWeight <= 0) {
    if (totalCents === 0) {
      return weights.map(() => 0);
    }

    throw new Error("Cannot allocate the electricity cost.");
  }

  const allocations = weights.map((weight) =>
    Math.floor((totalCents * weight) / totalWeight)
  );

  const remaining =
    totalCents -
    allocations.reduce((sum, amount) => sum + amount, 0);

  const remainders = weights
    .map((weight, index) => ({
      index,
      remainder: (totalCents * weight) % totalWeight,
    }))
    .sort((a, b) => b.remainder - a.remainder);

  for (let i = 0; i < remaining; i += 1) {
    allocations[remainders[i].index] += 1;
  }

  return allocations;
}

/**
 * Saves a manually entered bill for one room.
 *
 * households/{householdId}/rooms/{roomId}/bills/{month}
 */
export async function saveRoomBill({
  householdId,
  roomId,
  month,
  totalAmount,
  fixedAmount = 0,
  enteredBy,
}) {
  if (!householdId || !roomId) {
    throw new Error("Household and room are required.");
  }

  if (!enteredBy) {
    throw new Error("Admin user ID is required.");
  }

  validateMonth(month);

  const total = validateAmount(totalAmount, "bill amount");
  const fixed = validateAmount(fixedAmount, "fixed charges");

  if (fixed > total) {
    throw new Error("Fixed charges cannot exceed the bill amount.");
  }

  const billRef = doc(
    db,
    "households",
    householdId,
    "rooms",
    String(roomId),
    "bills",
    month
  );

  const billData = {
    month,
    totalAmount: fromCents(toCents(total)),
    fixedAmount: fromCents(toCents(fixed)),
    enteredBy,
    updatedAt: serverTimestamp(),
  };

  await setDoc(billRef, billData, { merge: true });

  return {
    ...billData,
    updatedAt: new Date(),
  };
}

/**
 * Saves one whole-building electricity bill and its room allocations.
 *
 * Building record:
 * households/{householdId}/buildingBills/{month}
 *
 * Room records:
 * households/{householdId}/rooms/{roomId}/bills/{month}
 *
 * The building record stores the actual electricity bill.
 * Room records store only their own usage allocation and
 * the shared per-tenant contribution amounts.
 */
export async function saveBuildingBill({
  householdId,
  month,
  totalAmount,
  fixedAmount = 0,
  mainMeterKwh,
  totalTenantCount,
  enteredBy,
  roomBills = [],
}) {
  if (!householdId) {
    throw new Error("Household is required.");
  }

  if (!enteredBy) {
    throw new Error("Admin user ID is required.");
  }

  validateMonth(month);

  const total = validateAmount(totalAmount, "building bill");
  const fixed = validateAmount(fixedAmount, "fixed charges");
  const mainKwh = Number(mainMeterKwh);
  const tenantCount = Number(totalTenantCount);

  if (fixed > total) {
    throw new Error("Fixed charges cannot exceed the building bill.");
  }

  if (!Number.isFinite(mainKwh) || mainKwh <= 0) {
    throw new Error(
      "Main building meter reading must be greater than zero."
    );
  }

  if (!Number.isInteger(tenantCount) || tenantCount <= 0) {
    throw new Error("At least one registered tenant is required.");
  }

  if (!Array.isArray(roomBills) || roomBills.length === 0) {
    throw new Error("At least one room reading is required.");
  }

  // One building document plus one document per room.
  if (roomBills.length + 1 > 500) {
    throw new Error(
      "Too many rooms to save in one operation. Please contact support."
    );
  }

  const seenRoomIds = new Set();

  const normalizedRooms = roomBills.map((room) => {
    const roomId = String(room.roomId || "").trim();

    if (!roomId) {
      throw new Error("A room reading is missing its room ID.");
    }

    if (seenRoomIds.has(roomId)) {
      throw new Error(`Duplicate room reading: ${roomId}.`);
    }

    seenRoomIds.add(roomId);

    const roomKwh = Number(room.roomKwh);

    if (!Number.isFinite(roomKwh) || roomKwh < 0) {
      throw new Error(`Invalid meter reading for room ${roomId}.`);
    }

    return {
      roomId,
      roomKwh,
    };
  });

  // Calculate the total consumption recorded by room submeters.
  const roomMeterKwh = normalizedRooms.reduce(
    (sum, room) => sum + room.roomKwh,
    0
  );

  // The difference is common-area/unaccounted consumption.
  const commonAreaKwh = mainKwh - roomMeterKwh;

  if (commonAreaKwh < -0.000001) {
    throw new Error(
      "The total room meter readings exceed the main building meter. Please check the readings."
    );
  }

  const safeCommonAreaKwh = Math.max(0, commonAreaKwh);

  // Convert money into cents to avoid floating-point allocation errors.
  const totalCents = toCents(total);
  const fixedCents = toCents(fixed);
  const variableCents = totalCents - fixedCents;

  // Allocate variable electricity charges according to kWh.
  // The last weight represents common-area/unaccounted consumption.
  const weights = [
    ...normalizedRooms.map((room) => room.roomKwh),
    safeCommonAreaKwh,
  ];

  const variableAllocations = allocateCents(
    variableCents,
    weights
  );

  const commonAreaAmountCents =
    variableAllocations[variableAllocations.length - 1];

  // Divide common-area and fixed charges equally among all tenants.
  const commonAreaShareCents = Math.floor(
    commonAreaAmountCents / tenantCount
  );

  const fixedShareCents = Math.floor(
    fixedCents / tenantCount
  );

  const unallocatedCommonAreaCents =
    commonAreaAmountCents -
    commonAreaShareCents * tenantCount;

  const unallocatedFixedCents =
    fixedCents - fixedShareCents * tenantCount;

  // Prepare each room's individual usage allocation.
  const roomAllocations = normalizedRooms.map((room, index) => {
    const usageCents = variableAllocations[index];

    return {
      roomId: room.roomId,
      roomKwh: room.roomKwh,

      usageAmount: fromCents(usageCents),
      totalAmount: fromCents(usageCents),
      fixedAmount: 0,

      commonAreaKwh: safeCommonAreaKwh,
      commonAreaAmount: fromCents(commonAreaAmountCents),

      commonAreaSharePerTenant: fromCents(
        commonAreaShareCents
      ),

      fixedChargeSharePerTenant: fromCents(
        fixedShareCents
      ),
    };
  });

  const batch = writeBatch(db);

  // Save the actual whole-building bill.
  const buildingBillRef = doc(
    db,
    "households",
    householdId,
    "buildingBills",
    month
  );

  batch.set(
    buildingBillRef,
    {
      month,

      totalAmount: fromCents(totalCents),
      fixedAmount: fromCents(fixedCents),
      variableAmount: fromCents(variableCents),

      mainMeterKwh: mainKwh,
      totalRoomMeterKwh: roomMeterKwh,
      commonAreaKwh: safeCommonAreaKwh,

      commonAreaAmount: fromCents(commonAreaAmountCents),

      registeredTenantCount: tenantCount,

      commonAreaSharePerTenant: fromCents(
        commonAreaShareCents
      ),

      fixedChargeSharePerTenant: fromCents(
        fixedShareCents
      ),

      unallocatedCommonAreaAmount: fromCents(
        unallocatedCommonAreaCents
      ),

      unallocatedFixedAmount: fromCents(
        unallocatedFixedCents
      ),

      enteredBy,
      updatedAt: serverTimestamp(),
    },
    { merge: true }
  );

  // Save each room's own usage allocation.
  roomAllocations.forEach((room) => {
    const billRef = doc(
      db,
      "households",
      householdId,
      "rooms",
      room.roomId,
      "bills",
      month
    );

    batch.set(
      billRef,
      {
        month,

        totalAmount: room.totalAmount,
        fixedAmount: 0,
        usageAmount: room.usageAmount,
        roomKwh: room.roomKwh,

        commonAreaKwh: room.commonAreaKwh,
        commonAreaAmount: room.commonAreaAmount,

        commonAreaSharePerTenant:
          room.commonAreaSharePerTenant,

        fixedChargeSharePerTenant:
          room.fixedChargeSharePerTenant,

        enteredBy,
        updatedAt: serverTimestamp(),
      },
      { merge: true }
    );
  });

  await batch.commit();

  return {
    month,

    totalAmount: fromCents(totalCents),
    fixedAmount: fromCents(fixedCents),

    mainMeterKwh: mainKwh,
    totalRoomMeterKwh: roomMeterKwh,
    commonAreaKwh: safeCommonAreaKwh,

    commonAreaAmount: fromCents(commonAreaAmountCents),

    registeredTenantCount: tenantCount,
    roomsSaved: roomAllocations.length,

    roomAllocations,

    unallocatedCommonAreaAmount: fromCents(
      unallocatedCommonAreaCents
    ),

    unallocatedFixedAmount: fromCents(
      unallocatedFixedCents
    ),
  };
}
