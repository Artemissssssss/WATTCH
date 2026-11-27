
import { useMemo, useState } from "react";
import {
  Zap,
  Users,
  Home,
  Search,
  Activity,
  Plus,
  Pencil,
  Trash2,
  X,
} from "lucide-react";

import { getManilaDateKeys } from "../../utils/dateUtils";
import {
  saveAppliance,
  deleteAppliance,
} from "../../services/applianceService";

function formatNumber(value, decimals = 2) {
  return Number(value || 0).toLocaleString("en-PH", {
    minimumFractionDigits: decimals,
    maximumFractionDigits: decimals,
  });
}

function getEstimatedMonthlyKwh(appliance) {
  const wattage = Number(appliance.wattage) || 0;
  const quantity = Number(appliance.quantity) || 1;
  const hoursPerDay = Number(appliance.hoursPerDay) || 0;
  const daysPerMonth = Number(appliance.daysPerMonth) || 30;

  return (
    (wattage * quantity * hoursPerDay * daysPerMonth) / 1000
  );
}

const EMPTY_FORM = {
  name: "",
  category: "",
  wattage: "",
  quantity: "1",
  hoursPerDay: "",
  daysPerMonth: "30",
  description: "",
  ownership: "SHARED",
  roomId: "",
  tenantId: "",
};

function ApplianceModal({
  appliance,
  rooms,
  onClose,
  onSave,
  saving,
  message,
}) {
  const [form, setForm] = useState(() => ({
    ...EMPTY_FORM,
    ...(appliance || {}),
    roomId: appliance?.roomId || "",
    wattage: appliance?.wattage ?? "",
    quantity: appliance?.quantity ?? "1",
    hoursPerDay: appliance?.hoursPerDay ?? "",
    daysPerMonth: appliance?.daysPerMonth ?? "30",
  }));

  function updateField(field, value) {
    setForm((current) => ({
      ...current,
      [field]: value,
    }));
  }

  function handleSubmit(event) {
    event.preventDefault();
    onSave(form);
  }

  return (
    <div
      className="appliance-modal-backdrop"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget && !saving) {
          onClose();
        }
      }}
    >
      <section
        className="appliance-modal"
        role="dialog"
        aria-modal="true"
        aria-labelledby="appliance-modal-title"
      >
        <div className="appliance-modal-header">
          <div>
            <span className="panel-eyebrow">
              SHARED APPLIANCE
            </span>

            <h2 id="appliance-modal-title">
              {appliance ? "Edit Appliance" : "Add Appliance"}
            </h2>

            <p>
              Register an appliance for a household room.
            </p>
          </div>

          <button
            type="button"
            className="appliance-close-button"
            onClick={onClose}
            disabled={saving}
            aria-label="Close form"
          >
            <X size={20} />
          </button>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="appliance-form-grid">
            <label className="appliance-form-field">
              <span>Appliance Name *</span>
              <input
                value={form.name}
                onChange={(event) =>
                  updateField("name", event.target.value)
                }
                placeholder="e.g. Electric Fan"
                required
                maxLength={80}
              />
            </label>

            <label className="appliance-form-field">
              <span>Category *</span>
              <select
                value={form.category}
                onChange={(event) =>
                  updateField("category", event.target.value)
                }
                required
              >
                <option value="">Select category</option>
                <option value="Cooling">Cooling</option>
                <option value="Lighting">Lighting</option>
                <option value="Kitchen">Kitchen</option>
                <option value="Entertainment">Entertainment</option>
                <option value="Laundry">Laundry</option>
                <option value="Other">Other</option>
              </select>
            </label>

            <label className="appliance-form-field">
              <span>Assigned Room *</span>
              <select
                value={form.roomId}
                onChange={(event) =>
                  updateField("roomId", event.target.value)
                }
                required
              >
                <option value="">Select room</option>

                {rooms.map((room) => (
                  <option key={room.id} value={room.id}>
                    {room.label}
                  </option>
                ))}
              </select>
            </label>

            <label className="appliance-form-field">
              <span>Wattage (W) *</span>
              <input
                type="number"
                min="1"
                step="1"
                value={form.wattage}
                onChange={(event) =>
                  updateField("wattage", event.target.value)
                }
                placeholder="e.g. 60"
                required
              />
            </label>

            <label className="appliance-form-field">
              <span>Quantity *</span>
              <input
                type="number"
                min="1"
                step="1"
                value={form.quantity}
                onChange={(event) =>
                  updateField("quantity", event.target.value)
                }
                required
              />
            </label>

            <label className="appliance-form-field">
              <span>Hours Used Per Day *</span>
              <input
                type="number"
                min="0"
                max="24"
                step="0.5"
                value={form.hoursPerDay}
                onChange={(event) =>
                  updateField("hoursPerDay", event.target.value)
                }
                placeholder="e.g. 8"
                required
              />
            </label>

            <label className="appliance-form-field">
              <span>Days Used Per Month *</span>
              <input
                type="number"
                min="1"
                max="31"
                step="1"
                value={form.daysPerMonth}
                onChange={(event) =>
                  updateField("daysPerMonth", event.target.value)
                }
                required
              />
            </label>

            <label className="appliance-form-field appliance-full-field">
              <span>Description</span>
              <textarea
                value={form.description}
                onChange={(event) =>
                  updateField("description", event.target.value)
                }
                placeholder="Optional appliance details"
                rows="3"
                maxLength={300}
              />
            </label>
          </div>

          {message && (
            <p className="appliance-form-error" role="alert">
              {message}
            </p>
          )}

          <div className="appliance-form-actions">
            <button
              type="button"
              className="secondary-button"
              onClick={onClose}
              disabled={saving}
            >
              Cancel
            </button>

            <button
              type="submit"
              className="primary-button"
              disabled={saving}
            >
              {saving
                ? "Saving..."
                : appliance
                  ? "Save Changes"
                  : "Add Appliance"}
            </button>
          </div>
        </form>
      </section>
    </div>
  );
}

export function AppliancesPage({
  summary,
  rooms: availableRooms = [],
  householdId,
  onRefresh,
}) {
  const [search, setSearch] = useState("");
  const [ownershipFilter, setOwnershipFilter] = useState("all");

  const [showModal, setShowModal] = useState(false);
  const [editingAppliance, setEditingAppliance] = useState(null);
  const [saving, setSaving] = useState(false);
  const [deletingKey, setDeletingKey] = useState(null);
  const [actionMessage, setActionMessage] = useState("");
  const [formMessage, setFormMessage] = useState("");

  const appliances = summary?.appliances || [];
  const consumption = summary?.consumption || [];

  const currentKeys = getManilaDateKeys();

  const personalAppliances = appliances.filter(
    (item) => (item.ownership || "PERSONAL") === "PERSONAL"
  );

  const sharedAppliances = appliances.filter(
    (item) => item.ownership === "SHARED"
  );

  const currentMonthUsage = Number(
    summary?.currentMonthUsage || 0
  );

  // Use the actual room value as the Firestore room document ID.
  // Do not use room.key because it is only a dashboard grouping key.
  const normalizedRooms = useMemo(() => {
    const uniqueRooms = new Map();

    availableRooms
      .filter(
        (room) =>
          room.room &&
          room.room !== "Unassigned" &&
          room.members?.length > 0
      )
      .forEach((room) => {
        const id = String(room.room).trim();

        if (!uniqueRooms.has(id)) {
          uniqueRooms.set(id, {
            id,
            label: `${room.dormitory} - Room ${room.room}`,
          });
        }
      });

    return Array.from(uniqueRooms.values()).sort((a, b) =>
      a.label.localeCompare(b.label, undefined, {
        numeric: true,
      })
    );
  }, [availableRooms]);

  const filteredAppliances = useMemo(() => {
    const searchValue = search.trim().toLowerCase();

    return appliances.filter((item) => {
      const ownership = item.ownership || "PERSONAL";

      const matchesOwnership =
        ownershipFilter === "all" ||
        ownership === ownershipFilter;

      const matchesSearch =
        !searchValue ||
        String(item.name || "").toLowerCase().includes(searchValue) ||
        String(item.category || "").toLowerCase().includes(searchValue) ||
        String(item.ownerName || "").toLowerCase().includes(searchValue) ||
        String(item.ownerRoom || item.room || item.roomId || "")
          .toLowerCase()
          .includes(searchValue);

      return matchesOwnership && matchesSearch;
    });
  }, [appliances, search, ownershipFilter]);

  const currentMonthRecords = useMemo(() => {
    return consumption
      .filter(
        (record) =>
          record.recordType === "monthly" &&
          record.month === currentKeys.month
      )
      .sort((a, b) =>
        String(a.ownerName || "").localeCompare(
          String(b.ownerName || "")
        )
      );
  }, [consumption, currentKeys.month]);

  function openAddModal() {
    setEditingAppliance(null);
    setFormMessage("");
    setActionMessage("");
    setShowModal(true);
  }

  function openEditModal(appliance) {
    if (appliance.ownership !== "SHARED") return;

    setEditingAppliance(appliance);
    setFormMessage("");
    setActionMessage("");
    setShowModal(true);
  }

  function closeModal() {
    if (saving) return;

    setShowModal(false);
    setEditingAppliance(null);
    setFormMessage("");
  }

  async function handleSaveAppliance(form) {
    if (!householdId) {
      setFormMessage("No household is assigned to this admin account.");
      return;
    }

    if (!normalizedRooms.some((room) => room.id === String(form.roomId))) {
      setFormMessage("Please select a valid room.");
      return;
    }

    setSaving(true);
    setFormMessage("");
    setActionMessage("");

    try {
      await saveAppliance(
        householdId,
        {
          ...form,
          roomId: String(form.roomId).trim(),
          ownership: "SHARED",
          tenantId: null,
        },
        editingAppliance
      );

      setShowModal(false);
      setEditingAppliance(null);
      setActionMessage(
        editingAppliance
          ? "Shared appliance updated successfully."
          : "Shared appliance added successfully."
      );

      await onRefresh?.();
    } catch (error) {
      setFormMessage(
        error?.message || "Unable to save the appliance."
      );
    } finally {
      setSaving(false);
    }
  }

  async function handleDeleteAppliance(appliance) {
    if (appliance.ownership !== "SHARED") return;

    const confirmed = window.confirm(
      `Delete "${appliance.name || "this appliance"}" from Room ${appliance.roomId}?`
    );

    if (!confirmed) return;

    const key = `${appliance.ownership}-${appliance.id}`;

    setDeletingKey(key);
    setActionMessage("");

    try {
      await deleteAppliance(householdId, appliance);

      setActionMessage("Shared appliance deleted successfully.");
      await onRefresh?.();
    } catch (error) {
      setActionMessage(
        error?.message || "Unable to delete the appliance."
      );
    } finally {
      setDeletingKey(null);
    }
  }

  return (
    <div className="appliances-page">
      <div className="page-heading">
        <span className="panel-eyebrow">
          ENERGY MANAGEMENT
        </span>

        <h1>Appliances & Consumption</h1>

        <p>
          Monitor personal and shared appliances and review
          estimated electricity usage.
        </p>
      </div>

      <div className="stats-grid">
        <div className="stat-card">
          <div className="stat-card-top">
            <span>Total Appliances</span>
            <div className="stat-icon">
              <Zap size={20} />
            </div>
          </div>

          <strong className="stat-value">
            {appliances.length}
          </strong>

          <span className="stat-detail">
            Registered household appliances
          </span>
        </div>

        <div className="stat-card">
          <div className="stat-card-top">
            <span>Personal Appliances</span>
            <div className="stat-icon">
              <Users size={20} />
            </div>
          </div>

          <strong className="stat-value">
            {personalAppliances.length}
          </strong>

          <span className="stat-detail">
            Assigned to individual tenants
          </span>
        </div>

        <div className="stat-card">
          <div className="stat-card-top">
            <span>Shared Appliances</span>
            <div className="stat-icon">
              <Home size={20} />
            </div>
          </div>

          <strong className="stat-value">
            {sharedAppliances.length}
          </strong>

          <span className="stat-detail">
            Assigned to rooms
          </span>
        </div>

        <div className="stat-card">
          <div className="stat-card-top">
            <span>Estimated Monthly Usage</span>
            <div className="stat-icon">
              <Activity size={20} />
            </div>
          </div>

          <strong className="stat-value">
            {formatNumber(currentMonthUsage)}{" "}
            <small style={{ fontSize: "15px" }}>kWh</small>
          </strong>

          <span className="stat-detail">
            From saved tenant consumption records
          </span>
        </div>
      </div>

      <section className="dashboard-panel">
        <div className="panel-heading appliance-panel-heading">
          <div>
            <h3>Registered Appliances</h3>
            <p>
              View appliance ownership, assigned tenants, and
              estimated monthly usage.
            </p>
          </div>

          <button
            type="button"
            className="primary-button"
            onClick={openAddModal}
            disabled={normalizedRooms.length === 0 || !householdId}
          >
            <Plus size={17} />
            Add Shared Appliance
          </button>
        </div>

        {normalizedRooms.length === 0 && (
          <p className="panel-footnote">
            No rooms are available for appliance assignment.
            Check your room records before adding an appliance.
          </p>
        )}

        {actionMessage && (
          <p className="appliance-action-message" role="status">
            {actionMessage}
          </p>
        )}

        <div className="appliance-toolbar">
          <div className="room-search-wrapper">
            <Search
              size={19}
              className="room-search-icon"
            />

            <input
              className="room-search-input"
              type="search"
              placeholder="Search appliance, tenant, or room..."
              value={search}
              onChange={(event) => setSearch(event.target.value)}
            />
          </div>

          <select
            className="appliance-filter"
            value={ownershipFilter}
            onChange={(event) =>
              setOwnershipFilter(event.target.value)
            }
            aria-label="Filter by appliance ownership"
          >
            <option value="all">All appliances</option>
            <option value="PERSONAL">Personal</option>
            <option value="SHARED">Shared</option>
          </select>
        </div>

        <div className="table-scroll">
          <table className="data-table">
            <thead>
              <tr>
                <th>Appliance</th>
                <th>Assigned To</th>
                <th>Ownership</th>
                <th>Wattage</th>
                <th>Quantity</th>
                <th>Hours / Day</th>
                <th>Est. kWh / Month</th>
                <th>Actions</th>
              </tr>
            </thead>

            <tbody>
              {filteredAppliances.map((appliance) => {
                const isShared =
                  appliance.ownership === "SHARED";

                const monthlyKwh =
                  getEstimatedMonthlyKwh(appliance);

                const key =
                  `${appliance.ownership || "PERSONAL"}-${appliance.id}`;

                return (
                  <tr key={key}>
                    <td>
                      <div className="appliance-name">
                        <strong className="table-primary">
                          {appliance.name || "Unnamed appliance"}
                        </strong>

                        <span>
                          {appliance.category || "Uncategorized"}
                        </span>
                      </div>
                    </td>

                    <td>
                      <div className="appliance-name">
                        <strong>
                          {isShared
                            ? `Room ${appliance.roomId || appliance.room || "Unassigned"}`
                            : appliance.ownerName || "Unknown tenant"}
                        </strong>

                        <span>
                          {isShared
                            ? appliance.dormitory || "Shared room appliance"
                            : appliance.ownerRoom
                              ? `Room ${appliance.ownerRoom}`
                              : appliance.ownerEmail || "Personal appliance"}
                        </span>
                      </div>
                    </td>

                    <td>
                      <span className="role-pill">
                        {isShared ? "Shared" : "Personal"}
                      </span>
                    </td>

                    <td>
                      {formatNumber(appliance.wattage, 0)} W
                    </td>

                    <td>
                      {Number(appliance.quantity) || 1}
                    </td>

                    <td>
                      {formatNumber(appliance.hoursPerDay, 1)} hrs
                    </td>

                    <td>
                      <strong className="table-primary">
                        {formatNumber(monthlyKwh)} kWh
                      </strong>
                    </td>

                    <td>
                      {isShared ? (
                        <div className="appliance-row-actions">
                          <button
                            type="button"
                            className="appliance-icon-button"
                            title="Edit appliance"
                            aria-label={`Edit ${appliance.name}`}
                            onClick={() =>
                              openEditModal(appliance)
                            }
                          >
                            <Pencil size={16} />
                          </button>

                          <button
                            type="button"
                            className="appliance-icon-button appliance-delete-button"
                            title="Delete appliance"
                            aria-label={`Delete ${appliance.name}`}
                            disabled={deletingKey === key}
                            onClick={() =>
                              handleDeleteAppliance(appliance)
                            }
                          >
                            <Trash2 size={16} />
                          </button>
                        </div>
                      ) : (
                        <span className="panel-footnote">
                          Tenant managed
                        </span>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>

          {filteredAppliances.length === 0 && (
            <div className="table-empty">
              {appliances.length === 0
                ? "No appliances have been registered yet."
                : "No appliances match your search or filter."}
            </div>
          )}
        </div>

        <p className="panel-footnote">
          Appliance estimates use wattage × quantity × hours per
          day × days per month. These are estimates, not actual
          electricity meter readings.
        </p>
      </section>

      <section className="dashboard-panel">
        <div className="panel-heading">
          <div>
            <h3>Monthly Consumption Records</h3>
            <p>
              Saved monthly estimated electricity usage per tenant.
            </p>
          </div>
        </div>

        <div className="table-scroll">
          <table className="data-table">
            <thead>
              <tr>
                <th>Tenant</th>
                <th>Room</th>
                <th>Month</th>
                <th>Estimated Usage</th>
              </tr>
            </thead>

            <tbody>
              {currentMonthRecords.map((record) => (
                <tr key={`${record.ownerUid}-${record.id}`}>
                  <td>
                    <strong className="table-primary">
                      {record.ownerName || "Unknown tenant"}
                    </strong>
                  </td>

                  <td>
                    {record.ownerRoom
                      ? `Room ${record.ownerRoom}`
                      : "Unassigned"}
                  </td>

                  <td>{record.month}</td>

                  <td>
                    <strong className="table-primary">
                      {formatNumber(record.kwh)} kWh
                    </strong>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>

          {currentMonthRecords.length === 0 && (
            <div className="table-empty">
              No monthly consumption records are available for
              the current month.
            </div>
          )}
        </div>

        <p className="panel-footnote">
          Total estimated usage from saved records:{" "}
          <strong>
            {formatNumber(currentMonthUsage)} kWh
          </strong>
          . This total is based on tenant consumption records and
          is separate from the appliance list estimates above.
        </p>
      </section>

      {showModal && (
        <ApplianceModal
          appliance={editingAppliance}
          rooms={normalizedRooms}
          onClose={closeModal}
          onSave={handleSaveAppliance}
          saving={saving}
          message={formMessage}
        />
      )}
    </div>
  );
}
