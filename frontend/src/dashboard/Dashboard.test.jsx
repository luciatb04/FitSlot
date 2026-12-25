import { http, HttpResponse } from "msw";
import { server } from "../mocks/server";
import { render, screen } from "../test-utils";
import Dashboard from "./index";

const session = {
  id: 1, name: "Yoga", room: "ROOM_1", location: { room: "ROOM_1" }, date: "2999-01-01",
  startTime: "10:00:00", endTime: "11:00:00", maxCapacity: 10, capacity: 10,
  confirmedBookings: 4, instructorId: null,
};
const payment = {
  id: 1, memberId: 1, memberName: "Ana Ruiz", tierName: "Monthly", amount: 30,
  status: "PENDING", subscriptionStatus: "ACTIVE", endDate: "2999-01-01",
};

function setup(role, responses) {
  const payload = btoa(JSON.stringify({ sub: "user1", authorities: [role] }));
  localStorage.setItem("jwt", JSON.stringify(`h.${payload}.s`));
  server.use(...Object.entries(responses).map(([path, body]) =>
    http.get(`*/api/v1${path}`, () => body === 404 || body === 500
      ? new HttpResponse(null, { status: body })
      : HttpResponse.json(body))));
  render(<Dashboard />);
}

afterEach(() => localStorage.clear());

test("member sees only active bookings and a missing membership", async () => {
  setup("MEMBER", {
    "/members/me/membership": 404,
    "/members/me/medical-certificate": { validity: "VALID", expiryDate: "2999-01-01" },
    "/class-sessions": [session, { ...session, id: 2, name: "Pilates" },
      { ...session, id: 3, name: "Spinning", date: "2000-01-01" }],
    "/class-sessions/reservations/me": [
      { classSessionId: 1, status: "WAITING_LIST", waitingListPosition: 2 },
      { classSessionId: 2, status: "CANCELLED" },
      { classSessionId: 3, status: "CONFIRMED" },
    ],
  });
  expect(await screen.findByText("Yoga")).toBeInTheDocument();
  expect(screen.getByText("Waiting list (#2)")).toBeInTheDocument();
  expect(screen.queryByText("Pilates")).not.toBeInTheDocument();
  expect(screen.queryByText("Spinning")).not.toBeInTheDocument();
  expect(await screen.findByText("No membership")).toBeInTheDocument();
});

test("instructor sees assigned classes", async () => {
  setup("INSTRUCTOR", {
    "/instructors/me/classes": [session], "/instructors/me/availability": [],
  });
  expect(await screen.findByText("4 / 10 booked")).toBeInTheDocument();
});

test("receptionist sees pending payments", async () => {
  setup("RECEPTIONIST", { "/members": [], "/payments": [payment] });
  expect(await screen.findByText("Ana Ruiz")).toBeInTheDocument();
});

test("gym owner sees the statistics slot and can assign an instructor", async () => {
  setup("GYM_OWNER", { "/class-sessions": [session], "/members": [], "/instructors": [] });
  expect(screen.getByRole("heading", { name: "Centre statistics" })).toBeInTheDocument();
  expect(await screen.findByRole("link", { name: "Assign" }))
    .toHaveAttribute("href", "/manage-classes/1/substitute");
});

test("a failed request does not break the rest of the dashboard", async () => {
  setup("ADMIN", {
    "/members": 500, "/instructors": [{ id: 1 }, { id: 2 }], "/class-sessions": [],
  });
  expect(await screen.findByText("Unavailable")).toBeInTheDocument();
  expect(await screen.findByText("2")).toBeInTheDocument();
  expect(screen.queryByRole("link", { name: /create/i })).not.toBeInTheDocument();
});
