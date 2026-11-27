
import { useState } from "react";
import {
  ArrowRight,
  CheckCircle2,
  Eye,
  EyeOff,
  LockKeyhole,
  ShieldCheck,
  Zap,
} from "lucide-react";

import { changeAdminPassword } from "../../services/authService";

export function ChangePasswordPage({ admin, onLogout }) {
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");

  const [showCurrent, setShowCurrent] = useState(false);
  const [showNew, setShowNew] = useState(false);
  const [showConfirm, setShowConfirm] = useState(false);

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError("");

    if (newPassword.length < 6) {
      setError("Your new password must contain at least 6 characters.");
      return;
    }

    if (newPassword !== confirmPassword) {
      setError("Your new passwords do not match.");
      return;
    }

    if (currentPassword === newPassword) {
      setError(
        "Your new password must be different from your current password."
      );
      return;
    }

    setSubmitting(true);

    try {
      await changeAdminPassword(currentPassword, newPassword);

      setCurrentPassword("");
      setNewPassword("");
      setConfirmPassword("");

      window.location.reload();
    } catch (err) {
      console.error("Password change failed:", err);

      setError(
        err.message || "Unable to change your password. Please try again."
      );
    } finally {
      setSubmitting(false);
    }
  };

  const passwordStrength = [
    newPassword.length >= 6,
    /[A-Z]/.test(newPassword),
    /[0-9]/.test(newPassword),
  ].filter(Boolean).length;

  const strengthLabel = ["", "Weak", "Fair", "Strong"][passwordStrength];

  return (
    <div className="app-shell change-password-page">
      <div className="background-glow glow-one" />
      <div className="background-glow glow-two" />

      <div className="login-layout">
        {/* LEFT BRAND PANEL */}
        <aside className="brand-panel">
          <div className="brand-logo">
            <div className="brand-mark">
              <Zap size={25} fill="currentColor" />
            </div>

            <div className="brand-name">
              <span>WATTCH</span>
              <small>ENERGY MANAGEMENT</small>
            </div>
          </div>

          <div className="brand-content">
            <div className="brand-eyebrow">
              <span className="eyebrow-dot" />
              ACCOUNT SECURITY
            </div>

            <h1>
              Protect your account.
              <br />
              <span>Stay in control.</span>
            </h1>

            <p className="brand-description">
              Before accessing your household dashboard, create
              your personal password and secure your administrator
              account.
            </p>

            <div className="energy-card">
              <div className="energy-card-top">
                <div className="energy-icon">
                  <ShieldCheck size={19} />
                </div>

                <span className="energy-label">
                  ACCOUNT PROTECTION
                </span>

                <span className="online-indicator">
                  <span />
                  REQUIRED
                </span>
              </div>

              <div className="energy-card-bottom">
                <strong>Your account.</strong>
                <span>Your responsibility.</span>
              </div>

              <div className="energy-bars" aria-hidden="true">
                {[
                  34, 52, 41, 67, 46, 78, 57, 88,
                  63, 74, 48, 94, 69, 83, 55, 76,
                ].map((height, index) => (
                  <span
                    key={index}
                    style={{ height: `${height}%` }}
                  />
                ))}
              </div>
            </div>
          </div>

          <div className="brand-footer">
            <ShieldCheck size={16} />
            <span>
              Secure administrator access powered by Firebase
            </span>
          </div>
        </aside>

        {/* RIGHT FORM PANEL */}
        <main className="form-panel">
          <div className="mobile-brand">
            <div className="brand-mark">
              <Zap size={22} fill="currentColor" />
            </div>

            <span>WATTCH</span>
          </div>

          <div className="form-content">
            <div className="form-topline">
              <span>ADMIN PORTAL</span>

              <span className="secure-label">
                <ShieldCheck size={14} />
                FIRST LOGIN SECURITY
              </span>
            </div>

            <div className="form-heading">
              <p className="form-eyebrow">
                <LockKeyhole size={14} />
                &nbsp; ACCOUNT SETUP
              </p>

              <h2>Create your password.</h2>

              <p>
                Welcome, {admin?.name || "Administrator"}. Replace
                your temporary password to continue to your
                household dashboard.
              </p>
            </div>

            <div className="user-account-info">
              <div className="user-account-avatar">
                {(admin?.name || "A").charAt(0).toUpperCase()}
              </div>

              <div className="user-account-details">
                <strong>{admin?.name || "Administrator"}</strong>
                <span>{admin?.email || "Administrator account"}</span>
              </div>

              <ShieldCheck
                size={18}
                className="user-account-shield"
              />
            </div>

            <form onSubmit={handleSubmit} className="login-form">
              <label htmlFor="current-password">
                Current password
              </label>

              <div className="input-wrap">
                <LockKeyhole size={18} />

                <input
                  id="current-password"
                  type={showCurrent ? "text" : "password"}
                  placeholder="Enter your temporary password"
                  value={currentPassword}
                  onChange={(event) =>
                    setCurrentPassword(event.target.value)
                  }
                  autoComplete="current-password"
                  disabled={submitting}
                  required
                />

                <button
                  className="password-toggle"
                  type="button"
                  onClick={() =>
                    setShowCurrent((current) => !current)
                  }
                  aria-label={
                    showCurrent ? "Hide password" : "Show password"
                  }
                >
                  {showCurrent ? (
                    <EyeOff size={18} />
                  ) : (
                    <Eye size={18} />
                  )}
                </button>
              </div>

              <label htmlFor="new-password">
                New password
              </label>

              <div className="input-wrap">
                <LockKeyhole size={18} />

                <input
                  id="new-password"
                  type={showNew ? "text" : "password"}
                  placeholder="Create your new password"
                  value={newPassword}
                  onChange={(event) =>
                    setNewPassword(event.target.value)
                  }
                  autoComplete="new-password"
                  minLength={6}
                  disabled={submitting}
                  required
                />

                <button
                  className="password-toggle"
                  type="button"
                  onClick={() =>
                    setShowNew((current) => !current)
                  }
                  aria-label={
                    showNew ? "Hide password" : "Show password"
                  }
                >
                  {showNew ? (
                    <EyeOff size={18} />
                  ) : (
                    <Eye size={18} />
                  )}
                </button>
              </div>

              {newPassword.length > 0 && (
                <div className="password-strength">
                  <div className="password-strength-heading">
                    <span>Password strength</span>
                    <strong>{strengthLabel}</strong>
                  </div>

                  <div className="password-strength-bars">
                    {[1, 2, 3].map((bar) => (
                      <span
                        key={bar}
                        className={
                          passwordStrength >= bar ? "active" : ""
                        }
                      />
                    ))}
                  </div>

                  <div className="password-hint">
                    Use at least 6 characters, an uppercase letter,
                    and a number for a stronger password.
                  </div>
                </div>
              )}

              <label htmlFor="confirm-password">
                Confirm new password
              </label>

              <div className="input-wrap">
                <LockKeyhole size={18} />

                <input
                  id="confirm-password"
                  type={showConfirm ? "text" : "password"}
                  placeholder="Enter your new password again"
                  value={confirmPassword}
                  onChange={(event) =>
                    setConfirmPassword(event.target.value)
                  }
                  autoComplete="new-password"
                  disabled={submitting}
                  required
                />

                <button
                  className="password-toggle"
                  type="button"
                  onClick={() =>
                    setShowConfirm((current) => !current)
                  }
                  aria-label={
                    showConfirm ? "Hide password" : "Show password"
                  }
                >
                  {showConfirm ? (
                    <EyeOff size={18} />
                  ) : (
                    <Eye size={18} />
                  )}
                </button>
              </div>

              {confirmPassword.length > 0 && (
                <div
                  className={`password-match ${
                    newPassword === confirmPassword
                      ? "matched"
                      : "not-matched"
                  }`}
                >
                  <CheckCircle2 size={14} />

                  {newPassword === confirmPassword
                    ? "Passwords match"
                    : "Passwords do not match"}
                </div>
              )}

              {error && (
                <div className="error-message" role="alert">
                  {error}
                </div>
              )}

              <button
                className="primary-button"
                type="submit"
                disabled={submitting}
              >
                {submitting && (
                  <span className="btn-spinner" aria-hidden="true" />
                )}

                {submitting
                  ? "Updating password..."
                  : "Update password"}

                {!submitting && <ArrowRight size={19} />}
              </button>
            </form>

            <div className="form-security">
              <ShieldCheck size={17} />

              <span>
                Password change is required before dashboard access.
              </span>
            </div>

            <button
              type="button"
              className="password-signout"
              onClick={onLogout}
            >
              Sign out of this account
            </button>
          </div>

          <footer className="form-footer">
            <span>WATTCH ADMIN</span>
            <span>© {new Date().getFullYear()} WATTCH</span>
          </footer>
        </main>
      </div>
    </div>
  );
}
