import api from "./api";

const BASE_URL = "/members/me/questions";

export async function getMyQuestions() {
  const response = await api.get(BASE_URL);
  return response.data;
}

export async function submitQuestion(question) {
  const response = await api.post(BASE_URL, { question });
  return response.data;
}
