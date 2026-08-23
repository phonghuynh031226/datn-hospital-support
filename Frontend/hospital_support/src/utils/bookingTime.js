export function isSlotOpenAt(slot, currentHour, currentMinute) {
  const endTime = String(slot ?? '').split(' - ')[1]
  if (!endTime) return false

  const [endHour, endMinute] = endTime.split(':').map(Number)
  if (!Number.isInteger(endHour) || !Number.isInteger(endMinute)) return false

  return endHour * 60 + endMinute > currentHour * 60 + currentMinute
}
