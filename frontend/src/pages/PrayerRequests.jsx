import { useEffect, useState } from "react";

function PrayerRequests() {
  const [requests, setRequests] = useState([]);
  const [privateRequests, setPrivateRequests] = useState([]);
  const [isLeadership, setIsLeadership] = useState(false);
  const [privateLoading, setPrivateLoading] = useState(false);
  const [privateError, setPrivateError] = useState("");
  const [refreshVersion, setRefreshVersion] = useState(0);
  const [formData, setFormData] = useState({
    title: "",
    requestText: "",
    privacyLevel: "PRIVATE",
  });

  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  useEffect(() => {
    const controller = new AbortController();

    const options = {
      credentials: "include",
      cache: "no-store",
      signal: controller.signal,
    };

    const loadPublicRequests = async () => {
      try {
        const response = await fetch("/api/prayer-requests/public", options);

        if (!response.ok) {
          throw new Error("Unable to retrieve public requests.");
        }

        const data = await response.json();

        if (!controller.signal.aborted) {
          setRequests(data);
        }
      } catch {
        if (!controller.signal.aborted) {
          setRequests([]);
          setError("Prayer requests could not be loaded.");
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    };

    const loadPrivateRequests = async () => {
      try {
        const authResponse = await fetch("/api/auth/me", options);

        if (!authResponse.ok) {
          return;
        }

        const user = await authResponse.json();

        if (controller.signal.aborted) {
          return;
        }

        const leadership = user.roles?.some(
          (role) => role === "ROLE_ADMIN" || role === "ROLE_LEADER",
        );

        if (!leadership) {
          return;
        }

        setIsLeadership(true);
        setPrivateLoading(true);

        const response = await fetch("/api/prayer-requests", options);

        if (response.status === 401 || response.status === 403) {
          if (!controller.signal.aborted) {
            setIsLeadership(false);
            setPrivateRequests([]);
          }
          return;
        }

        if (!response.ok) {
          throw new Error("Unable to retrieve private requests.");
        }

        const data = await response.json();

        if (!controller.signal.aborted) {
          setPrivateRequests(
            data.filter((request) => request.privacyLevel === "PRIVATE"),
          );
        }
      } catch {
        if (!controller.signal.aborted) {
          setPrivateRequests([]);
          setPrivateError("Confidential prayer requests could not be loaded.");
        }
      } finally {
        if (!controller.signal.aborted) {
          setPrivateLoading(false);
        }
      }
    };

    loadPublicRequests();
    loadPrivateRequests();

    return () => controller.abort();
  }, [refreshVersion]);

  const handleChange = (event) => {
    const { name, value } = event.target;

    setFormData((previous) => ({
      ...previous,
      [name]: value,
    }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();

    setSubmitting(true);
    setMessage("");
    setError("");

    const requestBody = {
      title: formData.title,
      requestText: formData.requestText,
      privacyLevel: formData.privacyLevel,
    };

    try {
      // Retrieve a CSRF token for the current session.
      const csrfResponse = await fetch("/api/auth/csrf", {
        method: "GET",
        credentials: "include",
      });

      if (!csrfResponse.ok) {
        throw new Error("Unable to initialize secure submission.");
      }

      const csrf = await csrfResponse.json();

      // Submit the prayer request as the authenticated member.
      const response = await fetch("/api/prayer-requests", {
        method: "POST",
        credentials: "include",
        headers: {
          "Content-Type": "application/json",
          [csrf.headerName]: csrf.token,
        },
        body: JSON.stringify(requestBody),
      });

      if (!response.ok) {
        throw new Error("Prayer request submission failed.");
      }

      setFormData({
        title: "",
        requestText: "",
        privacyLevel: "PRIVATE",
      });

      setMessage("Your prayer request has been submitted successfully.");

      // Refresh prayer requests after successful submission.
      setLoading(true);
      setPrivateRequests([]);
      setIsLeadership(false);
      setPrivateLoading(false);
      setPrivateError("");
      setRefreshVersion((previous) => previous + 1);
    } catch (err) {
      console.error(err);
      setError("Your prayer request could not be submitted. Please try again.");
    } finally {
      setSubmitting(false);
    }
  };

  const formatDate = (dateValue) => {
    if (!dateValue) return "";

    return new Date(dateValue).toLocaleDateString("en-US", {
      month: "short",
      day: "numeric",
      year: "numeric",
    });
  };

  return (
    <div className="prayer-page">
      <section className="prayer-hero">
        <span className="eyebrow">CONNECT THROUGH PRAYER</span>

        <h2>Prayer Requests</h2>

        <p>
          Share what is on your heart with the New Life in Christ Ministries
          community. Every request matters, whether you choose to share it with
          the church or keep it private.
        </p>
      </section>

      <section className="prayer-content">
        <div className="prayer-form-section">
          <span className="eyebrow">WE ARE HERE FOR YOU</span>
          <h2>How Can We Pray for You?</h2>

          <p className="section-description">
            Submit a prayer request below. You can choose whether the request is
            private or visible to the church community.
          </p>

          <form className="prayer-form" onSubmit={handleSubmit}>
            <div className="form-group">
              <label htmlFor="title">Prayer Request Title</label>

              <input
                id="title"
                name="title"
                type="text"
                maxLength="100"
                value={formData.title}
                onChange={handleChange}
                placeholder="Example: Prayer for my family"
                required
              />
            </div>

            <div className="form-group">
              <label htmlFor="requestText">How can we pray for you?</label>

              <textarea
                id="requestText"
                name="requestText"
                rows="7"
                value={formData.requestText}
                onChange={handleChange}
                placeholder="Share your prayer request..."
                required
              />
            </div>

            <div className="form-group">
              <label htmlFor="privacyLevel">Privacy</label>

              <select
                id="privacyLevel"
                name="privacyLevel"
                value={formData.privacyLevel}
                onChange={handleChange}
              >
                <option value="PRIVATE">
                  Private - Church leadership only
                </option>

                <option value="PUBLIC">Public - NLIC community</option>
              </select>

              <small>
                Private requests are intended for authorized church leadership
                and are not displayed publicly.
              </small>
            </div>

            {message && <div className="prayer-success">{message}</div>}

            {error && <div className="prayer-error">{error}</div>}

            <button
              className="prayer-submit"
              type="submit"
              disabled={submitting}
            >
              {submitting ? "Submitting..." : "Submit Prayer Request"}
            </button>
          </form>
        </div>

        <div className="prayer-list-section">
          <span className="eyebrow">PRAY WITH US</span>
          <h2>Community Prayer Wall</h2>

          <p className="section-description">
            Public prayer requests shared by members of the NLIC community
            appear here.
          </p>

          {loading && (
            <div className="prayer-empty">Loading prayer requests...</div>
          )}

          {!loading && requests.length === 0 && (
            <div className="prayer-empty">
              <div className="prayer-symbol">+</div>

              <h3>No public requests yet</h3>

              <p>
                When community prayer requests are submitted, they will appear
                here.
              </p>
            </div>
          )}

          <div className="prayer-list">
            {requests.map((request) => (
              <article className="prayer-card" key={request.prayerRequestId}>
                <span className="prayer-label">PRAYER REQUEST</span>

                <h3>{request.title}</h3>

                <p>{request.requestText}</p>

                <div className="prayer-card-footer">
                  <span>NLIC Member</span>
                  <span>{formatDate(request.createdAt)}</span>
                </div>
              </article>
            ))}
          </div>
        </div>
      </section>
      {isLeadership && (
        <section className="prayer-content">
          <div className="prayer-list-section" style={{ gridColumn: "1 / -1" }}>
            <span className="eyebrow">AUTHORIZED LEADERSHIP ONLY</span>

            <h2>Confidential Leadership Prayer Requests</h2>

            <p className="section-description">
              These private requests have been entrusted to church leadership.
              Please treat all information with confidentiality, compassion, and
              discretion.
            </p>

            {privateLoading && (
              <div className="prayer-empty">
                Loading confidential requests...
              </div>
            )}

            {privateError && (
              <div className="prayer-error" role="alert">
                {privateError}
              </div>
            )}

            {!privateLoading &&
              !privateError &&
              privateRequests.length === 0 && (
                <div className="prayer-empty">
                  <h3>No private prayer requests</h3>
                  <p>
                    Private submissions will appear here for authorized
                    leadership.
                  </p>
                </div>
              )}

            <div className="prayer-list">
              {privateRequests.map((request) => (
                <article className="prayer-card" key={request.prayerRequestId}>
                  <span className="prayer-label">
                    PRIVATE · LEADERSHIP ONLY
                  </span>

                  <h3>{request.title}</h3>

                  <p>{request.requestText}</p>

                  <div className="prayer-card-footer">
                    <span>Confidential request</span>
                    <span>{formatDate(request.createdAt)}</span>
                  </div>
                </article>
              ))}
            </div>
          </div>
        </section>
      )}
    </div>
  );
}

export default PrayerRequests;
