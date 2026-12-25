import {
  countActive, ListCard, QuickActions, StatCard, toIsoDate, useApiData,
} from "./shared";

const EXPIRY_WARNING_DAYS = 7;

// Keeps each member's latest active subscription, so renewed members are not listed.
function getExpiringMemberships(payments) {
  const latest = new Map();
  (payments ?? [])
    .filter(({ subscriptionStatus, endDate }) => subscriptionStatus === "ACTIVE" && endDate)
    .forEach((payment) => {
      const current = latest.get(payment.memberId);
      if (!current || payment.endDate > current.endDate) latest.set(payment.memberId, payment);
    });

  const limit = new Date();
  limit.setDate(limit.getDate() + EXPIRY_WARNING_DAYS);
  return [...latest.values()]
    .filter(({ endDate }) => endDate >= toIsoDate() && endDate <= toIsoDate(limit))
    .sort((a, b) => a.endDate.localeCompare(b.endDate));
}

export default function ReceptionistDashboard() {
  const members = useApiData("/members");
  const payments = useApiData("/payments");

  const pending = (payments.data ?? []).filter(({ status }) => status === "PENDING");
  const expiring = getExpiringMemberships(payments.data);

  return (
    <>
      <QuickActions links={[
        ["/check-in", "Check in a member"],
        ["/NewMember", "Register a member"],
        ["/payments", "Payments"],
        ["/medical-certificates", "Medical certificates"],
      ]} />
      <div className="dashboard-stats">
        <StatCard label="Active members" sources={[members]}>{countActive(members.data)}</StatCard>
        <StatCard label="Pending payments" sources={[payments]} alert={pending.length > 0}>
          {pending.length}
        </StatCard>
        <StatCard label="Memberships expiring soon" sources={[payments]}
          alert={expiring.length > 0} hint={`Next ${EXPIRY_WARNING_DAYS} days`}>
          {expiring.length}
        </StatCard>
      </div>
      <div className="dashboard-columns">
        <ListCard title="Pending payments" sources={[payments]} items={pending}
          empty="There are no pending payments."
          renderItem={(payment) => (
            <>
              <span><strong>{payment.memberName}</strong><small>{payment.tierName}</small></span>
              <span>{payment.amount} €</span>
            </>
          )} />
        <ListCard title="Memberships expiring soon" sources={[payments]} items={expiring}
          empty="No memberships expire in the next few days."
          renderItem={(payment) => (
            <>
              <span><strong>{payment.memberName}</strong><small>{payment.tierName}</small></span>
              <span>{payment.endDate}</span>
            </>
          )} />
      </div>
    </>
  );
}
