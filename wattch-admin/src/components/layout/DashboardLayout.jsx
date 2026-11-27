import { Header } from "./Header";
import { Sidebar } from "./Sidebar";

export function DashboardLayout({
  admin,
  activePage,
  pageTitle,
  isSuperAdmin,
  loading,
  error,
  onPageChange,
  onLogout,
  onRefresh,
  modal,
  children,
}) {
  return (
    <div className="dashboard-shell">
      <Sidebar
        admin={admin}
        activePage={activePage}
        isSuperAdmin={isSuperAdmin}
        onPageChange={onPageChange}
        onLogout={onLogout}
      />

      <main className="dashboard-main">
        <Header
          admin={admin}
          pageTitle={pageTitle}
          isSuperAdmin={isSuperAdmin}
          loading={loading}
          onRefresh={onRefresh}
        />

        <div className="dashboard-page-content">
          {error && !loading && (
            <div className="dashboard-inline-error" role="alert">
              Household data could not be refreshed: {error}
              <button onClick={onRefresh} type="button">
                Retry
              </button>
            </div>
          )}

          {children}
        </div>

        <footer className="dashboard-footer">
          <span>WATTCH ADMIN DASHBOARD</span>
          <span>Household: {admin.householdId}</span>
        </footer>
      </main>

      {modal}
    </div>
  );
}
