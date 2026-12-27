import { useState } from "react";
import { Link } from "react-router-dom";
import { useApiData } from "../../dashboard/shared";
import api from "../../services/api";
import tokenService from "../../services/token.service";
import OwnerPage from "../OwnerPage";

export default function InstructorListGymOwner() {
  const { data, loading, error } = useApiData(`/gyms/instructors?userId=${tokenService.getUser()?.id}`);
  const [deletedIds, setDeletedIds] = useState([]);
  const [deleteError, setDeleteError] = useState("");

  const instructors = (data ?? [])
    .filter(({ id }) => !deletedIds.includes(id))
    .sort((a, b) => `${a.lastName} ${a.firstName}`.localeCompare(`${b.lastName} ${b.firstName}`));

  async function handleDelete({ id, firstName, lastName }) {
    if (!window.confirm(`Are you sure you want to delete ${firstName} ${lastName}?`)) return;
    setDeleteError("");
    try {
      await api.delete(`/instructors/${id}`);
      setDeletedIds((current) => [...current, id]);
    } catch {
      setDeleteError(`${firstName} ${lastName} could not be deleted.`);
    }
  }

  return (
    <OwnerPage
      section="INSTRUCTORS"
      title="Instructors"
      subtitle="View and manage the instructors of your gym."
      action={<Link className="fm-button fm-button-primary" to="/instructors/new">Add instructor</Link>}
      error={error ? "The instructors could not be loaded." : deleteError}
    >
      <section className="fm-card" aria-label="Instructors">
        {loading ? (
          <p className="fm-empty" role="status">Loading instructors...</p>
        ) : instructors.length === 0 ? (
          !error && <p className="fm-empty">There are no instructors yet.</p>
        ) : (
          <div className="fm-table-scroll">
            <table className="fm-table">
              <thead>
                <tr>
                  <th scope="col">Name</th>
                  <th scope="col">City</th>
                  <th scope="col">Gym</th>
                  <th scope="col">Username</th>
                  <th scope="col">Actions</th>
                </tr>
              </thead>
              <tbody>
                {instructors.map((instructor) => (
                  <tr key={instructor.id}>
                    <td className="fm-person-name">{instructor.firstName} {instructor.lastName}</td>
                    <td>{instructor.city}</td>
                    <td>{instructor.gym?.name}</td>
                    <td>{instructor.user?.username}</td>
                    <td>
                      <div className="owner-actions">
                        <Link
                          className="fm-button fm-button-edit"
                          to={`/instructors/${instructor.id}`}
                          aria-label={`Edit ${instructor.firstName} ${instructor.lastName}`}
                        >
                          Edit
                        </Link>
                        <button
                          className="fm-button class-button-delete"
                          type="button"
                          onClick={() => handleDelete(instructor)}
                          aria-label={`Delete ${instructor.firstName} ${instructor.lastName}`}
                        >
                          Delete
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </OwnerPage>
  );
}
