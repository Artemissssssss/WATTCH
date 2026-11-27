export function getBillTotal(bill) {
  const items = Array.isArray(bill.items) ? bill.items : [];
  const otherCharges = Array.isArray(bill.otherCharges)
    ? bill.otherCharges
    : [];

  const energyCost = items.length
    ? items.reduce(
        (total, item) => total + (Number(item.cost) || 0),
        0
      )
    : (Number(bill.kwh) || 0) * (Number(bill.ratePerKwh) || 0);

  const additionalCost = otherCharges.reduce(
    (total, charge) => total + (Number(charge.amount) || 0),
    0
  );

  return energyCost + additionalCost;
}
