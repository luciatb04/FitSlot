import AppNavbar from "./AppNavbar";
import { render, screen, waitFor } from "./test-utils";
import { http, HttpResponse } from "msw";
import userEvent from "@testing-library/user-event";
import { server } from "./mocks/server";
import tokenService from "./services/token.service";

describe('AppNavbar', () => {

    test('renders public links correctly', () => {
        render(<AppNavbar />);
        const linkDocsElement = screen.getByRole('link', { name: 'Docs' });
        expect(linkDocsElement).toBeInTheDocument();

        const linkPlansElement = screen.getByRole('link', { name: 'Pricing Plans' });
        expect(linkPlansElement).toBeInTheDocument();

        const linkHomeElement = screen.getByRole('link', { name: 'logoFitSlot' });
        expect(linkHomeElement).toBeInTheDocument();
        expect(
            screen.queryByRole("button", { name: /Notifications/ }),
        ).not.toBeInTheDocument();
    });

    test('renders not user links correctly', () => {
        render(<AppNavbar />);
        const linkDocsElement = screen.getByRole('link', { name: 'Register' });
        expect(linkDocsElement).toBeInTheDocument();

        const linkPlansElement = screen.getByRole('link', { name: 'Login' });
        expect(linkPlansElement).toBeInTheDocument();
    });

    test("shows a member's notifications and updates the unread indicator", async () => {
        const token = `header.${btoa(
            JSON.stringify({
                authorities: ["MEMBER"],
                sub: "member",
            }),
        )}.signature`;
        vi.spyOn(tokenService, "getLocalAccessToken").mockReturnValue(token);
        server.use(
            http.get("*/api/v1/members/me/notifications", () =>
                HttpResponse.json([
                    {
                        id: 200,
                        className: "Yoga",
                        classDate: "2027-01-03",
                        classStartTime: "10:00:00",
                        message: "The instructor for Yoga has changed.",
                        createdAt: "2026-12-25T15:00:00",
                        read: false,
                    },
                ]),
            ),
            http.patch(
                "*/api/v1/members/me/notifications/200/read",
                () => new HttpResponse(null, { status: 204 }),
            ),
        );

        render(<AppNavbar />);
        const user = userEvent.setup();
        const bell = await screen.findByRole("button", {
            name: "Notifications, 1 unread",
        });
        await user.click(bell);

        expect(
            await screen.findByText(
                "The instructor for Yoga has changed.",
            ),
        ).toBeInTheDocument();
        await user.click(
            screen.getByRole("button", { name: "Mark as read" }),
        );

        expect(
            await screen.findByRole("button", { name: "Notifications" }),
        ).toBeInTheDocument();
        await waitFor(() => {
            expect(
                screen.queryByRole("status", { name: "1 new" }),
            ).not.toBeInTheDocument();
        });
    });

    test("does not show the notification bell to instructors", () => {
        const token = `header.${btoa(
            JSON.stringify({
                authorities: ["INSTRUCTOR"],
                sub: "instructor",
            }),
        )}.signature`;
        vi.spyOn(tokenService, "getLocalAccessToken").mockReturnValue(token);

        render(<AppNavbar />);

        expect(
            screen.queryByRole("button", { name: /Notifications/ }),
        ).not.toBeInTheDocument();
    });

});
