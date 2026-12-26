import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { server } from "../../mocks/server";
import ReceptionistQuestions from "./ReceptionistQuestions";

const pendingQuestion = {
  id: 900,
  memberId: 12,
  memberName: "Ada Lovelace",
  memberEmail: "ada@example.com",
  question: "Where is the swimming pool?",
  status: "PENDING",
  answer: null,
  submittedAt: "2026-12-25T10:00:00",
  answeredAt: null,
  answeredBy: null,
};

describe("ReceptionistQuestions", () => {
  test("loads pending questions and sends a response", async () => {
    let activeQuestion = pendingQuestion;
    let submittedBody;
    server.use(
      http.get("*/api/v1/receptionist/member-questions", ({ request }) => {
        const status = new URL(request.url).searchParams.get("status");
        if (status === "ANSWERED") {
          return HttpResponse.json(
            activeQuestion.status === "ANSWERED" ? [activeQuestion] : [],
          );
        }
        return HttpResponse.json(
          activeQuestion.status === "PENDING" ? [activeQuestion] : [],
        );
      }),
      http.post(
        "*/api/v1/receptionist/member-questions/900/answer",
        async ({ request }) => {
          submittedBody = await request.json();
          activeQuestion = {
            ...pendingQuestion,
            status: "ANSWERED",
            answer: submittedBody.answer,
            answeredAt: "2026-12-26T14:30:00",
            answeredBy: "receptionist1",
          };
          return HttpResponse.json(activeQuestion);
        },
      ),
    );

    const user = userEvent.setup();
    render(<ReceptionistQuestions />);

    expect(
      await screen.findByText("Where is the swimming pool?"),
    ).toBeInTheDocument();
    expect(screen.getByText("Ada Lovelace")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "ada@example.com" }))
      .toHaveAttribute("href", "mailto:ada@example.com");

    const answerField = screen.getByLabelText("Your response");
    await user.type(answerField, "  The pool is on floor one.  ");
    await user.click(screen.getByRole("button", { name: "Send response" }));

    expect(
      await screen.findByText("Your response was sent to the member."),
    ).toBeInTheDocument();
    expect(submittedBody).toEqual({
      answer: "The pool is on floor one.",
    });
    expect(
      await screen.findByText("There are no pending inquiries."),
    ).toBeInTheDocument();

    await user.selectOptions(
      screen.getByLabelText("Show inquiries"),
      "ANSWERED",
    );
    expect(
      await screen.findByText("The pool is on floor one."),
    ).toBeInTheDocument();
    expect(screen.getByText("Answered by receptionist1 · 26 dic 2026, 14:30"))
      .toBeInTheDocument();
    expect(
      screen.queryByLabelText("Your response"),
    ).not.toBeInTheDocument();
  });

  test("loads all inquiries when all statuses are selected", async () => {
    server.use(
      http.get("*/api/v1/receptionist/member-questions", ({ request }) => {
        const status = new URL(request.url).searchParams.get("status");
        if (status === "ANSWERED") {
          return HttpResponse.json([]);
        }
        return HttpResponse.json([pendingQuestion]);
      }),
    );

    const user = userEvent.setup();
    render(<ReceptionistQuestions />);

    await screen.findByText("Where is the swimming pool?");
    await user.selectOptions(
      screen.getByLabelText("Show inquiries"),
      "",
    );

    await waitFor(() => {
      expect(screen.getByText("Where is the swimming pool?"))
        .toBeInTheDocument();
    });
    expect(screen.getByLabelText("Show inquiries")).toHaveValue("");
  });

  test("shows load errors and supports retrying the pending queue", async () => {
    let requestCount = 0;
    server.use(
      http.get("*/api/v1/receptionist/member-questions", () => {
        requestCount += 1;
        if (requestCount === 1) {
          return HttpResponse.json(
            { message: "Inquiry queue unavailable" },
            { status: 500 },
          );
        }
        return HttpResponse.json([]);
      }),
    );

    const user = userEvent.setup();
    render(<ReceptionistQuestions />);

    expect(await screen.findByRole("alert"))
      .toHaveTextContent("Inquiry queue unavailable");
    await user.click(screen.getByRole("button", { name: "Retry" }));

    expect(
      await screen.findByText("There are no pending inquiries."),
    ).toBeInTheDocument();
    await waitFor(() => expect(requestCount).toBe(2));
  });
});
