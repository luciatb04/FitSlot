import { useEffect, useMemo, useState } from "react";
import { Link, useParams, useNavigate } from "react-router-dom";
import api from "../../services/api";
import "./memberRegistration.css";


const EMPTY_FORM = { firstName: "", lastName: "", email: "", telephone: "" };

function memberToForm(member) {
    return {
        firstName: member.firstName ?? "",
        lastName: member.lastName ?? "",
        email: member.email ?? "",
        telephone: member.telephone ?? ""
    };
}

function normalizedForm(form) {
    return {
        firstName: form.firstName.trim(),
        lastName: form.lastName.trim(),
        email: form.email.trim(),
        telephone: form.telephone.trim()
    };
}

function apiErrorMessage(error) {
    const status = error.response?.status;
    if (status === 400) return "Please check the information you entered.";
    if (status === 401) return "Your session has expired. Please sign in again.";
    if (status === 403) return "You do not have permission to view this member.";
    if (status === 404) return "This member does not exist.";
    if (status === 409) return "This email address is already registered to another member.";
    return "The operation could not be completed. Please try again.";
}

export default function EditMember({ readOnly = false }) {
    const { id } = useParams();
    const [form, setForm] = useState(EMPTY_FORM);
    const [original, setOriginal] = useState(EMPTY_FORM);
    const [loading, setLoading] = useState(true);
    const [saving, setSaving] = useState(false);
    const [loadError, setLoadError] = useState("");
    const [formError, setFormError] = useState("");
    const [success, setSuccess] = useState("");
    const [reloadKey, setReloadKey] = useState(0);
    const [passBalance, setPassBalance] = useState(null);
    const [passStatus, setPassStatus] = useState("loading");
    const [passReloadKey, setPassReloadKey] = useState(0);
    const navigate = useNavigate();


    useEffect(() => {
        let active = true;

        async function loadMember() {
            setLoading(true);
            setLoadError("");
            setFormError("");
            setSuccess("");

            try {
                const response = await api.get(`/members/${id}`);
                if (active) {
                    const data = memberToForm(response.data);
                    setForm(data);
                    setOriginal(data);
                }
            } catch (error) {
                if (active) setLoadError(apiErrorMessage(error));
            } finally {
                if (active) setLoading(false);
            }
        }

        loadMember();
        return () => { active = false; };
    }, [id, reloadKey]);

    useEffect(() => {
        let active = true;

        async function loadRemainingPasses() {
            setPassStatus("loading");
            setPassBalance(null);
            try {
                const response = await api.get(`/members/${id}/remaining-passes`);
                const balance = response.data;
                if (!Number.isInteger(balance?.remainingPasses)
                    || !Number.isInteger(balance?.totalPasses)
                    || balance.remainingPasses < 0
                    || balance.remainingPasses > balance.totalPasses) {
                    throw new Error("The remaining-passes response is invalid");
                }
                if (active) {
                    setPassBalance(balance);
                    setPassStatus("loaded");
                }
            } catch (error) {
                if (!active) return;
                const hasNoActiveEntrySubscription =
                    error.response?.status === 409
                    && error.response?.data?.message
                        === "Member does not have an active pay-per-visit subscription";
                setPassStatus(hasNoActiveEntrySubscription ? "not-applicable" : "error");
            }
        }

        loadRemainingPasses();
        return () => { active = false; };
    }, [id, passReloadKey]);

    const hasChanges = useMemo(() => {
        const current = normalizedForm(form);
        const before = normalizedForm(original);
        return Object.keys(current).some((key) => current[key] !== before[key]);
    }, [form, original]);

    function handleChange(event) {
        const { name, value } = event.target;
        setForm((previous) => ({ ...previous, [name]: value }));
        setFormError("");
        setSuccess("");
    }

    function resetChanges() {
        setForm({ ...original });
        setFormError("");
        setSuccess("");
    }

    async function handleSubmit(event) {
        event.preventDefault();
        if (!hasChanges || saving) return;

        const values = normalizedForm(form);
        if (!values.firstName || !values.lastName || !values.email) {
            setFormError("First name, last name and email are required.");
            return;
        }

        setSaving(true);
        setFormError("");
        setSuccess("");
        try {
            const response = await api.put(`/members/${id}`, {
                ...values,
                telephone: values.telephone || null
            });
            const savedData = memberToForm(response.data);
            setForm(savedData);
            setOriginal(savedData);
            setSuccess("Member details updated successfully.");

            setTimeout(() => {
                navigate("/members");
            }, 1500);
        } catch (error) {
            setFormError(apiErrorMessage(error));
        } finally {
            setSaving(false);
        }
    }

    const fullName = `${original.firstName} ${original.lastName}`.trim();

    return (
        <main className="fm-page">
            <div className="fm-container fm-container-narrow">
                <nav className="fm-breadcrumb" aria-label="Breadcrumb">
                    <Link to="/members">Members</Link>
                    <span aria-hidden="true">/</span>
                    <span>{readOnly ? "Member profile" : "Edit member"}</span>
                </nav>

                <header className="fm-page-header">
                    <div>
                        <p className="fm-eyebrow">MEMBER PROFILE</p>
                        <h1>{readOnly ? "Member profile" : "Edit member"}</h1>
                        <p className="fm-subtitle">
                            {readOnly
                                ? "View personal details and the current pass balance."
                                : "Update personal and contact information."}
                        </p>
                    </div>
                    <Link to="/members" className="fm-button fm-button-secondary">← Back to members</Link>
                </header>

                <section className="fm-card fm-edit-card">
                    {loading ? (
                        <p className="fm-empty" role="status">Loading member details...</p>
                    ) : loadError ? (
                        <div className="fm-alert fm-alert-error" role="alert">
                            {loadError} <button type="button" onClick={() => setReloadKey((key) => key + 1)}>Retry</button>
                        </div>
                    ) : (
                        <>
                            <div className="fm-profile-header">
                                <span className="fm-avatar fm-avatar-large" aria-hidden="true">
                                    {`${original.firstName?.[0] ?? ""}${original.lastName?.[0] ?? ""}`.toUpperCase() || "?"}
                                </span>
                                <div>
                                    <h2>{fullName || "Member profile"}</h2>
                                    <p className="fm-muted">Member ID #{id}</p>
                                </div>
                            </div>

                            <section className="fm-pass-balance" aria-labelledby="remaining-passes-heading">
                                <h3 id="remaining-passes-heading" className="fm-section-title">
                                    Remaining passes
                                </h3>
                                {passStatus === "loading" && (
                                    <p className="fm-empty" role="status">Loading remaining passes...</p>
                                )}
                                {passStatus === "loaded" && passBalance && (
                                    <div
                                        className={`fm-alert ${passBalance.remainingPasses === 0
                                            ? "fm-alert-warning"
                                            : "fm-alert-info"}`}
                                        role={passBalance.remainingPasses === 0 ? "alert" : "status"}
                                    >
                                        <strong>{passBalance.remainingPasses} of {passBalance.totalPasses} passes remaining</strong>
                                        <span>{passBalance.tierName}</span>
                                        {passBalance.remainingPasses === 0 && (
                                            <span>No passes remain on this subscription.</span>
                                        )}
                                    </div>
                                )}
                                {passStatus === "not-applicable" && (
                                    <p className="fm-alert fm-alert-info" role="status">
                                        This member does not have an active pay-per-visit subscription.
                                    </p>
                                )}
                                {passStatus === "error" && (
                                    <div className="fm-alert fm-alert-error" role="alert">
                                        Remaining passes could not be loaded.{" "}
                                        <button
                                            type="button"
                                            onClick={() => setPassReloadKey((key) => key + 1)}
                                        >
                                            Retry
                                        </button>
                                    </div>
                                )}
                            </section>

                            {formError && <div className="fm-alert fm-alert-error" role="alert">{formError}</div>}
                            {success && <div className="fm-alert fm-alert-success" role="status">{success}</div>}

                            <form onSubmit={handleSubmit}>
                                <h3 className="fm-section-title">Personal information</h3>
                                <div className="fm-form-grid">
                                    <label className="fm-field">
                                        <span>First name <span aria-hidden="true">*</span></span>
                                        <input name="firstName" value={form.firstName} onChange={handleChange} autoComplete="given-name" required disabled={saving || readOnly} />
                                    </label>
                                    <label className="fm-field">
                                        <span>Last name <span aria-hidden="true">*</span></span>
                                        <input name="lastName" value={form.lastName} onChange={handleChange} autoComplete="family-name" required disabled={saving || readOnly} />
                                    </label>
                                </div>

                                <h3 className="fm-section-title fm-section-spacing">Contact details</h3>
                                <div className="fm-form-grid">
                                    <label className="fm-field">
                                        <span>Email address <span aria-hidden="true">*</span></span>
                                        <input name="email" type="email" value={form.email} onChange={handleChange} autoComplete="email" required disabled={saving || readOnly} />
                                    </label>
                                    <label className="fm-field">
                                        <span>Telephone <span className="fm-optional">(optional)</span></span>
                                        <input name="telephone" type="tel" value={form.telephone} onChange={handleChange} autoComplete="tel" disabled={saving || readOnly} />
                                    </label>
                                </div>

                                {!readOnly && (
                                    <footer className="fm-form-footer">
                                        <span className="fm-muted fm-footer-note">* Required fields</span>
                                        <div className="fm-form-actions">
                                            <button type="button" className="fm-button fm-button-secondary" onClick={resetChanges} disabled={!hasChanges || saving}>Reset changes</button>
                                            <button type="submit" className="fm-button fm-button-primary" disabled={!hasChanges || saving}>
                                                {saving ? "Saving..." : "Save changes"}
                                            </button>
                                        </div>
                                    </footer>
                                )}
                            </form>
                        </>
                    )}
                </section>
            </div>
        </main>
    );
}
