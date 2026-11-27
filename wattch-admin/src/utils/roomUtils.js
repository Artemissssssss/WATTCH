export function getRoomKey(dormitory, room) {
  return `${String(dormitory || "Unassigned").trim()}::${String(
    room || "Unassigned"
  ).trim()}`;
}
