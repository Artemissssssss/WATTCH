
import { useMemo } from "react";
import { getBillTotal } from "../utils/billingUtils";
import { getManilaDateKeys } from "../utils/dateUtils";
import { getRoomKey } from "../utils/roomUtils";
import { hasValidTimestamp } from "../utils/validationUtils";

export function useDashboardSummary(data) {
  const currentKeys = getManilaDateKeys();

  const summary = useMemo(() => {
    const members = data?.members || [];
    const appliances = data?.appliances || [];
    const consumption = data?.consumption || [];
    const bills = data?.bills || [];
    const roomBills = data?.roomBills || [];
    const buildingBills = data?.buildingBills || [];
    const attendance = data?.attendance || [];

    const currentMonthUsage = consumption
      .filter(
        (record) =>
          record.recordType === "monthly" &&
          record.month === currentKeys.month
      )
      .reduce(
        (total, record) => total + (Number(record.kwh) || 0),
        0
      );

    const todayAttendance = attendance.filter(
      (record) =>
        record.id === currentKeys.today &&
        hasValidTimestamp(record.checkInMillis)
    );

    // Personal bills retain their existing payment-status behavior.
    const unpaidBills = bills.filter((bill) => !bill.paidDate);

    const outstandingAmount = unpaidBills.reduce(
      (total, bill) => total + getBillTotal(bill),
      0
    );

    const monthlyTotals = {};

    consumption
      .filter(
        (record) =>
          record.recordType === "monthly" && record.month
      )
      .forEach((record) => {
        monthlyTotals[record.month] =
          (monthlyTotals[record.month] || 0) +
          (Number(record.kwh) || 0);
      });

    const monthlyTrend = Object.entries(monthlyTotals)
      .sort(([a], [b]) => a.localeCompare(b))
      .slice(-6)
      .map(([month, kwh]) => ({ month, kwh }));

    return {
      members,
      appliances,
      consumption,
      bills,
      roomBills,
      buildingBills,
      attendance,
      currentMonthUsage,
      todayAttendance,
      unpaidBills,
      outstandingAmount,
      monthlyTrend,
    };
  }, [data, currentKeys.month, currentKeys.today]);

  const rooms = useMemo(() => {
    const roomMap = new Map();
    const memberRoomKeys = new Map();

    // Create room entries using tenant profiles.
    summary.members
      .filter((member) => member.role === "member")
      .forEach((member) => {
        const dormitory = String(
          member.dormitory || "Unassigned"
        ).trim();

        const room = String(
          member.room || "Unassigned"
        ).trim();

        const key = getRoomKey(dormitory, room);

        memberRoomKeys.set(member.uid, key);

        if (!roomMap.has(key)) {
          roomMap.set(key, {
            key,
            dormitory,
            room,
            members: [],
            appliances: [],
            consumption: [],
            bills: [],
            roomBills: [],
            attendance: [],
            unpaidBills: [],
            currentMonthUsage: 0,
            outstandingAmount: 0,
          });
        }

        roomMap.get(key).members.push(member);
      });

    // Assign personal and shared appliances to their rooms.
    summary.appliances.forEach((appliance) => {
      let roomKey = null;

      if (appliance.ownerUid) {
        roomKey = memberRoomKeys.get(appliance.ownerUid);
      } else if (appliance.roomId) {
        roomKey = getRoomKey(
          appliance.dormitory || "Unassigned",
          appliance.roomId
        );
      }

      const roomData = roomMap.get(roomKey);

      if (roomData) {
        roomData.appliances.push(appliance);
      }
    });

    // Assign personal consumption and bills to their tenant's room.
    summary.consumption.forEach((record) => {
      const roomKey = memberRoomKeys.get(record.ownerUid);
      const roomData = roomMap.get(roomKey);

      if (roomData) {
        roomData.consumption.push(record);
      }
    });

    summary.bills.forEach((bill) => {
      const roomKey = memberRoomKeys.get(bill.ownerUid);
      const roomData = roomMap.get(roomKey);

      if (roomData) {
        roomData.bills.push(bill);
      }
    });

    // Actual monthly electricity bills belong to the room.
    summary.roomBills.forEach((bill) => {
      const roomKey = getRoomKey(
        bill.dormitory || "Unassigned",
        bill.roomId || bill.room || "Unassigned"
      );

      const roomData = roomMap.get(roomKey);

      if (roomData) {
        roomData.roomBills.push(bill);
      }
    });

    // Room attendance belongs to the room, not an individual subcollection.
    summary.attendance.forEach((record) => {
      const roomKey = getRoomKey(
        record.dormitory || "Unassigned",
        record.roomId || record.room || "Unassigned"
      );

      const roomData = roomMap.get(roomKey);

      if (roomData) {
        roomData.attendance.push(record);
      }
    });

    roomMap.forEach((roomData) => {
      roomData.unpaidBills = roomData.bills.filter(
        (bill) => !bill.paidDate
      );

      roomData.currentMonthUsage = roomData.consumption
        .filter(
          (record) =>
            record.recordType === "monthly" &&
            record.month === currentKeys.month
        )
        .reduce(
          (total, record) => total + (Number(record.kwh) || 0),
          0
        );

      roomData.outstandingAmount = roomData.unpaidBills.reduce(
        (total, bill) => total + getBillTotal(bill),
        0
      );
    });

    return Array.from(roomMap.values()).sort((a, b) => {
      const dormitoryCompare = a.dormitory.localeCompare(
        b.dormitory
      );

      if (dormitoryCompare !== 0) {
        return dormitoryCompare;
      }

      return a.room.localeCompare(b.room, undefined, {
        numeric: true,
      });
    });
  }, [summary, currentKeys.month]);

  return { summary, rooms };
}
