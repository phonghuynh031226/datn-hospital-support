export function formatVietnameseDate(value) {
  if (!value) return '---'

  const datePart = String(value).split('T')[0]
  const parts = datePart.split('-')
  if (parts.length !== 3) return String(value)

  const [year, month, day] = parts
  return `${day}/${month}/${year}`
}
