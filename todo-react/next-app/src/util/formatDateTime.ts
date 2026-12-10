export function formatDateTime(dateTime: string) {
  return dateTime.substring(0, 16).replace("T", " ");
}
