import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { afterEach, vi } from "vitest";
import { server } from "../mocks/server";
import api from "../services/api";
import MemberMembership from "./MemberMembership";

afterEach(() => {
  vi.restoreAllMocks();
});

function formatLocalDate(date) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
}

function addDays(dateString, days) {
  const date = new Date(`${dateString}T12:00:00`);
  date.setDate(date.getDate() + days);
  return formatLocalDate(date);
}

const today = formatLocalDate(new Date());
const freezeEndDate = addDays(today, 2);

const activeMembership = {
  subscriptionId: 42,
  tierName: "Monthly",
  status: "ACTIVE",
  startDate: addDays(today, -15),
  endDate: addDays(today, 30),
  frozenDaysUsed: 0,
  remainingFreezeDays: 30,
  freezePeriod: null
};

function mockMembership(data = activeMembership) {
  server.use(
    http.get("*/api/v1/members/me/membership", () => HttpResponse.json(data))
  );
}

describe("MemberMembership", () => {
  test("submits a freeze with dates and an injury certificate, then displays frozen status", async () => {
    mockMembership();
    let freezeRequest;
    let requestConfig;
    vi.spyOn(api, "post").mockImplementation(async (url, request, config) => {
      expect(url).toBe("/members/me/membership/freezes");
      freezeRequest = request;
      requestConfig = config;
      return {
        data: {
          ...activeMembership,
          status: "FROZEN",
          endDate: addDays(activeMembership.endDate, 3),
          frozenDaysUsed: 3,
          remainingFreezeDays: 27,
          freezePeriod: {
            id: 8,
            startDate: today,
            endDate: freezeEndDate
          }
        }
      };
    });
    const user = userEvent.setup();
    render(<MemberMembership />);

    expect(await screen.findByText("Monthly")).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Freeze Membership" }));
    fireEvent.change(screen.getByLabelText("Freeze start date"), {
      target: { value: today }
    });
    const endDate = screen.getByLabelText("Freeze end date");
    fireEvent.change(endDate, { target: { value: freezeEndDate } });
    const pdf = new File(["%PDF-1.4 test"], "injury.pdf", { type: "application/pdf" });
    const certificateInput = screen.getByLabelText(/Injury certificate/);
    await user.upload(certificateInput, pdf);
    expect(certificateInput.files).toHaveLength(1);
    expect(screen.getByRole("button", { name: "Submit freeze request" })).toBeEnabled();
    await user.click(screen.getByRole("button", { name: "Submit freeze request" }));

    expect(await screen.findByText("Frozen")).toBeInTheDocument();
    expect(await screen.findByText("Your membership freeze was registered successfully."))
      .toHaveTextContent("Your membership freeze was registered successfully.");
    expect(freezeRequest.get("subscriptionId")).toBe("42");
    expect(freezeRequest.get("startDate")).toMatch(/^\d{4}-\d{2}-\d{2}$/);
    expect(freezeRequest.get("endDate")).toBe(freezeEndDate);
    expect(freezeRequest.get("injuryCertificate").name).toBe("injury.pdf");
    expect(requestConfig.headers["Content-Type"]).toBe("multipart/form-data");
    expect(screen.getByText("27", { selector: "dd" })).toBeInTheDocument();
  });

  test("accepts freeze dates after the membership end", async () => {
    mockMembership({ ...activeMembership, remainingFreezeDays: 0 });
    const user = userEvent.setup();
    render(<MemberMembership />);

    await user.click(await screen.findByRole("button", { name: "Freeze Membership" }));
    const start = screen.getByLabelText("Freeze start date");
    fireEvent.change(start, { target: { value: addDays(today, 400) } });
    expect(start).toBeValid();
    expect(start).toHaveAttribute("min", `${Number(today.slice(0, 4)) + 1}-01-01`);
    expect(screen.getByText(/will not extend it/)).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText("Freeze end date"), { target: { value: addDays(today, 405) } });
    const end = screen.getByLabelText("Freeze end date");
    expect(end).toBeValid();

    // At most 30 days, both included
    expect(end).toHaveAttribute("max", addDays(today, 429));
    fireEvent.change(end, { target: { value: addDays(today, 430) } });
    expect(end).toBeInvalid();
    fireEvent.change(start, { target: { value: addDays(today, 390) } });
    expect(end).toHaveValue("");
  });

  test("shows the frozen interval and does not offer a second freeze", async () => {
    mockMembership({
      ...activeMembership,
      status: "FROZEN",
      freezePeriod: {
        id: 8,
        startDate: today,
        endDate: addDays(today, 3)
      }
    });

    render(<MemberMembership />);

    expect(await screen.findByText("Frozen")).toBeInTheDocument();
    expect(screen.getByRole("status"))
      .toHaveTextContent(`frozen from ${today} through ${addDays(today, 3)}`);
    expect(screen.queryByRole("button", { name: "Freeze Membership" })).not.toBeInTheDocument();
  });

  test("displays remaining sessions for a pay-per-visit membership", async () => {
    mockMembership({
      ...activeMembership,
      tierName: "10 Entries",
      entryQuota: 10,
      remainingEntries: 4
    });

    render(<MemberMembership />);

    expect(await screen.findByText("10 Entries")).toBeInTheDocument();
    expect(screen.getByText("4 of 10")).toBeInTheDocument();
    expect(screen.getByText("Sessions remaining")).toBeInTheDocument();
  });

  test("displays expired status and does not allow an expired membership to be frozen", async () => {
    mockMembership({
      ...activeMembership,
      status: "EXPIRED",
      endDate: "2026-11-30"
    });

    render(<MemberMembership />);

    expect(await screen.findByText("Expired")).toBeInTheDocument();
    expect(screen.getByRole("status"))
      .toHaveTextContent("Your membership expired on 2026-11-30.");
    expect(screen.queryByRole("button", { name: "Freeze Membership" })).not.toBeInTheDocument();
  });

  test("keeps a legacy frozen membership unavailable when no period is recorded", async () => {
    mockMembership({
      ...activeMembership,
      status: "FROZEN"
    });

    render(<MemberMembership />);

    expect(await screen.findByText(
      "Your membership is currently frozen. Access is unavailable while it is frozen."
    )).toHaveAttribute("role", "status");
    expect(screen.queryByRole("button", { name: "Freeze Membership" })).not.toBeInTheDocument();
  });

  test("shows a scheduled freeze without allowing another request", async () => {
    mockMembership({
      ...activeMembership,
      freezePeriod: {
        id: 8,
        startDate: addDays(today, 7),
        endDate: addDays(today, 9)
      }
    });

    render(<MemberMembership />);

    expect(await screen.findByText(
      `Your membership freeze is scheduled from ${addDays(today, 7)} through ${addDays(today, 9)}.`
    )).toHaveAttribute("role", "status");
    expect(screen.queryByRole("button", { name: "Freeze Membership" })).not.toBeInTheDocument();
  });

  test("displays validation feedback when the annual limit is exceeded", async () => {
    mockMembership();
    vi.spyOn(api, "post").mockRejectedValue({
      response: {
        data: {
          message: `The annual limit of 30 freezing days would be exceeded for ${today.slice(0, 4)}`
        }
      }
    });
    const user = userEvent.setup();
    render(<MemberMembership />);

    await user.click(await screen.findByRole("button", { name: "Freeze Membership" }));
    fireEvent.change(screen.getByLabelText("Freeze start date"), {
      target: { value: today }
    });
    fireEvent.change(screen.getByLabelText("Freeze end date"), {
      target: { value: freezeEndDate }
    });
    const certificateInput = screen.getByLabelText(/Injury certificate/);
    await user.upload(
      certificateInput,
      new File(["%PDF-1.4 test"], "injury.pdf", { type: "application/pdf" })
    );
    expect(certificateInput.files).toHaveLength(1);
    await user.click(screen.getByRole("button", { name: "Submit freeze request" }));

    expect(await screen.findByRole("alert"))
      .toHaveTextContent("annual limit of 30 freezing days");
    expect(screen.queryByRole("status")).not.toBeInTheDocument();
  });
});
