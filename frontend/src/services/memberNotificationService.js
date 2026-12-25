import api from "./api";

const BASE_URL = "/members/me/notifications";

export async function getMyNotifications() {
  const response = await api.get(BASE_URL);
  return response.data;
}

export async function markNotificationAsRead(notificationId) {
  await api.patch(`${BASE_URL}/${notificationId}/read`);
}
