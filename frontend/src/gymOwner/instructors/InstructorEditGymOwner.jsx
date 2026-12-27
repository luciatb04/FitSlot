import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { useApiData } from "../../dashboard/shared";
import api from "../../services/api";
import tokenService from "../../services/token.service";
import OwnerPage, { FormField } from "../OwnerPage";

const EMPTY_INSTRUCTOR = {
  firstName: "", lastName: "", city: "", email: "", username: "", password: "", gymId: ""
};

export default function InstructorEditGymOwner() {
  const { id } = useParams();
  const isNew = id === "new";
  const navigate = useNavigate();
  const { data: gyms } = useApiData(`/gyms?userId=${tokenService.getUser()?.id}`);
  const [instructor, setInstructor] = useState(isNew ? EMPTY_INSTRUCTOR : null);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    if (isNew) return undefined;
    let active = true;
    api.get(`/instructors/${id}`)
      .then(({ data }) => active && setInstructor(data))
      .catch(() => active && setError("The instructor could not be loaded."));
    return () => {
      active = false;
    };
  }, [id, isNew]);

  function handleChange({ target: { name, value } }) {
    setInstructor((current) => ({ ...current, [name]: value }));
    setError("");
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setSaving(true);
    try {
      if (isNew) await api.post("/instructors", { ...instructor, gymId: Number(gymId) });
      else await api.put(`/instructors/${id}`, instructor);
      navigate("/instructors");
    } catch (requestError) {
      setError(requestError.response?.data?.message || "The instructor could not be saved.");
      setSaving(false);
    }
  }

  // With a single gym there is nothing to choose
  const gymId = instructor?.gymId || (gyms?.length === 1 ? gyms[0].id : "");

  const field = (name) => ({ name, value: instructor[name] ?? "", onChange: handleChange, disabled: saving, required: true });

  return (
    <OwnerPage
      section="INSTRUCTORS"
      title={isNew ? "Add instructor" : "Edit instructor"}
      subtitle={isNew
        ? "Enter their details and the account they will sign in with."
        : "Personal details of the instructor."}
      error={error}
    >
      {!instructor && !error && <p role="status">Loading instructor...</p>}
      {instructor && (
        <section className="fm-card">
          <form className="owner-form" onSubmit={handleSubmit}>
            <div className="class-form-grid">
              <FormField label="First name" {...field("firstName")} />
              <FormField label="Last name" {...field("lastName")} />
              <FormField label="City" {...field("city")} />
              {isNew && (
                <>
                  <div className="class-form-field">
                    <label htmlFor="gymId">Gym</label>
                    <select id="gymId" name="gymId" value={gymId} onChange={handleChange} disabled={saving} required>
                      <option value="">Select a gym</option>
                      {gyms?.map((gym) => <option key={gym.id} value={gym.id}>{gym.name}</option>)}
                    </select>
                  </div>
                  <FormField label="Email" type="email" {...field("email")} />
                  <FormField label="Username" autoComplete="off" {...field("username")} />
                  <FormField
                    label="Password (at least 8 characters)"
                    type="password"
                    autoComplete="new-password"
                    minLength={8}
                    maxLength={72}
                    {...field("password")}
                  />
                </>
              )}
            </div>
            <div className="class-form-actions">
              <Link className="fm-button fm-button-secondary" to="/instructors">Cancel</Link>
              <button className="fm-button fm-button-primary" type="submit" disabled={saving}>
                {saving ? "Saving..." : "Save"}
              </button>
            </div>
          </form>
        </section>
      )}
    </OwnerPage>
  );
}
