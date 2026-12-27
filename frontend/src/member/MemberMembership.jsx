import { useEffect, useState } from "react";
import api from "../services/api";
import "./memberMembership.css";
import MembershipSummary from "./MembershipSummary";

function todayAsInputValue() {
  const now = new Date();
  const localDate = new Date(now.getTime() - now.getTimezoneOffset() * 60000);
  return localDate.toISOString().slice(0, 10);
}

const MAX_FREEZE_DAYS = 30;

// Last day a freeze can end on, counting the start date as its first day
function getMaxEndDate(startDate) {
  if (!startDate) return undefined;
  const date = new Date(`${startDate}T00:00:00Z`);
  date.setUTCDate(date.getUTCDate() + MAX_FREEZE_DAYS - 1);
  return date.toISOString().slice(0, 10);
}

function getErrorMessage(error) {
  if (error.response?.data?.message) return error.response.data.message;
  if (error.response?.status === 404) {
    return "No current membership is available for your account.";
  }
  return "Membership information could not be loaded.";
}

export default function MemberMembership() {
  const [membership, setMembership] = useState(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [showForm, setShowForm] = useState(false);
  const [startDate, setStartDate] = useState("");
  const [endDate, setEndDate] = useState("");
  const [certificate, setCertificate] = useState(null);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [reloadKey, setReloadKey] = useState(0);
  const today = todayAsInputValue();
  // With no days left this year, a freeze can still be requested for the next one
  const yearLimitReached = membership?.remainingFreezeDays === 0;
  const minStartDate = yearLimitReached ? `${Number(today.slice(0, 4)) + 1}-01-01` : today;

  useEffect(() => {
    let active = true;

    async function loadMembership() {
      setLoading(true);
      setError("");
      try {
        const { data } = await api.get("/members/me/membership");
        if (active) setMembership(data);
      } catch (requestError) {
        if (active) {
          setMembership(null);
          setError(getErrorMessage(requestError));
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    loadMembership();
    return () => {
      active = false;
    };
  }, [reloadKey]);

  async function handleSubmit(event) {
    event.preventDefault();
    if (!membership || !certificate || !startDate || !endDate || saving) return;

    const formData = new FormData();
    formData.append("subscriptionId", String(membership.subscriptionId));
    formData.append("startDate", startDate);
    formData.append("endDate", endDate);
    formData.append("injuryCertificate", certificate);

    setSaving(true);
    setError("");
    setSuccess("");

    try {
      const { data } = await api.post("/members/me/membership/freezes", formData, {
        headers: { "Content-Type": "multipart/form-data" }
      });
      setMembership(data);
      setShowForm(false);
      setStartDate("");
      setEndDate("");
      setCertificate(null);
      setSuccess("Your membership freeze was registered successfully.");
    } catch (requestError) {
      setError(getErrorMessage(requestError));
    } finally {
      setSaving(false);
    }
  }

  return (
    <main className="member-membership-page">
      <section className="member-membership-card" aria-labelledby="membership-title">
        <h1 id="membership-title">My membership</h1>
        {error && <div className="membership-alert membership-alert-error" role="alert">{error}</div>}
        {success && <div className="membership-alert membership-alert-success" role="status">{success}</div>}

        {loading ? (
          <p role="status">Loading membership information...</p>
        ) : membership ? (
          <>
            <section aria-labelledby="membership-details-title">
              <h2 id="membership-details-title">Membership details</h2>
              <MembershipSummary membership={membership} />
              <dl className="membership-freeze-summary">
                <dt>Freezing days used this year</dt>
                <dd>{membership.frozenDaysUsed}</dd>
                <dt>Freezing days remaining this year</dt>
                <dd>{membership.remainingFreezeDays}</dd>
              </dl>
            </section>

            {membership.status === "FROZEN" ? (
              <p className="membership-alert membership-alert-warning" role="status">
                {membership.freezePeriod
                  ? `Your membership is frozen from ${membership.freezePeriod.startDate} through ${membership.freezePeriod.endDate}. `
                  : "Your membership is currently frozen. "}
                Access is unavailable while it is frozen.
              </p>
            ) : membership.status === "EXPIRED" ? (
              <p className="membership-alert membership-alert-warning" role="status">
                Your membership expired on {membership.endDate}. Contact reception to renew it.
              </p>
            ) : membership.freezePeriod ? (
              <p className="membership-alert membership-alert-warning" role="status">
                Your membership freeze is scheduled from {membership.freezePeriod.startDate} through{" "}
                {membership.freezePeriod.endDate}.
              </p>
            ) : (
              <section aria-labelledby="freeze-membership-title">
                <h2 id="freeze-membership-title">Injury leave</h2>
                <p>
                  A freeze must start today or later, requires an injury certificate, and is limited to
                  30 days in a row and 30 days per calendar year.
                </p>
                {yearLimitReached && (
                  <p role="status">
                    You have used the 30 freezing days available this year. You can still request a
                    freeze for next year.
                  </p>
                )}
                {!showForm ? (
                  <button
                    className="membership-primary-button"
                    onClick={() => setShowForm(true)}
                    type="button"
                  >
                    Freeze Membership
                  </button>
                ) : (
                  <form className="membership-freeze-form" onSubmit={handleSubmit}>
                    <label>
                      Freeze start date
                      <input
                        min={minStartDate}
                        onChange={({ target: { value } }) => {
                          setStartDate(value);
                          // Drop an end date that no longer fits the new start date
                          if (endDate < value || endDate > getMaxEndDate(value)) setEndDate("");
                        }}
                        required
                        type="date"
                        value={startDate}
                      />
                    </label>
                    <label>
                      Freeze end date
                      <input
                        disabled={!startDate}
                        max={getMaxEndDate(startDate)}
                        min={startDate || minStartDate}
                        onChange={(event) => setEndDate(event.target.value)}
                        required
                        type="date"
                        value={endDate}
                      />
                    </label>
                    <label className="membership-certificate-field">
                      Injury certificate (PDF, JPEG or PNG; max. 5 MB)
                      <input
                        accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
                        aria-required="true"
                        onChange={(event) => setCertificate(event.target.files?.[0] ?? null)}
                        type="file"
                      />
                    </label>
                    {startDate > membership.endDate && (
                      <p className="membership-alert membership-alert-warning" role="status">
                        Your membership ends on {membership.endDate}. A freeze that starts after that
                        date will not extend it.
                      </p>
                    )}
                    <div className="membership-form-actions">
                      <button
                        className="membership-primary-button"
                        disabled={saving || !endDate || !certificate}
                        type="submit"
                      >
                        {saving ? "Submitting..." : "Submit freeze request"}
                      </button>
                      <button
                        className="membership-secondary-button"
                        disabled={saving}
                        onClick={() => {
                          setShowForm(false);
                          setStartDate("");
                          setEndDate("");
                          setCertificate(null);
                          setError("");
                        }}
                        type="button"
                      >
                        Cancel
                      </button>
                    </div>
                  </form>
                )}
              </section>
            )}
          </>
        ) : (
          <button
            className="membership-secondary-button"
            onClick={() => setReloadKey((key) => key + 1)}
            type="button"
          >
            Retry
          </button>
        )}
      </section>
    </main>
  );
}
