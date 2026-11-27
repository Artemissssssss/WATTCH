import { useEffect, useState } from "react";
import { Building2, Check, Pencil, RefreshCw, UserCheck, Users, UserX, X } from "lucide-react";
import { getAdminAccounts, updateAdminProfile, updateAdminStatus } from "../../services/adminService";
import { SUPER_ADMIN_UID } from "../../utils/constants";
import { TableSkeleton } from "../../components/common/Skeletons";

export function AdminManagementPanel({ admin }) {
  const [admins, setAdmins] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const [editingAdmin, setEditingAdmin] = useState(null);
  const [editName, setEditName] = useState("");
  const [editHousehold, setEditHousehold] = useState("");
  const [saving, setSaving] = useState(false);

  const loadAdmins = async () => {
    setLoading(true);
    setError("");
    try {
      setAdmins(await getAdminAccounts());
    } catch (err) {
      console.error("Failed to load administrators:", err);
      setError(
        "Unable to load administrators. Check your Firestore security rules."
      );
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    let active = true;

    getAdminAccounts()
      .then((adminList) => {
        if (!active) return;
        setAdmins(adminList);
        setError("");
      })
      .catch((err) => {
        if (!active) return;
        console.error("Failed to load administrators:", err);
        setError(
          "Unable to load administrators. Check your Firestore security rules."
        );
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [admin.uid]);

  const startEditing = (selectedAdmin) => {
    setEditingAdmin(selectedAdmin);
    setEditName(selectedAdmin.fullName || "");
    setEditHousehold(selectedAdmin.householdId || "");
    setError("");
    setSuccess("");
  };

  const saveAdmin = async (event) => {
    event.preventDefault();

    if (admin.uid !== SUPER_ADMIN_UID || !editingAdmin) return;

    const cleanName = editName.trim();
    const cleanHousehold = editHousehold.trim();

    if (!cleanName || !cleanHousehold) {
      setError("Name and Household ID are required.");
      return;
    }

    setSaving(true);
    setError("");
    setSuccess("");

    try {
      await updateAdminProfile(editingAdmin.id, {
        fullName: cleanName,
        householdId: cleanHousehold,
        updatedBy: admin.uid,
      });

      setSuccess("Administrator information updated successfully.");
      setEditingAdmin(null);
      await loadAdmins();
    } catch (err) {
      console.error("Failed to update administrator:", err);
      setError("Unable to update administrator. Check your Firestore rules.");
    } finally {
      setSaving(false);
    }
  };

  const toggleAdminStatus = async (selectedAdmin) => {
    if (admin.uid !== SUPER_ADMIN_UID) return;

    if (selectedAdmin.id === SUPER_ADMIN_UID) {
      setError("The Super Administrator account cannot be deactivated.");
      return;
    }

    const currentlyActive = selectedAdmin.active !== false;
    const action = currentlyActive ? "deactivate" : "reactivate";

    const confirmed = window.confirm(
      `Are you sure you want to ${action} ${selectedAdmin.fullName || selectedAdmin.email}?`
    );

    if (!confirmed) return;

    setError("");
    setSuccess("");

    try {
      await updateAdminStatus(
        selectedAdmin.id,
        !currentlyActive,
        admin.uid
      );

      setSuccess(
        `${selectedAdmin.fullName || "Administrator"} has been ${action}d.`
      );

      await loadAdmins();
    } catch (err) {
      console.error("Failed to change administrator status:", err);
      setError("Unable to change administrator status. Check your Firestore rules.");
    }
  };

  if (admin.uid !== SUPER_ADMIN_UID) return null;

  return (
    <section className="dashboard-panel" style={{ marginTop: "24px" }}>
      <div className="panel-heading">
        <div>
          <span className="panel-eyebrow">SUPER ADMINISTRATION</span>
          <h3>Admin Management</h3>
          <p>View, edit, and manage household administrators.</p>
        </div>

        <div className="panel-heading-icon">
          <Users size={20} />
        </div>
      </div>

      <button
        type="button"
        className="secondary-button"
        onClick={() => {
          setLoading(true);
          setError("");
          loadAdmins();
        }}
        disabled={loading}
        style={{ marginBottom: "20px" }}
      >
        <RefreshCw size={16} />
        {loading ? "Loading..." : "Refresh administrators"}
      </button>

      {error && (
        <div className="error-message" role="alert">
          {error}
        </div>
      )}

      {success && (
        <div
          className="error-message"
          role="status"
          style={{ color: "#16834a" }}
        >
          {success}
        </div>
      )}

      {editingAdmin && (
        <form
          onSubmit={saveAdmin}
          className="login-form"
          style={{
            padding: "20px",
            marginBottom: "24px",
            border: "1px solid var(--border-color, #ddd)",
            borderRadius: "12px",
          }}
        >
          <div className="panel-heading">
            <div>
              <span className="panel-eyebrow">EDIT ACCOUNT</span>
              <h3>Edit administrator</h3>
            </div>
          </div>

          <div>
            <label htmlFor="edit-admin-name">Full name</label>
            <div className="input-wrap">
              <Users size={18} />
              <input
                id="edit-admin-name"
                value={editName}
                onChange={(event) => setEditName(event.target.value)}
                required
              />
            </div>
          </div>

          <div>
            <label htmlFor="edit-admin-household">Household ID</label>
            <div className="input-wrap">
              <Building2 size={18} />
              <input
                id="edit-admin-household"
                value={editHousehold}
                onChange={(event) => setEditHousehold(event.target.value)}
                required
              />
            </div>
          </div>

          <div style={{ display: "flex", gap: "10px", flexWrap: "wrap" }}>
            <button
              type="submit"
              className="primary-button"
              disabled={saving}
            >
              <Check size={17} />
              {saving ? "Saving..." : "Save changes"}
            </button>

            <button
              type="button"
              className="secondary-button"
              onClick={() => setEditingAdmin(null)}
              disabled={saving}
            >
              <X size={17} />
              Cancel
            </button>
          </div>
        </form>
      )}

      {loading ? (
        <TableSkeleton rows={3} columns={3} />
      ) : admins.length === 0 ? (
        <p>No administrator accounts found.</p>
      ) : (
        <div style={{ display: "grid", gap: "14px" }}>
          {admins.map((item) => {
            const isSuperAdmin = item.id === SUPER_ADMIN_UID;
            const isActive = item.active !== false;

            return (
              <div
                key={item.id}
                style={{
                  border: "1px solid var(--border-color, #ddd)",
                  borderRadius: "12px",
                  padding: "16px",
                  display: "flex",
                  justifyContent: "space-between",
                  alignItems: "center",
                  gap: "16px",
                  flexWrap: "wrap",
                }}
              >
                <div style={{ minWidth: 0, flex: "1 1 220px" }}>
                  <strong style={{ display: "block" }}>
                    {item.fullName || "Unnamed administrator"}
                    {isSuperAdmin && (
                      <span style={{ marginLeft: "8px", fontSize: "12px" }}>
                        (Super Admin)
                      </span>
                    )}
                  </strong>

                  <span className="stat-detail">
                    {item.email || "No email"}
                  </span>

                  <div style={{ marginTop: "6px", fontSize: "13px" }}>
                    <Building2
                      size={13}
                      style={{ display: "inline", marginRight: "5px" }}
                    />
                    {item.householdId || "No Household ID"}
                  </div>

                  <div
                    style={{
                      marginTop: "8px",
                      fontSize: "12px",
                      fontWeight: 600,
                      color: isActive ? "#16834a" : "#c0392b",
                    }}
                  >
                    {isActive ? "Active" : "Inactive"}
                  </div>
                </div>

                <div style={{ display: "flex", gap: "8px", flexWrap: "wrap" }}>
                  <button
                    type="button"
                    className="secondary-button"
                    onClick={() => startEditing(item)}
                  >
                    <Pencil size={15} />
                    Edit
                  </button>

                  {!isSuperAdmin && (
                    <button
                      type="button"
                      className="secondary-button"
                      onClick={() => toggleAdminStatus(item)}
                    >
                      {isActive ? (
                        <>
                          <UserX size={15} />
                          Deactivate
                        </>
                      ) : (
                        <>
                          <UserCheck size={15} />
                          Reactivate
                        </>
                      )}
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}
    </section>
  );
}
