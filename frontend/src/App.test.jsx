import { render, screen } from "@testing-library/react";
import { http, HttpResponse } from "msw";
import { MemoryRouter } from "react-router-dom";
import { server } from "./mocks/server";
import tokenService from "./services/token.service";
import App from "./App";

describe("App receptionist membership route", () => {
  test("returns to the public page when the stored token is malformed", async () => {
    localStorage.setItem("jwt", JSON.stringify("invalid-token"));

    render(
      <MemoryRouter initialEntries={["/"]}>
        <App />
      </MemoryRouter>,
    );

    expect(await screen.findByRole("heading", { name: "Standard" })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Login" })).toBeInTheDocument();
    expect(localStorage.getItem("jwt")).toBeNull();
  });

  test("opens the renewal form from the receptionist membership route", async () => {
    const token = `header.${btoa(
      JSON.stringify({
        authorities: ["RECEPTIONIST"],
        sub: "receptionist",
      }),
    )}.signature`;
    vi.spyOn(tokenService, "getLocalAccessToken").mockReturnValue(token);
    server.use(
      http.get("*/api/v1/auth/validate", () => HttpResponse.json(true)),
      http.get("*/api/v1/members", () =>
        HttpResponse.json([
          {
            id: 21,
            firstName: "Ada",
            lastName: "Lovelace",
            email: "ada@example.com",
          },
        ]),
      ),
      http.get("*/api/membership-tiers", () =>
        HttpResponse.json([
          {
            id: 4,
            name: "Monthly",
            price: 35,
            durationDays: 30,
            entryQuota: null,
          },
        ]),
      ),
    );

    render(
      <MemoryRouter initialEntries={["/reception-memberships"]}>
        <App />
      </MemoryRouter>,
    );

    expect(
      await screen.findByRole("heading", {
        name: "Membership renewal and payments",
      }),
    ).toBeInTheDocument();
    expect(
      await screen.findByLabelText("Search members"),
    ).toBeInTheDocument();
  });
});

describe("App instructor classes route", () => {
  test("opens the instructor's classes from the instructor route", async () => {
    const token = `header.${btoa(
      JSON.stringify({
        authorities: ["INSTRUCTOR"],
        sub: "instructor",
      }),
    )}.signature`;
    vi.spyOn(tokenService, "getLocalAccessToken").mockReturnValue(token);
    server.use(
      http.get("*/api/v1/auth/validate", () => HttpResponse.json(true)),
      http.get("*/api/v1/instructors/me/classes", () =>
        HttpResponse.json([]),
      ),
    );

    render(
      <MemoryRouter initialEntries={["/myClasses"]}>
        <App />
      </MemoryRouter>,
    );

    expect(
      await screen.findByRole("heading", { name: "My Classes" }),
    ).toBeInTheDocument();
    expect(
      await screen.findByText("You have no assigned classes yet."),
    ).toBeInTheDocument();
  });
});

describe("App member questions route", () => {
  test("opens question history for members", async () => {
    const token = `header.${btoa(
      JSON.stringify({
        authorities: ["MEMBER"],
        sub: "member",
      }),
    )}.signature`;
    vi.spyOn(tokenService, "getLocalAccessToken").mockReturnValue(token);
    server.use(
      http.get("*/api/v1/auth/validate", () => HttpResponse.json(true)),
      http.get("*/api/v1/members/me/questions", () =>
        HttpResponse.json([]),
      ),
      http.get("*/api/v1/members/me/notifications", () =>
        HttpResponse.json([]),
      ),
    );

    render(
      <MemoryRouter initialEntries={["/my-questions"]}>
        <App />
      </MemoryRouter>,
    );
    expect(screen.getByRole("link", { name: "logoFitSlot" })).toHaveAttribute("href", "/dashboard");

    expect(
      await screen.findByRole("heading", { name: "Ask the gym" }),
    ).toBeInTheDocument();
    expect(
      await screen.findByRole("link", { name: "My Questions" }),
    ).toHaveAttribute("href", "/my-questions");
  });

  test("opens the dashboard instead of the landing page when signed in", async () => {
    const token = `header.${btoa(JSON.stringify({ authorities: [], sub: "someone" }))}.signature`;
    vi.spyOn(tokenService, "getLocalAccessToken").mockReturnValue(token);
    server.use(http.get("*/api/v1/auth/validate", () => HttpResponse.json(true)));

    render(
      <MemoryRouter initialEntries={["/"]}>
        <App />
      </MemoryRouter>,
    );

    expect(await screen.findByRole("heading", { name: "Welcome, someone" })).toBeInTheDocument();
  });
});

describe("App receptionist member questions route", () => {
  test("opens the inquiry queue for receptionists", async () => {
    const token = `header.${btoa(
      JSON.stringify({
        authorities: ["RECEPTIONIST"],
        sub: "receptionist1",
      }),
    )}.signature`;
    vi.spyOn(tokenService, "getLocalAccessToken").mockReturnValue(token);
    server.use(
      http.get("*/api/v1/auth/validate", () => HttpResponse.json(true)),
      http.get("*/api/v1/receptionist/member-questions", () =>
        HttpResponse.json([]),
      ),
    );

    render(
      <MemoryRouter initialEntries={["/member-questions"]}>
        <App />
      </MemoryRouter>,
    );

    expect(
      await screen.findByRole("heading", { name: "Member inquiries" }),
    ).toBeInTheDocument();
    expect(
      await screen.findByRole("link", { name: "Member questions" }),
    ).toHaveAttribute("href", "/member-questions");
  });
});
