import { useCallback, useEffect, useState } from "react";
import { subscribeHouseholdDashboard } from "../services/dashboardService";

export function useDashboardData(admin, sessionVersion) {
  const [dashboardResult, setDashboardResult] = useState({
    requestKey: null,
    data: null,
    error: "",
  });
  const [reloadKey, setReloadKey] = useState(0);

  const currentRequestKey =
    admin?.uid && admin?.householdId
      ? `${sessionVersion}:${admin.uid}:${admin.householdId}:${reloadKey}`
      : null;

  useEffect(() => {
    const userUid = admin?.uid;
    const householdId = admin?.householdId;

    if (!userUid || !householdId) return;

    const requestKey = `${sessionVersion}:${userUid}:${householdId}:${reloadKey}`;
    let active = true;

    const unsubscribe = subscribeHouseholdDashboard(
      householdId,
      (data) => {
        if (!active) return;

        setDashboardResult((current) => {
          if (currentRequestKey !== requestKey) return current;

          return {
            requestKey,
            data,
            error: "",
          };
        });
      },
      (error) => {
        if (!active) return;

        console.error("Household real-time update failed:", error);
        const errorMessage =
          error?.code === "permission-denied"
            ? "Firebase denied access to some household records. Check the Firestore rules and household assignment."
            : error?.message || "Unable to retrieve household records.";

        setDashboardResult((current) => {
          if (currentRequestKey !== requestKey) return current;

          return {
            requestKey,
            data: null,
            error: errorMessage,
          };
        });
      }
    );

    return () => {
      active = false;
      unsubscribe();
    };
  }, [
    admin?.uid,
    admin?.householdId,
    currentRequestKey,
    reloadKey,
    sessionVersion,
  ]);

  const refresh = useCallback(() => {
    setReloadKey((current) => current + 1);
  }, []);

  const dashboardReady =
    dashboardResult.requestKey === currentRequestKey &&
    currentRequestKey !== null;

  return {
    data: dashboardReady ? dashboardResult.data : null,
    error: dashboardReady ? dashboardResult.error : "",
    loading: Boolean(currentRequestKey && !dashboardReady),
    refresh,
  };
}
