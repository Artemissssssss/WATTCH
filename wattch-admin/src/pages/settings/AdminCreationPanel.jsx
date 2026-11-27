
import { useState } from "react";
import {
  ArrowRight,
  Building2,
  Eye,
  EyeOff,
  LockKeyhole,
  Mail,
  ShieldCheck,
  Users,
} from "lucide-react";

import { createAdminAccount } from "../../services/adminService";
import { SUPER_ADMIN_UID } from "../../utils/constants";

export function AdminCreationPanel({ admin }) {
  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [householdId, setHouseholdId] = useState("");

  const [showPassword, setShowPassword] = useState(false);
  const [creating, setCreating] = useState(false);
  const [message, setMessage] = useState("");
  const [messageType, setMessageType] = useState("");

  const isSuperAdmin = admin?.uid === SUPER_ADMIN_UID;

  const createAdmin = async (event) => {
    event.preventDefault();

    setMessage("");
    setMessageType("");

    if (!isSuperAdmin) {
      setMessage("You are not authorized to create administrator accounts.");
      setMessageType("error");
      return;
    }

    const cleanName = fullName.trim();
    const cleanEmail = email.trim().toLowerCase();
    const cleanHouseholdId = householdId.trim();

    if (!cleanName || !cleanEmail || !password || !cleanHouseholdId) {
      setMessage("Please complete all fields.");
      setMessageType("error");
      return;
    }

    if (password.length < 6) {
      setMessage("Password must contain at least 6 characters.");
      setMessageType("error");
      return;
    }

    setCreating(true);

    try {
      await createAdminAccount({
        fullName: cleanName,
        email: cleanEmail,
        householdId: cleanHouseholdId,
        password,
        createdBy: admin.uid,
      });

      setMessage(
        `Administrator account successfully created for ${cleanName}.`
      );
      setMessageType("success");

      setFullName("");
      setEmail("");
      setPassword("");
      setHouseholdId("");
      setShowPassword(false);
    } catch (error) {
      console.error("Admin creation failed:", error);

      if (error.code === "auth/email-already-in-use") {
        setMessage("This email address is already registered.");
      } else if (error.code === "auth/weak-password") {
        setMessage("Please use a stronger password.");
      } else if (error.code === "auth/invalid-email") {
        setMessage("Please enter a valid email address.");
      } else if (
        error.code === "permission-denied" ||
        error.code === "firestore/permission-denied"
      ) {
        setMessage(
          "Firebase denied permission to create the administrator profile. Check your Firestore security rules."
        );
      } else if (error.code === "auth/network-request-failed") {
        setMessage(
          "Network error. Please check your internet connection and try again."
        );
      } else {
        setMessage(
          error.message || "Unable to create the administrator account."
        );
      }

      setMessageType("error");
    } finally {
      setCreating(false);
    }
  };

  return (
    <section className="dashboard-panel" style={{ marginTop: "24px" }}>
      <div className="panel-heading">
        <div>
          <span className="panel-eyebrow">SUPER ADMINISTRATION</span>
          <h3>Create administrator account</h3>
          <p>Create a household administrator and assign their household.</p>
        </div>

        <div className="panel-heading-icon">
          <ShieldCheck size={20} />
        </div>
      </div>

      {!isSuperAdmin ? (
        <div className="error-message" role="alert">
          You are not authorized to create administrator accounts.
        </div>
      ) : (
        <form onSubmit={createAdmin} className="login-form">
          <div>
            <label htmlFor="new-admin-name">Full name</label>
            <div className="input-wrap">
              <Users size={18} />
              <input
                id="new-admin-name"
                type="text"
                placeholder="Enter administrator's full name"
                value={fullName}
                onChange={(event) => setFullName(event.target.value)}
                disabled={creating}
                required
              />
            </div>
          </div>

          <div>
            <label htmlFor="new-admin-email">Email address</label>
            <div className="input-wrap">
              <Mail size={18} />
              <input
                id="new-admin-email"
                type="email"
                placeholder="admin@example.com"
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                disabled={creating}
                required
              />
            </div>
          </div>

          <div>
            <label htmlFor="new-admin-password">Temporary password</label>
            <div className="input-wrap">
              <LockKeyhole size={18} />
              <input
                id="new-admin-password"
                type={showPassword ? "text" : "password"}
                placeholder="At least 6 characters"
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                disabled={creating}
                minLength={6}
                required
              />

              <button
                className="password-toggle"
                type="button"
                onClick={() => setShowPassword((current) => !current)}
                aria-label={showPassword ? "Hide password" : "Show password"}
              >
                {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
              </button>
            </div>
          </div>

          <div>
            <label htmlFor="new-admin-household">Household ID</label>
            <div className="input-wrap">
              <Building2 size={18} />
              <input
                id="new-admin-household"
                type="text"
                placeholder="Enter household ID"
                value={householdId}
                onChange={(event) => setHouseholdId(event.target.value)}
                disabled={creating}
                required
              />
            </div>
          </div>

          {message && (
            <div
              className="error-message"
              role="alert"
              style={{
                color: messageType === "success" ? "#16834a" : undefined,
              }}
            >
              {message}
            </div>
          )}

          <button className="primary-button" type="submit" disabled={creating}>
            {creating ? "Creating administrator..." : "Create administrator"}
            {!creating && <ArrowRight size={19} />}
          </button>
        </form>
      )}
    </section>
  );
}
