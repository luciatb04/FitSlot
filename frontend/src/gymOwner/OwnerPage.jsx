import "../receptionist/members/memberRegistration.css";
import "./classes/ClassSession.css";
import "./gymOwner.css";

/** Common layout of the gym owner's pages. */
export default function OwnerPage({ section, title, subtitle, action, error, children }) {
  return (
    <main className="fm-page owner-page">
      <div className="fm-container">
        <header className="fm-page-header">
          <div>
            <p className="fm-eyebrow">GYM OWNER / {section}</p>
            <h1>{title}</h1>
            <p className="fm-subtitle">{subtitle}</p>
          </div>
          {action}
        </header>
        {error && <div className="fm-alert fm-alert-error" role="alert">{error}</div>}
        {children}
      </div>
    </main>
  );
}

export function FormField({ label, ...props }) {
  return (
    <div className="class-form-field">
      <label htmlFor={props.id ?? props.name}>{label}</label>
      <input id={props.name} {...props} />
    </div>
  );
}
