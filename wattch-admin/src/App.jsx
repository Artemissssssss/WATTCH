import { useCallback, useEffect, useState } from "react";
import { DashboardPage } from "./pages/DashboardPage";
import { LoginPage } from "./pages/LoginPage";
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
  const {
    data,
    error,
    loading,
    refresh,
  } = useDashboardData(admin, sessionVersion);

  // Full-screen splash only for the very first session check. Later auth
  // changes (signing in, signing out) keep the existing in-page states.
  const [booted, setBooted] = useState(false);

  useEffect(() => {
    if (!authLoading) setBooted(true);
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

  if (authLoading && !booted) {
    return <SplashScreen label="Checking your session" />;
  }

  if (admin && !authLoading) {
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

  return (
    <LoginPage
      authLoading={authLoading}
      message={message}
      onMessageChange={setMessage}
    />
  );
}

export default App;
