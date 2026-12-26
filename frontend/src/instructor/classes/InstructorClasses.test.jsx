import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { afterEach, vi } from "vitest";
import { server } from "../../mocks/server";
import tokenService from "../../services/token.service";
import InstructorClasses from "./InstructorClasses";

const classItem = {
  id: 110,
  name: "Yoga",
  date: "2027-01-10",
  startTime: "10:00:00",
  endTime: "11:00:00",
  location: {
    gymName: "Central Gym",
    address: "1 Main Street",
    room: "CLASS_ROOM_1",
  },
  status: "UPCOMING",
  capacity: 10,
  confirmedBookings: 4,
  waitingListBookings: 2,
  availableSpots: 6,
};

describe("InstructorClasses", () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  test("loads the instructor schedule and displays class and booking details", async () => {
    let requestHeaders;
    server.use(
      http.get("*/api/v1/instructors/me/classes", ({ request }) => {
        requestHeaders = request.headers;
        return HttpResponse.json([classItem]);
      }),
    );
    vi.spyOn(tokenService, "getLocalAccessToken").mockReturnValue(
      "instructor-token",
    );

    render(<InstructorClasses />);

    expect(
      await screen.findByRole("heading", { name: "My Classes" }),
    ).toBeInTheDocument();
    expect(await screen.findByRole("row", { name: /Yoga/ })).toBeInTheDocument();
    expect(screen.getByText("Central Gym")).toBeInTheDocument();
    expect(screen.getByText("1 Main Street")).toBeInTheDocument();
    expect(screen.getByText("CLASS ROOM 1")).toBeInTheDocument();
    expect(screen.getByText("4 confirmed")).toBeInTheDocument();
    expect(screen.getByText("2 waiting")).toBeInTheDocument();
    expect(screen.getByText("6 / 10")).toBeInTheDocument();
    expect(requestHeaders.get("Authorization")).toBe(
      "Bearer instructor-token",
    );
  });

  test("sends selected date and status as API filters", async () => {
    const requestedUrls = [];
    server.use(
      http.get("*/api/v1/instructors/me/classes", ({ request }) => {
        requestedUrls.push(new URL(request.url));
        return HttpResponse.json([classItem]);
      }),
    );

    const user = userEvent.setup();
    render(<InstructorClasses />);

    await screen.findByRole("row", { name: /Yoga/ });
    await user.type(screen.getByLabelText("Filter by date"), "2027-01-10");
    await user.selectOptions(
      screen.getByLabelText("Filter by status"),
      "UPCOMING",
    );

    await waitFor(() => {
      const latestUrl = requestedUrls.at(-1);
      expect(latestUrl.searchParams.get("date")).toBe("2027-01-10");
      expect(latestUrl.searchParams.get("status")).toBe("UPCOMING");
    });
  });

  test("shows an empty state when no classes match the filters", async () => {
    server.use(
      http.get("*/api/v1/instructors/me/classes", () =>
        HttpResponse.json([]),
      ),
    );

    render(<InstructorClasses />);

    expect(
      await screen.findByText("You have no assigned classes yet."),
    ).toBeInTheDocument();
  });

  test("confirms class cancellation and refreshes its cancelled status", async () => {
    let cancelled = false;
    let cancellationRequests = 0;
    server.use(
      http.get("*/api/v1/instructors/me/classes", () =>
        HttpResponse.json([
          {
            ...classItem,
            status: cancelled ? "CANCELLED" : "UPCOMING",
          },
        ]),
      ),
      http.post("*/api/v1/instructors/me/classes/110/cancel", () => {
        cancelled = true;
        cancellationRequests += 1;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    vi.spyOn(window, "confirm").mockReturnValue(true);

    const user = userEvent.setup();
    render(<InstructorClasses />);

    await screen.findByRole("row", { name: /Yoga/ });
    await user.click(screen.getByRole("button", { name: "Cancel Yoga" }));

    expect(
      await screen.findByRole("row", { name: /Yoga.*Cancelled/ }),
    ).toBeInTheDocument();
    expect(window.confirm).toHaveBeenCalledOnce();
    expect(cancellationRequests).toBe(1);
    expect(
      screen.queryByRole("button", { name: "Cancel Yoga" }),
    ).not.toBeInTheDocument();
  });

  test("shows confirmed participants and waiting list when a class is expanded", async () => {
    const participantRequestUrls = [];
    server.use(
      http.get("*/api/v1/instructors/me/classes", () =>
        HttpResponse.json([classItem]),
      ),
      http.get(
        "*/api/v1/instructors/me/classes/110/participants",
        ({ request }) => {
          participantRequestUrls.push(new URL(request.url));
          return HttpResponse.json([
            {
              reservationId: 501,
              memberId: 31,
              firstName: "Ada",
              lastName: "Lovelace",
              status: "CONFIRMED",
              waitingListPosition: null,
            },
            {
              reservationId: 502,
              memberId: 32,
              firstName: "Grace",
              lastName: "Hopper",
              status: "WAITING_LIST",
              waitingListPosition: 1,
            },
          ]);
        },
      ),
    );

    const user = userEvent.setup();
    render(<InstructorClasses />);

    await screen.findByRole("row", { name: /Yoga/ });
    await user.click(
      screen.getByRole("button", {
        name: "View participants for Yoga",
      }),
    );

    expect(
      await screen.findByRole("heading", {
        name: "Confirmed participants (1)",
      }),
    ).toBeInTheDocument();
    expect(screen.getByText("Ada Lovelace")).toBeInTheDocument();
    expect(
      screen.getByRole("heading", { name: "Waiting list (1)" }),
    ).toBeInTheDocument();
    expect(screen.getByText("Grace Hopper")).toBeInTheDocument();
    expect(participantRequestUrls.at(-1).pathname).toBe(
      "/api/v1/instructors/me/classes/110/participants",
    );
  });

  test("shows the backend error and allows retrying", async () => {
    let requestCount = 0;
    server.use(
      http.get("*/api/v1/instructors/me/classes", () => {
        requestCount += 1;
        return HttpResponse.json(
          { message: "Instructor profile not found" },
          { status: 404 },
        );
      }),
    );

    const user = userEvent.setup();
    render(<InstructorClasses />);

    expect(
      await screen.findByRole("alert"),
    ).toHaveTextContent("Instructor profile not found");
    await user.click(screen.getByRole("button", { name: "Retry" }));

    await waitFor(() => expect(requestCount).toBe(2));
  });
});
