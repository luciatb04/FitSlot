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
    http.get("*/api/v1/class-sessions/reservations/me", () =>
      HttpResponse.json([]),
    ),
  );
}

function memberReservation(status, waitingListPosition) {
  return {
    id: 501,
    classSessionId: session.id,
    status,
    waitingListPosition,
  };
}

describe("ClassSchedule reservations", () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  test("books a class, sends the member token, and shows confirmation", async () => {
    let bookingRequest;
    let reservations = [];
    mockSchedule();
    server.use(
      http.get("*/api/v1/class-sessions/reservations/me", () =>
        HttpResponse.json(reservations),
      ),
      http.post(
        "*/api/v1/class-sessions/110/reservations",
        async ({ request }) => {
          bookingRequest = {
            method: request.method,
            authorization: request.headers.get("Authorization"),
          };
          reservations = [memberReservation("CONFIRMED")];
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

  describe("cancellation", () => {
    test("cancels a confirmed reservation and shows the backend message", async () => {
      let reservations = [memberReservation("CONFIRMED")];
      let cancellationRequest;
      mockSchedule();
      server.use(
        http.get("*/api/v1/class-sessions/reservations/me", () =>
          HttpResponse.json(reservations),
        ),
        http.delete(
          "*/api/v1/class-sessions/110/reservations",
          async ({ request }) => {
            cancellationRequest = {
              method: request.method,
              authorization: request.headers.get("Authorization"),
            };
            reservations = [];
            return HttpResponse.json({
              classSessionId: 110,
              status: "CANCELLED",
              lateCancellation: false,
              penaltyApplied: false,
              message: "Reservation cancelled successfully.",
            });
          },
        ),
      );
      vi.spyOn(tokenService, "getLocalAccessToken").mockReturnValue(
        "member-token",
      );
      const confirm = vi.spyOn(window, "confirm").mockReturnValue(true);

      const user = userEvent.setup();
      render(<ClassSchedule />);

      await user.click(
        await screen.findByRole("button", {
          name: "Cancel booking",
        }),
      );

      expect(confirm).toHaveBeenCalledWith(
        expect.stringContaining("cancel your reservation for Pilates"),
      );
      expect(
        await screen.findByText("Reservation cancelled successfully."),
      ).toBeInTheDocument();
      expect(cancellationRequest).toEqual({
        method: "DELETE",
        authorization: "Bearer member-token",
      });
      expect(screen.queryByText("Booking confirmed")).not.toBeInTheDocument();
    });

    test("lets a member leave the waiting list after confirmation", async () => {
      let reservations = [memberReservation("WAITING_LIST")];
      const confirm = vi.spyOn(window, "confirm").mockReturnValue(true);
      mockSchedule();
      server.use(
        http.get("*/api/v1/class-sessions/reservations/me", () =>
          HttpResponse.json(reservations),
        ),
        http.delete("*/api/v1/class-sessions/110/reservations", () => {
          reservations = [];
          return HttpResponse.json({
            classSessionId: 110,
            status: "CANCELLED",
            lateCancellation: false,
            penaltyApplied: false,
            message: "You have left the waiting list.",
          });
        }),
      );
      vi.spyOn(tokenService, "getLocalAccessToken").mockReturnValue(
        "member-token",
      );

      const user = userEvent.setup();
      render(<ClassSchedule />);

      await user.click(
        await screen.findByRole("button", {
          name: "Leave waiting list",
        }),
      );

      expect(confirm).toHaveBeenCalledWith(
        "Are you sure you want to leave the waiting list for Pilates?\n\nIf you have already been assigned a spot, the late cancellation policy may apply.",
      );
      expect(
        await screen.findByText("You have left the waiting list."),
      ).toBeInTheDocument();
    });

    test("keeps the reservation visible when the backend rejects cancellation", async () => {
      mockSchedule();
      server.use(
        http.get("*/api/v1/class-sessions/reservations/me", () =>
          HttpResponse.json([memberReservation("CONFIRMED")]),
        ),
        http.delete("*/api/v1/class-sessions/110/reservations", () =>
          HttpResponse.json(
            { message: "Cannot cancel a class that has already started" },
            { status: 409 },
          ),
        ),
      );
      vi.spyOn(tokenService, "getLocalAccessToken").mockReturnValue(
        "member-token",
      );
      vi.spyOn(window, "confirm").mockReturnValue(true);

      const user = userEvent.setup();
      render(<ClassSchedule />);

      await user.click(
        await screen.findByRole("button", {
          name: "Cancel booking",
        }),
      );

      expect(await screen.findByRole("alert")).toHaveTextContent(
        "Cannot cancel a class that has already started",
      );
      expect(screen.getByText("Booking confirmed")).toBeInTheDocument();
      expect(
        screen.getByRole("button", { name: "Cancel booking" }),
      ).toBeEnabled();
    });
  });

  test("shows waiting-list confirmation when the class is full", async () => {
    let reservations = [];
    mockSchedule(0);
    server.use(
      http.get("*/api/v1/class-sessions/reservations/me", () =>
        HttpResponse.json(reservations),
      ),
      http.post("*/api/v1/class-sessions/110/reservations", () => {
        reservations = [memberReservation("WAITING_LIST", 1)];
        return HttpResponse.json({
          id: 502,
          classSessionId: 110,
          status: "WAITING_LIST",
          waitingListPosition: 1,
        });
      }),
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
    expect(screen.getByText("#1")).toBeInTheDocument();
    expect(screen.getByText("You are next in line.")).toBeInTheDocument();
  });

  test("updates the waiting position and announces a promotion", async () => {
    let reservation = memberReservation("WAITING_LIST", 2);
    mockSchedule(0);
    server.use(
      http.get("*/api/v1/class-sessions/reservations/me", () =>
        HttpResponse.json([reservation]),
      ),
    );
    vi.spyOn(tokenService, "getLocalAccessToken").mockReturnValue(
      "member-token",
    );

    const user = userEvent.setup();
    render(<ClassSchedule />);

    expect(await screen.findByText("#2")).toBeInTheDocument();
    expect(screen.getByText("1 member ahead of you.")).toBeInTheDocument();

    reservation = memberReservation("CONFIRMED");
    await user.click(
      screen.getByRole("button", { name: "Refresh availability" }),
    );

    expect(
      await screen.findByText(
        "Good news! You have been assigned a spot from the waiting list.",
      ),
    ).toBeInTheDocument();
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
