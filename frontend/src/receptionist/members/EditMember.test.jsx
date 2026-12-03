import { delay, http, HttpResponse } from "msw";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import userEvent from "@testing-library/user-event";
import { render, screen } from "@testing-library/react";
import { server } from "../../mocks/server";
import EditMember from "./EditMember";

const member = {
  id: 4,
  firstName: "Ada",
  lastName: "Lovelace",
  email: "ada@example.com",
  telephone: "123456789"
};

function mockMember() {
  server.use(
    http.get("*/api/v1/members/:id", () => HttpResponse.json(member))
  );
}

function renderMemberProfile(readOnly = false) {
  return render(
    <MemoryRouter initialEntries={["/members/4/edit"]}>
      <Routes>
        <Route
          path="/members/:id/edit"
          element={<EditMember readOnly={readOnly} />}
        />
      </Routes>
    </MemoryRouter>
  );
}

describe("EditMember remaining passes", () => {
  test("displays the current remaining and total passes in the member profile", async () => {
    mockMember();
    let requestedUrl;
    server.use(
      http.get("*/api/v1/members/:id/remaining-passes", ({ request }) => {
        requestedUrl = new URL(request.url).pathname;
        return HttpResponse.json({
          memberId: 4,
          subscriptionId: 20,
          tierName: "10 Entries",
          totalPasses: 10,
          remainingPasses: 6
        });
      })
    );

    renderMemberProfile();

    expect(await screen.findByText("6 of 10 passes remaining")).toBeInTheDocument();
    expect(requestedUrl).toBe("/api/v1/members/4/remaining-passes");
    expect(screen.getByLabelText(/First name/i)).toBeEnabled();
  });

  test("shows a loading state while the pass balance is being retrieved", async () => {
    mockMember();
    server.use(
      http.get("*/api/v1/members/:id/remaining-passes", async () => {
        await delay(50);
        return HttpResponse.json({
          memberId: 4,
          subscriptionId: 20,
          tierName: "10 Entries",
          totalPasses: 10,
          remainingPasses: 6
        });
      })
    );

    renderMemberProfile();

    expect(await screen.findByText("Loading remaining passes...")).toBeInTheDocument();
    expect(await screen.findByText("6 of 10 passes remaining")).toBeInTheDocument();
  });

  test("warns when a pay-per-visit member has used all passes", async () => {
    mockMember();
    server.use(
      http.get("*/api/v1/members/:id/remaining-passes", () => HttpResponse.json({
        memberId: 4,
        subscriptionId: 20,
        tierName: "10 Entries",
        totalPasses: 10,
        remainingPasses: 0
      }))
    );

    renderMemberProfile();

    expect(await screen.findByRole("alert"))
      .toHaveTextContent("No passes remain on this subscription.");
  });

  test("explains when a member has no current pay-per-visit subscription", async () => {
    mockMember();
    server.use(
      http.get(
        "*/api/v1/members/:id/remaining-passes",
        () => HttpResponse.json(
          { message: "Member does not have an active pay-per-visit subscription" },
          { status: 409 }
        )
      )
    );

    renderMemberProfile();

    expect(await screen.findByText(
      "This member does not have an active pay-per-visit subscription."
    )).toBeInTheDocument();
  });

  test("provides a retry when the remaining-passes request fails", async () => {
    mockMember();
    let attempts = 0;
    server.use(
      http.get("*/api/v1/members/:id/remaining-passes", () => {
        attempts += 1;
        return attempts === 1
          ? HttpResponse.json({ message: "Unavailable" }, { status: 500 })
          : HttpResponse.json({
              memberId: 4,
              subscriptionId: 20,
              tierName: "10 Entries",
              totalPasses: 10,
              remainingPasses: 4
            });
      })
    );

    const user = userEvent.setup();
    renderMemberProfile(true);

    expect(await screen.findByRole("alert"))
      .toHaveTextContent("Remaining passes could not be loaded.");
    await user.click(screen.getByRole("button", { name: "Retry" }));

    expect(await screen.findByText("4 of 10 passes remaining")).toBeInTheDocument();
    expect(screen.getByLabelText(/First name/i)).toBeDisabled();
    expect(screen.queryByRole("button", { name: "Save changes" })).not.toBeInTheDocument();
  });
});
