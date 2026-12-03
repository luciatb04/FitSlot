import { render, screen } from "@testing-library/react";
import { http, HttpResponse } from "msw";
import { MemoryRouter } from "react-router-dom";
import { server } from "./mocks/server";
import tokenService from "./services/token.service";
import App from "./App";

describe("App receptionist membership route", () => {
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
    expect(await screen.findByLabelText("Member")).toBeInTheDocument();
    expect(screen.getByLabelText("Membership type")).toBeInTheDocument();
    expect(
      screen.getByLabelText("Subscription start date"),
    ).toBeInTheDocument();
  });
});
