import { useEffect, useState } from "react";
import {
  answerMemberQuestion,
  getMemberQuestions,
} from "../../services/receptionistQuestionService";
import "./receptionistQuestions.css";

const STATUS_OPTIONS = [
  ["PENDING", "Pending"],
  ["ANSWERED", "Answered"],
];
const MAX_ANSWER_LENGTH = 2000;

function getErrorMessage(error, action) {
  const status = error.response?.status;
  if (status === 401) {
    return "Your session has expired. Please sign in again.";
  }
  if (status === 403) {
    return `You do not have permission to ${action}.`;
  }
  if (status === 404) {
    return "This inquiry could not be found.";
  }
  if (status === 409) {
    return "This inquiry has already been answered. Refresh the list.";
  }
  return error.response?.data?.message
    || error.response?.data?.detail
    || `Unable to ${action}. Please try again.`;
}

function formatDate(value) {
  if (!value) return "Date unavailable";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "Date unavailable";
  return date.toLocaleString(undefined, {
    dateStyle: "medium",
    timeStyle: "short",
  });
}

export default function ReceptionistQuestions() {
  const [status, setStatus] = useState("PENDING");
  const [questions, setQuestions] = useState([]);
  const [answers, setAnswers] = useState({});
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState("");
  const [answerError, setAnswerError] = useState("");
  const [successMessage, setSuccessMessage] = useState("");
  const [answeringId, setAnsweringId] = useState(null);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let active = true;

    async function loadQuestions() {
      setLoading(true);
      setLoadError("");
      try {
        const data = await getMemberQuestions(status);
        if (!Array.isArray(data)) {
          throw new Error("Invalid member questions response");
        }
        if (active) {
          setQuestions(data);
          setAnswers({});
        }
      } catch (error) {
        if (active) {
          setLoadError(getErrorMessage(error, "load member inquiries"));
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    loadQuestions();
    return () => {
      active = false;
    };
  }, [status, reloadKey]);

  function changeAnswer(questionId, value) {
    setAnswers((current) => ({ ...current, [questionId]: value }));
    setAnswerError("");
    setSuccessMessage("");
  }

  async function handleAnswer(questionId) {
    const answer = (answers[questionId] || "").trim();
    if (!answer) {
      setAnswerError("Enter a response before submitting.");
      return;
    }

    setAnsweringId(questionId);
    setAnswerError("");
    setSuccessMessage("");

    try {
      const updatedQuestion = await answerMemberQuestion(questionId, answer);
      setQuestions((current) =>
        status === "PENDING"
          ? current.filter((question) => question.id !== questionId)
          : current.map((question) =>
              question.id === questionId ? updatedQuestion : question,
            ),
      );
      setAnswers((current) => {
        const next = { ...current };
        delete next[questionId];
        return next;
      });
      setSuccessMessage("Your response was sent to the member.");
    } catch (error) {
      setAnswerError(getErrorMessage(error, "send this response"));
    } finally {
      setAnsweringId(null);
    }
  }

  return (
    <main className="receptionist-questions-page">
      <div className="receptionist-questions-container">
        <header className="receptionist-questions-header">
          <div>
            <p className="receptionist-questions-eyebrow">
              RECEPTION / MEMBER SUPPORT
            </p>
            <h1>Member inquiries</h1>
            <p>
              Review member questions and reply with clear, helpful
              information.
            </p>
          </div>
          <button
            className="receptionist-questions-refresh"
            type="button"
            onClick={() => setReloadKey((key) => key + 1)}
            disabled={loading}
          >
            Refresh
          </button>
        </header>

        <section className="receptionist-questions-card">
          <div className="receptionist-questions-toolbar">
            <div className="receptionist-questions-filter">
              <label htmlFor="question-status-filter">Show inquiries</label>
              <select
                id="question-status-filter"
                value={status}
                onChange={(event) => {
                  setStatus(event.target.value);
                  setAnswerError("");
                  setSuccessMessage("");
                }}
              >
                <option value="">All statuses</option>
                {STATUS_OPTIONS.map(([value, label]) => (
                  <option value={value} key={value}>
                    {label}
                  </option>
                ))}
              </select>
            </div>
            {!loading && !loadError && (
              <p className="receptionist-questions-count" role="status">
                {questions.length}
                {" "}
                {questions.length === 1 ? "inquiry" : "inquiries"}
              </p>
            )}
          </div>

          {answerError && (
            <p className="receptionist-questions-error" role="alert">
              {answerError}
            </p>
          )}
          {successMessage && (
            <p className="receptionist-questions-success" role="status">
              {successMessage}
            </p>
          )}
          {loadError && (
            <div className="receptionist-questions-error" role="alert">
              <span>{loadError}</span>
              <button
                type="button"
                onClick={() => setReloadKey((key) => key + 1)}
                disabled={loading}
              >
                Retry
              </button>
            </div>
          )}

          {loading ? (
            <p className="receptionist-questions-message" role="status">
              Loading inquiries...
            </p>
          ) : loadError ? null : questions.length === 0 ? (
            <p className="receptionist-questions-message">
              {status === "PENDING"
                ? "There are no pending inquiries."
                : "No inquiries match this filter."}
            </p>
          ) : (
            <ul className="receptionist-questions-list">
              {questions.map((question) => (
                <li
                  className="receptionist-question"
                  key={question.id}
                >
                  <article aria-labelledby={`question-${question.id}`}>
                    <header className="receptionist-question-header">
                      <div>
                        <h2 id={`question-${question.id}`}>
                          {question.memberName}
                        </h2>
                        <a href={`mailto:${question.memberEmail}`}>
                          {question.memberEmail}
                        </a>
                      </div>
                      <div className="receptionist-question-meta">
                        <span
                          className={`receptionist-question-status ${question.status?.toLowerCase() || "unknown"}`}
                        >
                          {question.status === "ANSWERED"
                            ? "Answered"
                            : "Pending"}
                        </span>
                        <time dateTime={question.submittedAt}>
                          {formatDate(question.submittedAt)}
                        </time>
                      </div>
                    </header>

                    <p className="receptionist-question-text">
                      {question.question}
                    </p>

                    {question.status === "PENDING" ? (
                      <div className="receptionist-question-answer-form">
                        <label htmlFor={`answer-${question.id}`}>
                          Your response
                        </label>
                        <textarea
                          id={`answer-${question.id}`}
                          value={answers[question.id] || ""}
                          maxLength={MAX_ANSWER_LENGTH}
                          rows={4}
                          onChange={(event) =>
                            changeAnswer(question.id, event.target.value)
                          }
                        />
                        <div className="receptionist-question-answer-footer">
                          <span>
                            {(answers[question.id] || "").length}
                            /{MAX_ANSWER_LENGTH}
                          </span>
                          <button
                            type="button"
                            onClick={() => handleAnswer(question.id)}
                            disabled={
                              answeringId === question.id
                              || !(answers[question.id] || "").trim()
                            }
                          >
                            {answeringId === question.id
                              ? "Sending..."
                              : "Send response"}
                          </button>
                        </div>
                      </div>
                    ) : (
                      <div className="receptionist-question-existing-answer">
                        <h3>Response</h3>
                        <p>{question.answer}</p>
                        <span>
                          {question.answeredBy
                            ? `Answered by ${question.answeredBy} · `
                            : ""}
                          {formatDate(question.answeredAt)}
                        </span>
                      </div>
                    )}
                  </article>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>
    </main>
  );
}
