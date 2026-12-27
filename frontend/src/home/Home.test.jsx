import { http, HttpResponse } from "msw";
import { render, screen } from "../test-utils";
import { server } from "../mocks/server";
import Home from "./index";

describe("Home", () => {
  test("shows membership prices to visitors", async () => {
    render(<Home />);
    expect(await screen.findByRole("heading", { name: "Standard" })).toBeInTheDocument();
    expect(screen.getByText("€30.00")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Member login" })).toHaveAttribute("href", "/login");
  });

  test("shows a message when prices cannot be loaded", async () => {
    server.use(http.get("*/api/membership-tiers", () => new HttpResponse(null, { status: 500 })));
    render(<Home />);
    expect(await screen.findByRole("alert")).toHaveTextContent("Prices are not available");
  });
});
