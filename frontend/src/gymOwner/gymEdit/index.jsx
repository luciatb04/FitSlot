import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { useApiData } from "../../dashboard/shared";
import api from "../../services/api";
import { CLOSING_TIME, OPENING_TIME } from "../../util/schedule";
import OwnerPage, { FormField } from "../OwnerPage";

export default function EditGym() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { data, loading } = useApiData(`/gyms/${id}`);
  const [gym, setGym] = useState(null);
  const [saving, setSaving] = useState(false);
  const [saveFailed, setSaveFailed] = useState(false);

  useEffect(() => setGym(data || null), [data]);

  function handleChange({ target: { name, value } }) {
    setGym((current) => ({ ...current, [name]: value }));
    setSaveFailed(false);
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setSaving(true);
    try {
      await api.put(`/gyms/${id}`, gym);
      navigate("/gyms");
    } catch {
      setSaveFailed(true);
      setSaving(false);
    }
  }

  const field = (name) => ({ name, value: gym[name] ?? "", onChange: handleChange, disabled: saving, required: true });

  return (
    <OwnerPage
      section="GYM"
      title="Edit gym"
      subtitle="Update the details of your gym."
      error={saveFailed
        ? "The gym could not be saved. Check the details and try again."
        : !loading && !data && "The gym could not be loaded."}
    >
      {loading && <p role="status">Loading gym...</p>}
      {gym && (
        <section className="fm-card">
          <form className="owner-form" onSubmit={handleSubmit}>
            <div className="class-form-grid">
              <FormField label="Name" {...field("name")} />
              <FormField label="Opening hours" id="hours" value={`${OPENING_TIME} – ${CLOSING_TIME}`} disabled readOnly />
              <FormField label="Phone number" type="tel" pattern="[0-9]{9}" title="9 digits" {...field("telephone")} />
              <FormField label="Email" type="email" {...field("email")} />
              <FormField label="Location" {...field("address")} />
            </div>
            <div className="class-form-actions">
              <Link className="fm-button fm-button-secondary" to="/gyms">Cancel</Link>
              <button className="fm-button fm-button-primary" type="submit" disabled={saving}>
                {saving ? "Saving..." : "Save changes"}
              </button>
            </div>
          </form>
        </section>
      )}
    </OwnerPage>
  );
}
