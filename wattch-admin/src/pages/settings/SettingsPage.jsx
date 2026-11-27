





import { LogOut, Settings } from "lucide-react";
import { AdminCreationPanel } from "./AdminCreationPanel";
import { AdminManagementPanel } from "./AdminManagementPanel";

/* =====================================================
   SETTINGS PAGE
===================================================== */

export function SettingsPage({ admin, isSuperAdmin, onLogout }) {
  return (
    <>
      <section className="dashboard-panel">
        <div className="panel-heading">
          <div>
            <span className="panel-eyebrow">ACCOUNT</span>
            <h3>Administrator account</h3>
            <p>Your sign-in details and household assignment.</p>
          </div>

          <div className="panel-heading-icon">
            <Settings size={20} />
          </div>
        </div>

        <div className="overview-grid">
          <div>
            <span className="stat-detail">Name</span>
            <strong>{admin.name}</strong>
          </div>

          <div>
            <span className="stat-detail">Email</span>
            <strong>{admin.email || "—"}</strong>
          </div>

          <div>
            <span className="stat-detail">Household</span>
            <strong>{admin.householdId}</strong>
          </div>

          <div>
            <span className="stat-detail">Role</span>
            <strong>
              {isSuperAdmin ? "Super Administrator" : "Administrator"}
            </strong>
          </div>
        </div>

        <button
          type="button"
          className="secondary-button settings-signout"
          onClick={onLogout}
        >
          <LogOut size={16} />
          Sign out
        </button>
      </section>

      {isSuperAdmin && (
        <>
          <AdminCreationPanel admin={admin} />
          <AdminManagementPanel admin={admin} />
        </>
      )}
    </>
  );
}
