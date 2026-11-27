import { useEffect, useState } from "react";
import { auth } from "../../services/firebase/firebase";
import { TableSkeleton } from "../../components/common/Skeletons";
import {
  createHouseholdInvitation,
  subscribeHouseholdInvitations,
} from "../../services/invitationService";

export function InvitationsPage({ householdId }) {
  const [dormitory, setDormitory] = useState("");
  const [room, setRoom] = useState("");
  const [expiryDays, setExpiryDays] = useState("7");
  const [invites, setInvites] = useState([]);
  const [loading, setLoading] = useState(true);
  const [generating, setGenerating] = useState(false);
  const [message, setMessage] = useState("");

  useEffect(() => {
    if (!householdId) return;

    const unsubscribe = subscribeHouseholdInvitations(
      householdId,
      (invitationList) => {
        setInvites(invitationList);
        setLoading(false);
      },
      (error) => {
        console.error("Invitation listener error:", error);

        setMessage(
          error.code === "permission-denied"
            ? "Permission denied. Firestore rules do not allow access to these invitation records."
            : `Unable to load invitation codes: ${error.message || "Unknown error"}`
        );

        setLoading(false);
      }
    );

    return unsubscribe;
  }, [householdId]);

  const generateCode = async () => {
    if (!dormitory.trim() || !room.trim()) {
      setMessage("Please enter both dormitory and room.");
      return;
    }

    if (!auth.currentUser) {
      setMessage("Your admin session has expired. Please sign in again.");
      return;
    }

    if (!globalThis.crypto?.getRandomValues) {
      setMessage(
        "Secure code generation is unavailable in this browser. Please use a secure browser connection."
      );
      return;
    }

    setGenerating(true);
    setMessage("");

    try {
      const createdCode = await createHouseholdInvitation({
        householdId,
        dormitory: dormitory.trim(),
        room: room.trim(),
        expiryDays,
        createdBy: auth.currentUser.uid,
      });

      if (!createdCode) {
        setMessage("Unable to generate a unique code. Please try again.");
        return;
      }

      setMessage(`Invitation code created: ${createdCode}`);
      setDormitory("");
      setRoom("");
    } catch (error) {
      console.error("Invitation creation error:", error);

      setMessage(
        error.code === "permission-denied"
          ? "Permission denied. Firestore security rules need to allow admin invitation creation."
          : `Failed to create invitation: ${error.message || "Please try again."}`
      );
    } finally {
      setGenerating(false);
    }
  };

  const getStatus = (invite) => {
    if (invite.used) return "Used";

    const expiry = invite.expiresAt?.toDate?.();

    if (expiry && expiry < new Date()) {
      return "Expired";
    }

    return "Active";
  };

  const copyCode = async (code) => {
    try {
      await navigator.clipboard.writeText(code);
      setMessage(`Code ${code} copied!`);
    } catch {
      setMessage("Unable to copy code.");
    }
  };

  return (
    <div className="page-content">
      <div className="page-heading">
        <div>
          <h1>Invitation Codes</h1>
          <p>Generate and manage resident registration codes.</p>
        </div>
      </div>

      <div className="invite-create-card">
        <h2>Create Invitation</h2>
        <p>
          Generate a unique code that a resident can use during registration.
        </p>

        <div className="invite-form">
          <div>
            <label>Dormitory</label>
            <input
              type="text"
              placeholder="Enter dormitory"
              value={dormitory}
              onChange={(e) => setDormitory(e.target.value)}
            />
          </div>

          <div>
            <label>Room</label>
            <input
              type="text"
              placeholder="Enter room number"
              value={room}
              onChange={(e) => setRoom(e.target.value)}
            />
          </div>

          <div>
            <label>Expires After</label>
            <select
              value={expiryDays}
              onChange={(e) => setExpiryDays(e.target.value)}
            >
              <option value="1">1 day</option>
              <option value="3">3 days</option>
              <option value="7">7 days</option>
              <option value="14">14 days</option>
              <option value="30">30 days</option>
            </select>
          </div>
        </div>

        <button
          className="invite-generate-btn"
          onClick={generateCode}
          disabled={generating}
          type="button"
        >
          {generating ? "Generating..." : "+ Generate Invitation Code"}
        </button>

        {message && (
          <p className="invite-message" role="alert">
            {message}
          </p>
        )}
      </div>

      <div className="invite-list-card">
        <div className="invite-list-heading">
          <div>
            <h2>Generated Invitations</h2>
            <p>Manage codes created for your household.</p>
          </div>

          <span>{invites.length} total</span>
        </div>

        {loading ? (
          <TableSkeleton rows={4} columns={4} />
        ) : invites.length === 0 ? (
          <p className="invite-empty">
            {message
              ? "Invitation records could not be loaded."
              : "No invitation codes have been generated yet."}
          </p>
        ) : (
          <div className="invite-table-wrapper">
            <table className="invite-table">
              <thead>
                <tr>
                  <th>Code</th>
                  <th>Dormitory</th>
                  <th>Room</th>
                  <th>Expires</th>
                  <th>Status</th>
                  <th>Action</th>
                </tr>
              </thead>

              <tbody>
                {invites.map((invite) => {
                  const status = getStatus(invite);

                  return (
                    <tr key={invite.id}>
                      <td>
                        <strong>{invite.id}</strong>
                      </td>
                      <td>{invite.dormitory || "—"}</td>
                      <td>{invite.room || "—"}</td>
                      <td>
                        {invite.expiresAt?.toDate
                          ? invite.expiresAt.toDate().toLocaleDateString(
                              "en-PH",
                              { timeZone: "Asia/Manila" }
                            )
                          : "—"}
                      </td>
                      <td>
                        <span
                          className={`invite-status ${status.toLowerCase()}`}
                        >
                          {status}
                        </span>
                      </td>
                      <td>
                        <button
                          className="invite-copy-btn"
                          onClick={() => copyCode(invite.id)}
                          disabled={status !== "Active"}
                          type="button"
                        >
                          Copy
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
