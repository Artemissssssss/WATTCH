import { useState } from "react";
import {
  Activity,
  ArrowRight,
  Eye,
  EyeOff,
  LockKeyhole,
  Mail,
  ShieldCheck,
  Zap,
} from "lucide-react";
import { signInAdmin } from "../services/authService";
import { getErrorMessage } from "../utils/errorUtils";

export function LoginPage({
  authLoading,
  message,
  onMessageChange,
}) {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const handleLogin = async (event) => {
    event.preventDefault();
    onMessageChange("");
    setSubmitting(true);

    try {
      await signInAdmin(email.trim(), password);
    } catch (error) {
      console.error("Login failed:", error);
      onMessageChange(getErrorMessage(error));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="app-shell">
      <div className="background-glow glow-one" />
      <div className="background-glow glow-two" />

      <div className="login-layout">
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
              SMARTER DORM ENERGY
            </div>

            <h1>
              Manage energy.
              <br />
              <span>Make an impact.</span>
            </h1>

            <p className="brand-description">
              Your central workspace for monitoring household
              consumption, managing members, and making smarter
              energy decisions.
            </p>

            <div className="energy-card">
              <div className="energy-card-top">
                <div className="energy-icon">
                  <Activity size={19} />
                </div>

                <span className="energy-label">
                  HOUSEHOLD MANAGEMENT
                </span>

                <span className="online-indicator">
                  <span />
                  ACTIVE
                </span>
              </div>

              <div className="energy-card-bottom">
                <strong>One dashboard.</strong>
                <span>Better energy visibility.</span>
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
              Administrator access protected by Firebase
            </span>
          </div>
        </aside>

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
                SECURE LOGIN
              </span>
            </div>

            {authLoading ? (
              <div className="auth-state">
                <div className="loader" />
                <h2>Checking your session</h2>
                <p>
                  Verifying your WATTCH administrator access.
                </p>
              </div>
            ) : (
              <>
                <div className="form-heading">
                  <p className="form-eyebrow">
                    WELCOME TO WATTCH
                  </p>

                  <h2>Welcome back.</h2>

                  <p>
                    Sign in with your administrator account to
                    access your dashboard.
                  </p>
                </div>

                <form onSubmit={handleLogin} className="login-form">
                  <label htmlFor="email">Email address</label>

                  <div className="input-wrap">
                    <Mail size={18} />

                    <input
                      id="email"
                      type="email"
                      placeholder="admin@example.com"
                      value={email}
                      onChange={(event) => setEmail(event.target.value)}
                      autoComplete="username"
                      required
                    />
                  </div>

                  <div className="password-label-row">
                    <label htmlFor="password">Password</label>
                  </div>

                  <div className="input-wrap">
                    <LockKeyhole size={18} />

                    <input
                      id="password"
                      type={showPassword ? "text" : "password"}
                      placeholder="Enter your password"
                      value={password}
                      onChange={(event) => setPassword(event.target.value)}
                      autoComplete="current-password"
                      required
                    />

                    <button
                      className="password-toggle"
                      type="button"
                      onClick={() =>
                        setShowPassword((current) => !current)
                      }
                      aria-label={
                        showPassword ? "Hide password" : "Show password"
                      }
                    >
                      {showPassword ? (
                        <EyeOff size={18} />
                      ) : (
                        <Eye size={18} />
                      )}
                    </button>
                  </div>

                  {message && (
                    <div className="error-message" role="alert">
                      {message}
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
                      ? "Signing in..."
                      : "Sign in to dashboard"}

                    {!submitting && <ArrowRight size={19} />}
                  </button>
                </form>

                <div className="form-security">
                  <ShieldCheck size={17} />

                  <span>
                    Protected access for authorized household
                    administrators.
                  </span>
                </div>
              </>
            )}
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
