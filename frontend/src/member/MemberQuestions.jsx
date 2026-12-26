import { useEffect, useState } from "react";
import {
  getMyQuestions,
  submitQuestion,
} from "../services/memberQuestionService";
import "./memberQuestions.css";

const MAX_QUESTION_LENGTH = 1000;

function getErrorMessage(error, action) {
  if (error.response?.status === 401) {
    return "Your session has expired. Please sign in again.";
  }

  if (error.response?.status === 403) {
    return `You do not have permission to ${action}.`;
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

function formatStatus(status) {
  if (status === "ANSWERED") return "Answered";
  if (status === "PENDING") return "Awaiting response";
  return status?.replaceAll("_", " ") || "Unknown";
}

export default function MemberQuestions() {
  const [questionText, setQuestionText] = useState("");
  const [questions, setQuestions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState("");
  const [submitError, setSubmitError] = useState("");
  const [successMessage, setSuccessMessage] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let active = true;

    async function loadQuestions() {
      setLoading(true);
      setLoadError("");

      try {
        const data = await getMyQuestions();
        if (!Array.isArray(data)) {
          throw new Error("Invalid member questions response");
        }
        if (active) {
          setQuestions(data);
        }
      } catch (error) {
        if (active) {
          setLoadError(getErrorMessage(error, "load your questions"));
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
  }, [reloadKey]);

  async function handleSubmit(event) {
    event.preventDefault();
    const trimmedQuestion = questionText.trim();
    if (!trimmedQuestion) {
      setSubmitError("Enter a question before submitting.");
      return;
    }

    setSubmitting(true);
    setSubmitError("");
    setSuccessMessage("");

    try {
      const question = await submitQuestion(trimmedQuestion);
      setQuestions((currentQuestions) => [
        question,
        ...currentQuestions.filter(
          (existingQuestion) => existingQuestion.id !== question.id,
        ),
      ]);
      setQuestionText("");
      setSuccessMessage("Your question was sent to the gym.");
    } catch (error) {
      setSubmitError(getErrorMessage(error, "submit your question"));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="member-questions-page">
      <div className="member-questions-container">
        <header className="member-questions-header">
          <p className="member-questions-eyebrow">MEMBER / SUPPORT</p>
          <h1>Ask the gym</h1>
          <p>
            Send a question about the gym or its services and check its status
            here.
          </p>
        </header>

        <section
          className="member-questions-card member-questions-form-card"
          aria-labelledby="new-question-heading"
        >
          <h2 id="new-question-heading">Ask a question</h2>
          <form onSubmit={handleSubmit}>
            <label htmlFor="member-question">
              What would you like to know?
            </label>
            <textarea
              id="member-question"
              name="question"
              value={questionText}
              onChange={(event) => {
                setQuestionText(event.target.value);
                setSubmitError("");
                setSuccessMessage("");
              }}
              maxLength={MAX_QUESTION_LENGTH}
              rows={5}
              required
              aria-describedby="member-question-hint member-question-count"
            />
            <div className="member-questions-form-footer">
              <span id="member-question-hint">
                Questions can be up to {MAX_QUESTION_LENGTH} characters.
              </span>
              <span id="member-question-count" aria-live="polite">
                {questionText.length}/{MAX_QUESTION_LENGTH}
              </span>
            </div>

            {submitError && (
              <p className="member-questions-error" role="alert">
                {submitError}
              </p>
            )}
            {successMessage && (
              <p className="member-questions-success" role="status">
                {successMessage}
              </p>
            )}

            <button
              className="member-questions-submit"
              type="submit"
              disabled={submitting || !questionText.trim()}
            >
              {submitting ? "Sending..." : "Send question"}
            </button>
          </form>
        </section>

        <section
          className="member-questions-card"
          aria-labelledby="question-history-heading"
        >
          <div className="member-questions-list-header">
            <div>
              <h2 id="question-history-heading">Your questions</h2>
              <p>Only you can see the questions in this list.</p>
            </div>
            {!loading && !loadError && (
              <span className="member-questions-count" role="status">
                {questions.length}
                {" "}
                {questions.length === 1 ? "question" : "questions"}
              </span>
            )}
          </div>

          {loadError && (
            <div className="member-questions-error" role="alert">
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
            <p className="member-questions-message" role="status">
              Loading your questions...
            </p>
          ) : loadError ? null : questions.length === 0 ? (
            <p className="member-questions-message">
              You haven&apos;t asked a question yet.
            </p>
          ) : (
            <ul className="member-questions-list">
              {questions.map((question) => (
                <li className="member-question-item" key={question.id}>
                  <div className="member-question-item-header">
                    <span
                      className={`member-question-status ${question.status?.toLowerCase() || "unknown"}`}
                    >
                      {formatStatus(question.status)}
                    </span>
                    <time dateTime={question.submittedAt}>
                      {formatDate(question.submittedAt)}
                    </time>
                  </div>
                  <p className="member-question-text">{question.question}</p>
                  {question.answer ? (
                    <div className="member-question-answer">
                      <h3>Gym response</h3>
                      <p>{question.answer}</p>
                      {question.answeredAt && (
                        <time dateTime={question.answeredAt}>
                          {formatDate(question.answeredAt)}
                        </time>
                      )}
                    </div>
                  ) : question.status === "PENDING" ? (
                    <p className="member-question-pending-note">
                      A response will appear here when available.
                    </p>
                  ) : null}
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>
    </main>
  );
}
