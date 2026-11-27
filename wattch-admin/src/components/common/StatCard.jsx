import { CountUp } from "./CountUp";

export function StatCard({ label, value, detail, icon: Icon }) {
  return (
    <div className="stat-card">
      <div className="stat-card-top">
        <span>{label}</span>
        <div className="stat-icon">
          <Icon size={19} />
        </div>
      </div>

      <strong className="stat-value">
        <CountUp value={value} />
      </strong>
      <span className="stat-detail">{detail}</span>
    </div>
  );
}
