import { RefreshCw } from "lucide-react";

export function Header({ admin, pageTitle, isSuperAdmin, loading, onRefresh }) {
  return (
    <header className="dashboard-header">
      <div>
        <div className="header-breadcrumb">
          WATTCH <span>/</span> {pageTitle}
        </div>

        <h1>{pageTitle}</h1>

        <p>
          Welcome back, {admin.name}. Here's your household overview.
        </p>
      </div>

      <div className="header-actions">
        <div className="admin-profile">
          <div className="admin-avatar">
            {(admin.name || "A").charAt(0).toUpperCase()}
          </div>

          <div>
            <strong>{admin.name}</strong>
            <span>
              {isSuperAdmin ? "Super Administrator" : "Administrator"}
            </span>
          </div>
        </div>

        <button
          className="refresh-button"
          onClick={onRefresh}
          disabled={loading}
          type="button"
          title="Refresh household data"
        >
          <RefreshCw size={18} />
        </button>
      </div>
    </header>
  );
}
