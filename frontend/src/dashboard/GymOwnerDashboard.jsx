import { Link } from "react-router-dom";
import GymOwnerStatistics from "./GymOwnerStatistics";
import {
  countActive, formatSession, getPendingSessions, ListCard, QuickActions, StatCard, useApiData,
} from "./shared";

export default function GymOwnerDashboard() {
  const sessions = useApiData("/class-sessions");
  const members = useApiData("/members");
  const instructors = useApiData("/instructors");

  const upcoming = getPendingSessions(sessions.data);
  const unassigned = upcoming.filter(({ instructorId }) => instructorId == null);

  return (
    <>
      <QuickActions links={[
        ["/manage-classes/new", "Create class"],
        ["/manage-classes", "Manage classes"],
        ["/instructors", "Instructors"],
        ["/membership-services", "Memberships"],
      ]} />
      <div className="dashboard-stats">
        <StatCard label="Active members" sources={[members]}>{countActive(members.data)}</StatCard>
        <StatCard label="Instructors" sources={[instructors]}>
          {instructors.data?.length ?? 0}
        </StatCard>
        <StatCard label="Upcoming classes" sources={[sessions]}>{upcoming.length}</StatCard>
        <StatCard label="Classes without instructor" sources={[sessions]}
          alert={unassigned.length > 0}>
          {unassigned.length}
        </StatCard>
      </div>
      <GymOwnerStatistics />
      <div className="dashboard-columns">
        <ListCard title="Next classes" sources={[sessions]} items={upcoming}
          empty="There are no upcoming classes."
          renderItem={(session) => (
            <>
              <span>
                <strong>{session.name}</strong>
                <small>{formatSession(session)}</small>
              </span>
              <span>{session.confirmedBookings} / {session.maxCapacity} booked</span>
            </>
          )} />
        <ListCard title="Classes without instructor" sources={[sessions]} items={unassigned}
          empty="Every upcoming class has an instructor."
          renderItem={(session) => (
            <>
              <span>
                <strong>{session.name}</strong>
                <small>{formatSession(session)}</small>
              </span>
              <Link to={`/manage-classes/${session.id}/substitute`}>Assign</Link>
            </>
          )} />
      </div>
    </>
  );
}
