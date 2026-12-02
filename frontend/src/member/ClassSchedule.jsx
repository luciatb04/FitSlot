
import React, { useEffect, useMemo, useRef, useState } from "react";
import tokenService from "../services/token.service";
import "./ClassSchedule.css";

function getToday() {
  const today = new Date();

  const year = today.getFullYear();
  const month = String(today.getMonth() + 1).padStart(2, "0");
  const day = String(today.getDate()).padStart(2, "0");

  return `${year}-${month}-${day}`;
}

function formatDate(dateString) {
  if (!dateString) return "Date not available";

  const [year, month, day] = dateString.split("-").map(Number);
  const date = new Date(year, month - 1, day);

  return date.toLocaleDateString("en-GB", {
    weekday: "long",
    day: "numeric",
    month: "long",
    year: "numeric",
  });
}

function formatTime(time) {
  return time ? time.substring(0, 5) : "--:--";
}

function formatRoom(room) {
  if (!room) return "Not assigned";

  return room
    .replaceAll("_", " ")
    .toLowerCase()
    .replace(/\b\w/g, (letter) => letter.toUpperCase());
}

// Check whether the class has already started
function hasClassStarted(session) {
  if (!session.date || !session.startTime) {
    return true;
  }

  const start = new Date(
    `${session.date}T${session.startTime}`
  );

  return Number.isNaN(start.getTime()) || start <= new Date();
}

// Check whether a confirmed booking is cancelled
// less than two hours before the class
function isLateCancellation(session, reservationStatus) {
  if (reservationStatus !== "CONFIRMED") {
    return false;
  }

  const start = new Date(
    `${session.date}T${session.startTime}`
  );

  const remainingMilliseconds =
    start.getTime() - Date.now();

  return (
    remainingMilliseconds > 0 &&
    remainingMilliseconds < 2 * 60 * 60 * 1000
  );
}

// Retrieve an error message returned by the backend
async function getApiError(response, action) {
  let data;

  try {
    data = await response.json();
  } catch {
    data = null;
  }

  if (data?.message) {
    return data.message;
  }

  if (data?.detail) {
    return data.detail;
  }

  switch (response.status) {
    case 401:
      return "Your session has expired. Please log in again.";

    case 403:
      return `You do not have permission to ${action}.`;

    case 404:
      return "The class or reservation could not be found.";

    case 409:
      return `Unable to ${action}. Please refresh the schedule and try again.`;

    default:
      return `Failed to ${action} (${response.status}).`;
  }
}

export default function ClassSchedule() {
  const [classes, setClasses] = useState([]);
  const [selectedDate, setSelectedDate] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [refreshKey, setRefreshKey] = useState(0);

  // Reservation state
  const [reservations, setReservations] = useState({});
  const [bookingErrors, setBookingErrors] = useState({});
  const [cancellationMessages, setCancellationMessages] =
    useState({});

  // Current booking or cancellation operation
  const [activeOperation, setActiveOperation] =
    useState(null);

  const operationLock = useRef(false);

  const today = getToday();

  // Retrieve scheduled classes and member reservations
  useEffect(() => {
    const controller = new AbortController();

    async function fetchClasses() {
      setLoading(true);
      setError(null);

      try {
        const token = tokenService.getLocalAccessToken();

        if (!token) {
          throw new Error(
            "You must be logged in to view the class schedule."
          );
        }

        const headers = {
          Accept: "application/json",
          Authorization: `Bearer ${token}`,
        };

        // Retrieve class sessions and reservations
        const [classesResponse, reservationsResponse] =
          await Promise.all([
            fetch("/api/v1/class-sessions", {
              method: "GET",
              headers,
              signal: controller.signal,
            }),

            fetch(
              "/api/v1/class-sessions/reservations/me",
              {
                method: "GET",
                headers,
                signal: controller.signal,
              }
            ),
          ]);

        if (!classesResponse.ok) {
          throw new Error(
            await getApiError(
              classesResponse,
              "load the class schedule"
            )
          );
        }

        if (!reservationsResponse.ok) {
          throw new Error(
            await getApiError(
              reservationsResponse,
              "load your reservations"
            )
          );
        }

        const classesData = await classesResponse.json();

        const reservationsData =
          await reservationsResponse.json();

        if (!Array.isArray(classesData)) {
          throw new Error(
            "Invalid class schedule response"
          );
        }

        if (!Array.isArray(reservationsData)) {
          throw new Error(
            "Invalid reservations response"
          );
        }

        // Convert reservations into a map indexed by session ID
        const reservationMap = Object.fromEntries(
          reservationsData
            .filter(
              (reservation) =>
                reservation.status === "CONFIRMED" ||
                reservation.status === "WAITING_LIST"
            )
            .map((reservation) => [
              reservation.classSessionId,
              reservation.status,
            ])
        );

        if (!controller.signal.aborted) {
          setClasses(classesData);
          setReservations(reservationMap);
        }

      } catch (err) {
        if (
          err.name !== "AbortError" &&
          !controller.signal.aborted
        ) {
          setError(err.message);
        }

      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    fetchClasses();

    return () => controller.abort();
  }, [refreshKey]);

  // Display upcoming classes sorted by date and time
  const filteredClasses = useMemo(() => {
    return classes
      .filter((session) => {
        if (!session.date || session.date < today) {
          return false;
        }

        return (
          !selectedDate ||
          session.date === selectedDate
        );
      })
      .sort((a, b) => {
        const dateComparison =
          a.date.localeCompare(b.date);

        if (dateComparison !== 0) {
          return dateComparison;
        }

        return (a.startTime || "").localeCompare(
          b.startTime || ""
        );
      });
  }, [classes, selectedDate, today]);

  // Refresh classes and reservation statuses
  function refreshSchedule() {
    setRefreshKey((previous) => previous + 1);
  }

  // Book a class for the authenticated member
  async function bookClass(session) {
    const sessionId = session.id;

    if (
      operationLock.current ||
      loading ||
      reservations[sessionId] ||
      hasClassStarted(session)
    ) {
      return;
    }

    operationLock.current = true;

    setActiveOperation({
      sessionId,
      type: "BOOK",
    });

    setBookingErrors((previous) => ({
      ...previous,
      [sessionId]: null,
    }));

    setCancellationMessages((previous) => ({
      ...previous,
      [sessionId]: null,
    }));

    try {
      const token =
        tokenService.getLocalAccessToken();

      if (!token) {
        throw new Error(
          "You must be logged in to book a class."
        );
      }

      const response = await fetch(
        `/api/v1/class-sessions/${sessionId}/reservations`,
        {
          method: "POST",
          headers: {
            Accept: "application/json",
            Authorization: `Bearer ${token}`,
          },
        }
      );

      if (!response.ok) {
        throw new Error(
          await getApiError(response, "book the class")
        );
      }

      const reservation = await response.json();

      if (
        reservation.status !== "CONFIRMED" &&
        reservation.status !== "WAITING_LIST"
      ) {
        throw new Error(
          "Unexpected reservation status."
        );
      }

      // Update the reservation status
      setReservations((previous) => ({
        ...previous,
        [sessionId]: reservation.status,
      }));

      // Retrieve updated availability
      setLoading(true);
      refreshSchedule();

    } catch (err) {
      setBookingErrors((previous) => ({
        ...previous,
        [sessionId]: err.message,
      }));

    } finally {
      operationLock.current = false;
      setActiveOperation(null);
    }
  }

  // Cancel an existing reservation
  async function cancelClass(session) {
    const sessionId = session.id;

    const reservationStatus =
      reservations[sessionId];

    if (
      operationLock.current ||
      loading ||
      !reservationStatus ||
      hasClassStarted(session)
    ) {
      return;
    }

    const lateCancellation =
      isLateCancellation(
        session,
        reservationStatus
      );

    let confirmationMessage;

    if (reservationStatus === "WAITING_LIST") {
      confirmationMessage =
        `Are you sure you want to leave the waiting list for ${session.name}?`;
    } else {
      confirmationMessage =
        `Are you sure you want to cancel your reservation for ${session.name}?`;
    }

    // Display a warning for late cancellations
    if (lateCancellation) {
      confirmationMessage +=
        "\n\nWARNING: The class starts in less than two hours. " +
        "One entry may be deducted from your membership.";
    }

    // Ask the member to confirm the cancellation
    if (!window.confirm(confirmationMessage)) {
      return;
    }

    operationLock.current = true;

    setActiveOperation({
      sessionId,
      type: "CANCEL",
    });

    setBookingErrors((previous) => ({
      ...previous,
      [sessionId]: null,
    }));

    setCancellationMessages((previous) => ({
      ...previous,
      [sessionId]: null,
    }));

    try {
      const token =
        tokenService.getLocalAccessToken();

      if (!token) {
        throw new Error(
          "You must be logged in to cancel a reservation."
        );
      }

      const response = await fetch(
        `/api/v1/class-sessions/${sessionId}/reservations`,
        {
          method: "DELETE",
          headers: {
            Accept: "application/json",
            Authorization: `Bearer ${token}`,
          },
        }
      );

      if (!response.ok) {
        throw new Error(
          await getApiError(
            response,
            "cancel the reservation"
          )
        );
      }

      const result = await response.json();

      // Remove the cancelled reservation
      setReservations((previous) => {
        const updated = { ...previous };

        delete updated[sessionId];

        return updated;
      });

      // Display the result returned by the backend
      setCancellationMessages((previous) => ({
        ...previous,
        [sessionId]:
          result.message ||
          "Reservation cancelled successfully.",
      }));

      // Refresh class availability and reservations
      setLoading(true);
      refreshSchedule();

    } catch (err) {
      setBookingErrors((previous) => ({
        ...previous,
        [sessionId]: err.message,
      }));

    } finally {
      operationLock.current = false;
      setActiveOperation(null);
    }
  }

  return (
    <main className="class-schedule-container">

      <div className="class-schedule-header">
        <div>
          <h1>Class Schedule</h1>

          <p>
            Explore upcoming classes, check available
            spots and manage your reservations.
          </p>
        </div>

        <button
          type="button"
          className="class-schedule-refresh"
          onClick={refreshSchedule}
          disabled={
            loading || activeOperation !== null
          }
        >
          Refresh availability
        </button>
      </div>

      <div className="class-schedule-filters">

        <label htmlFor="class-date">
          Filter by date
        </label>

        <input
          id="class-date"
          type="date"
          min={today}
          value={selectedDate}
          onChange={(event) =>
            setSelectedDate(event.target.value)
          }
        />

        {selectedDate && (
          <button
            type="button"
            className="class-schedule-clear"
            onClick={() => setSelectedDate("")}
          >
            Clear filter
          </button>
        )}

      </div>

      {loading && (
        <div
          className="class-schedule-message"
          role="status"
        >
          Loading class schedule...
        </div>
      )}

      {!loading && error && (
        <div
          className="class-schedule-error"
          role="alert"
        >
          <p>{error}</p>

          <button
            type="button"
            onClick={refreshSchedule}
          >
            Try again
          </button>
        </div>
      )}

      {!loading && !error && (
        <>

          <div className="class-schedule-results">
            <h2>Upcoming Classes</h2>

            <span>
              {filteredClasses.length} classes found
            </span>
          </div>

          {filteredClasses.length === 0 ? (

            <div className="class-schedule-message">
              No classes scheduled for the selected date.
            </div>

          ) : (

            <div className="class-schedule-grid">

              {filteredClasses.map((session) => {

                const availableSpots =
                  Number.isInteger(session.availableSpots)
                    ? Math.max(
                        0,
                        session.availableSpots
                      )
                    : null;

                const isFull =
                  availableSpots === 0;

                const reservationStatus =
                  reservations[session.id];

                const isBooking =
                  activeOperation?.sessionId ===
                    session.id &&
                  activeOperation?.type === "BOOK";

                const isCancelling =
                  activeOperation?.sessionId ===
                    session.id &&
                  activeOperation?.type === "CANCEL";

                const bookingError =
                  bookingErrors[session.id];

                const cancellationMessage =
                  cancellationMessages[session.id];

                const classStarted =
                  hasClassStarted(session);

                const lateCancellation =
                  isLateCancellation(
                    session,
                    reservationStatus
                  );

                return (
                  <article
                    key={session.id}
                    className="class-schedule-card"
                  >

                    <div className="class-schedule-card-header">

                      <h3>{session.name}</h3>

                      <span
                        className={`class-schedule-badge ${
                          availableSpots === null
                            ? "unknown"
                            : isFull
                            ? "full"
                            : "available"
                        }`}
                      >
                        {availableSpots === null
                          ? "Availability unknown"
                          : isFull
                          ? "Full"
                          : `${availableSpots} spots left`}
                      </span>

                    </div>

                    <div className="class-schedule-details">

                      <p>
                        <strong>Date:</strong>{" "}
                        {formatDate(session.date)}
                      </p>

                      <p>
                        <strong>Time:</strong>{" "}
                        {formatTime(session.startTime)}
                        {" - "}
                        {formatTime(session.endTime)}
                      </p>

                      <p>
                        <strong>Room:</strong>{" "}
                        {formatRoom(session.room)}
                      </p>

                      <p>
                        <strong>Instructor:</strong>{" "}
                        {session.instructorName ||
                          "Not assigned"}
                      </p>

                      <p>
                        <strong>Maximum capacity:</strong>{" "}
                        {session.maxCapacity}
                      </p>

                    </div>

                    <div className="class-schedule-card-footer">

                      <div className="class-schedule-booking-actions">

                        {/* Confirmed reservation */}
                        {reservationStatus === "CONFIRMED" ? (

                          <>
                            <div
                              className="class-booking-confirmed"
                              role="status"
                            >
                              <strong>
                                Booking confirmed
                              </strong>

                              <span>
                                Your spot has been
                                successfully booked.
                              </span>
                            </div>

                            {!classStarted &&
                              lateCancellation && (
                                <div
                                  className="class-cancellation-warning"
                                  role="status"
                                >
                                  Late cancellation:
                                  one entry may be deducted
                                  from your membership.
                                </div>
                              )}

                            <button
                              type="button"
                              className="class-cancellation-button"
                              onClick={() =>
                                cancelClass(session)
                              }
                              disabled={
                                activeOperation !== null ||
                                classStarted
                              }
                            >
                              {isCancelling
                                ? "Cancelling..."
                                : classStarted
                                ? "Class already started"
                                : "Cancel booking"}
                            </button>
                          </>

                        ) : reservationStatus === "WAITING_LIST" ? (

                          /* Waiting list reservation */
                          <>
                            <div
                              className="class-booking-waiting"
                              role="status"
                            >
                              <strong>
                                On waiting list
                              </strong>

                              <span>
                                You have joined the
                                waiting list.
                              </span>
                            </div>

                            <button
                              type="button"
                              className="class-cancellation-button"
                              onClick={() =>
                                cancelClass(session)
                              }
                              disabled={
                                activeOperation !== null ||
                                classStarted
                              }
                            >
                              {isCancelling
                                ? "Leaving..."
                                : classStarted
                                ? "Class already started"
                                : "Leave waiting list"}
                            </button>
                          </>

                        ) : (

                          /* Class without a reservation */
                          <>
                            {availableSpots === null ? (

                              <span>
                                Availability not provided
                              </span>

                            ) : isFull ? (

                              <span className="class-schedule-full-text">
                                No spots available
                              </span>

                            ) : (

                              <span className="class-schedule-available-text">
                                Places available
                              </span>

                            )}

                            <button
                              type="button"
                              className={`class-booking-button ${
                                isFull ? "waiting-list" : ""
                              }`}
                              onClick={() =>
                                bookClass(session)
                              }
                              disabled={
                                activeOperation !== null ||
                                availableSpots === null ||
                                classStarted
                              }
                            >
                              {isBooking
                                ? "Booking..."
                                : classStarted
                                ? "Class already started"
                                : isFull
                                ? "Join waiting list"
                                : "Book class"}
                            </button>
                          </>
                        )}

                        {/* Successful cancellation message */}
                        {cancellationMessage && (
                          <div
                            className="class-cancellation-success"
                            role="status"
                          >
                            {cancellationMessage}
                          </div>
                        )}

                        {/* Booking or cancellation error */}
                        {bookingError && (
                          <div
                            className="class-booking-error"
                            role="alert"
                          >
                            {bookingError}
                          </div>
                        )}

                      </div>
                    </div>
                  </article>
                );
              })}
            </div>
          )}
        </>
      )}
    </main>
  );
}
