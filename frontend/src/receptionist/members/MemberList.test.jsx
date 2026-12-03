import { http, HttpResponse } from "msw";
import { render, screen } from "../../test-utils";
import { server } from "../../mocks/server";
import MemberList from "./MemberList";

describe("MemberList", () => {
  test("offers member profiles in view-only mode for gym owners", async () => {
    server.use(
      http.get("*/api/v1/members", () => HttpResponse.json([
        {
          id: 4,
          firstName: "Ada",
          lastName: "Lovelace",
          email: "ada@example.com",
          telephone: null
        }
      ]))
    );

    render(<MemberList readOnly />);

    expect(await screen.findByRole("link", { name: "View" }))
      .toHaveAttribute("href", "/members/4/edit");
    expect(screen.queryByRole("link", { name: "Edit" })).not.toBeInTheDocument();
  });
});
