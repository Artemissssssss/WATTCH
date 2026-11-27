
import { LogOut, Zap } from "lucide-react";
import { navigation } from "./navigation";

export function Sidebar({
  admin,
  activePage,
  isSuperAdmin,
  onPageChange,
  onLogout,
}) {
  return (
    <aside className="dashboard-sidebar">
      <div className="dashboard-brand">
        <div className="brand-mark">
          <Zap size={23} fill="currentColor" />
        </div>

        <div className="brand-name">
          <span>WATTCH</span>
          <small>ADMIN PORTAL</small>
        </div>
      </div>

      <div className="sidebar-section-label">WORKSPACE</div>

      <nav className="dashboard-nav" aria-label="Main navigation">
        {navigation.map((item) => {
          const Icon = item.icon;

          return (
            <button
              className={`nav-item ${
                activePage === item.id ? "nav-item-active" : ""
              }`}
              key={item.id}
              aria-current={
                activePage === item.id ? "page" : undefined
              }
              onClick={() => onPageChange(item.id)}
              type="button"
            >
              <Icon size={19} />
              <span>{item.label}</span>

              {activePage === item.id && (
                <span className="nav-active-indicator" />
              )}
            </button>
          );
        })}
      </nav>

      <div className="sidebar-household">
        <span>ACTIVE HOUSEHOLD</span>
        <strong>{admin?.householdId || "No household assigned"}</strong>
        <small>
          {isSuperAdmin
            ? "Super administrator access"
            : "Administrator access"}
        </small>
      </div>

      <button
        className="sidebar-logout"
        onClick={onLogout}
        type="button"
      >
        <LogOut size={18} />
        Sign out
      </button>
    </aside>
  );
}
