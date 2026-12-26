import { useEffect, useState } from "react";
import api from "../services/api";
import ProfileInfo from "../profile/ProfileInfo";
import MembershipSummary from "./MembershipSummary";
import "./memberProfile.css";

function getErrorMessage(error) {
  if (error.response?.status === 401) {
    return "Your session has expired. Please sign in again.";
  }
  if (error.response?.status === 403) {
    return "You do not have permission to view this certificate.";
  }
  if (error.response?.status === 404) {
    return "No member profile is linked to this account. Please contact reception.";
  }
  return "Medical certificate information could not be loaded.";
}

function getMembershipErrorMessage(error) {
  if (error.response?.status === 401) {
    return "Your session has expired. Please sign in again.";
  }
  if (error.response?.status === 403) {
    return "You do not have permission to view this membership.";
  }
  if (error.response?.status === 404) {
    return "No membership history is linked to your account.";
  }
  if (error.response?.data?.message) return error.response.data.message;
  return "Membership information could not be loaded.";
}

function getStatusLabel(validity) {
  switch (validity) {
    case "VALID":
      return "Valid";
    case "EXPIRED":
      return "Expired";
    case "NOT_YET_VALID":
      return "Not yet valid";
    case "MISSING":
      return "Missing";
    default:
      return "Unknown";
  }
}

export default function MemberProfile() {
  const [certificate, setCertificate] = useState(null);
  const [membership, setMembership] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [reloadKey, setReloadKey] = useState(0);
  const [membershipLoading, setMembershipLoading] = useState(true);
  const [membershipError, setMembershipError] = useState("");
  const [membershipReloadKey, setMembershipReloadKey] = useState(0);

  useEffect(() => {
    let active = true;

    async function loadCertificate() {
      setLoading(true);
      setError("");

      try {
        const { data } = await api.get("/members/me/medical-certificate");
        if (active) setCertificate(data);
      } catch (requestError) {
        if (active) {
          setCertificate(null);
          setError(getErrorMessage(requestError));
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    loadCertificate();
    return () => {
      active = false;
    };
  }, [reloadKey]);

  useEffect(() => {
    let active = true;

    async function loadMembership() {
      setMembershipLoading(true);
      setMembershipError("");
      try {
        const { data } = await api.get("/members/me/membership");
        if (active) setMembership(data);
      } catch (requestError) {
        if (active) {
          setMembership(null);
          setMembershipError(getMembershipErrorMessage(requestError));
        }
      } finally {
        if (active) setMembershipLoading(false);
      }
    }

    loadMembership();
    return () => {
      active = false;
    };
  }, [membershipReloadKey]);

  const needsWarning = certificate?.validity === "EXPIRED"
    || certificate?.validity === "MISSING"
    || certificate?.validity === "NOT_YET_VALID";

  return (
    <main className="member-profile-page">
      <div className="member-profile-card">
        <h1>My profile</h1>
        <ProfileInfo />
        <section aria-labelledby="my-membership-title">
          <h2 id="my-membership-title">My membership</h2>
          {membershipLoading ? (
            <p role="status">Loading membership information...</p>
          ) : membershipError ? (
            <div className="member-profile-alert member-profile-alert-error" role="alert">
              <span>{membershipError}</span>
              <button
                type="button"
                onClick={() => setMembershipReloadKey((key) => key + 1)}
              >
                Retry
              </button>
            </div>
          ) : membership ? (
            <MembershipSummary membership={membership} />
          ) : null}
        </section>
        <section aria-labelledby="member-certificate-title">
          <h2 id="member-certificate-title">Medical certificate</h2>
          {loading ? (
            <p role="status">Loading medical certificate...</p>
          ) : error ? (
            <div className="member-profile-alert member-profile-alert-error" role="alert">
              <span>{error}</span>
              <button type="button" onClick={() => setReloadKey((key) => key + 1)}>
                Retry
              </button>
            </div>
          ) : (
            <>
              <dl className="member-certificate-details">
                <dt>Status</dt>
                <dd>{getStatusLabel(certificate.validity)}</dd>
                {certificate.expiryDate && (
                  <>
                    <dt>Expiration date</dt>
                    <dd>
                      <time dateTime={certificate.expiryDate}>{certificate.expiryDate}</time>
                    </dd>
                  </>
                )}
              </dl>
              {needsWarning && (
                <p className="member-profile-alert member-profile-alert-warning" role="alert">
                  {certificate.validity === "MISSING"
                    ? "No medical certificate is registered for your account."
                    : certificate.validity === "EXPIRED"
                      ? "Your medical certificate has expired. Please contact reception to renew it."
                      : "Your medical certificate is not valid yet. Please contact reception."}
                </p>
              )}
            </>
          )}
        </section>
      </div>
    </main>
  );
}
