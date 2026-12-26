import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { afterEach, vi } from "vitest";
import { server } from "../mocks/server";
import MemberQuestions from "./MemberQuestions";

describe("MemberQuestions", () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  test("loads the member's question history and pending state", async () => {
    server.use(
      http.get("*/api/v1/members/me/questions", () =>
        HttpResponse.json([
          {
            id: 901,
            question: "Can I book the sauna?",
            status: "PENDING",
            answer: null,
            submittedAt: "2026-12-26T20:00:00",
            answeredAt: null,
          },
        ]),
      ),
    );

    render(<MemberQuestions />);

    expect(
      await screen.findByText("Can I book the sauna?"),
    ).toBeInTheDocument();
    expect(screen.getByText("Awaiting response")).toBeInTheDocument();
    expect(
      screen.getByText("A response will appear here when available."),
    ).toBeInTheDocument();
  });

  test("submits a trimmed question and adds it to the history", async () => {
    let submittedBody;
    server.use(
      http.get("*/api/v1/members/me/questions", () =>
        HttpResponse.json([]),
      ),
      http.post(
        "*/api/v1/members/me/questions",
        async ({ request }) => {
          submittedBody = await request.json();
          return HttpResponse.json(
            {
              id: 902,
              question: submittedBody.question,
              status: "PENDING",
              answer: null,
              submittedAt: "2026-12-26T20:00:00",
              answeredAt: null,
            },
            { status: 201 },
          );
        },
      ),
    );

    const user = userEvent.setup();
    render(<MemberQuestions />);

    const textarea = screen.getByLabelText("What would you like to know?");
    await user.type(textarea, "  Where is the swimming pool?  ");
    expect(screen.getByText("31/1000")).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Send question" }));

    expect(
      await screen.findByText("Your question was sent to the gym."),
    ).toBeInTheDocument();
    expect(screen.getByText("Where is the swimming pool?")).toBeInTheDocument();
    expect(submittedBody).toEqual({
      question: "Where is the swimming pool?",
    });
    expect(textarea).toHaveValue("");
  });

  test("shows load errors and retries the question history", async () => {
    let requestCount = 0;
    server.use(
      http.get("*/api/v1/members/me/questions", () => {
        requestCount += 1;
        if (requestCount === 1) {
          return HttpResponse.json(
            { message: "Questions are temporarily unavailable" },
            { status: 500 },
          );
        }
        return HttpResponse.json([]);
      }),
    );

    const user = userEvent.setup();
    render(<MemberQuestions />);

    expect(
      await screen.findByRole("alert"),
    ).toHaveTextContent("Questions are temporarily unavailable");
    await user.click(screen.getByRole("button", { name: "Retry" }));

    expect(
      await screen.findByText("You haven't asked a question yet."),
    ).toBeInTheDocument();
    await waitFor(() => expect(requestCount).toBe(2));
  });

  test("shows an answer when the history includes one", async () => {
    server.use(
      http.get("*/api/v1/members/me/questions", () =>
        HttpResponse.json([
          {
            id: 903,
            question: "What are the pool opening hours?",
            status: "ANSWERED",
            answer: "The pool is open from 8 AM to 9 PM.",
            submittedAt: "2026-12-25T10:00:00",
            answeredAt: "2026-12-26T14:30:00",
          },
        ]),
      ),
    );

    render(<MemberQuestions />);

    expect(
      await screen.findByText("The pool is open from 8 AM to 9 PM."),
    ).toBeInTheDocument();
    expect(screen.getByText("Answered")).toBeInTheDocument();
  });
});
