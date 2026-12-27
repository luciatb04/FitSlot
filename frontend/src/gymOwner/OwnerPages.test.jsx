import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { server } from "../mocks/server";
import tokenService from "../services/token.service";
import EditGym from "./gymEdit";
import GymsList from "./gymsList";
import InstructorEdit from "./instructors/InstructorEditGymOwner";
import InstructorList from "./instructors/InstructorListGymOwner";

const gym = { id: 1, name: "FitSlot", address: "Av. Palmera, 26", telephone: "955684230", email: "info@fitslot.example.com", plan: "PLATINUM" };
const instructor = { id: 3, firstName: "Linda", lastName: "Douglas", city: "Sevilla", gym, user: { username: "instructor3" } };

function renderAt(path) {
  render(
    <MemoryRouter initialEntries={[path]}>
      <Routes>
        <Route path="/gyms" element={<GymsList />} />
        <Route path="/gyms/:id" element={<EditGym />} />
        <Route path="/instructors" element={<InstructorList />} />
        <Route path="/instructors/:id" element={<InstructorEdit />} />
      </Routes>
    </MemoryRouter>
  );
  return userEvent.setup();
}

describe("gym owner pages", () => {
  let saved;
  beforeEach(() => {
    saved = undefined;
    vi.spyOn(tokenService, "getUser").mockReturnValue({ id: 2 });
    const save = async ({ request }) => {
      saved = await request.json();
      return HttpResponse.json(saved);
    };
    server.use(
      http.get("*/api/v1/gyms/instructors", () => HttpResponse.json([instructor])),
      http.get("*/api/v1/gyms", () => HttpResponse.json([gym])),
      http.get("*/api/v1/gyms/1", () => HttpResponse.json(gym)),
      http.put("*/api/v1/gyms/1", save),
      http.get("*/api/v1/instructors/3", () => HttpResponse.json(instructor)),
      http.put("*/api/v1/instructors/3", save),
      http.post("*/api/v1/instructors", save),
      http.delete("*/api/v1/instructors/3", () => HttpResponse.json({}))
    );
  });

  test("shows the gym and edits only its details", async () => {
    const user = renderAt("/gyms");
    for (const text of ["08:00 – 20:00", "955684230", "info@fitslot.example.com", "Av. Palmera, 26"]) {
      expect(await screen.findByText(text)).toBeInTheDocument();
    }
    expect(screen.queryByText(/add gym|delete/i)).not.toBeInTheDocument();

    await user.click(screen.getByRole("link", { name: "Edit gym" }));
    const email = await screen.findByLabelText("Email");
    expect(screen.getByLabelText("Opening hours")).toBeDisabled();
    expect(screen.queryByText(/plan/i)).not.toBeInTheDocument();
    await user.clear(email);
    await user.type(email, "new@fitslot.example.com");
    await user.click(screen.getByRole("button", { name: "Save changes" }));

    expect(await screen.findByRole("heading", { name: "My gym" })).toBeInTheDocument();
    expect(saved.email).toBe("new@fitslot.example.com");
  });

  test("adds an instructor with their own account", async () => {
    const user = renderAt("/instructors");
    await user.click(await screen.findByRole("link", { name: "Add instructor" }));
    await waitFor(() => expect(screen.getByLabelText("Gym")).toHaveValue("1"));
    const values = {
      "First name": "Ana", "Last name": "Ruiz", City: "Sevilla", Email: "ana@example.com",
      Username: "ana", "Password (at least 8 characters)": "Password123!"
    };
    for (const [label, value] of Object.entries(values)) {
      await user.type(screen.getByLabelText(label), value);
    }
    await user.click(screen.getByRole("button", { name: "Save" }));

    expect(await screen.findByRole("heading", { name: "Instructors" })).toBeInTheDocument();
    expect(saved).toEqual({
      firstName: "Ana", lastName: "Ruiz", city: "Sevilla", email: "ana@example.com",
      username: "ana", password: "Password123!", gymId: 1
    });
  });

  test("edits and deletes an instructor", async () => {
    vi.spyOn(window, "confirm").mockReturnValue(true);
    const user = renderAt("/instructors");
    await user.click(await screen.findByRole("link", { name: "Edit Linda Douglas" }));
    const city = await screen.findByLabelText("City");
    await user.clear(city);
    await user.type(city, "Badajoz");
    await user.click(screen.getByRole("button", { name: "Save" }));

    await user.click(await screen.findByRole("button", { name: "Delete Linda Douglas" }));
    expect(await screen.findByText("There are no instructors yet.")).toBeInTheDocument();
    expect(saved).toMatchObject({ city: "Badajoz", gym: { id: 1 } });
  });
});
