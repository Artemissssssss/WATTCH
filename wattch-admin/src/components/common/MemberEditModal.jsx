export function MemberEditModal({
  member,
  dormitory,
  room,
  onDormitoryChange,
  onRoomChange,
  onClose,
  onSave,
  saving,
  message,
}) {
  if (!member) return null;

  return (
    <div
      className="member-modal-overlay"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget && !saving) {
          onClose();
        }
      }}
    >
      <div
        className="member-modal"
        role="dialog"
        aria-modal="true"
        aria-labelledby="member-modal-title"
      >
        <div className="member-modal-header">
          <div>
            <span className="panel-eyebrow">MEMBER MANAGEMENT</span>
            <h2 id="member-modal-title">Edit member location</h2>
            <p>Update the dormitory and room assigned to this member.</p>
          </div>

          <button
            type="button"
            className="member-modal-close"
            onClick={onClose}
            disabled={saving}
            aria-label="Close edit dialog"
          >
            ×
          </button>
        </div>

        <div className="member-modal-profile">
          <strong>{member.fullName || "Unknown member"}</strong>
          <span>{member.email || "No email available"}</span>
        </div>

        <div className="member-modal-fields">
          <div>
            <label htmlFor="edit-dormitory">Dormitory</label>
            <input
              id="edit-dormitory"
              type="text"
              value={dormitory}
              onChange={(event) => onDormitoryChange(event.target.value)}
              placeholder="Enter dormitory"
              disabled={saving}
            />
          </div>

          <div>
            <label htmlFor="edit-room">Room</label>
            <input
              id="edit-room"
              type="text"
              value={room}
              onChange={(event) => onRoomChange(event.target.value)}
              placeholder="Enter room number"
              disabled={saving}
            />
          </div>
        </div>

        {message && (
          <p className="member-modal-error" role="alert">
            {message}
          </p>
        )}

        <div className="member-modal-actions">
          <button
            type="button"
            className="member-cancel-btn"
            onClick={onClose}
            disabled={saving}
          >
            Cancel
          </button>

          <button
            type="button"
            className="member-save-btn"
            onClick={onSave}
            disabled={saving}
          >
            {saving ? "Saving..." : "Save changes"}
          </button>
        </div>
      </div>
    </div>
  );
}
