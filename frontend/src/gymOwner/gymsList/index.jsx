import { Link } from "react-router-dom";
import { useApiData } from "../../dashboard/shared";
import tokenService from "../../services/token.service";
import { CLOSING_TIME, OPENING_TIME } from "../../util/schedule";
import OwnerPage from "../OwnerPage";

export default function GymsList() {
  const { data: gyms, loading, error } = useApiData(`/gyms?userId=${tokenService.getUser()?.id}`);

  return (
    <OwnerPage
      section="GYM"
      title="My gym"
      subtitle="Contact details and opening hours."
      error={error && "The gym information could not be loaded."}
    >
      {loading && <p role="status">Loading gym...</p>}
      {gyms?.length === 0 && <p>There is no gym linked to your account.</p>}
      {gyms?.map((gym) => (
        <section className="fm-card" key={gym.id} aria-label={gym.name}>
          <div className="fm-card-top">
            <h2>{gym.name}</h2>
            <Link className="fm-button fm-button-edit" to={`/gyms/${gym.id}`}>Edit gym</Link>
          </div>
          <dl className="owner-details">
            <div><dt>Name</dt><dd>{gym.name}</dd></div>
            <div><dt>Opening hours</dt><dd>{OPENING_TIME} – {CLOSING_TIME}</dd></div>
            <div><dt>Phone number</dt><dd>{gym.telephone}</dd></div>
            <div><dt>Email</dt><dd>{gym.email || "Not provided"}</dd></div>
            <div><dt>Location</dt><dd>{gym.address}</dd></div>
          </dl>
        </section>
      ))}
    </OwnerPage>
  );
}
