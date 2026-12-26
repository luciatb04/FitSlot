import api from "./api";

const BASE_URL = "/instructors/me/classes";

export async function getMyClasses(filters = {}) {
  const response = await api.get(BASE_URL, {
    params: {
      date: filters.date || undefined,
      status: filters.status || undefined,
    },
  });

  return response.data;
}

export async function getClassParticipants(classSessionId) {
  const response = await api.get(
    `${BASE_URL}/${classSessionId}/participants`,
  );

  return response.data;
}

export async function cancelClass(classSessionId) {
  await api.post(`${BASE_URL}/${classSessionId}/cancel`);
}
