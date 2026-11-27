
import {
  Activity,
  ArrowRight,
  Building2,
  CalendarCheck,
  Receipt,
  Users,
  Zap,
} from "lucide-react";

import { DataTable } from "../../components/common/DataTable";
import { StatCard } from "../../components/common/StatCard";

import {
  formatMoney,
  formatNumber,
} from "../../utils/currencyUtils";

import { formatMonth } from "../../utils/dateUtils";

export function OverviewPage({
  summary,
  rooms,
  setActivePage,
  setSelectedRoomKey,
}) {
  const maxUsage = Math.max(
    ...summary.monthlyTrend.map((item) => item.kwh),
    1
  );

  const recentMembers = [...summary.members]
    .sort((a, b) =>
      (a.fullName || "").localeCompare(b.fullName || "")
    )
    .slice(0, 5);

  return (
    <>
      <div className="stats-grid">
        <StatCard
          label="Monthly consumption"
          value={`${formatNumber(summary.currentMonthUsage)} kWh`}
          detail="Estimated usage this month"
          icon={Zap}
        />

        <StatCard
          label="Total rooms"
          value={rooms.length}
          detail="Registered household rooms"
          icon={Building2}
        />

        <StatCard
          label="Household accounts"
          value={summary.members.length}
          detail="Including the administrator"
          icon={Users}
        />

        <StatCard
          label="Checked in today"
          value={summary.todayAttendance.length}
          detail="Accounts with today's check-in"
          icon={CalendarCheck}
        />
      </div>

      <div className="dashboard-content-grid">
        <section className="dashboard-panel">
          <div className="panel-heading">
            <div>
              <span className="panel-eyebrow">
                ENERGY OVERVIEW
              </span>

              <h3>Monthly consumption</h3>

              <p>
                Estimated electricity usage across the household
              </p>
            </div>

            <div className="panel-heading-icon">
              <Activity size={20} />
            </div>
          </div>

          {summary.monthlyTrend.length ? (
            <div className="usage-chart">
              {summary.monthlyTrend.map((item) => (
                <div
                  className="usage-chart-column"
                  key={item.month}
                >
                  <span className="usage-chart-value">
                    {formatNumber(item.kwh)}
                  </span>

                  <div className="usage-chart-track">
                    <div
                      className="usage-chart-bar"
                      style={{
                        height: `${Math.max(
                          (item.kwh / maxUsage) * 100,
                          3
                        )}%`,
                      }}
                    />
                  </div>

                  <span className="usage-chart-label">
                    {formatMonth(item.month)}
                  </span>
                </div>
              ))}
            </div>
          ) : (
            <div className="table-empty">
              No monthly consumption records found yet.
            </div>
          )}

          <p className="panel-footnote">
            Values are estimates calculated from registered
            appliances, not electricity-meter readings.
          </p>
        </section>

        <section className="dashboard-panel attention-panel">
          <div className="panel-heading">
            <div>
              <span className="panel-eyebrow">
                BILLING SUMMARY
              </span>

              <h3>Unpaid bill records</h3>

              <p>
                Saved bills currently marked as unpaid
              </p>
            </div>

            <div className="panel-heading-icon">
              <Receipt size={20} />
            </div>
          </div>

          <strong className="attention-amount">
            {formatMoney(summary.outstandingAmount)}
          </strong>

          <div className="attention-count">
            <span>{summary.unpaidBills.length}</span>
            unpaid bill record(s)
          </div>

          <button
            className="text-action"
            onClick={() => setActivePage("billing")}
            type="button"
          >
            View billing <ArrowRight size={16} />
          </button>

          <p className="panel-footnote">
            This total includes every saved unpaid personal bill
            record, including prototype sample bills stored in
            Firestore.
          </p>
        </section>
      </div>

      <section className="dashboard-panel">
        <div className="panel-heading">
          <div>
            <span className="panel-eyebrow">
              HOUSEHOLD DIRECTORY
            </span>

            <h3>Household accounts</h3>

            <p>
              Accounts assigned to this household
            </p>
          </div>

          <button
            className="text-action"
            onClick={() => setActivePage("members")}
            type="button"
          >
            View all <ArrowRight size={16} />
          </button>
        </div>

        <DataTable
          columns={[
            {
              label: "Name",
              render: (row) => (
                <span className="table-primary">
                  {row.fullName || "Unknown"}
                </span>
              ),
            },
            {
              label: "Email",
              key: "email",
            },
            {
              label: "Room",
              key: "room",
            },
            {
              label: "Role",
              render: (row) => (
                <span className="role-pill">
                  {row.role || "member"}
                </span>
              ),
            },
          ]}
          rows={recentMembers}
          emptyMessage="No household accounts found."
        />
      </section>
    </>
  );
}
