import { Fragment, useEffect, useState } from "react";
import {
  cancelClass,
  getClassParticipants,
  getMyClasses,
} from "../../services/instructorClassService";
import "./InstructorClasses.css";

const STATUS_OPTIONS = [
  ["UPCOMING", "Upcoming"],
  ["IN_PROGRESS", "In progress"],
  ["COMPLETED", "Completed"],
  ["CANCELLED", "Cancelled"],
];

function getErrorMessage(error, resource = "classes") {
  const status = error.response?.status;

  if (status === 401) {
    return "Your session has expired. Please sign in again.";
  }

  if (status === 403) {
    return `You do not have permission to view these ${resource}.`;
  }

  return error.response?.data?.message
    || error.response?.data?.detail
    || `Unable to load your ${resource}. Please try again.`;
}

function getCancellationErrorMessage(error) {
  const status = error.response?.status;

  if (status === 401) {
    return "Your session has expired. Please sign in again.";
  }

  if (status === 403) {
    return "You do not have permission to cancel this class.";
  }

  return error.response?.data?.message
    || error.response?.data?.detail
    || "Unable to cancel this class. Please try again.";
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
  const [expandedClassId, setExpandedClassId] = useState(null);
  const [participants, setParticipants] = useState([]);
  const [participantsLoading, setParticipantsLoading] = useState(false);
  const [participantsError, setParticipantsError] = useState("");
  const [participantsReloadKey, setParticipantsReloadKey] = useState(0);
  const [cancellingClassId, setCancellingClassId] = useState(null);
  const [cancellationError, setCancellationError] = useState("");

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

  useEffect(() => {
    if (expandedClassId === null) {
      return undefined;
    }

    let active = true;

    async function loadParticipants() {
      setParticipantsLoading(true);
      setParticipantsError("");
      setParticipants([]);

      try {
        const data = await getClassParticipants(expandedClassId);

        if (active) {
          if (!Array.isArray(data)) {
            throw new Error("Invalid class participants response");
          }
          setParticipants(data);
        }
      } catch (requestError) {
        if (active) {
          setParticipantsError(
            getErrorMessage(requestError, "participants"),
          );
        }
      } finally {
        if (active) {
          setParticipantsLoading(false);
        }
      }
    }

    loadParticipants();

    return () => {
      active = false;
    };
  }, [expandedClassId, participantsReloadKey]);

  function resetFilters() {
    setDate("");
    setStatus("");
    setExpandedClassId(null);
  }

  function toggleParticipants(classSessionId) {
    setExpandedClassId((currentId) =>
      currentId === classSessionId ? null : classSessionId,
    );
  }

  async function handleCancelClass(classItem) {
    const confirmed = window.confirm(
      `Cancel ${classItem.name} on ${classItem.date}? Members with active bookings will be notified.`,
    );
    if (!confirmed) return;

    setCancellingClassId(classItem.id);
    setCancellationError("");
    try {
      await cancelClass(classItem.id);
      setExpandedClassId((currentId) =>
        currentId === classItem.id ? null : currentId,
      );
      setReloadKey((key) => key + 1);
    } catch (requestError) {
      setCancellationError(
        getCancellationErrorMessage(requestError),
      );
    } finally {
      setCancellingClassId(null);
    }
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
                  onChange={(event) => {
                    setDate(event.target.value);
                    setExpandedClassId(null);
                  }}
                />
              </div>

              <div className="instructor-classes-field">
                <label htmlFor="class-status-filter">Filter by status</label>
                <select
                  id="class-status-filter"
                  value={status}
                  onChange={(event) => {
                    setStatus(event.target.value);
                    setExpandedClassId(null);
                  }}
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

          {cancellationError && (
            <div className="instructor-classes-alert" role="alert">
              {cancellationError}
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
                    <th scope="col">Participants</th>
                    <th scope="col">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {classes.map((classItem) => {
                    const isExpanded =
                      expandedClassId === classItem.id;
                    const confirmedParticipants = participants.filter(
                      (participant) => participant.status === "CONFIRMED",
                    );
                    const waitingListParticipants = participants.filter(
                      (participant) => participant.status === "WAITING_LIST",
                    );

                    return (
                      <Fragment key={classItem.id}>
                        <tr>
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
                          <td>
                            <button
                              type="button"
                              className="instructor-classes-participants-toggle"
                              aria-expanded={isExpanded}
                              aria-controls={`class-participants-${classItem.id}`}
                              aria-label={`${isExpanded ? "Hide" : "View"} participants for ${classItem.name}`}
                              onClick={() => toggleParticipants(classItem.id)}
                            >
                              {isExpanded ? "Hide" : "View"}
                            </button>
                          </td>
                          <td>
                            {classItem.status === "UPCOMING" ? (
                              <button
                                type="button"
                                className="instructor-classes-cancel"
                                aria-label={`Cancel ${classItem.name}`}
                                onClick={() =>
                                  handleCancelClass(classItem)
                                }
                                disabled={
                                  cancellingClassId === classItem.id
                                }
                              >
                                {cancellingClassId === classItem.id
                                  ? "Cancelling..."
                                  : "Cancel class"}
                              </button>
                            ) : classItem.status === "CANCELLED" ? (
                              <span>Cancelled</span>
                            ) : (
                              "—"
                            )}
                          </td>
                        </tr>
                        {isExpanded && (
                          <tr key={`${classItem.id}-participants`}>
                            <td colSpan={9}>
                              <section
                                id={`class-participants-${classItem.id}`}
                                className="instructor-class-participants"
                                aria-label={`Participants for ${classItem.name}`}
                              >
                                <h3>Participants for {classItem.name}</h3>

                                {participantsLoading ? (
                                  <p role="status">Loading participants...</p>
                                ) : participantsError ? (
                                  <div role="alert">
                                    <span>{participantsError}</span>
                                    <button
                                      type="button"
                                      onClick={() =>
                                        setParticipantsReloadKey(
                                          (key) => key + 1,
                                        )
                                      }
                                    >
                                      Retry
                                    </button>
                                  </div>
                                ) : (
                                  <div className="instructor-class-participant-groups">
                                    <section aria-label="Confirmed participants">
                                      <h4>
                                        Confirmed participants
                                        {" "}
                                        ({confirmedParticipants.length})
                                      </h4>
                                      {confirmedParticipants.length === 0 ? (
                                        <p>No confirmed participants.</p>
                                      ) : (
                                        <ul>
                                          {confirmedParticipants.map(
                                            (participant) => (
                                              <li key={participant.reservationId}>
                                                {participant.firstName}{" "}
                                                {participant.lastName}
                                              </li>
                                            ),
                                          )}
                                        </ul>
                                      )}
                                    </section>

                                    <section aria-label="Waiting list">
                                      <h4>
                                        Waiting list
                                        {" "}
                                        ({waitingListParticipants.length})
                                      </h4>
                                      {waitingListParticipants.length === 0 ? (
                                        <p>No members on the waiting list.</p>
                                      ) : (
                                        <ol>
                                          {waitingListParticipants.map(
                                            (participant) => (
                                              <li key={participant.reservationId}>
                                                {participant.firstName}{" "}
                                                {participant.lastName}
                                              </li>
                                            ),
                                          )}
                                        </ol>
                                      )}
                                    </section>
                                  </div>
                                )}
                              </section>
                            </td>
                          </tr>
                        )}
                      </Fragment>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </section>
      </div>
    </main>
  );
}
