import "./membershipSummary.css";

const STATUS_LABELS = {
  ACTIVE: "Active",
  EXPIRED: "Expired",
  FROZEN: "Frozen"
};

export default function MembershipSummary({ membership }) {
  return (
    <dl className="membership-summary">
      <dt>Membership type</dt>
      <dd>{membership.tierName}</dd>
      <dt>Status</dt>
      <dd>{STATUS_LABELS[membership.status] ?? "Unknown"}</dd>
      <dt>Expiration date</dt>
      <dd>
        <time dateTime={membership.endDate}>{membership.endDate}</time>
      </dd>
      {membership.entryQuota != null && (
        <>
          <dt>Sessions remaining</dt>
          <dd>
            {membership.remainingEntries == null
              ? "Unavailable"
              : `${membership.remainingEntries} of ${membership.entryQuota}`}
          </dd>
        </>
      )}
    </dl>
  );
}
