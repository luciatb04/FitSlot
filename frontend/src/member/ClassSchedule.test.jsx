import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { afterEach, vi } from "vitest";
import { server } from "../mocks/server";
import tokenService from "../services/token.service";
import ClassSchedule from "./ClassSchedule";

function getFutureDate() {
  const date = new Date();
  date.setDate(date.getDate() + 2);

  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");

  return `${year}-${month}-${day}`;
}

const session = {
  id: 110,
  name: "Pilates",
  date: getFutureDate(),
  startTime: "17:00:00",
  endTime: "18:00:00",
  room: "CLASS_ROOM_1",
  maxCapacity: 15,
  availableSpots: 4,
  instructorName: "Linda Douglas",
};

function mockSchedule(availableSpots = session.availableSpots) {
  server.use(
    http.get("*/api/v1/class-sessions", () =>
      HttpResponse.json([{ ...session, availableSpots }]),
    ),
  );
}

describe("ClassSchedule booking", () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  test("books a class, sends the member token, and shows confirmation", async () => {
    let bookingRequest;
    mockSchedule();
    server.use(
      http.post(
        "*/api/v1/class-sessions/110/reservations",
        async ({ request }) => {
          bookingRequest = {
            method: request.method,
            authorization: request.headers.get("Authorization"),
          };
          return HttpResponse.json({
            id: 501,
            classSessionId: 110,
            status: "CONFIRMED",
          });
        },
      ),
    );
    vi.spyOn(tokenService, "getLocalAccessToken").mockReturnValue(
      "member-token",
    );

    const user = userEvent.setup();
    render(<ClassSchedule />);

    await user.click(
      await screen.findByRole("button", {
        name: "Book class",
      }),
    );

    expect(await screen.findByText("Booking confirmed")).toBeInTheDocument();
    expect(bookingRequest).toEqual({
      method: "POST",
      authorization: "Bearer member-token",
    });
  });

  test("shows waiting-list confirmation when the class is full", async () => {
    mockSchedule(0);
    server.use(
      http.post("*/api/v1/class-sessions/110/reservations", () =>
        HttpResponse.json({
          id: 502,
          classSessionId: 110,
          status: "WAITING_LIST",
        }),
      ),
    );
    vi.spyOn(tokenService, "getLocalAccessToken").mockReturnValue(
      "member-token",
    );

    const user = userEvent.setup();
    render(<ClassSchedule />);

    await user.click(
      await screen.findByRole("button", {
        name: "Join waiting list",
      }),
    );

    expect(await screen.findByText("On waiting list")).toBeInTheDocument();
  });

  test("displays the backend reason when a booking is forbidden", async () => {
    mockSchedule();
    server.use(
      http.post("*/api/v1/class-sessions/110/reservations", () =>
        HttpResponse.json(
          { message: "Access denied: Subscription payment is not paid" },
          { status: 403 },
        ),
      ),
    );
    vi.spyOn(tokenService, "getLocalAccessToken").mockReturnValue(
      "member-token",
    );

    const user = userEvent.setup();
    render(<ClassSchedule />);

    await user.click(
      await screen.findByRole("button", {
        name: "Book class",
      }),
    );

    expect(await screen.findByRole("alert")).toHaveTextContent(
      "Access denied: Subscription payment is not paid",
    );
    expect(screen.getByRole("button", { name: "Book class" })).toBeEnabled();
  });
});
