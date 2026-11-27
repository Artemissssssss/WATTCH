import { Activity, CalendarCheck, ShieldCheck, Users } from "lucide-react";
import { AttendanceStatusBadge } from "../../components/common/StatusBadge";
import { DataTable } from "../../components/common/DataTable";
import { StatCard } from "../../components/common/StatCard";
import {
  formatDate,
  formatTime,
} from "../../utils/dateUtils";
import { getRoomKey } from "../../utils/roomUtils";
import { hasValidTimestamp } from "../../utils/validationUtils";

export function AttendancePage({ summary, rooms, attendanceRoomFilter, setAttendanceRoomFilter, attendanceDateFilter, setAttendanceDateFilter }) {
    const filteredAttendance = summary.attendance
      .filter((record) => {
        const matchesRoom =
          attendanceRoomFilter === "all" ||
          getRoomKey(
            record.ownerDormitory,
            record.ownerRoom
          ) === attendanceRoomFilter;

        const matchesDate =
          !attendanceDateFilter ||
          record.id === attendanceDateFilter;

        return matchesRoom && matchesDate;
      })
      .sort((a, b) => (b.id || "").localeCompare(a.id || ""));

    const totalRecords = filteredAttendance.length;

    const checkedIn = filteredAttendance.filter((record) =>
      hasValidTimestamp(record.checkInMillis)
    ).length;

    const checkedOut = filteredAttendance.filter((record) =>
      hasValidTimestamp(record.checkOutMillis)
    ).length;

    const currentlyCheckedIn = filteredAttendance.filter(
      (record) =>
        hasValidTimestamp(record.checkInMillis) &&
        !hasValidTimestamp(record.checkOutMillis)
    ).length;

    return (
      <div className="page-content">
        <div className="stats-grid">
          <StatCard
            label="Attendance records"
            value={totalRecords}
            detail="Matching the selected filters"
            icon={CalendarCheck}
          />

          <StatCard
            label="Checked in"
            value={checkedIn}
            detail="Recorded check-ins"
            icon={Users}
          />

          <StatCard
            label="Checked out"
            value={checkedOut}
            detail="Completed attendance sessions"
            icon={ShieldCheck}
          />

          <StatCard
            label="Currently checked in"
            value={currentlyCheckedIn}
            detail="Without a recorded check-out"
            icon={Activity}
          />
        </div>

        <section className="dashboard-panel">
          <div className="panel-heading">
            <div>
              <span className="panel-eyebrow">RESIDENT ACTIVITY</span>
              <h3>Attendance records</h3>
              <p>
                Monitor check-in and check-out activity by room and date.
              </p>
            </div>

            <div className="panel-heading-icon">
              <CalendarCheck size={20} />
            </div>
          </div>

          <div className="filter-bar">
            <div className="filter-field">
              <label htmlFor="attendance-room-filter">Room</label>

              <select
                id="attendance-room-filter"
                value={attendanceRoomFilter}
                onChange={(event) =>
                  setAttendanceRoomFilter(event.target.value)
                }
              >
                <option value="all">All Rooms</option>

                {rooms.map((room) => (
                  <option key={room.key} value={room.key}>
                    {room.dormitory} - Room {room.room}
                  </option>
                ))}
              </select>
            </div>

            <div className="filter-field">
              <label htmlFor="attendance-date-filter">Date</label>

              <input
                id="attendance-date-filter"
                type="date"
                value={attendanceDateFilter}
                onChange={(event) =>
                  setAttendanceDateFilter(event.target.value)
                }
              />
            </div>

            <button
              type="button"
              className="secondary-button"
              onClick={() => {
                setAttendanceRoomFilter("all");
                setAttendanceDateFilter("");
              }}
            >
              Reset
            </button>
          </div>

          <div className="panel-heading">
            <div>
              <h3>Attendance history</h3>
              <p>
                Showing {totalRecords} matching attendance record(s).
              </p>
            </div>
          </div>

          <DataTable
            columns={[
              {
                label: "Date",
                render: (row) => formatDate(row.id),
              },
              {
                label: "Account",
                render: (row) => (
                  <span className="table-primary">
                    {row.ownerName || "Unknown"}
                  </span>
                ),
              },
              {
                label: "Dormitory",
                key: "ownerDormitory",
              },
              {
                label: "Room",
                key: "ownerRoom",
              },
              {
                label: "Check-in",
                render: (row) => formatTime(row.checkInMillis),
              },
              {
                label: "Check-out",
                render: (row) => formatTime(row.checkOutMillis),
              },
              {
                label: "Status",
                render: (row) => (
                  <AttendanceStatusBadge
                    completed={hasValidTimestamp(row.checkOutMillis)}
                  />
                ),
              },
            ]}
            rows={filteredAttendance}
            emptyMessage="No attendance records match the selected room and date."
          />

          <p className="panel-footnote">
            Room and date filters work together. All times are displayed
            in Philippine time. Room assignments use each member's current
            profile location.
          </p>
        </section>
      </div>
    );
  }
