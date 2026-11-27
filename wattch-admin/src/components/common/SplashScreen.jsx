import { Zap } from "lucide-react";

export function SplashScreen({ label = "Preparing your workspace" }) {
  return (
    <div className="splash" role="status" aria-live="polite">
      <div className="splash-glow" aria-hidden="true" />

      <div className="splash-core">
        <div className="splash-mark" aria-hidden="true">
          <span className="splash-ring" />
          <span className="splash-ring splash-ring-late" />
          <Zap size={34} fill="currentColor" />
        </div>

        <div className="splash-word">WATTCH</div>
        <div className="splash-sub">ADMIN PORTAL</div>

        <div className="splash-meter" aria-hidden="true">
          <span />
        </div>

        <p className="splash-label">{label}</p>
      </div>
    </div>
  );
}
