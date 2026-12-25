import {
  formatRoom, formatSession, getPendingSessions, ListCard, QuickActions, StatCard, useApiData,
} from "./shared";

const CERTIFICATE_LABELS = {
  VALID: "Valid",
  NOT_YET_VALID: "Not yet valid",
  EXPIRED: "Expired",
  MISSING: "Missing",
};

export default function MemberDashboard() {
  const membership = useApiData("/members/me/membership");
  const certificate = useApiData("/members/me/medical-certificate");
  const sessions = useApiData("/class-sessions");
  const reservations = useApiData("/class-sessions/reservations/me");

  const plan = membership.data;
  const validity = certificate.data?.validity ?? "MISSING";
  const bookings = new Map((reservations.data ?? [])
    .filter(({ status }) => status !== "CANCELLED")
    .map((reservation) => [reservation.classSessionId, reservation]));
  const booked = getPendingSessions(sessions.data).filter(({ id }) => bookings.has(id));

  return (
    <>
      <QuickActions links={[
        ["/class-schedule", "Book a class"],
        ["/my-membership", "My membership"],
        ["/profile", "My profile"],
      ]} />
      <div className="dashboard-stats">
        <StatCard label="Membership" sources={[membership]}
          alert={plan?.status !== "ACTIVE"}
          hint={plan && `${plan.status.toLowerCase()}, until ${plan.endDate}`}>
          {plan?.tierName ?? "No membership"}
        </StatCard>
        {plan?.entryQuota != null && (
          <StatCard label="Sessions remaining" sources={[membership]}
            alert={plan.remainingEntries === 0}>
            {plan.remainingEntries ?? "Unavailable"} / {plan.entryQuota}
          </StatCard>
        )}
        <StatCard label="Medical certificate" sources={[certificate]}
          alert={validity !== "VALID"}
          hint={certificate.data?.expiryDate && `Expiry date: ${certificate.data.expiryDate}`}>
          {CERTIFICATE_LABELS[validity] ?? validity}
        </StatCard>
        <StatCard label="Upcoming bookings" sources={[sessions, reservations]}>
          {booked.length}
        </StatCard>
      </div>
      <ListCard title="My next classes" sources={[sessions, reservations]} items={booked}
        empty="You have no upcoming bookings."
        renderItem={(session) => {
          const { status, waitingListPosition } = bookings.get(session.id);
          return (
            <>
              <span>
                <strong>{session.name}</strong>
                <small>{formatSession(session)} · {formatRoom(session.room)}</small>
              </span>
              <span>
                {status === "CONFIRMED"
                  ? "Confirmed"
                  : `Waiting list${waitingListPosition ? ` (#${waitingListPosition})` : ""}`}
              </span>
            </>
          );
        }} />
    </>
  );
}
