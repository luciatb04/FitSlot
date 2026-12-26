import { http, HttpResponse } from "msw";
import { server } from "../mocks/server";
import { render, screen } from "../test-utils";
import UserProfile from "./UserProfile";

describe("UserProfile", () => {
  test("shows only the information that applies to an instructor", async () => {
    server.use(http.get("*/api/v1/profile/me", () => HttpResponse.json({
      username: "instructor1", role: "INSTRUCTOR", name: "James Carter",
      email: "instructor1@fitslot.example.com", city: "Sevilla", gyms: ["FitSlot"],
    })));
    render(<UserProfile />);
    for (const text of ["James Carter", "instructor1@fitslot.example.com", "Instructor", "Sevilla", "FitSlot"]) {
      expect(await screen.findByText(text)).toBeInTheDocument();
    }
    expect(screen.queryByText("Phone")).not.toBeInTheDocument();
  });

  test("shows an error when the profile cannot be loaded", async () => {
    server.use(http.get("*/api/v1/profile/me", () => new HttpResponse(null, { status: 500 })));
    render(<UserProfile />);
    expect(await screen.findByRole("alert")).toHaveTextContent("could not be loaded");
  });
});
