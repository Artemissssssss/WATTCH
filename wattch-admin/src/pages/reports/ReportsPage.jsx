import { useMemo, useState } from "react";
import {
  CalendarDays,
  ChartNoAxesCombined,
  Receipt,
  Users,
  Wallet,
  ClipboardCheck,
} from "lucide-react";

import { formatMoney } from "../../utils/currencyUtils";
import { calculateRoomBillShares } from "../../utils/roomBillingUtils";

function getManilaMonth() {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Manila",
    year: "numeric",
    month: "2-digit",
  }).formatToParts(new Date());

  const year = parts.find((part) => part.type === "year")?.value;
  const month = parts.find((part) => part.type === "month")?.value;

  return `${year}-${month}`;
}

function getMonthLabel(month) {
  if (!month || !/^\d{4}-\d{2}$/.test(month)) return month || "—";

  return new Intl.DateTimeFormat("en-PH", {
    month: "long",
    year: "numeric",
    timeZone: "Asia/Manila",
  }).format(new Date(`${month}-01T00:00:00+08:00`));
}

function getTimestampMonth(timestamp) {
  const value = Number(timestamp);

  if (!Number.isFinite(value)) return null;

  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Manila",
    year: "numeric",
    month: "2-digit",
  }).formatToParts(new Date(value));

  const year = parts.find((part) => part.type === "year")?.value;
  const month = parts.find((part) => part.type === "month")?.value;

  return year && month ? `${year}-${month}` : null;
}

function getTenantName(member, fallback = "Tenant") {
  return (
    member?.fullName ||
    member?.tenantName ||
    member?.name ||
    fallback
  );
}

function StatCard({ icon: Icon, label, value, detail }) {
  return (
    <article className="stat-card">
      <div className="stat-card-top">
        <span>{label}</span>
        <span className="stat-icon">
          <Icon size={19} />
        </span>
      </div>
      <strong className="stat-value">{value}</strong>
      {detail ? <p className="stat-detail">{detail}</p> : null}
    </article>
  );
}

export function ReportsPage({ summary, rooms = [] }) {
  const [selectedMonth, setSelectedMonth] = useState(getManilaMonth());

  const reportData = useMemo(() => {
    const roomReports = rooms.map((room) => {
      const roomBill = (room.roomBills || []).find(
        (bill) => bill.month === selectedMonth
      );

      let calculation = {
        tenantShares: [],
        unallocatedUsageAmount: 0,
        unallocatedFixedAmount: 0,
        unallocatedAmount: 0,
      };

      if (roomBill) {
        try {
          calculation = calculateRoomBillShares({
            bill: roomBill,
            members: room.members || [],
            attendance: room.attendance || [],
          });
        } catch {
          // Keep the report usable if one saved record has invalid data.
        }
      }

      return {
        key: room.key,
        dormitory: room.dormitory || "Unassigned",
        room: room.room || "Unassigned",
        bill: roomBill || null,
        members: room.members || [],
        calculation,
      };
    });

    const roomsWithBills = roomReports.filter((room) => room.bill);

    const totalActualBillAmount = roomsWithBills.reduce(
      (total, room) => total + (Number(room.bill.totalAmount) || 0),
      0
    );

    const totalUnallocatedAmount = roomsWithBills.reduce(
      (total, room) =>
        total + (Number(room.calculation.unallocatedAmount) || 0),
      0
    );

    const tenantShares = roomsWithBills.flatMap((room) =>
      room.calculation.tenantShares.map((share) => ({
        ...share,
        dormitory: room.dormitory,
        room: room.room,
      }))
    );

    const attendanceEntries = rooms.flatMap((room) =>
      (room.attendance || []).filter(
        (entry) =>
          getTimestampMonth(entry.checkInMillis) === selectedMonth
      )
    );

    const presentTenantIds = new Set(
      attendanceEntries.map((entry) => entry.uid).filter(Boolean)
    );

    const members = summary?.members || [];
    const memberNames = new Map(
      members.map((member) => [
        member.uid,
        getTenantName(member),
      ])
    );

    const personalBills = (summary?.bills || []).filter(
      (bill) => bill.month === selectedMonth
    );

    const paidPersonalBills = personalBills.filter(
      (bill) => Boolean(bill.paidDate)
    );

    const unpaidPersonalBills = personalBills.filter(
      (bill) => !bill.paidDate
    );

    const personalBillAmount = (bill) => {
      const items = Array.isArray(bill.items) ? bill.items : [];
      const otherCharges = Array.isArray(bill.otherCharges)
        ? bill.otherCharges
        : [];

      const energyCost = items.length
        ? items.reduce(
            (total, item) => total + (Number(item.cost) || 0),
            0
          )
        : (Number(bill.kwh) || 0) *
          (Number(bill.ratePerKwh) || 0);

      const additionalCost = otherCharges.reduce(
        (total, charge) => total + (Number(charge.amount) || 0),
        0
      );

      return energyCost + additionalCost;
    };

    const personalPaymentRows = personalBills.map((bill) => ({
      id: bill.id || `${bill.ownerUid}-${bill.month}`,
      tenantName:
        bill.tenantName ||
        memberNames.get(bill.ownerUid) ||
        "Tenant",
      room: bill.room || "—",
      amount: personalBillAmount(bill),
      paid: Boolean(bill.paidDate),
      paidDate: bill.paidDate || null,
    }));

    return {
      roomReports,
      roomsWithBills,
      totalActualBillAmount,
      totalUnallocatedAmount,
      tenantShares,
      attendanceEntries,
      presentTenantCount: presentTenantIds.size,
      personalBills,
      paidPersonalBills,
      unpaidPersonalBills,
      personalPaymentRows,
      memberCount: members.filter(
        (member) => member.role === "member"
      ).length,
    };
  }, [rooms, summary, selectedMonth]);

  return (
    <div className="reports-page">
      <section className="dashboard-section-heading reports-heading">
        <div>
          <h2>Reports &amp; History</h2>
          <p>
            Review monthly electricity expenses, room billing allocations,
            attendance, and personal bill payment records.
          </p>
        </div>

        <div className="reports-month-picker">
          <CalendarDays size={17} />
          <input
            aria-label="Select report month"
            type="month"
            value={selectedMonth}
            onChange={(event) => setSelectedMonth(event.target.value)}
          />
        </div>
      </section>

      <div className="reports-selected-month">
        Showing records for <strong>{getMonthLabel(selectedMonth)}</strong>
      </div>

      <section className="stats-grid">
        <StatCard
          icon={Wallet}
          label="Actual Room Electricity Bills"
          value={formatMoney(reportData.totalActualBillAmount)}
          detail={`${reportData.roomsWithBills.length} room bill(s) recorded`}
        />
        <StatCard
          icon={Receipt}
          label="Rooms with Saved Bills"
          value={reportData.roomsWithBills.length}
          detail={`${reportData.roomReports.length} room(s) in the household`}
        />
        <StatCard
          icon={Users}
          label="Registered Tenants"
          value={reportData.memberCount}
          detail="Member accounts in the household"
        />
        <StatCard
          icon={ClipboardCheck}
          label="Tenants Present"
          value={reportData.presentTenantCount}
          detail={`${reportData.attendanceEntries.length} attendance record(s) for this month`}
        />
      </section>

      <section className="dashboard-panel">
        <div className="panel-heading">
          <div>
            <span className="panel-eyebrow">MONTHLY EXPENSES</span>
            <h3>Room-by-Room Electricity Bills</h3>
            <p>
              Actual bill amounts entered by the admin for the selected month.
            </p>
          </div>
        </div>

        <div className="table-scroll">
          <table className="data-table">
            <thead>
              <tr>
                <th>Dormitory</th>
                <th>Room</th>
                <th>Registered Tenants</th>
                <th>Actual Bill</th>
                <th>Fixed Charges</th>
                <th>Usage Charges</th>
              </tr>
            </thead>
            <tbody>
              {reportData.roomReports.length === 0 ? (
                <tr>
                  <td colSpan={6} className="table-empty">
                    No room records are available.
                  </td>
                </tr>
              ) : (
                reportData.roomReports.map((room) => {
                  const total = Number(room.bill?.totalAmount) || 0;
                  const fixed = Number(room.bill?.fixedAmount) || 0;

                  return (
                    <tr key={room.key}>
                      <td>{room.dormitory}</td>
                      <td>{room.room}</td>
                      <td>{room.members.length}</td>
                      <td className="table-primary">
                        {room.bill ? formatMoney(total) : "No bill"}
                      </td>
                      <td>
                        {room.bill ? formatMoney(fixed) : "—"}
                      </td>
                      <td>
                        {room.bill
                          ? formatMoney(Math.max(0, total - fixed))
                          : "—"}
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
            {reportData.roomsWithBills.length > 0 ? (
              <tfoot>
                <tr>
                  <th colSpan={3}>Total actual room bills</th>
                  <th>{formatMoney(reportData.totalActualBillAmount)}</th>
                  <th>
                    {formatMoney(
                      reportData.roomsWithBills.reduce(
                        (total, room) =>
                          total + (Number(room.bill.fixedAmount) || 0),
                        0
                      )
                    )}
                  </th>
                  <th>
                    {formatMoney(
                      reportData.roomsWithBills.reduce(
                        (total, room) =>
                          total +
                          Math.max(
                            0,
                            (Number(room.bill.totalAmount) || 0) -
                              (Number(room.bill.fixedAmount) || 0)
                          ),
                        0
                      )
                    )}
                  </th>
                </tr>
              </tfoot>
            ) : null}
          </table>
        </div>

        <p className="panel-footnote">
          Room bill totals are actual amounts saved in the shared room billing
          records. They are kept separate from personal appliance estimates.
        </p>
      </section>

      <section className="dashboard-panel">
        <div className="panel-heading">
          <div>
            <span className="panel-eyebrow">TENANT ALLOCATION</span>
            <h3>Calculated Tenant Billing Shares</h3>
            <p>
              Usage charges are divided by daily attendance. Fixed charges are
              shared equally among all registered tenants in the room.
            </p>
          </div>
        </div>

        <div className="table-scroll">
          <table className="data-table">
            <thead>
              <tr>
                <th>Tenant</th>
                <th>Dormitory</th>
                <th>Room</th>
                <th>Present Days</th>
                <th>Usage Share</th>
                <th>Fixed Share</th>
                <th>Total Share</th>
              </tr>
            </thead>
            <tbody>
              {reportData.tenantShares.length === 0 ? (
                <tr>
                  <td colSpan={7} className="table-empty">
                    No tenant billing shares are available for this month.
                  </td>
                </tr>
              ) : (
                reportData.tenantShares.map((share) => (
                  <tr key={`${share.userId}-${share.dormitory}-${share.room}`}>
                    <td className="table-primary">{share.tenantName}</td>
                    <td>{share.dormitory}</td>
                    <td>{share.room}</td>
                    <td>{share.presentDays}</td>
                    <td>{formatMoney(share.usageBasedShare)}</td>
                    <td>{formatMoney(share.fixedChargeShare)}</td>
                    <td className="table-primary">
                      {formatMoney(share.totalShare)}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        {reportData.totalUnallocatedAmount > 0 ? (
          <div className="reports-notice">
            <ChartNoAxesCombined size={18} />
            <p>
              <strong>{formatMoney(reportData.totalUnallocatedAmount)}</strong>{" "}
              remains unallocated because some usage charges have no recorded
              occupants for those dates, or there are no registered tenants
              available for allocation.
            </p>
          </div>
        ) : null}

        <p className="panel-footnote">
          Shares are calculated from saved room bills, registered room
          members, and attendance records. This report does not create
          individual tenant bill documents.
        </p>
      </section>

      <section className="dashboard-panel">
        <div className="panel-heading">
          <div>
            <span className="panel-eyebrow">PAYMENT HISTORY</span>
            <h3>Personal Appliance Bill Records</h3>
            <p>
              Payment status for personal monthly appliance estimates only.
            </p>
          </div>
        </div>

        <div className="reports-payment-summary">
          <div>
            <span>Paid personal bills</span>
            <strong>{reportData.paidPersonalBills.length}</strong>
          </div>
          <div>
            <span>Unpaid personal bills</span>
            <strong>{reportData.unpaidPersonalBills.length}</strong>
          </div>
        </div>

        <div className="table-scroll">
          <table className="data-table">
            <thead>
              <tr>
                <th>Tenant</th>
                <th>Room</th>
                <th>Bill Amount</th>
                <th>Payment Status</th>
                <th>Paid Date</th>
              </tr>
            </thead>
            <tbody>
              {reportData.personalPaymentRows.length === 0 ? (
                <tr>
                  <td colSpan={5} className="table-empty">
                    No personal bill records for this month.
                  </td>
                </tr>
              ) : (
                reportData.personalPaymentRows.map((bill) => (
                  <tr key={bill.id}>
                    <td className="table-primary">{bill.tenantName}</td>
                    <td>{bill.room}</td>
                    <td>{formatMoney(bill.amount)}</td>
                    <td>
                      <span
                        className={`status-pill ${
                          bill.paid ? "status-paid" : "status-unpaid"
                        }`}
                      >
                        {bill.paid ? "Paid" : "Unpaid"}
                      </span>
                    </td>
                    <td>{bill.paidDate || "—"}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        <p className="panel-footnote">
          Shared room bills do not currently store tenant payment statuses, so
          they are not marked as paid or unpaid in this table.
        </p>
      </section>
    </div>
  );
}
