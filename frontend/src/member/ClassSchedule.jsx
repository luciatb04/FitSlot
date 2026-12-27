
import React, { useEffect, useMemo, useRef, useState } from "react";
import tokenService from "../services/token.service";
import "./ClassSchedule.css";

const REFRESH_INTERVAL = 15000;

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

  return (
    Number.isNaN(start.getTime()) ||
    start <= new Date()
  );
}

// Check whether a confirmed booking would be cancelled late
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
  const [refreshError, setRefreshError] = useState(null);
  const [refreshKey, setRefreshKey] = useState(0);

  // Member reservations indexed by class session ID
  const [reservations, setReservations] = useState({});

  const [bookingErrors, setBookingErrors] = useState({});

  const [cancellationMessages, setCancellationMessages] =
    useState({});

  // Current booking or cancellation operation
  const [activeOperation, setActiveOperation] =
    useState(null);

  const operationLock = useRef(false);
  const mutationVersion = useRef(0);
  const hasLoaded = useRef(false);

  const today = getToday();

  // Retrieve class sessions and the member's own reservations
  useEffect(() => {

    const controller = new AbortController();

    let isFetching = false;

    async function fetchClasses() {

      if (
        controller.signal.aborted ||
        operationLock.current ||
        isFetching
      ) {
        return;
      }

      isFetching = true;

      const currentVersion = mutationVersion.current;

      const isCurrentRequest = () =>
        !controller.signal.aborted &&
        !operationLock.current &&
        currentVersion === mutationVersion.current;

      if (!hasLoaded.current) {
        setLoading(true);
      }

      try {

        const token =
          tokenService.getLocalAccessToken();

        if (!token) {
          throw new Error(
            "You must be logged in to view the class schedule."
          );
        }

        const headers = {
          Accept: "application/json",
          Authorization: `Bearer ${token}`,
        };

        // Retrieve class availability and personal reservations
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

        const classesData =
          await classesResponse.json();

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

        // Ignore outdated responses
        if (!isCurrentRequest()) {
          return;
        }

        setClasses(classesData);

        // Update personal reservation statuses and positions
        setReservations((previous) => {

          return Object.fromEntries(

            reservationsData
              .filter(
                (reservation) =>
                  reservation.status === "CONFIRMED" ||
                  reservation.status === "WAITING_LIST"
              )
              .map((reservation) => {

                const sessionId =
                  reservation.classSessionId;

                const oldReservation =
                  previous[sessionId];

                // Detect promotion from the waiting list
                const promoted =
                  reservation.status === "CONFIRMED" &&
                  (
                    oldReservation?.status === "WAITING_LIST" ||
                    oldReservation?.promoted === true
                  );

                return [
                  sessionId,
                  {
                    ...reservation,
                    promoted,
                  },
                ];
              })
          );
        });

        hasLoaded.current = true;

        setError(null);
        setRefreshError(null);

      } catch (err) {

        if (
          err.name !== "AbortError" &&
          isCurrentRequest()
        ) {

          if (hasLoaded.current) {
            setRefreshError(err.message);
          } else {
            setError(err.message);
          }
        }

      } finally {

        isFetching = false;

        if (isCurrentRequest()) {
          setLoading(false);
        }
      }
    }

    // Initial request
    fetchClasses();

    // Automatically refresh every 15 seconds
    const intervalId = window.setInterval(() => {

      if (document.visibilityState === "visible") {
        fetchClasses();
      }

    }, REFRESH_INTERVAL);

    // Refresh when returning to the browser tab
    function handleVisibilityChange() {

      if (document.visibilityState === "visible") {
        fetchClasses();
      }
    }

    document.addEventListener(
      "visibilitychange",
      handleVisibilityChange
    );

    return () => {

      controller.abort();

      window.clearInterval(intervalId);

      document.removeEventListener(
        "visibilitychange",
        handleVisibilityChange
      );
    };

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

  // Manually refresh classes and reservations
  function refreshSchedule() {
    setRefreshKey((previous) => previous + 1);
  }

  // Book a class or join its waiting list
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
    mutationVersion.current += 1;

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

      // Store the status and personal waiting list position
      setReservations((previous) => ({
        ...previous,
        [sessionId]: {
          ...reservation,
          promoted: false,
        },
      }));

    } catch (err) {

      setBookingErrors((previous) => ({
        ...previous,
        [sessionId]: err.message,
      }));

    } finally {

      operationLock.current = false;

      setActiveOperation(null);

      // Synchronize with the backend after the operation
      refreshSchedule();
    }
  }

  // Cancel a reservation or leave the waiting list
  async function cancelClass(session) {

    const sessionId = session.id;

    const reservationStatus =
      reservations[sessionId]?.status;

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

      confirmationMessage +=
        "\n\nIf you have already been assigned a spot, " +
        "the late cancellation policy may apply.";

    } else {

      confirmationMessage =
        `Are you sure you want to cancel your reservation for ${session.name}?`;

      if (lateCancellation) {

        confirmationMessage +=
          "\n\nWARNING: The class starts in less than two hours. " +
          "One entry may be deducted from your membership.";

      } else {

        confirmationMessage +=
          "\n\nCancellations made less than two hours before " +
          "the class may result in an entry being deducted.";
      }
    }

    // Ask the member to confirm the operation
    if (!window.confirm(confirmationMessage)) {
      return;
    }

    operationLock.current = true;
    mutationVersion.current += 1;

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

    } catch (err) {

      setBookingErrors((previous) => ({
        ...previous,
        [sessionId]: err.message,
      }));

    } finally {

      operationLock.current = false;

      setActiveOperation(null);

      refreshSchedule();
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

      <div className="class-schedule-live-status">

        <span className="class-schedule-live-dot" />

        Availability and waiting list positions
        refresh automatically every 15 seconds
        while this page is open.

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

        {selectedDate && selectedDate < today && (
          <p role="alert">Past classes cannot be searched. Choose today or a later date.</p>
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

          {refreshError && (

            <div
              className="class-booking-error"
              role="alert"
            >
              Could not refresh the schedule.
              The displayed information may be outdated.
              {" "}{refreshError}
            </div>

          )}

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

                const reservation =
                  reservations[session.id];

                const reservationStatus =
                  reservation?.status;

                const waitingListPosition =
                  reservation?.waitingListPosition;

                const hasValidPosition =
                  Number.isInteger(waitingListPosition) &&
                  waitingListPosition > 0;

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
                                {reservation.promoted
                                  ? "Good news! You have been assigned a spot from the waiting list."
                                  : "Your spot has been successfully booked."}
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

                              {hasValidPosition ? (

                                <div className="class-waiting-position">

                                  <span className="class-waiting-position-label">
                                    Your position
                                  </span>

                                  <strong className="class-waiting-position-number">
                                    #{waitingListPosition}
                                  </strong>

                                  <span className="class-waiting-position-description">

                                    {waitingListPosition === 1
                                      ? "You are next in line."
                                      : waitingListPosition === 2
                                      ? "1 member ahead of you."
                                      : `${waitingListPosition - 1} members ahead of you.`}

                                  </span>

                                </div>

                              ) : (

                                <span>
                                  Waiting list position
                                  is currently unavailable.
                                </span>

                              )}

                              <span className="class-waiting-information">
                                An available spot will
                                be assigned automatically
                                when it is your turn,
                                provided you meet the
                                access requirements.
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
                                ? isFull
                                  ? "Joining..."
                                  : "Booking..."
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
