import api from "./api";

const BASE_URL = "/receptionist/member-questions";

export async function getMemberQuestions(status = "") {
  const response = await api.get(BASE_URL, {
    params: {
      status: status || undefined,
    },
  });
  return response.data;
}

export async function answerMemberQuestion(questionId, answer) {
  const response = await api.post(
    `${BASE_URL}/${questionId}/answer`,
    { answer },
  );
  return response.data;
}
