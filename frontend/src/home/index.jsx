import React, { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { FiActivity, FiCalendar, FiCheck, FiDroplet } from "react-icons/fi";
import tokenService from "../services/token.service";
import "../static/css/home/home.css";

const FEATURES = [
  { icon: FiActivity, title: "Weight room", text: "Train at your own pace, whatever your level." },
  { icon: FiCalendar, title: "Guided classes", text: "Check the schedule and find the class that suits you." },
  { icon: FiDroplet, title: "Pool", text: "Swim, recover and complete your training." },
];

const humanize = (value) => {
  const text = value.replaceAll("_", " ").toLowerCase();
  return text.charAt(0).toUpperCase() + text.slice(1);
};

const formatPrice = (price) =>
  new Intl.NumberFormat("en-IE", { style: "currency", currency: "EUR" }).format(price);

function getPerks({ durationDays, entryQuota, timeBand, allowedServices }) {
  return [
    durationDays && `Valid for ${durationDays} days`,
    entryQuota ? `${entryQuota} entries` : "Unlimited entries",
    timeBand && `${humanize(timeBand)} access`,
    ...(allowedServices ?? []).map(humanize),
  ].filter(Boolean);
}

export default function Home() {
  const [tiers, setTiers] = useState(null);
  const [failed, setFailed] = useState(false);
  const loggedIn = Boolean(tokenService.getLocalAccessToken());

  useEffect(() => {
    let active = true;
    fetch("/api/membership-tiers")
      .then((response) => {
        if (!response.ok) throw new Error("Could not load prices");
        return response.json();
      })
      .then((data) => active && setTiers(data))
      .catch(() => active && setFailed(true));
    return () => {
      active = false;
    };
  }, []);

  return (
    <main className="landing">
      <section className="landing-hero">
        <h1>Get stronger with FitSlot</h1>
        <p>Weights, classes and pool, with a membership that fits your routine.</p>
        <div className="landing-actions">
          <a className="landing-btn" href="#prices">See prices</a>
          <Link className="landing-btn landing-btn-outline" to={loggedIn ? "/dashboard" : "/login"}>
            {loggedIn ? "Go to dashboard" : "Member login"}
          </Link>
        </div>
      </section>

      <section className="landing-section">
        <h2>Everything you need to train</h2>
        <div className="landing-grid">
          {FEATURES.map(({ icon: Icon, title, text }) => (
            <article className="landing-card" key={title}>
              <Icon className="landing-icon" aria-hidden="true" />
              <h3>{title}</h3>
              <p>{text}</p>
            </article>
          ))}
        </div>
      </section>

      <section className="landing-section landing-prices" id="prices">
        <h2>Choose your membership</h2>
        {failed && <p role="alert">Prices are not available right now. Ask at reception.</p>}
        {!failed && !tiers && <p role="status">Loading prices...</p>}
        {tiers?.length === 0 && <p>New memberships coming soon.</p>}
        <div className="landing-grid">
          {tiers?.map((tier) => (
            <article className="landing-card" key={tier.id}>
              <h3>{tier.name}</h3>
              <p className="landing-price">{formatPrice(tier.price)}</p>
              <ul>
                {getPerks(tier).map((perk) => (
                  <li key={perk}><FiCheck aria-hidden="true" /> {perk}</li>
                ))}
              </ul>
            </article>
          ))}
        </div>
      </section>

      <section className="landing-join">
        <h2>Ready to start?</h2>
        <p>Visit reception and our team will set up your membership.</p>
      </section>
    </main>
  );
}
