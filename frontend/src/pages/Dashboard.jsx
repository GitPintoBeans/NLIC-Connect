
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import "./Dashboard.css";

const API = "http://localhost:8080";

async function request(path, signal) {
  const response = await fetch(`${API}${path}`, {
    credentials: "include",
    signal,
    cache: "no-store",
  });

  if (!response.ok) {
    const error = new Error("Unable to retrieve dashboard information.");
    error.status = response.status;
    throw error;
  }

  return response.json();
}

function formatDate(value) {
  return new Date(value).toLocaleString("en-US", {
    month: "short",
    day: "numeric",
    year: "numeric",
    hour: "numeric",
    minute: "2-digit",
  });
}

function DashboardPanel({ title, link, linkLabel, children }) {
  return (
    <section className="md-panel">
      <div className="md-panel-heading">
        <h3>{title}</h3>
        <Link to={link}>{linkLabel} →</Link>
      </div>

      {children}
    </section>
  );
}

function DashboardMetric({ label, value }) {
  return (
    <div className="md-metric">
      <strong>{value}</strong>
      <span>{label}</span>
    </div>
  );
}

function Unavailable({ module }) {
  return (
    <p className="md-unavailable" role="status">
      {module} information is temporarily unavailable.
      Use Refresh Dashboard to try again.
    </p>
  );
}

/**
 * Personalized member dashboard.
 *
 * Displays information associated with the authenticated
 * member without requesting administrative data.
 *
 * @author James Pinto
 */
function Dashboard() {
  const [dashboard, setDashboard] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [refreshCount, setRefreshCount] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    const signal = controller.signal;

    async function loadDashboard() {
      try {
        const member = await request("/api/auth/me", signal);

        const results = await Promise.allSettled([
          Promise.all([
            request("/api/events", signal),
            request("/api/event-registrations/me", signal),
          ]),

          Promise.all([
            request("/api/volunteer/opportunities", signal),
            request("/api/volunteer/signups/me", signal),
          ]),

          Promise.all([
            request("/api/new-life-path/steps", signal),
            request("/api/new-life-path/progress/me", signal),
          ]),
        ]);

        if (signal.aborted) return;

        // Do not retain personal information after
        // an authorization or session failure.
        const authorizationFailure = results.some(
          (result) =>
            result.status === "rejected" &&
            [401, 403].includes(result.reason?.status)
        );

        if (authorizationFailure) {
          throw new Error(
            "Your session is no longer authorized. Please sign in again."
          );
        }

        const getResult = (index) =>
          results[index].status === "fulfilled"
            ? results[index].value
            : null;

        setDashboard({
          member,
          events: getResult(0),
          volunteer: getResult(1),
          path: getResult(2),
          loadedAt: Date.now(),
        });

        setError("");
      } catch (err) {
        if (!signal.aborted) {
          setDashboard(null);

          setError(
            [401, 403].includes(err.status)
              ? "Please sign in again to view your dashboard."
              : err.message
          );
        }
      } finally {
        if (!signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadDashboard();

    return () => controller.abort();
  }, [refreshCount]);

  function refreshDashboard() {
    setLoading(true);
    setError("");
    setDashboard(null);
    setRefreshCount((count) => count + 1);
  }

  const member = dashboard?.member;

  const roleLabel = member?.roles?.includes("ROLE_ADMIN")
    ? "Administrator"
    : member?.roles?.includes("ROLE_LEADER")
      ? "Ministry Leader"
      : "Church Member";

  // Events and personal RSVPs.
  const events = dashboard?.events?.[0] || [];
  const registrations = dashboard?.events?.[1] || [];

  const upcomingEvents = events
    .filter(
      (event) =>
        new Date(event.eventDate).getTime() >
        dashboard.loadedAt
    )
    .sort(
      (a, b) =>
        new Date(a.eventDate) - new Date(b.eventDate)
    );

  const registeredEventIds = new Set(
    registrations
      .filter((item) => item.status === "REGISTERED")
      .map((item) => item.eventId)
  );

  const upcomingRsvps = upcomingEvents.filter(
    (event) => registeredEventIds.has(event.eventId)
  ).length;

  // Volunteer opportunities and personal participation.
  const opportunities = dashboard?.volunteer?.[0] || [];
  const signups = dashboard?.volunteer?.[1] || [];

  const activeSignups = signups.filter(
    (item) => item.status === "SIGNED_UP"
  ).length;

  const completedService = signups.filter(
    (item) => item.status === "COMPLETED"
  ).length;

  // Only approved milestones contribute to progress.
  const steps = dashboard?.path?.[0] || [];
  const progress = dashboard?.path?.[1] || [];

  const completedSteps = steps.filter(
    (step) =>
      progress.some(
        (item) =>
          item.stepId === step.stepId &&
          item.status === "COMPLETED"
      )
  ).length;

  const pendingSteps = steps.filter(
    (step) =>
      progress.some(
        (item) =>
          item.stepId === step.stepId &&
          item.status === "PENDING_REVIEW"
      )
  ).length;

  const progressPercent = steps.length
    ? Math.round((completedSteps / steps.length) * 100)
    : 0;

  const features = [
    {
      number: "01",
      title: "Events",
      description:
        "Discover upcoming services, fellowship opportunities, and church events.",
      link: "/events",
      action: "Explore Events",
    },
    {
      number: "02",
      title: "Prayer Requests",
      description:
        "Share prayer needs securely and pray for our church community.",
      link: "/prayer",
      action: "Prayer Requests",
    },
    {
      number: "03",
      title: "Volunteer",
      description:
        "Find opportunities to serve and view your recorded ministry involvement.",
      link: "/volunteer",
      action: "Find Opportunities",
    },
    {
      number: "04",
      title: "New Life Path",
      description:
        "Follow your discipleship journey and view your approved milestones.",
      link: "/new-life-path",
      action: "View Your Path",
    },
  ];

  return (
    <div className="member-dashboard">
      <section className="hero">
        <div>
          <span className="eyebrow">MEMBER DASHBOARD</span>

          <h2>Welcome to NLIC Connect</h2>

          {member && (
            <div className="md-identity">
              <strong>{member.email}</strong>
              <span>{roleLabel}</span>
            </div>
          )}

          <p>
            Stay connected with New Life in Christ Ministries
            through upcoming events, prayer, service
            opportunities, and your New Life Path.
          </p>

          <div className="hero-actions">
            <Link className="primary-button" to="/events">
              View Upcoming Events
            </Link>

            <Link
              className="secondary-button"
              to="/new-life-path"
            >
              View New Life Path
            </Link>
          </div>
        </div>

        <div className="verse-card">
          <span>COMMUNITY</span>

          <blockquote>
            “For where two or three gather in my name,
            there am I with them.”
          </blockquote>

          <p>Matthew 18:20</p>
        </div>
      </section>

      <section className="dashboard-section md-overview">
        <div className="md-section-heading">
          <div>
            <span className="eyebrow">YOUR INVOLVEMENT</span>
            <h2>Your Personal Overview</h2>

            <p>
              Stay connected with your church activities
              and discipleship journey.
            </p>
          </div>

          <button
            type="button"
            className="md-refresh"
            onClick={refreshDashboard}
            disabled={loading}
          >
            {loading ? "Loading..." : "Refresh Dashboard"}
          </button>
        </div>

        {loading && (
          <p className="md-notice" role="status">
            Loading your personal dashboard...
          </p>
        )}

        {error && (
          <p className="md-notice md-error" role="alert">
            {error}
          </p>
        )}

        {dashboard && !loading && (
          <>
            <div className="md-panel-grid">
              <DashboardPanel
                title="My New Life Path"
                link="/new-life-path"
                linkLabel="View Path"
              >
                {dashboard.path ? (
                  <>
                    <div className="md-path-progress">
                      <strong>{progressPercent}%</strong>

                      <span>
                        {completedSteps} of {steps.length}
                        {" "}milestones approved
                      </span>
                    </div>

                    <progress
                      className="md-progress-bar"
                      value={progressPercent}
                      max={100}
                      aria-label="Approved New Life Path progress"
                    />

                    <div className="md-metrics">
                      <DashboardMetric
                        label="Approved"
                        value={completedSteps}
                      />

                      <DashboardMetric
                        label="Pending Review"
                        value={pendingSteps}
                      />
                    </div>

                    <p className="md-note">
                      Track your activities and continue growing.
                      This is not a measure of your faith.
                    </p>
                  </>
                ) : (
                  <Unavailable module="New Life Path" />
                )}
              </DashboardPanel>

              <DashboardPanel
                title="Upcoming Events"
                link="/events"
                linkLabel="View Events"
              >
                {dashboard.events ? (
                  <>
                    <div className="md-metrics">
                      <DashboardMetric
                        label="Upcoming Events"
                        value={upcomingEvents.length}
                      />

                      <DashboardMetric
                        label="My Upcoming RSVPs"
                        value={upcomingRsvps}
                      />
                    </div>

                    <div className="md-activity-list">
                      {upcomingEvents.slice(0, 3).map(
                        (event) => (
                          <div
                            className="md-activity"
                            key={event.eventId}
                          >
                            <div>
                              <strong>{event.title}</strong>
                              <small>
                                {formatDate(event.eventDate)}
                              </small>
                            </div>

                            {registeredEventIds.has(
                              event.eventId
                            ) && (
                              <span className="md-status">
                                Registered
                              </span>
                            )}
                          </div>
                        )
                      )}

                      {upcomingEvents.length === 0 && (
                        <p className="md-note">
                          No upcoming events are scheduled.
                        </p>
                      )}
                    </div>
                  </>
                ) : (
                  <Unavailable module="Event" />
                )}
              </DashboardPanel>

              <DashboardPanel
                title="My Volunteer Involvement"
                link="/volunteer"
                linkLabel="View Opportunities"
              >
                {dashboard.volunteer ? (
                  <>
                    <div className="md-metrics md-three-metrics">
                      <DashboardMetric
                        label="Available"
                        value={opportunities.length}
                      />

                      <DashboardMetric
                        label="Signed Up"
                        value={activeSignups}
                      />

                      <DashboardMetric
                        label="Completed"
                        value={completedService}
                      />
                    </div>

                    <div className="md-activity-list">
                      {opportunities.slice(0, 2).map(
                        (opportunity) => (
                          <div
                            className="md-activity"
                            key={opportunity.opportunityId}
                          >
                            <div>
                              <strong>
                                {opportunity.title}
                              </strong>

                              <small>
                                {formatDate(
                                  opportunity.startDate
                                )}
                              </small>
                            </div>

                            {signups.some(
                              (signup) =>
                                signup.opportunityId ===
                                  opportunity.opportunityId &&
                                signup.status === "SIGNED_UP"
                            ) && (
                              <span className="md-status">
                                Signed Up
                              </span>
                            )}
                          </div>
                        )
                      )}

                      {opportunities.length === 0 && (
                        <p className="md-note">
                          No upcoming volunteer opportunities
                          are currently available.
                        </p>
                      )}
                    </div>
                  </>
                ) : (
                  <Unavailable module="Volunteer" />
                )}
              </DashboardPanel>

              <DashboardPanel
                title="Prayer and Community"
                link="/prayer"
                linkLabel="View Prayer Requests"
              >
                <div className="md-prayer-content">
                  <span className="eyebrow">PRAY TOGETHER</span>

                  <h4>You are not alone.</h4>

                  <p>
                    Submit a prayer request, choose the
                    appropriate privacy setting, or pray for
                    others in our church community.
                  </p>

                  <Link
                    className="md-prayer-button"
                    to="/prayer"
                  >
                    Go to Prayer Requests
                  </Link>
                </div>

                <p className="md-note">
                  Prayer request contents are not displayed
                  on this dashboard to protect member privacy.
                </p>
              </DashboardPanel>
            </div>

            <p className="md-updated">
              Last refreshed: {formatDate(dashboard.loadedAt)}
            </p>
          </>
        )}
      </section>

      <section className="dashboard-section md-quick-links">
        <div className="section-heading">
          <div>
            <span className="eyebrow">GET CONNECTED</span>
            <h2>Your NLIC Community</h2>
          </div>

          <p>
            Access the tools designed to help members
            connect, grow, and serve.
          </p>
        </div>

        <div className="feature-grid">
          {features.map((feature) => (
            <Link
              className="feature-card"
              to={feature.link}
              key={feature.number}
            >
              <div className="feature-icon">
                {feature.number}
              </div>

              <h3>{feature.title}</h3>

              <p>{feature.description}</p>

              <span>{feature.action} →</span>
            </Link>
          ))}
        </div>
      </section>
    </div>
  );
}

export default Dashboard;
