import { useState } from "react";
import {
  Activity,
  ArrowLeft,
  ArrowRight,
  Building2,
  PlugZap,
  Receipt,
  Search,
  Users,
  Zap,
} from "lucide-react";
import { DataTable } from "../../components/common/DataTable";
import { StatCard } from "../../components/common/StatCard";
import { PaymentStatusBadge } from "../../components/common/StatusBadge";
import {
  formatDate,
  formatMonth,
} from "../../utils/dateUtils";
import {
  formatMoney,
  formatNumber,
} from "../../utils/currencyUtils";
import { getBillTotal } from "../../utils/billingUtils";

export function RoomManagementPage({
  rooms,
  selectedRoomKey,
  setSelectedRoomKey,
}) {
  const [activeRoomTab, setActiveRoomTab] = useState("members");
  const [roomSearch, setRoomSearch] = useState("");

  const selectedRoom = rooms.find(
    (room) => room.key === selectedRoomKey
  );

  const filteredRooms = rooms.filter((room) => {
    const search = roomSearch.trim().toLowerCase();

    if (!search) return true;

    const matchesDormitory = String(room.dormitory || "")
      .toLowerCase()
      .includes(search);

    const matchesRoom = String(room.room || "")
      .toLowerCase()
      .includes(search);

    const matchesMember = room.members.some((member) =>
      String(member.fullName || "")
        .toLowerCase()
        .includes(search)
    );

    return matchesDormitory || matchesRoom || matchesMember;
  });

  const roomTabs = [
    { id: "members", label: "Members", icon: Users },
    { id: "appliances", label: "Appliances", icon: PlugZap },
    { id: "consumption", label: "Consumption", icon: Activity },
    { id: "billing", label: "Billing", icon: Receipt },
  ];

  const openRoom = (room) => {
    setSelectedRoomKey(room.key);
    setActiveRoomTab("members");
  };

  if (!selectedRoom) {
    return (
      <div className="page-content">
        <div className="page-heading">
          <div>
            <h1>Room Management</h1>
            <p>
              Monitor room occupancy, appliances, energy usage, and bills.
            </p>
          </div>
        </div>

        <div className="stats-grid">
          <StatCard
            label="Total rooms"
            value={rooms.length}
            detail="Rooms with registered members"
            icon={Building2}
          />

          <StatCard
            label="Total residents"
            value={rooms.reduce(
              (total, room) => total + room.members.length,
              0
            )}
            detail="Residents assigned to rooms"
            icon={Users}
          />

          <StatCard
            label="Monthly consumption"
            value={`${formatNumber(
              rooms.reduce(
                (total, room) => total + room.currentMonthUsage,
                0
              )
            )} kWh`}
            detail="Combined room usage this month"
            icon={Zap}
          />

          <StatCard
            label="Outstanding bills"
            value={formatMoney(
              rooms.reduce(
                (total, room) => total + room.outstandingAmount,
                0
              )
            )}
            detail="Combined unpaid room bills"
            icon={Receipt}
          />
        </div>

        <section className="dashboard-panel">
          <div className="panel-heading">
            <div>
              <span className="panel-eyebrow">ROOM DIRECTORY</span>
              <h3>All rooms</h3>
              <p>Select a room to view its members and records.</p>
            </div>

            <div className="panel-heading-icon">
              <Building2 size={20} />
            </div>
          </div>

          {rooms.length > 0 && (
            <div className="room-search-wrapper">
              <Search size={16} className="room-search-icon" />
              <input
                type="text"
                className="room-search-input"
                placeholder="Search dormitory, room, or resident..."
                value={roomSearch}
                onChange={(event) => setRoomSearch(event.target.value)}
                aria-label="Search rooms"
              />
            </div>
          )}

          {rooms.length === 0 ? (
            <div className="table-empty">
              No rooms with registered members were found.
            </div>
          ) : filteredRooms.length === 0 ? (
            <div className="table-empty">
              No rooms found matching "{roomSearch}".
            </div>
          ) : (
            <>
              <p className="room-result-count">
                Showing {filteredRooms.length} of {rooms.length} room(s).
              </p>

              <div className="room-grid">
                {filteredRooms.map((room) => (
                  <button
                    type="button"
                    key={room.key}
                    onClick={() => openRoom(room)}
                    className="room-card"
                  >
                    <div className="room-card-top">
                      <h3>Room {room.room}</h3>
                      <span className="room-count">
                        {room.members.length} resident(s)
                      </span>
                    </div>

                    <span className="room-dormitory">{room.dormitory}</span>

                    <div className="room-card-metrics">
                      <div>
                        <span>Monthly usage</span>
                        <strong>
                          {formatNumber(room.currentMonthUsage)} kWh
                        </strong>
                      </div>

                      <div>
                        <span>Unpaid bills</span>
                        <strong>{formatMoney(room.outstandingAmount)}</strong>
                      </div>
                    </div>

                    <div className="room-card-footer">
                      View details <ArrowRight size={15} />
                    </div>
                  </button>
                ))}
              </div>
            </>
          )}
        </section>
      </div>
    );
  }

  return (
    <div className="page-content">
      <button
        type="button"
        onClick={() => setSelectedRoomKey(null)}
        className="room-back-button"
      >
        <ArrowLeft size={16} /> Back to all rooms
      </button>

      <div className="page-heading">
        <div>
          <span className="panel-eyebrow">{selectedRoom.dormitory}</span>
          <h1>Room {selectedRoom.room}</h1>
          <p>
            Room information, resident accounts, energy usage, and billing.
          </p>
        </div>
      </div>

      <div className="stats-grid">
        <StatCard
          label="Occupancy"
          value={selectedRoom.members.length}
          detail="Registered residents"
          icon={Users}
        />

        <StatCard
          label="Appliances"
          value={selectedRoom.appliances.length}
          detail="Registered room appliances"
          icon={PlugZap}
        />

        <StatCard
          label="Monthly consumption"
          value={`${formatNumber(selectedRoom.currentMonthUsage)} kWh`}
          detail="Combined usage this month"
          icon={Zap}
        />

        <StatCard
          label="Outstanding bills"
          value={formatMoney(selectedRoom.outstandingAmount)}
          detail={`${selectedRoom.unpaidBills.length} unpaid bill record(s)`}
          icon={Receipt}
        />
      </div>

      <section className="dashboard-panel">
        <div className="panel-heading">
          <div>
            <span className="panel-eyebrow">ROOM INFORMATION</span>
            <h3>Room overview</h3>
            <p>Summary of registered room records.</p>
          </div>

          <div className="panel-heading-icon">
            <Building2 size={20} />
          </div>
        </div>

        <div className="overview-grid">
          <div>
            <span className="stat-detail">Dormitory</span>
            <strong>{selectedRoom.dormitory}</strong>
          </div>

          <div>
            <span className="stat-detail">Room number</span>
            <strong>{selectedRoom.room}</strong>
          </div>

          <div>
            <span className="stat-detail">Registered residents</span>
            <strong>{selectedRoom.members.length}</strong>
          </div>

          <div>
            <span className="stat-detail">Total bill records</span>
            <strong>{selectedRoom.bills.length}</strong>
          </div>
        </div>
      </section>

      <section className="dashboard-panel">
        <div className="room-tabs" role="tablist">
          {roomTabs.map((tab) => {
            const Icon = tab.icon;
            const active = activeRoomTab === tab.id;

            return (
              <button
                type="button"
                role="tab"
                aria-selected={active}
                key={tab.id}
                onClick={() => setActiveRoomTab(tab.id)}
                className={`room-tab ${active ? "active" : ""}`}
              >
                <Icon size={16} />
                {tab.label}
              </button>
            );
          })}
        </div>

        {activeRoomTab === "members" && (
          <>
            <div className="panel-heading">
              <div>
                <span className="panel-eyebrow">ROOM RESIDENTS</span>
                <h3>Members assigned to this room</h3>
                <p>Resident accounts registered under this room.</p>
              </div>
            </div>

            <DataTable
              columns={[
                {
                  label: "Full name",
                  render: (row) => (
                    <span className="table-primary">
                      {row.fullName || "Unknown"}
                    </span>
                  ),
                },
                { label: "Email", key: "email" },
                {
                  label: "Appliances",
                  render: (row) =>
                    selectedRoom.appliances.filter(
                      (item) => item.ownerUid === row.uid
                    ).length,
                },
                {
                  label: "Bills",
                  render: (row) =>
                    selectedRoom.bills.filter(
                      (bill) => bill.ownerUid === row.uid
                    ).length,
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
              rows={selectedRoom.members}
              emptyMessage="No members are assigned to this room."
            />
          </>
        )}

        {activeRoomTab === "appliances" && (
          <>
            <div className="panel-heading">
              <div>
                <span className="panel-eyebrow">ROOM INVENTORY</span>
                <h3>Room appliances</h3>
                <p>Appliances registered by residents of this room.</p>
              </div>
            </div>

            <DataTable
              columns={[
                {
                  label: "Appliance",
                  render: (row) => (
                    <span className="table-primary">
                      {row.name || "Unnamed"}
                    </span>
                  ),
                },
                { label: "Category", key: "category" },
                {
                  label: "Wattage",
                  render: (row) => `${formatNumber(row.wattage)} W`,
                },
                { label: "Quantity", key: "quantity" },
                {
                  label: "Hours/day",
                  render: (row) => formatNumber(row.hoursPerDay),
                },
                { label: "Owner", key: "ownerName" },
              ]}
              rows={selectedRoom.appliances}
              emptyMessage="No appliances registered in this room."
            />
          </>
        )}

        {activeRoomTab === "consumption" && (
          <>
            <div className="panel-heading">
              <div>
                <span className="panel-eyebrow">ROOM ENERGY RECORDS</span>
                <h3>Consumption history</h3>
                <p>
                  Consumption records from residents assigned to this room.
                </p>
              </div>
            </div>

            <DataTable
              columns={[
                {
                  label: "Period",
                  render: (row) =>
                    row.date
                      ? formatDate(row.date)
                      : formatMonth(row.month),
                },
                {
                  label: "Type",
                  render: (row) => (
                    <span className="role-pill">
                      {row.recordType || "—"}
                    </span>
                  ),
                },
                {
                  label: "Consumption",
                  render: (row) => `${formatNumber(row.kwh)} kWh`,
                },
                {
                  label: "Rate",
                  render: (row) =>
                    `${formatMoney(row.ratePerKwh)}/kWh`,
                },
                { label: "Account", key: "ownerName" },
              ]}
              rows={selectedRoom.consumption}
              emptyMessage="No consumption records found for this room."
            />

            <p className="panel-footnote">
              Current-month total includes monthly records for the current
              Philippine calendar month.
            </p>
          </>
        )}

        {activeRoomTab === "billing" && (
          <>
            <div className="panel-heading">
              <div>
                <span className="panel-eyebrow">ROOM FINANCES</span>
                <h3>Room billing records</h3>
                <p>
                  Bills and payment status for every resident in this room.
                </p>
              </div>
            </div>

            <DataTable
              columns={[
                {
                  label: "Billing month",
                  render: (row) => formatMonth(row.month),
                },
                { label: "Account", key: "ownerName" },
                {
                  label: "Consumption",
                  render: (row) => `${formatNumber(row.kwh)} kWh`,
                },
                {
                  label: "Amount",
                  render: (row) => (
                    <span className="table-primary">
                      {formatMoney(getBillTotal(row))}
                    </span>
                  ),
                },
                {
                  label: "Payment status",
                  render: (row) => (
                    <PaymentStatusBadge paid={Boolean(row.paidDate)} />
                  ),
                },
                {
                  label: "Paid date",
                  render: (row) =>
                    row.paidDate ? formatDate(row.paidDate) : "—",
                },
              ]}
              rows={selectedRoom.bills}
              emptyMessage="No billing records found for this room."
            />

            <p className="panel-footnote">
              Outstanding amount:{" "}
              <strong>{formatMoney(selectedRoom.outstandingAmount)}</strong>
            </p>
          </>
        )}
      </section>
    </div>
  );
}
