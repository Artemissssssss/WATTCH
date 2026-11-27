
import { useMemo, useState } from "react";
import { DataTable } from "../../components/common/DataTable";

export function MembersPage({
  summary,
  admin,
  openEditMember,
  onToggleMemberStatus,
}) {
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("all");

  const memberAccounts = useMemo(() => {
    return (summary.members || []).filter(
      (member) => member.role === "member"
    );
  }, [summary.members]);

  const rows = useMemo(() => {
    const searchTerm = search.trim().toLowerCase();

    return [...memberAccounts]
      .filter((member) => {
        const matchesSearch =
          !searchTerm ||
          [
            member.fullName,
            member.email,
            member.dormitory,
            member.room,
          ].some((value) =>
            String(value || "").toLowerCase().includes(searchTerm)
          );

        const isActive = member.active !== false;

        const matchesStatus =
          statusFilter === "all" ||
          (statusFilter === "active" && isActive) ||
          (statusFilter === "deactivated" && !isActive);

        return matchesSearch && matchesStatus;
      })
      .sort((a, b) =>
        (a.fullName || "").localeCompare(b.fullName || "")
      );
  }, [memberAccounts, search, statusFilter]);

  const clearFilters = () => {
    setSearch("");
    setStatusFilter("all");
  };

  const hasFilters = search !== "" || statusFilter !== "all";

  return (
    <section className="dashboard-panel">
      <div className="panel-heading">
        <div>
          <span className="panel-eyebrow">HOUSEHOLD DIRECTORY</span>
          <h3>Members</h3>
          <p>All members assigned to {admin.householdId}</p>
        </div>
      </div>

      {/* SEARCH AND FILTERS */}
      <div
        style={{
          display: "flex",
          gap: "12px",
          flexWrap: "wrap",
          alignItems: "center",
          marginBottom: "20px",
        }}
      >
        <input
          type="text"
          placeholder="Search name, email, dormitory, or room..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          style={{
            flex: "1 1 240px",
            minWidth: "200px",
            padding: "11px 14px",
            border: "1px solid var(--border-color, #ddd)",
            borderRadius: "8px",
            fontSize: "14px",
            background: "var(--surface, white)",
            color: "inherit",
          }}
        />

        <select
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
          style={{
            padding: "11px 14px",
            border: "1px solid var(--border-color, #ddd)",
            borderRadius: "8px",
            fontSize: "14px",
            background: "var(--surface, white)",
            color: "inherit",
          }}
        >
          <option value="all">All Statuses</option>
          <option value="active">Active</option>
          <option value="deactivated">Deactivated</option>
        </select>

        {hasFilters && (
          <button
            type="button"
            onClick={clearFilters}
            className="member-edit-btn"
          >
            Clear Filters
          </button>
        )}
      </div>

      {/* RESULTS COUNT */}
      <p
        style={{
          fontSize: "13px",
          color: "var(--muted, #777)",
          marginBottom: "12px",
        }}
      >
        Showing {rows.length} of {memberAccounts.length} members
      </p>

      {/* MEMBERS TABLE */}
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
          {
            label: "Email",
            key: "email",
          },
          {
            label: "Dormitory",
            key: "dormitory",
          },
          {
            label: "Room",
            key: "room",
          },
          {
            label: "Status",
            render: (row) => {
              const isActive = row.active !== false;

              return (
                <span
                  className="role-pill"
                  style={{
                    color: isActive ? "#15803d" : "#dc2626",
                  }}
                >
                  {isActive ? "Active" : "Deactivated"}
                </span>
              );
            },
          },
          {
            label: "Action",
            render: (row) => {
              if (!row.uid) {
                return <span>—</span>;
              }

              const isActive = row.active !== false;

              return (
                <div
                  style={{
                    display: "flex",
                    gap: "8px",
                    alignItems: "center",
                    flexWrap: "wrap",
                  }}
                >
                  <button
                    type="button"
                    className="member-edit-btn"
                    onClick={() => openEditMember(row)}
                  >
                    Edit
                  </button>

                  <button
                    type="button"
                    className="member-edit-btn"
                    style={{
                      color: isActive ? "#dc2626" : "#15803d",
                      borderColor: isActive ? "#dc2626" : "#15803d",
                    }}
                    onClick={() => {
                      const action = isActive
                        ? "deactivate"
                        : "reactivate";

                      const confirmed = window.confirm(
                        `Are you sure you want to ${action} ${
                          row.fullName || "this member"
                        }?`
                      );

                      if (confirmed && onToggleMemberStatus) {
                        onToggleMemberStatus(row);
                      }
                    }}
                  >
                    {isActive ? "Deactivate" : "Reactivate"}
                  </button>
                </div>
              );
            },
          },
        ]}
        rows={rows}
        emptyMessage={
          hasFilters
            ? "No members match your search or filters."
            : "No members found in this household."
        }
      />
    </section>
  );
}
