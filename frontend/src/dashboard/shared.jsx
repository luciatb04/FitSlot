import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import api from "../services/api";

// Loads one endpoint. A 404 means "nothing registered yet", so it yields null.
export function useApiData(path) {
  const [state, setState] = useState({ data: null, loading: true, error: false });

  useEffect(() => {
    let active = true;
    api.get(path)
      .then(({ data }) => active && setState({ data, loading: false, error: false }))
      .catch((error) => active && setState({
        data: null,
        loading: false,
        error: error.response?.status !== 404,
      }));
    return () => { active = false; };
  }, [path]);

  return state;
}

export function toIsoDate(date = new Date()) {
  const pad = (number) => String(number).padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

export function getPendingSessions(sessions) {
  const now = new Date();
  return (sessions ?? [])
    .filter((session) => new Date(`${session.date}T${session.endTime}`) > now)
    .sort((a, b) =>
      `${a.date}T${a.startTime}`.localeCompare(`${b.date}T${b.startTime}`));
}

export function formatSession({ date, startTime, endTime }) {
  return `${date} · ${startTime.slice(0, 5)}–${endTime.slice(0, 5)}`;
}

export function formatRoom(room) {
  return room?.replaceAll("_", " ") ?? "";
}

export function countActive(members) {
  return (members ?? []).filter(({ status }) => status === "ACTIVE").length;
}

// `sources` are the useApiData results that the displayed value depends on.
export function StatCard({ label, sources, children, hint, alert = false }) {
  const loading = sources.some((source) => source.loading);
  const error = sources.some((source) => source.error);
  const ready = !loading && !error;

  return (
    <div className={`dashboard-card dashboard-stat${ready && alert ? " alert-stat" : ""}`}>
      <span className="dashboard-stat-label">{label}</span>
      <strong className="dashboard-stat-value">
        {loading ? "…" : error ? "Unavailable" : children}
      </strong>
      {ready && hint && <span className="dashboard-muted">{hint}</span>}
    </div>
  );
}

export function ListCard({ title, sources, items, empty, renderItem }) {
  let content;
  if (sources.some((source) => source.loading)) {
    content = <p className="dashboard-muted">Loading...</p>;
  } else if (sources.some((source) => source.error)) {
    content = <p role="alert">Unable to load this information.</p>;
  } else if (items.length === 0) {
    content = <p className="dashboard-muted">{empty}</p>;
  } else {
    content = (
      <ul className="dashboard-list">
        {items.slice(0, 5).map((item) => <li key={item.id}>{renderItem(item)}</li>)}
      </ul>
    );
  }

  return (
    <section className="dashboard-card">
      <h2>{title}</h2>
      {content}
    </section>
  );
}

export function QuickActions({ links }) {
  return (
    <nav className="dashboard-actions" aria-label="Quick actions">
      {links.map(([to, label]) => <Link key={to} to={to}>{label}</Link>)}
    </nav>
  );
}
