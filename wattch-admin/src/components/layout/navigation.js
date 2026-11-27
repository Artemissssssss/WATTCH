
import {
  Building2,
  CalendarCheck,
  LayoutDashboard,
  Mail,
  Settings,
  Users,
  Zap,
  Receipt,
  ChartNoAxesCombined,
} from "lucide-react";

export const navigation = [
  { id: "overview", label: "Overview", icon: LayoutDashboard },
  { id: "members", label: "Members", icon: Users },
  { id: "rooms", label: "Rooms", icon: Building2 },
  { id: "attendance", label: "Attendance", icon: CalendarCheck },
  { id: "invitations", label: "Invitations", icon: Mail },
  { id: "appliances", label: "Appliances & Consumption", icon: Zap },
  { id: "billing", label: "Billing", icon: Receipt },
  { id: "reports", label: "Reports & History", icon: ChartNoAxesCombined },
  { id: "settings", label: "Settings", icon: Settings },
];
