import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { server } from "../../mocks/server";
import { render, screen, waitFor, within } from "../../test-utils";
import InstructorAvailability from "./InstructorAvailability";

const optionsOf = (label) =>
  within(screen.getByLabelText(label)).getAllByRole("option").map(({ value }) => value).filter(Boolean);

async function renderPage(slots = []) {
  server.use(http.get("*/api/v1/instructors/me/availability", () => HttpResponse.json(slots)));
  const user = userEvent.setup();
  render(<InstructorAvailability />);
  await waitFor(() => expect(screen.getByLabelText("Start time")).toBeEnabled());
  return user;
}

describe("InstructorAvailability", () => {
  // Wednesday 6 January 2027, 12:05
  beforeEach(() => {
    vi.useFakeTimers({ toFake: ["Date"], now: new Date(2027, 0, 6, 12, 5) });
  });
  afterEach(() => vi.useRealTimers());

  test("only offers opening hours, with the end after the start", async () => {
    const user = await renderPage();
    expect(optionsOf("Start time")[0]).toBe("08:00");
    expect(optionsOf("Start time").at(-1)).toBe("19:45");
    expect(optionsOf("End time").at(-1)).toBe("20:00");

    await user.selectOptions(screen.getByLabelText("Start time"), "10:00");
    expect(optionsOf("End time")[0]).toBe("10:15");
    await user.selectOptions(screen.getByLabelText("End time"), "12:00");
    expect(optionsOf("Start time").at(-1)).toBe("11:45");
  });

  test("does not offer past times or past days", async () => {
    const user = await renderPage([
      { id: 1, date: "2027-01-05", startTime: "10:00:00", endTime: "11:00:00" },
    ]);
    await user.click(screen.getByRole("button", { name: /Previous/ }));
    await waitFor(() => expect(screen.getByLabelText("Start time")).toBeEnabled());
    expect(optionsOf("Start time")[0]).toBe("12:15");

    await user.click(screen.getByRole("button", { name: /^Tue/ }));
    expect(screen.queryByLabelText("Start time")).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Edit" })).not.toBeInTheDocument();
    expect(screen.getByText(/no longer available/)).toBeInTheDocument();
  });
});
