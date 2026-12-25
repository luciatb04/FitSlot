import { countActive, getPendingSessions, QuickActions, StatCard, useApiData } from "./shared";

export default function AdminDashboard() {
  const members = useApiData("/members");
  const instructors = useApiData("/instructors");
  const sessions = useApiData("/class-sessions");

  return (
    <>
      <QuickActions links={[["/members", "Manage members"]]} />
      <div className="dashboard-stats">
        <StatCard label="Registered members" sources={[members]}
          hint={`${countActive(members.data)} active`}>
          {members.data?.length ?? 0}
        </StatCard>
        <StatCard label="Instructors" sources={[instructors]}>
          {instructors.data?.length ?? 0}
        </StatCard>
        <StatCard label="Upcoming classes" sources={[sessions]}>
          {getPendingSessions(sessions.data).length}
        </StatCard>
      </div>
    </>
  );
}
