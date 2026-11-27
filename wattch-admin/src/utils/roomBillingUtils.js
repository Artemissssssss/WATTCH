
const toCents = (amount) =>
  Math.round((Number(amount) || 0) * 100);

const fromCents = (cents) =>
  Math.round(cents) / 100;

function getManilaDateKey(timestamp) {
  const date = new Date(Number(timestamp));

  if (Number.isNaN(date.getTime())) {
    return null;
  }

  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Manila",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).formatToParts(date);

  const values = {};

  parts.forEach((part) => {
    if (part.type !== "literal") {
      values[part.type] = part.value;
    }
  });

  return `${values.year}-${values.month}-${values.day}`;
}

function getMonthDays(month) {
  if (!/^\d{4}-(0[1-9]|1[0-2])$/.test(month || "")) {
    throw new Error("Invalid billing month.");
  }

  const [year, monthNumber] = month.split("-").map(Number);

  return new Date(Date.UTC(year, monthNumber, 0)).getUTCDate();
}

function allocateDailyCents(totalCents, days) {
  const baseAmount = Math.floor(totalCents / days);
  const remainder = totalCents % days;

  return Array.from(
    { length: days },
    (_, index) => baseAmount + (index < remainder ? 1 : 0)
  );
}

/**
 * Calculates room electricity usage contributions.
 *
 * Room usage is divided equally among tenants who attended
 * on each individual day of the billing month.
 *
 * Building-wide fixed charges and common-area charges
 * are intentionally NOT calculated here.
 */
export function calculateRoomBillShares({
  bill,
  members = [],
  attendance = [],
}) {
  if (!bill?.month) {
    throw new Error("Billing month is required.");
  }

  const daysInMonth = getMonthDays(bill.month);

  const usageAmount = Number(
    bill.usageAmount ??
    (
      Number(bill.totalAmount || 0) -
      Number(bill.fixedAmount || 0)
    )
  );

  if (!Number.isFinite(usageAmount) || usageAmount < 0) {
    throw new Error("Invalid room usage amount.");
  }

  const usageCents = toCents(usageAmount);

  const tenants = members.filter(
    (member) =>
      member.role === "member" &&
      member.uid
  );

  const tenantShares = new Map();

  tenants.forEach((member) => {
    tenantShares.set(member.uid, {
      userId: member.uid,
      tenantName: member.fullName || "Unknown member",
      presentDays: 0,
      usageBasedShare: 0,
      fixedChargeShare: 0,
      totalShare: 0,
    });
  });

  // Build a unique attendance list for each Manila calendar day.
  const dailyAttendance = new Map();

  attendance.forEach((record) => {
    if (!record.uid) return;

    const timestamp = record.checkInMillis;

    if (!Number.isFinite(Number(timestamp))) return;

    const dateKey = getManilaDateKey(timestamp);

    if (!dateKey || !dateKey.startsWith(`${bill.month}-`)) {
      return;
    }

    if (!tenantShares.has(record.uid)) {
      return;
    }

    if (!dailyAttendance.has(dateKey)) {
      dailyAttendance.set(dateKey, new Set());
    }

    dailyAttendance.get(dateKey).add(record.uid);
  });

  const dailyAmounts = allocateDailyCents(
    usageCents,
    daysInMonth
  );

  let unallocatedUsageCents = 0;

  for (let day = 1; day <= daysInMonth; day += 1) {
    const dateKey =
      `${bill.month}-${String(day).padStart(2, "0")}`;

    const presentUids = [
      ...(dailyAttendance.get(dateKey) || []),
    ].filter((uid) => tenantShares.has(uid));

    const dailyAmountCents = dailyAmounts[day - 1];

    if (presentUids.length === 0) {
      unallocatedUsageCents += dailyAmountCents;
      continue;
    }

    const baseShare = Math.floor(
      dailyAmountCents / presentUids.length
    );

    const remainder =
      dailyAmountCents % presentUids.length;

    presentUids.forEach((uid, index) => {
      const share =
        baseShare + (index < remainder ? 1 : 0);

      const tenant = tenantShares.get(uid);

      tenant.presentDays += 1;
      tenant.usageBasedShare += share;
    });
  }

  const results = Array.from(tenantShares.values()).map(
    (tenant) => {
      const usageCentsForTenant = tenant.usageBasedShare;

      return {
        ...tenant,
        usageBasedShare: fromCents(usageCentsForTenant),
        fixedChargeShare: 0,
        totalShare: fromCents(usageCentsForTenant),
      };
    }
  );

  return {
    month: bill.month,
    totalRoomUsageAmount: fromCents(usageCents),
    tenantShares: results,
    unallocatedUsageAmount: fromCents(
      unallocatedUsageCents
    ),
    unallocatedFixedAmount: 0,
    unallocatedAmount: fromCents(
      unallocatedUsageCents
    ),
  };
}
