import { http, HttpResponse } from "msw";
import { server } from "../mocks/server";
import { render, screen, within } from "../test-utils";
import { beforeEach } from "vitest";
import userEvent from "@testing-library/user-event";
import MemberProfile from "./MemberProfile";

const validCertificate = {
  memberId: 12,
  issueDate: "2026-01-01",
  expiryDate: "2026-12-31",
  validity: "VALID"
};

const activeMembership = {
  subscriptionId: 42,
  tierName: "Monthly",
  status: "ACTIVE",
  startDate: "2026-11-15",
  endDate: "2026-12-31",
  frozenDaysUsed: 0,
  remainingFreezeDays: 30,
  freezePeriod: null,
  entryQuota: null,
  remainingEntries: null
};

beforeEach(() => {
  server.use(
    http.get("*/api/v1/members/me/membership", () => HttpResponse.json(activeMembership)),
    http.get("*/api/v1/members/me/medical-certificate", () => HttpResponse.json(validCertificate))
  );
});

describe("MemberProfile", () => {
  test("shows the member's valid certificate and expiration date", async () => {
    server.use(
      http.get("*/api/v1/members/me/medical-certificate", () => HttpResponse.json({
        memberId: 12,
        issueDate: "2026-01-01",
        expiryDate: "2026-12-31",
        validity: "VALID"
      }))
    );

    render(<MemberProfile />);

    expect(await screen.findByText("Valid")).toBeInTheDocument();
    const membershipSection = screen.getByRole("region", { name: "My membership" });
    expect(await screen.findByText("Monthly")).toBeInTheDocument();
    expect(membershipSection).toHaveTextContent("Active");
    expect(membershipSection).toHaveTextContent("2026-12-31");
    expect(membershipSection).not.toHaveTextContent("Sessions remaining");
    const certificateSection = screen.getByRole("region", { name: "Medical certificate" });
    expect(within(certificateSection).getByText("2026-12-31"))
      .toHaveAttribute("datetime", "2026-12-31");
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });

  test("shows membership status, expiration date, and remaining pay-per-visit sessions", async () => {
    server.use(
      http.get("*/api/v1/members/me/membership", () => HttpResponse.json({
        ...activeMembership,
        tierName: "10 Entries",
        entryQuota: 10,
        remainingEntries: 4
      }))
    );

    render(<MemberProfile />);

    const membershipSection = screen.getByRole("region", { name: "My membership" });
    expect(await screen.findByText("10 Entries")).toBeInTheDocument();
    expect(membershipSection).toHaveTextContent("Active");
    expect(membershipSection).toHaveTextContent("2026-12-31");
    expect(membershipSection).toHaveTextContent("4 of 10");
    expect(membershipSection).toHaveTextContent("Sessions remaining");
  });

  test("shows zero remaining sessions without treating it as missing data", async () => {
    server.use(
      http.get("*/api/v1/members/me/membership", () => HttpResponse.json({
        ...activeMembership,
        tierName: "10 Entries",
        entryQuota: 10,
        remainingEntries: 0
      }))
    );

    render(<MemberProfile />);

    const membershipSection = screen.getByRole("region", { name: "My membership" });
    expect(await screen.findByText("10 Entries")).toBeInTheDocument();
    expect(membershipSection).toHaveTextContent("0 of 10");
  });

  test.each([
    ["EXPIRED", "Expired"],
    ["FROZEN", "Frozen"]
  ])("shows %s membership status in the member profile", async (status, label) => {
    server.use(
      http.get("*/api/v1/members/me/membership", () => HttpResponse.json({
        ...activeMembership,
        status
      }))
    );

    render(<MemberProfile />);

    const membershipSection = screen.getByRole("region", { name: "My membership" });
    expect(await within(membershipSection).findByText(label)).toBeInTheDocument();
  });

  test.each([
    ["EXPIRED", "Expired", "Your medical certificate has expired."],
    ["MISSING", "Missing", "No medical certificate is registered for your account."]
  ])("warns when the certificate is %s", async (validity, status, warning) => {
    server.use(
      http.get("*/api/v1/members/me/medical-certificate", () => HttpResponse.json({
        memberId: 12,
        issueDate: null,
        expiryDate: validity === "EXPIRED" ? "2026-01-01" : null,
        validity
      }))
    );

    render(<MemberProfile />);

    expect(await screen.findByText(status)).toBeInTheDocument();
    expect(screen.getByRole("alert")).toHaveTextContent(warning);
  });

  test("shows an actionable error when certificate information cannot be loaded", async () => {
    server.use(
      http.get(
        "*/api/v1/members/me/medical-certificate",
        () => HttpResponse.json({ message: "Unavailable" }, { status: 500 })
      )
    );

    render(<MemberProfile />);

    expect(await screen.findByRole("alert"))
      .toHaveTextContent("Medical certificate information could not be loaded.");
    expect(screen.getByRole("button", { name: "Retry" })).toBeInTheDocument();
  });

  test("shows and retries a membership endpoint error", async () => {
    const user = userEvent.setup();
    let attempts = 0;
    server.use(
      http.get("*/api/v1/members/me/membership", () => {
        attempts += 1;
        return attempts === 1
          ? HttpResponse.json({ message: "Unavailable" }, { status: 500 })
          : HttpResponse.json(activeMembership);
      })
    );

    render(<MemberProfile />);

    expect(await screen.findByText("Unavailable")).toBeInTheDocument();
    await user.click(await screen.findByRole("button", { name: "Retry" }));

    expect(await screen.findByText("Monthly")).toBeInTheDocument();
  });

  test("explains when the signed-in account has no linked member profile", async () => {
    server.use(
      http.get(
        "*/api/v1/members/me/medical-certificate",
        () => HttpResponse.json({ message: "Member not found" }, { status: 404 })
      )
    );

    render(<MemberProfile />);

    expect(await screen.findByRole("alert"))
      .toHaveTextContent("No member profile is linked to this account. Please contact reception.");
  });
});
