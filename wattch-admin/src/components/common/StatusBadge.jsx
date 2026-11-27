export function PaymentStatusBadge({ paid }) {
  return (
    <span className={`status-pill ${paid ? "status-paid" : "status-unpaid"}`}>
      <span />
      {paid ? "Paid" : "Unpaid"}
    </span>
  );
}

export function AttendanceStatusBadge({ completed }) {
  return (
    <span
      className={`status-pill ${
        completed ? "status-paid" : "status-unpaid"
      }`}
    >
      <span />
      {completed ? "Completed" : "Checked in"}
    </span>
  );
}
