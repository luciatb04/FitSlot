import { useEffect, useState } from "react";
import { getMyClasses } from "../../services/instructorClassService";
import "./InstructorClasses.css";

const STATUS_OPTIONS = [
  ["UPCOMING", "Upcoming"],
  ["IN_PROGRESS", "In progress"],
  ["COMPLETED", "Completed"],
];

function getErrorMessage(error) {
  const status = error.response?.status;

  if (status === 401) {
    return "Your session has expired. Please sign in again.";
  }

  if (status === 403) {
    return "You do not have permission to view these classes.";
  }

  return error.response?.data?.message
    || "Unable to load your classes. Please try again.";
}

function formatTime(value) {
  return value?.slice(0, 5) || "--:--";
}

function formatRoom(value) {
  return value?.replaceAll("_", " ") || "Room not specified";
}

function formatStatus(value) {
  return STATUS_OPTIONS.find(([status]) => status === value)?.[1]
    || value?.replaceAll("_", " ")
    || "Unknown";
}

export default function InstructorClasses() {
  const [date, setDate] = useState("");
  const [status, setStatus] = useState("");
  const [classes, setClasses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let active = true;

    async function loadClasses() {
      setLoading(true);
      setError("");

      try {
        const data = await getMyClasses({ date, status });

        if (active) {
          if (!Array.isArray(data)) {
            throw new Error("Invalid instructor class list response");
          }
          setClasses(data);
        }
      } catch (requestError) {
        if (active) {
          setError(getErrorMessage(requestError));
          setClasses([]);
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    loadClasses();

    return () => {
      active = false;
    };
  }, [date, status, reloadKey]);

  function resetFilters() {
    setDate("");
    setStatus("");
  }

  return (
    <main className="instructor-classes-page">
      <div className="instructor-classes-container">
        <header className="instructor-classes-header">
          <div>
            <p className="instructor-classes-eyebrow">
              INSTRUCTOR / CLASSES
            </p>
            <h1>My Classes</h1>
            <p>Review your teaching schedule, bookings, and class locations.</p>
          </div>

          <button
            type="button"
            className="instructor-classes-button"
            onClick={() => setReloadKey((key) => key + 1)}
            disabled={loading}
          >
            Refresh
          </button>
        </header>

        <section className="instructor-classes-card">
          <div className="instructor-classes-toolbar">
            <div className="instructor-classes-filters">
              <div className="instructor-classes-field">
                <label htmlFor="class-date-filter">Filter by date</label>
                <input
                  id="class-date-filter"
                  type="date"
                  value={date}
                  onChange={(event) => setDate(event.target.value)}
                />
              </div>

              <div className="instructor-classes-field">
                <label htmlFor="class-status-filter">Filter by status</label>
                <select
                  id="class-status-filter"
                  value={status}
                  onChange={(event) => setStatus(event.target.value)}
                >
                  <option value="">All statuses</option>
                  {STATUS_OPTIONS.map(([value, label]) => (
                    <option key={value} value={value}>
                      {label}
                    </option>
                  ))}
                </select>
              </div>

              <button
                type="button"
                className="instructor-classes-reset"
                onClick={resetFilters}
                disabled={!date && !status}
              >
                Clear filters
              </button>
            </div>

            {!loading && !error && (
              <p className="instructor-classes-count" role="status">
                {classes.length} {classes.length === 1 ? "class" : "classes"}
              </p>
            )}
          </div>

          {error && (
            <div className="instructor-classes-alert" role="alert">
              <span>{error}</span>
              <button
                type="button"
                onClick={() => setReloadKey((key) => key + 1)}
                disabled={loading}
              >
                Retry
              </button>
            </div>
          )}

          {loading ? (
            <p className="instructor-classes-message" role="status">
              Loading your classes...
            </p>
          ) : error ? null : classes.length === 0 ? (
            <p className="instructor-classes-message">
              {date || status
                ? "No classes match these filters."
                : "You have no assigned classes yet."}
            </p>
          ) : (
            <div className="instructor-classes-table-scroll">
              <table className="instructor-classes-table">
                <caption className="instructor-classes-sr-only">
                  Classes assigned to you
                </caption>
                <thead>
                  <tr>
                    <th scope="col">Class</th>
                    <th scope="col">Date</th>
                    <th scope="col">Time</th>
                    <th scope="col">Location</th>
                    <th scope="col">Status</th>
                    <th scope="col">Bookings</th>
                    <th scope="col">Available</th>
                  </tr>
                </thead>
                <tbody>
                  {classes.map((classItem) => (
                    <tr key={classItem.id}>
                      <th scope="row">{classItem.name}</th>
                      <td>{classItem.date}</td>
                      <td>
                        {formatTime(classItem.startTime)}
                        {" – "}
                        {formatTime(classItem.endTime)}
                      </td>
                      <td>
                        <strong>{classItem.location?.gymName || "Gym not specified"}</strong>
                        <span className="instructor-classes-location-detail">
                          {classItem.location?.address || "Address not specified"}
                        </span>
                        <span className="instructor-classes-location-detail">
                          {formatRoom(classItem.location?.room)}
                        </span>
                      </td>
                      <td>
                        <span
                          className={`instructor-classes-status ${classItem.status?.toLowerCase() || "unknown"}`}
                        >
                          {formatStatus(classItem.status)}
                        </span>
                      </td>
                      <td>
                        {classItem.confirmedBookings ?? 0} confirmed
                        <span className="instructor-classes-location-detail">
                          {classItem.waitingListBookings ?? 0} waiting
                        </span>
                      </td>
                      <td>
                        {classItem.availableSpots ?? 0} / {classItem.capacity ?? 0}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      </div>
    </main>
  );
}
