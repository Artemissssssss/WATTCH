
import { useEffect, useMemo, useState } from "react";
import {
  Receipt,
  Calculator,
  Save,
  RefreshCw,
  Users,
  Zap,
  AlertCircle,
  CheckCircle2,
  Building2,
} from "lucide-react";

import { formatMoney } from "../../utils/currencyUtils";
import { calculateRoomBillShares } from "../../utils/roomBillingUtils";
import { saveBuildingBill } from "../../services/roomBillingService";

function getCurrentManilaMonth() {
  return new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Manila",
    year: "numeric",
    month: "2-digit",
  }).format(new Date());
}

function getRecentMonths(count = 12) {
  const currentMonth = getCurrentManilaMonth();
  const [year, month] = currentMonth.split("-").map(Number);

  return Array.from({ length: count }, (_, index) => {
    const date = new Date(year, month - 1 - index, 1);

    const value = [
      date.getFullYear(),
      String(date.getMonth() + 1).padStart(2, "0"),
    ].join("-");

    return {
      value,
      label: new Intl.DateTimeFormat("en-PH", {
        month: "long",
        year: "numeric",
      }).format(date),
    };
  });
}

function formatMonth(month) {
  if (!month) return "Unknown month";

  const [year, monthNumber] = month.split("-").map(Number);

  return new Intl.DateTimeFormat("en-PH", {
    month: "long",
    year: "numeric",
  }).format(new Date(year, monthNumber - 1, 1));
}

function toCents(amount) {
  return Math.round((Number(amount) || 0) * 100);
}

function centsToAmount(cents) {
  return cents / 100;
}

function allocateWeightedCents(totalCents, items, totalWeight) {
  if (!items.length || totalWeight <= 0) {
    return items.map((item) => ({
      ...item,
      allocatedCents: 0,
    }));
  }

  let remainingCents = totalCents;

  return items.map((item, index) => {
    const isLast = index === items.length - 1;

    const allocatedCents = isLast
      ? remainingCents
      : Math.floor(
          (totalCents * item.weight) / totalWeight
        );

    remainingCents -= allocatedCents;

    return {
      ...item,
      allocatedCents,
    };
  });
}

function getTenantCount(rooms) {
  return rooms.reduce(
    (total, room) => total + (room.members?.length || 0),
    0
  );
}

export function BillingPage({
  summary,
  rooms = [],
  householdId,
  adminUid,
  onRefresh,
}) {
  const availableRooms = useMemo(() => {
    return rooms
      .filter(
        (room) =>
          room.room &&
          room.room !== "Unassigned"
      )
      .sort((a, b) =>
        String(a.room).localeCompare(
          String(b.room),
          undefined,
          { numeric: true }
        )
      );
  }, [rooms]);

  const months = useMemo(() => getRecentMonths(), []);

  const [selectedMonth, setSelectedMonth] = useState(
    getCurrentManilaMonth()
  );

  const [buildingTotal, setBuildingTotal] = useState("");
  const [buildingFixed, setBuildingFixed] = useState("");
  const [mainMeterKwh, setMainMeterKwh] = useState("");
  const [roomReadings, setRoomReadings] = useState({});

  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");
  const [messageType, setMessageType] = useState("success");

  // Get the saved whole-building bill from the buildingBills collection.
  const selectedBuildingBill = useMemo(() => {
    return (summary?.buildingBills || []).find(
      (bill) =>
        bill.month === selectedMonth ||
        bill.id === selectedMonth
    ) || null;
  }, [summary?.buildingBills, selectedMonth]);

  // Get the saved room allocations for the selected month.
  const existingRoomBills = useMemo(() => {
    return availableRooms
      .map((room) =>
        room.roomBills?.find(
          (bill) => bill.month === selectedMonth
        )
      )
      .filter(Boolean);
  }, [availableRooms, selectedMonth]);

  const hasExistingBill = Boolean(
    selectedBuildingBill || existingRoomBills.length > 0
  );

  // Load the actual building bill and room readings.
  useEffect(() => {
    setBuildingTotal(
      selectedBuildingBill?.totalAmount != null
        ? String(selectedBuildingBill.totalAmount)
        : ""
    );

    setBuildingFixed(
      selectedBuildingBill?.fixedAmount != null
        ? String(selectedBuildingBill.fixedAmount)
        : ""
    );

    setMainMeterKwh(
      selectedBuildingBill?.mainMeterKwh != null
        ? String(selectedBuildingBill.mainMeterKwh)
        : ""
    );

    const readings = {};

    availableRooms.forEach((room) => {
      const bill = room.roomBills?.find(
        (item) => item.month === selectedMonth
      );

      readings[room.key] =
        bill?.roomKwh != null
          ? String(bill.roomKwh)
          : "";
    });

    setRoomReadings(readings);
    setMessage("");
  }, [
    selectedMonth,
    selectedBuildingBill,
    availableRooms,
  ]);

  const totalTenantCount = useMemo(
    () => getTenantCount(availableRooms),
    [availableRooms]
  );

  const totalRoomKwh = useMemo(() => {
    return availableRooms.reduce((total, room) => {
      const value = Number(roomReadings[room.key]);

      return total + (
        Number.isFinite(value) && value >= 0
          ? value
          : 0
      );
    }, 0);
  }, [availableRooms, roomReadings]);

  const mainKwh = Number(mainMeterKwh);

  const validMainMeter =
    mainMeterKwh.trim() !== "" &&
    Number.isFinite(mainKwh) &&
    mainKwh > 0;

  const commonAreaKwh = validMainMeter
    ? mainKwh - totalRoomKwh
    : 0;

  const hasExcessRoomConsumption =
    validMainMeter &&
    totalRoomKwh > mainKwh + 0.000001;

  const buildingTotalNumber = Number(buildingTotal);
  const buildingFixedNumber = Number(buildingFixed);

  const validBillAmounts =
    buildingTotal.trim() !== "" &&
    buildingFixed.trim() !== "" &&
    Number.isFinite(buildingTotalNumber) &&
    Number.isFinite(buildingFixedNumber) &&
    buildingTotalNumber > 0 &&
    buildingFixedNumber >= 0 &&
    buildingFixedNumber <= buildingTotalNumber;

  const allRoomReadingsEntered = availableRooms.every((room) => {
    const value = roomReadings[room.key];

    return (
      value !== undefined &&
      String(value).trim() !== "" &&
      Number.isFinite(Number(value)) &&
      Number(value) >= 0
    );
  });

  const canCalculate =
    validBillAmounts &&
    validMainMeter &&
    allRoomReadingsEntered &&
    !hasExcessRoomConsumption &&
    totalTenantCount > 0;

  const roomAllocations = useMemo(() => {
    if (
      !validBillAmounts ||
      !validMainMeter ||
      !allRoomReadingsEntered ||
      hasExcessRoomConsumption ||
      totalTenantCount <= 0
    ) {
      return {
        rooms: [],
        commonAreaAmount: 0,
        commonAreaKwh: 0,
        commonAreaSharePerTenant: 0,
        fixedChargeSharePerTenant: 0,
        unallocatedUsageAmount: 0,
        unallocatedCommonAreaAmount: 0,
        unallocatedFixedAmount: 0,
        totalAllocated: 0,
      };
    }

    const variableAmountCents =
      toCents(buildingTotalNumber) -
      toCents(buildingFixedNumber);

    const readings = availableRooms.map((room) => {
      const value = Number(roomReadings[room.key]);

      return {
        key: room.key,
        roomId: String(room.room),
        room: room.room,
        dormitory: room.dormitory,
        members: room.members || [],
        attendance: room.attendance || [],
        kwh: value,
        weight: value,
      };
    });

    const commonAreaItem = {
      key: "__common_area__",
      weight: Math.max(0, mainKwh - totalRoomKwh),
    };

    const allocationItems = [
      ...readings,
      commonAreaItem,
    ];

    const variableAllocations = allocateWeightedCents(
      variableAmountCents,
      allocationItems,
      mainKwh
    );

    const roomResults = variableAllocations
      .filter((item) => item.key !== "__common_area__")
      .map((room) => {
        const usageAmount = centsToAmount(
          room.allocatedCents
        );

        let tenantPreview = null;

        try {
          tenantPreview = calculateRoomBillShares({
            bill: {
              month: selectedMonth,
              totalAmount: usageAmount,
              fixedAmount: 0,
              usageAmount,
            },
            members: room.members,
            attendance: room.attendance,
          });
        } catch (error) {
          console.error(
            "Unable to calculate tenant shares:",
            error
          );
        }

        return {
          ...room,
          usageAmount,
          totalAmount: usageAmount,
          fixedAmount: 0,
          tenantPreview,
        };
      });

    const commonAreaAllocation = variableAllocations.find(
      (item) => item.key === "__common_area__"
    );

    const commonAreaAmount = centsToAmount(
      commonAreaAllocation?.allocatedCents || 0
    );

    const fixedAmountCents = toCents(buildingFixedNumber);

    const commonAreaShareCents = Math.floor(
      (commonAreaAllocation?.allocatedCents || 0) /
      totalTenantCount
    );

    const fixedShareCents = Math.floor(
      fixedAmountCents / totalTenantCount
    );

    const commonAreaSharePerTenant = centsToAmount(
      commonAreaShareCents
    );

    const fixedChargeSharePerTenant = centsToAmount(
      fixedShareCents
    );

    const roomsWithTenantShares = roomResults.map((room) => {
      const originalShares =
        room.tenantPreview?.tenantShares || [];

      const tenantShares = originalShares.map((tenant) => {
        const totalShare =
          tenant.usageBasedShare +
          commonAreaSharePerTenant +
          fixedChargeSharePerTenant;

        return {
          ...tenant,
          commonAreaShare: commonAreaSharePerTenant,
          fixedChargeShare: fixedChargeSharePerTenant,
          totalShare,
        };
      });

      const originalUnallocatedUsage =
        room.tenantPreview?.unallocatedUsageAmount ??
        room.tenantPreview?.unallocatedAmount ??
        0;

      return {
        ...room,
        tenantPreview: room.tenantPreview
          ? {
              ...room.tenantPreview,
              tenantShares,
              unallocatedUsageAmount:
                originalUnallocatedUsage,
              unallocatedAmount:
                originalUnallocatedUsage,
            }
          : null,
      };
    });

    const roomUsageTotalCents = roomsWithTenantShares.reduce(
      (total, room) => total + toCents(room.usageAmount),
      0
    );

    const unallocatedUsageCents =
      roomsWithTenantShares.reduce(
        (total, room) =>
          total +
          toCents(
            room.tenantPreview?.unallocatedUsageAmount || 0
          ),
        0
      );

    const commonAreaUnallocatedCents =
      (commonAreaAllocation?.allocatedCents || 0) -
      commonAreaShareCents * totalTenantCount;

    const fixedUnallocatedCents =
      fixedAmountCents -
      fixedShareCents * totalTenantCount;

    return {
      rooms: roomsWithTenantShares,
      commonAreaAmount,
      commonAreaKwh: Math.max(0, mainKwh - totalRoomKwh),
      commonAreaSharePerTenant,
      fixedChargeSharePerTenant,
      unallocatedUsageAmount: centsToAmount(
        unallocatedUsageCents
      ),
      unallocatedCommonAreaAmount: centsToAmount(
        commonAreaUnallocatedCents
      ),
      unallocatedFixedAmount: centsToAmount(
        fixedUnallocatedCents
      ),
      totalAllocated: centsToAmount(
        roomUsageTotalCents +
        (commonAreaAllocation?.allocatedCents || 0) +
        fixedAmountCents
      ),
    };
  }, [
    availableRooms,
    roomReadings,
    buildingTotalNumber,
    buildingFixedNumber,
    mainKwh,
    totalRoomKwh,
    totalTenantCount,
    validBillAmounts,
    validMainMeter,
    allRoomReadingsEntered,
    hasExcessRoomConsumption,
    selectedMonth,
  ]);

  const allocations = roomAllocations.rooms || [];

  const tenantCountWithShares = allocations.reduce(
    (total, room) =>
      total +
      (room.tenantPreview?.tenantShares?.length || 0),
    0
  );

  const totalTenantEstimatedShares = allocations.reduce(
    (total, room) => {
      const roomTotal = (
        room.tenantPreview?.tenantShares || []
      ).reduce(
        (sum, tenant) => sum + tenant.totalShare,
        0
      );

      return total + roomTotal;
    },
    0
  );

  function handleReadingChange(roomKey, value) {
    setRoomReadings((previous) => ({
      ...previous,
      [roomKey]: value,
    }));
  }

  async function handleSaveBill(event) {
    event.preventDefault();
    setMessage("");

    if (!householdId) {
      setMessageType("error");
      setMessage("Household could not be identified.");
      return;
    }

    if (!adminUid) {
      setMessageType("error");
      setMessage(
        "Administrator account could not be identified."
      );
      return;
    }

    if (!validBillAmounts) {
      setMessageType("error");
      setMessage(
        "Enter a valid building bill and fixed-charge amount. Fixed charges cannot exceed the actual bill."
      );
      return;
    }

    if (!validMainMeter) {
      setMessageType("error");
      setMessage(
        "Enter the building's main-meter consumption in kWh."
      );
      return;
    }

    if (!allRoomReadingsEntered) {
      setMessageType("error");
      setMessage(
        "Enter a valid submeter reading for every listed room. Use 0 if a room recorded no consumption."
      );
      return;
    }

    if (hasExcessRoomConsumption) {
      setMessageType("error");
      setMessage(
        "The combined room submeter readings exceed the main-meter reading. Check the readings before saving."
      );
      return;
    }

    if (totalTenantCount <= 0) {
      setMessageType("error");
      setMessage(
        "No registered tenants were found. Add tenants before creating a building bill."
      );
      return;
    }

    if (allocations.length !== availableRooms.length) {
      setMessageType("error");
      setMessage(
        "Unable to calculate all room allocations. Check the bill and meter readings."
      );
      return;
    }

    try {
      setSaving(true);

      await saveBuildingBill({
        householdId,
        month: selectedMonth,
        totalAmount: buildingTotalNumber,
        fixedAmount: buildingFixedNumber,
        mainMeterKwh: mainKwh,
        totalTenantCount,
        enteredBy: adminUid,
        roomBills: allocations.map((room) => ({
          roomId: room.roomId,
          roomKwh: room.kwh,
          totalAmount: room.usageAmount,
          fixedAmount: 0,
          usageAmount: room.usageAmount,
        })),
      });

      setMessageType("success");
      setMessage(
        "Building bill and room allocations saved successfully."
      );

      if (onRefresh) {
        onRefresh();
      }
    } catch (error) {
      console.error("Failed to save building bill:", error);

      setMessageType("error");
      setMessage(
        error.message ||
        "Unable to save the building electricity bill."
      );
    } finally {
      setSaving(false);
    }
  }

  if (!availableRooms.length) {
    return (
      <section className="dashboard-panel">
        <div className="panel-heading">
          <div>
            <span className="panel-eyebrow">
              BILLING MANAGEMENT
            </span>
            <h3>Building Electricity Bill</h3>
            <p>
              Manage the building bill and room allocations.
            </p>
          </div>

          <div className="panel-heading-icon">
            <Building2 size={20} />
          </div>
        </div>

        <div className="table-empty">
          No rooms were found. Add rooms and assign tenants
          before creating a building bill.
        </div>
      </section>
    );
  }

  return (
    <div className="billing-page">
      <div className="stats-grid">
        <div className="stat-card">
          <div className="stat-card-top">
            <span className="stat-label">
              Registered tenants
            </span>
            <div className="stat-icon">
              <Users size={19} />
            </div>
          </div>

          <strong className="stat-value">
            {totalTenantCount}
          </strong>

          <span className="stat-detail">
            Across all listed rooms
          </span>
        </div>

        <div className="stat-card">
          <div className="stat-card-top">
            <span className="stat-label">
              Actual building bill
            </span>
            <div className="stat-icon">
              <Zap size={19} />
            </div>
          </div>

          <strong className="stat-value">
            {formatMoney(Number(buildingTotal) || 0)}
          </strong>

          <span className="stat-detail">
            Total amount from the electricity provider
          </span>
        </div>

        <div className="stat-card">
          <div className="stat-card-top">
            <span className="stat-label">
              Main-meter consumption
            </span>
            <div className="stat-icon">
              <Receipt size={19} />
            </div>
          </div>

          <strong className="stat-value">
            {validMainMeter
              ? mainKwh.toLocaleString("en-PH", {
                  maximumFractionDigits: 2,
                })
              : "0"}{" "}
            kWh
          </strong>

          <span className="stat-detail">
            Total electricity recorded by the building meter
          </span>
        </div>
      </div>

      <section className="dashboard-panel">
        <div className="panel-heading">
          <div>
            <span className="panel-eyebrow">
              BUILDING BILLING INPUT
            </span>
            <h3>Enter monthly building electricity bill</h3>
            <p>
              Enter the actual bill, main-meter reading,
              fixed charges, and each room's submeter reading.
            </p>
          </div>

          <div className="panel-heading-icon">
            <Calculator size={20} />
          </div>
        </div>

        <form onSubmit={handleSaveBill}>
          <div className="billing-form-grid">
            <div className="billing-field">
              <label htmlFor="building-billing-month">
                Billing month
              </label>

              <select
                id="building-billing-month"
                value={selectedMonth}
                onChange={(event) =>
                  setSelectedMonth(event.target.value)
                }
              >
                {months.map((month) => (
                  <option
                    key={month.value}
                    value={month.value}
                  >
                    {month.label}
                  </option>
                ))}
              </select>
            </div>

            <div className="billing-field">
              <label htmlFor="building-total">
                Actual whole-building bill (₱)
              </label>

              <input
                id="building-total"
                type="number"
                min="0.01"
                step="0.01"
                placeholder="Enter actual building bill"
                value={buildingTotal}
                onChange={(event) =>
                  setBuildingTotal(event.target.value)
                }
                required
              />
            </div>

            <div className="billing-field">
              <label htmlFor="building-fixed">
                Provider fixed charges (₱)
              </label>

              <input
                id="building-fixed"
                type="number"
                min="0"
                step="0.01"
                placeholder="Enter fixed charges"
                value={buildingFixed}
                onChange={(event) =>
                  setBuildingFixed(event.target.value)
                }
                required
              />
            </div>

            <div className="billing-field">
              <label htmlFor="main-meter-kwh">
                Main building meter (kWh)
              </label>

              <input
                id="main-meter-kwh"
                type="number"
                min="0.01"
                step="0.01"
                placeholder="Enter main-meter kWh"
                value={mainMeterKwh}
                onChange={(event) =>
                  setMainMeterKwh(event.target.value)
                }
                required
              />
            </div>
          </div>

          <p className="billing-helper">
            The main meter records the entire building's
            consumption. Room submeters record each room's
            consumption. The difference is treated as
            common-area/unaccounted consumption. Variable
            charges are allocated according to kWh. Common-area
            charges and provider fixed charges are divided
            equally among all registered tenants.
          </p>

          <div className="billing-room-readings">
            <div className="billing-room-readings-heading">
              <div>
                <strong>Room submeter readings</strong>
                <p>
                  Enter the monthly kWh consumption for every
                  room. Enter 0 if a room recorded no consumption.
                </p>
              </div>
            </div>

            <div className="table-scroll">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Room</th>
                    <th>Registered tenants</th>
                    <th>Submeter consumption (kWh)</th>
                  </tr>
                </thead>

                <tbody>
                  {availableRooms.map((room) => (
                    <tr key={room.key}>
                      <td>
                        <span className="table-primary">
                          {room.dormitory
                            ? `${room.dormitory} - `
                            : ""}
                          Room {room.room}
                        </span>
                      </td>

                      <td>
                        {room.members?.length || 0}
                      </td>

                      <td>
                        <input
                          className="billing-reading-input"
                          type="number"
                          min="0"
                          step="0.01"
                          placeholder="Enter kWh"
                          value={roomReadings[room.key] ?? ""}
                          onChange={(event) =>
                            handleReadingChange(
                              room.key,
                              event.target.value
                            )
                          }
                          required
                        />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="billing-total-kwh">
              <span>Combined room consumption</span>
              <strong>
                {totalRoomKwh.toLocaleString("en-PH", {
                  maximumFractionDigits: 2,
                })}{" "}
                kWh
              </strong>
            </div>

            <div className="billing-total-kwh">
              <span>Main building meter</span>
              <strong>
                {validMainMeter
                  ? mainKwh.toLocaleString("en-PH", {
                      maximumFractionDigits: 2,
                    })
                  : "—"}{" "}
                kWh
              </strong>
            </div>

            <div className="billing-total-kwh">
              <span>Common-area/unaccounted consumption</span>
              <strong>
                {validMainMeter && !hasExcessRoomConsumption
                  ? commonAreaKwh.toLocaleString("en-PH", {
                      maximumFractionDigits: 2,
                    })
                  : "—"}{" "}
                kWh
              </strong>
            </div>

            {hasExcessRoomConsumption && (
              <div className="billing-warning">
                <AlertCircle size={18} />
                <div>
                  <strong>Meter readings do not match</strong>
                  <p>
                    The combined room readings exceed the
                    main-meter reading by{" "}
                    {Math.abs(commonAreaKwh).toLocaleString(
                      "en-PH",
                      { maximumFractionDigits: 2 }
                    )}{" "}
                    kWh. Check the readings before saving.
                  </p>
                </div>
              </div>
            )}
          </div>

          {hasExistingBill && (
            <p className="billing-existing-note">
              A saved building bill or room allocation already
              exists for this month. Saving will update the
              building bill and its room allocations.
            </p>
          )}

          {message && (
            <div
              className={`billing-message ${
                messageType === "error"
                  ? "billing-message-error"
                  : "billing-message-success"
              }`}
              role="status"
            >
              {messageType === "error" ? (
                <AlertCircle size={17} />
              ) : (
                <CheckCircle2 size={17} />
              )}

              {message}
            </div>
          )}

          <div className="billing-form-actions">
            <button
              className="primary-button"
              type="submit"
              disabled={saving || !availableRooms.length}
            >
              {saving ? (
                <>
                  <RefreshCw
                    size={17}
                    className="billing-spin"
                  />
                  Saving...
                </>
              ) : (
                <>
                  <Save size={17} />
                  {hasExistingBill
                    ? "Update building bill"
                    : "Save building bill"}
                </>
              )}
            </button>
          </div>
        </form>
      </section>

      <section className="dashboard-panel">
        <div className="panel-heading">
          <div>
            <span className="panel-eyebrow">
              BUILDING BREAKDOWN
            </span>
            <h3>How the building bill is divided</h3>
            <p>
              {formatMonth(selectedMonth)} · Based on the main
              meter and room submeters
            </p>
          </div>

          <div className="panel-heading-icon">
            <Building2 size={20} />
          </div>
        </div>

        {canCalculate ? (
          <>
            <div className="billing-breakdown-grid">
              <div className="billing-breakdown-item">
                <span>Actual building bill</span>
                <strong>
                  {formatMoney(buildingTotalNumber)}
                </strong>
              </div>

              <div className="billing-breakdown-item">
                <span>Variable electricity charges</span>
                <strong>
                  {formatMoney(
                    buildingTotalNumber - buildingFixedNumber
                  )}
                </strong>
              </div>

              <div className="billing-breakdown-item">
                <span>Provider fixed charges</span>
                <strong>
                  {formatMoney(buildingFixedNumber)}
                </strong>
              </div>

              <div className="billing-breakdown-item">
                <span>Common-area/unaccounted cost</span>
                <strong>
                  {formatMoney(
                    roomAllocations.commonAreaAmount
                  )}
                </strong>
              </div>
            </div>

            <div className="table-scroll">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Room</th>
                    <th>Room consumption</th>
                    <th>Room usage cost</th>
                  </tr>
                </thead>

                <tbody>
                  {allocations.map((room) => (
                    <tr key={room.key}>
                      <td>
                        <span className="table-primary">
                          {room.dormitory
                            ? `${room.dormitory} - `
                            : ""}
                          Room {room.room}
                        </span>
                      </td>

                      <td>
                        {room.kwh.toLocaleString("en-PH", {
                          maximumFractionDigits: 2,
                        })}{" "}
                        kWh
                      </td>

                      <td>
                        <strong>
                          {formatMoney(room.usageAmount)}
                        </strong>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <p className="panel-footnote">
              Room usage cost is based on each room's submeter
              consumption. It does not include the common-area
              share or provider fixed-charge share assigned
              separately to each tenant.
            </p>
          </>
        ) : (
          <div className="table-empty">
            Enter the actual bill, fixed charges, main-meter
            reading, and all room readings to preview the
            building allocation.
          </div>
        )}
      </section>

      <section className="dashboard-panel">
        <div className="panel-heading">
          <div>
            <span className="panel-eyebrow">
              TENANT ALLOCATION
            </span>
            <h3>Estimated tenant contributions</h3>
            <p>
              Room usage is divided by daily attendance.
              Common-area and fixed charges are shared equally
              by all registered tenants.
            </p>
          </div>

          <div className="panel-heading-icon">
            <Users size={20} />
          </div>
        </div>

        {canCalculate ? (
          <>
            <div className="billing-breakdown-grid">
              <div className="billing-breakdown-item">
                <span>Registered tenants</span>
                <strong>{totalTenantCount}</strong>
              </div>

              <div className="billing-breakdown-item">
                <span>Common-area share per tenant</span>
                <strong>
                  {formatMoney(
                    roomAllocations.commonAreaSharePerTenant
                  )}
                </strong>
              </div>

              <div className="billing-breakdown-item">
                <span>Fixed-charge share per tenant</span>
                <strong>
                  {formatMoney(
                    roomAllocations.fixedChargeSharePerTenant
                  )}
                </strong>
              </div>

              <div className="billing-breakdown-item">
                <span>Tenants with calculated shares</span>
                <strong>{tenantCountWithShares}</strong>
              </div>
            </div>

            {allocations.map((room) => (
              <div
                className="billing-room-tenant-section"
                key={room.key}
              >
                <div className="billing-room-tenant-heading">
                  <strong>
                    {room.dormitory
                      ? `${room.dormitory} - `
                      : ""}
                    Room {room.room}
                  </strong>

                  <span>
                    Room usage cost:{" "}
                    {formatMoney(room.usageAmount)}
                  </span>
                </div>

                {room.tenantPreview?.tenantShares?.length ? (
                  <div className="table-scroll">
                    <table className="data-table">
                      <thead>
                        <tr>
                          <th>Tenant</th>
                          <th>Present days</th>
                          <th>Room usage share</th>
                          <th>Common-area share</th>
                          <th>Fixed-charge share</th>
                          <th>Total contribution</th>
                        </tr>
                      </thead>

                      <tbody>
                        {room.tenantPreview.tenantShares.map(
                          (tenant) => (
                            <tr key={tenant.userId}>
                              <td>
                                <span className="table-primary">
                                  {tenant.tenantName}
                                </span>
                              </td>

                              <td>
                                {tenant.presentDays} days
                              </td>

                              <td>
                                {formatMoney(
                                  tenant.usageBasedShare
                                )}
                              </td>

                              <td>
                                {formatMoney(
                                  tenant.commonAreaShare
                                )}
                              </td>

                              <td>
                                {formatMoney(
                                  tenant.fixedChargeShare
                                )}
                              </td>

                              <td>
                                <strong>
                                  {formatMoney(
                                    tenant.totalShare
                                  )}
                                </strong>
                              </td>
                            </tr>
                          )
                        )}
                      </tbody>
                    </table>
                  </div>
                ) : (
                  <div className="table-empty">
                    No tenant usage shares could be calculated
                    for this room. Check its attendance records.
                  </div>
                )}

                {room.tenantPreview?.unallocatedUsageAmount > 0 && (
                  <div className="billing-warning">
                    <AlertCircle size={18} />

                    <div>
                      <strong>Unallocated room usage cost</strong>
                      <p>
                        {formatMoney(
                          room.tenantPreview.unallocatedUsageAmount
                        )}{" "}
                        could not be assigned because no tenant
                        was recorded as present on some billing
                        dates.
                      </p>
                    </div>
                  </div>
                )}
              </div>
            ))}

            {(roomAllocations.unallocatedCommonAreaAmount > 0 ||
              roomAllocations.unallocatedFixedAmount > 0) && (
              <div className="billing-warning">
                <AlertCircle size={18} />

                <div>
                  <strong>Unallocated centavos</strong>
                  <p>
                    Common-area amount not assigned:{" "}
                    {formatMoney(
                      roomAllocations.unallocatedCommonAreaAmount
                    )}
                    . Fixed charges not assigned:{" "}
                    {formatMoney(
                      roomAllocations.unallocatedFixedAmount
                    )}
                    . These are rounding remainders from equal
                    tenant allocation.
                  </p>
                </div>
              </div>
            )}

            <div className="billing-breakdown-grid">
              <div className="billing-breakdown-item">
                <span>Total estimated tenant contributions</span>
                <strong>
                  {formatMoney(totalTenantEstimatedShares)}
                </strong>
              </div>

              <div className="billing-breakdown-item">
                <span>Building bill</span>
                <strong>
                  {formatMoney(buildingTotalNumber)}
                </strong>
              </div>
            </div>
          </>
        ) : (
          <div className="table-empty">
            Enter valid building billing information and
            submeter readings to preview tenant contributions.
          </div>
        )}

        <p className="panel-footnote">
          These are estimated contributions, not direct
          measurements of each tenant's personal electricity
          use. Room usage is divided using attendance records.
          Common-area/unaccounted consumption and provider
          fixed charges are divided equally among all
          registered tenants.
        </p>
      </section>
    </div>
  );
}
