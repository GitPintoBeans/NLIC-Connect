
import { useEffect, useState } from "react";

const API = "http://localhost:8080";

const STATUS_LABELS = {
  SIGNED_UP: "Signed Up",
  CANCELLED: "Cancelled",
  COMPLETED: "Completed",
};

async function request(path, options = {}) {
  const response = await fetch(`${API}${path}`, {
    ...options,
    credentials: "include",
  });

  const data = await response.json().catch(() => null);

  if (!response.ok) {
    const messages = {
      400: "Invalid volunteer signup request.",
      401: "Please sign in again.",
      403: "Your session is no longer authorized.",
      409: "This opportunity is no longer available or you are already registered.",
    };

    throw new Error(
      data?.message ||
      messages[response.status] ||
      "Unable to complete the volunteer request."
    );
  }

  return data;
}

function formatDate(value) {
  if (!value) return "Date to be announced";

  return new Date(value).toLocaleDateString("en-US", {
    month: "short",
    day: "numeric",
    year: "numeric",
  });
}

function formatTime(value) {
  if (!value) return "";

  return new Date(value).toLocaleTimeString("en-US", {
    hour: "numeric",
    minute: "2-digit",
  });
}

/**
 * Member-facing volunteer opportunities and
 * personal participation history.
 *
 * @author James Pinto
 */
function Volunteer() {
  const [opportunities, setOpportunities] = useState([]);
  const [signups, setSignups] = useState([]);
  const [loading, setLoading] = useState(true);
  const [signingUpId, setSigningUpId] = useState(null);
  const [error, setError] = useState("");
  const [loadError, setLoadError] = useState("");
  const [message, setMessage] = useState("");
  const [refreshCount, setRefreshCount] = useState(0);

  useEffect(() => {
    const controller = new AbortController();

    async function loadVolunteerData() {
      try {
        const [opportunityData, signupData] =
          await Promise.all([
            request("/api/volunteer/opportunities", {
              signal: controller.signal,
            }),

            request("/api/volunteer/signups/me", {
              signal: controller.signal,
            }),
          ]);

        if (!controller.signal.aborted) {
          setOpportunities(opportunityData);
          setSignups(signupData);
          setLoadError("");
        }
      } catch (err) {
        if (!controller.signal.aborted) {
          setOpportunities([]);
          setSignups([]);
          setLoadError(err.message);
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadVolunteerData();

    return () => controller.abort();
  }, [refreshCount]);

  const signedUpCount = signups.filter(
    (item) => item.status === "SIGNED_UP"
  ).length;

  const completedCount = signups.filter(
    (item) => item.status === "COMPLETED"
  ).length;

  const cancelledCount = signups.filter(
    (item) => item.status === "CANCELLED"
  ).length;

  function refreshData() {
    setLoading(true);
    setError("");
    setLoadError("");
    setRefreshCount((count) => count + 1);
  }

  async function handleSignup(opportunity) {
    if (signingUpId !== null || loading) return;

    try {
      setSigningUpId(opportunity.opportunityId);
      setMessage("");
      setError("");

      const csrf = await request("/api/auth/csrf");

      await request("/api/volunteer/signups", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          [csrf.headerName]: csrf.token,
        },
        body: JSON.stringify({
          opportunityId: opportunity.opportunityId,
        }),
      });

      setMessage(
        `You are now signed up to serve with ${opportunity.title}.`
      );

      refreshData();
    } catch (err) {
      setError(err.message);
    } finally {
      setSigningUpId(null);
    }
  }

  return (
    <main className="volunteer-page">
      <section className="volunteer-hero">
        <div className="volunteer-hero-content">
          <p className="section-label">MAKE A DIFFERENCE</p>
          <h1>Serve With Us</h1>

          <p>
            Use your gifts to serve New Life in Christ
            Ministries and make an impact in our church
            and community.
          </p>
        </div>
      </section>

      <section className="volunteer-content">
        <div className="volunteer-heading">
          <div>
            <p className="section-label">GET INVOLVED</p>
            <h2>Volunteer Opportunities</h2>
          </div>

          <p>
            Find a place to serve, connect with others,
            and make a difference.
          </p>
        </div>

        <button
          className="volunteer-refresh"
          type="button"
          onClick={refreshData}
          disabled={loading || signingUpId !== null}
        >
          Refresh Opportunities
        </button>

        {message && (
          <div className="volunteer-success" role="status">
            {message}
          </div>
        )}

        {error && (
          <div className="volunteer-error" role="alert">
            {error}
          </div>
        )}

        {loadError && (
          <div className="volunteer-error" role="alert">
            {loadError}
          </div>
        )}

        {loading && (
          <div className="volunteer-message" role="status">
            Loading volunteer opportunities...
          </div>
        )}

        {!loading && !loadError && (
          <>
            {opportunities.length === 0 ? (
              <div className="volunteer-message">
                <h3>No opportunities available yet</h3>
                <p>
                  Please check back soon for new ways to serve.
                </p>
              </div>
            ) : (
              <div className="volunteer-grid">
                {opportunities.map((opportunity) => {
                  const signup = signups.find(
                    (item) =>
                      item.opportunityId ===
                      opportunity.opportunityId
                  );

                  const alreadySignedUp =
                    signup?.status === "SIGNED_UP";

                  const completed =
                    signup?.status === "COMPLETED";

                  const cancelled =
                    signup?.status === "CANCELLED";

                  const signingUp =
                    signingUpId === opportunity.opportunityId;

                  return (
                    <article
                      className="volunteer-card"
                      key={opportunity.opportunityId}
                    >
                      <div className="volunteer-number">
                        {String(
                          opportunity.opportunityId
                        ).padStart(2, "0")}
                      </div>

                      <p className="section-label">SERVE</p>

                      <h3>{opportunity.title}</h3>

                      <p className="volunteer-description">
                        {opportunity.description}
                      </p>

                      <div className="volunteer-details">
                        <div>
                          <span>DATE</span>
                          <p>
                            {formatDate(opportunity.startDate)}
                          </p>
                        </div>

                        <div>
                          <span>TIME</span>
                          <p>
                            {formatTime(opportunity.startDate)}
                          </p>
                        </div>

                        <div>
                          <span>LOCATION</span>
                          <p>{opportunity.location || "NLIC"}</p>
                        </div>

                        {opportunity.minAge > 0 && (
                          <div>
                            <span>MINIMUM AGE</span>
                            <p>{opportunity.minAge}+</p>
                          </div>
                        )}
                      </div>

                      {cancelled && (
                        <p className="volunteer-history-note">
                          Your previous signup was cancelled.
                          You may rejoin while registration is open.
                        </p>
                      )}

                      <button
                        className={
                          alreadySignedUp || completed
                            ? "volunteer-button signed-up"
                            : "volunteer-button"
                        }
                        type="button"
                        disabled={
                          alreadySignedUp ||
                          completed ||
                          signingUpId !== null
                        }
                        onClick={() =>
                          handleSignup(opportunity)
                        }
                      >
                        {completed
                          ? "✓ Service Completed"
                          : alreadySignedUp
                            ? "✓ You're Signed Up"
                            : signingUp
                              ? "Signing Up..."
                              : cancelled
                                ? "Rejoin Opportunity"
                                : "Sign Up to Serve"}
                      </button>
                    </article>
                  );
                })}
              </div>
            )}

            <section
              className="volunteer-history"
              aria-labelledby="volunteer-history-title"
            >
              <p className="section-label">MY INVOLVEMENT</p>

              <h2 id="volunteer-history-title">
                My Volunteer History
              </h2>

              <p className="volunteer-history-note">
                View your volunteer registrations and
                recorded participation.
              </p>

              <div className="volunteer-history-metrics">
                {[
                  ["Signed Up", signedUpCount],
                  ["Completed", completedCount],
                  ["Cancelled", cancelledCount],
                ].map(([label, count]) => (
                  <div
                    className="volunteer-history-metric"
                    key={label}
                  >
                    <span>{label}</span>
                    <strong>{count}</strong>
                  </div>
                ))}
              </div>

              {signups.length === 0 ? (
                <p className="volunteer-history-note">
                  You have not signed up for any
                  volunteer opportunities yet.
                </p>
              ) : (
                <div className="volunteer-history-list">
                  {signups.map((signup) => {
                    const opportunity = opportunities.find(
                      (item) =>
                        item.opportunityId ===
                        signup.opportunityId
                    );

                    return (
                      <article
                        className="volunteer-history-row"
                        key={signup.signupId}
                      >
                        <div>
                          <strong>
                            {opportunity?.title ||
                              `Opportunity #${signup.opportunityId}`}
                          </strong>

                          <small>
                            Registered {formatDate(signup.signupDate)}
                          </small>
                        </div>

                        <span
                          className={`volunteer-history-status volunteer-history-${signup.status.toLowerCase()}`}
                        >
                          {STATUS_LABELS[signup.status] ||
                            signup.status}
                        </span>
                      </article>
                    );
                  })}
                </div>
              )}

              <p className="volunteer-history-note">
                Participation completion is recorded by
                authorized church leadership.
              </p>
            </section>
          </>
        )}
      </section>
    </main>
  );
}

export default Volunteer;
