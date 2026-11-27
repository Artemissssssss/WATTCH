
import { useCallback, useEffect, useState } from "react";

import { DashboardPage } from "./pages/DashboardPage";
import { LoginPage } from "./pages/LoginPage";
import { ChangePasswordPage } from "./pages/changepassword/ChangePasswordPage";

import { SplashScreen } from "./components/common/SplashScreen";

import { useAuth } from "./hooks/useAuth";
import { useDashboardData } from "./hooks/useDashboardData";

import { signOutCurrentUser } from "./services/authService";

import "./styles/dashboard.css";
import "./styles/polish.css";

function App() {
  const {
    admin,
    authLoading,
    message,
    setMessage,
    sessionVersion,
  } = useAuth();

  // Dashboard data is loaded only after authentication
  // and any mandatory password change are completed.
  const dashboardAdmin =
    admin && !admin.mustChangePassword ? admin : null;

  const {
    data,
    error,
    loading,
    refresh,
  } = useDashboardData(dashboardAdmin, sessionVersion);

  const [booted, setBooted] = useState(false);

  useEffect(() => {
    if (!authLoading) {
      setBooted(true);
    }
  }, [authLoading]);

  const handleLogout = useCallback(async () => {
    try {
      await signOutCurrentUser();
      setMessage("");
    } catch (logoutError) {
      console.error("Logout failed:", logoutError);
      setMessage("Unable to sign out. Please try again.");
    }
  }, [setMessage]);

  // Initial application loading.
  if (authLoading && !booted) {
    return <SplashScreen label="Checking your session" />;
  }

  // Authentication verification.
  if (authLoading) {
    return <SplashScreen label="Verifying administrator access" />;
  }

  // Mandatory first-login password change.
  if (admin?.mustChangePassword) {
    return (
      <ChangePasswordPage
        admin={admin}
        onLogout={handleLogout}
      />
    );
  }

  // Authenticated administrator dashboard.
  if (admin) {
    return (
      <DashboardPage
        admin={admin}
        data={data}
        loading={loading}
        error={error}
        onRefresh={refresh}
        onLogout={handleLogout}
      />
    );
  }

  // Login screen.
  return (
    <LoginPage
      authLoading={authLoading}
      message={message}
      onMessageChange={setMessage}
    />
  );
}

export default App;
