import { useEffect, useState } from "react";
import api from "../services/api";
import "../member/memberProfile.css";

const ROLE_LABELS = {
  ADMIN: "Administrator",
  GYM_OWNER: "Gym owner",
  INSTRUCTOR: "Instructor",
  MEMBER: "Member",
  RECEPTIONIST: "Receptionist",
};

const STATUS_LABELS = { ACTIVE: "Active", INACTIVE: "Inactive" };

function getRows(profile) {
  const optionalRows = [
    ["Phone", profile.telephone],
    ["Account status", STATUS_LABELS[profile.status] ?? profile.status],
    ["City", profile.city],
    [profile.gyms?.length > 1 ? "Gyms" : "Gym", profile.gyms?.join(", ")],
  ].filter(([, value]) => value);

  return [
    ["Name", profile.name || "Not provided"],
    ["Email", profile.email || "Not provided"],
    ["Username", profile.username],
    ["User type", ROLE_LABELS[profile.role] ?? profile.role],
    ...optionalRows,
  ];
}

export default function ProfileInfo() {
  const [profile, setProfile] = useState(null);
  const [failed, setFailed] = useState(false);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let active = true;
    setFailed(false);
    api.get("/profile/me")
      .then(({ data }) => active && setProfile(data))
      .catch(() => active && setFailed(true));
    return () => {
      active = false;
    };
  }, [reloadKey]);

  return (
    <section aria-labelledby="profile-info-title">
      <h2 id="profile-info-title">Personal information</h2>
      {failed ? (
        <div className="member-profile-alert member-profile-alert-error" role="alert">
          <span>Your personal information could not be loaded.</span>
          <button type="button" onClick={() => setReloadKey((key) => key + 1)}>Retry</button>
        </div>
      ) : profile ? (
        <dl className="member-certificate-details">
          {getRows(profile).map(([label, value]) => (
            <div className="profile-info-row" key={label}>
              <dt>{label}</dt>
              <dd>{value}</dd>
            </div>
          ))}
        </dl>
      ) : (
        <p role="status">Loading personal information...</p>
      )}
    </section>
  );
}
