
import { useState } from "react";
import {
  RefreshCw,
  ShieldCheck,
} from "lucide-react";

import { ReportsPage } from "./reports/ReportsPage";
import { AttendancePage } from "./attendance/AttendancePage";
import { AppliancesPage } from "./appliances/AppliancesPage";
import { BillingPage } from "./billing/BillingPage";
import { InvitationsPage } from "./invitations/InvitationsPage";
import { MembersPage } from "./members/MembersPage";
import { OverviewPage } from "./overview/OverviewPage";
import { RoomManagementPage } from "./rooms/RoomManagementPage";
import { SettingsPage } from "./settings/SettingsPage";

import { SUPER_ADMIN_UID } from "../utils/constants";
import { navigation } from "../components/layout/navigation";
import { useDashboardSummary } from "../hooks/useDashboardSummary";
import { DashboardLayout } from "../components/layout/DashboardLayout";
import { MemberEditModal } from "../components/common/MemberEditModal";
import { DashboardSkeleton } from "../components/common/Skeletons";
import { useMemberManagement } from "../hooks/useMemberManagement";

export function DashboardPage({
  admin,
  data,
  loading,
  error,
  onRefresh,
  onLogout,
}) {
  const [activePage, setActivePage] = useState("overview");
  const [selectedRoomKey, setSelectedRoomKey] = useState(null);

  const [attendanceRoomFilter, setAttendanceRoomFilter] =
    useState("all");

  const [attendanceDateFilter, setAttendanceDateFilter] =
    useState("");

  const {
    editingMember,
    editDormitory,
    setEditDormitory,
    editRoom,
    setEditRoom,
    savingMember,
    memberEditMessage,
    openEditMember,
    closeEditMember,
    saveMemberLocation,
    handleToggleMemberStatus,
  } = useMemberManagement(admin);

  const { summary, rooms } = useDashboardSummary(data);

  const isSuperAdmin = admin.uid === SUPER_ADMIN_UID;

  const activeNavigation = navigation.find(
    (item) => item.id === activePage
  );

  const pageTitle = activeNavigation?.label || "Overview";

  function renderPage() {
    if (loading) {
      return <DashboardSkeleton />;
    }

    if (error) {
      return (
        <div className="dashboard-error" role="alert">
          <ShieldCheck size={25} />

          <h3>Unable to load household data</h3>
          <p>{error}</p>

          <button
            className="primary-button"
            onClick={onRefresh}
            type="button"
          >
            Try again <RefreshCw size={17} />
          </button>
        </div>
      );
    }

    switch (activePage) {
      case "overview":
        return (
          <OverviewPage
            summary={summary}
            rooms={rooms}
            setActivePage={setActivePage}
            setSelectedRoomKey={setSelectedRoomKey}
          />
        );

      case "members":
        return (
          <MembersPage
            summary={summary}
            admin={admin}
            openEditMember={openEditMember}
            onToggleMemberStatus={handleToggleMemberStatus}
          />
        );

      case "rooms":
        return (
          <RoomManagementPage
            rooms={rooms}
            selectedRoomKey={selectedRoomKey}
            setSelectedRoomKey={setSelectedRoomKey}
          />
        );

      case "attendance":
        return (
          <AttendancePage
            summary={summary}
            rooms={rooms}
            attendanceRoomFilter={attendanceRoomFilter}
            setAttendanceRoomFilter={setAttendanceRoomFilter}
            attendanceDateFilter={attendanceDateFilter}
            setAttendanceDateFilter={setAttendanceDateFilter}
          />
        );

      case "invitations":
        return (
          <InvitationsPage
            householdId={admin.householdId}
          />
        );

      case "appliances":
        return (
          <AppliancesPage
            summary={summary}
            rooms={rooms}
            householdId={admin.householdId}
            onRefresh={onRefresh}
          />
        );

      case "billing":
        return (
          <BillingPage
            summary={summary}
            rooms={rooms}
            householdId={admin.householdId}
            adminUid={admin.uid}
            onRefresh={onRefresh}
          />
        );

      case "reports":
        return (
          <ReportsPage
            summary={summary}
            rooms={rooms}
          />
        );

      case "settings":
        return (
          <SettingsPage
            admin={admin}
            isSuperAdmin={isSuperAdmin}
            onLogout={onLogout}
          />
        );

      default:
        return (
          <OverviewPage
            summary={summary}
            rooms={rooms}
            setActivePage={setActivePage}
            setSelectedRoomKey={setSelectedRoomKey}
          />
        );
    }
  }

  return (
    <DashboardLayout
      admin={admin}
      activePage={activePage}
      pageTitle={pageTitle}
      isSuperAdmin={isSuperAdmin}
      loading={loading}
      error={error}
      onPageChange={(page) => {
        setActivePage(page);
        setSelectedRoomKey(null);
      }}
      onLogout={onLogout}
      onRefresh={onRefresh}
      modal={
        <MemberEditModal
          member={editingMember}
          dormitory={editDormitory}
          room={editRoom}
          onDormitoryChange={setEditDormitory}
          onRoomChange={setEditRoom}
          onClose={closeEditMember}
          onSave={saveMemberLocation}
          saving={savingMember}
          message={memberEditMessage}
        />
      }
    >
      <div
        className="page-enter"
        key={`${activePage}-${loading ? "loading" : error ? "error" : "ready"}`}
      >
        {renderPage()}
      </div>
    </DashboardLayout>
  );
}
