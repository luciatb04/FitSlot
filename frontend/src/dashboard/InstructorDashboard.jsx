import {
  formatRoom, formatSession, getPendingSessions, ListCard, QuickActions, StatCard, toIsoDate,
  useApiData,
} from "./shared";

export default function InstructorDashboard() {
  const classes = useApiData("/instructors/me/classes");
  const availability = useApiData("/instructors/me/availability");

  const today = toIsoDate();
  const pending = getPendingSessions(classes.data);
  const slots = getPendingSessions(availability.data);

  return (
    <>
      <QuickActions links={[
        ["/myClasses", "My classes and participants"],
        ["/availability", "Manage availability"],
      ]} />
      <div className="dashboard-stats">
        <StatCard label="Classes left today" sources={[classes]}>
          {pending.filter(({ date }) => date === today).length}
        </StatCard>
        <StatCard label="Upcoming classes" sources={[classes]}>{pending.length}</StatCard>
        <StatCard label="Availability slots" sources={[availability]}
          alert={slots.length === 0}
          hint={slots.length === 0 && "Add your availability to be assigned classes"}>
          {slots.length}
        </StatCard>
      </div>
      <ListCard title="My next classes" sources={[classes]} items={pending}
        empty="You have no upcoming classes."
        renderItem={(session) => (
          <>
            <span>
              <strong>{session.name}</strong>
              <small>{formatSession(session)} · {formatRoom(session.location?.room)}</small>
            </span>
            <span>{session.confirmedBookings} / {session.capacity} booked</span>
          </>
        )} />
    </>
  );
}
