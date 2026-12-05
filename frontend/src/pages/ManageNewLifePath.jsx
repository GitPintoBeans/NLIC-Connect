
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import "./ManageEvents.css";
import "./ManageNewLifePath.css";

const API = "http://localhost:8080";
const PATH_API = "/api/new-life-path";

const STATUS_LABELS = {
  NOT_STARTED: "Not Started",
  IN_PROGRESS: "In Progress",
  PENDING_REVIEW: "Pending Review",
  COMPLETED: "Completed",
};

/**
 * Sends authenticated requests to the NLIC backend.
 */
async function request(path, options = {}) {
  const response = await fetch(`${API}${path}`, {
    ...options,
    credentials: "include",
  });

  if (!response.ok) {
    const messages = {
      400: "Invalid milestone review request.",
      401: "Please sign in again.",
      403: "You do not have permission for this operation.",
      404: "The requested milestone or member was not found.",
      409: "This milestone cannot be updated in its current state. Refresh the page.",
    };

    const error = new Error(
      messages[response.status] ||
      "Unable to complete the request."
    );

    error.status = response.status;
    throw error;
  }

  return response.json();
}

/**
 * Leadership management for New Life Path.
 *
 * @author James Pinto
 */
function ManageNewLifePath() {
  const [participants, setParticipants] = useState([]);
  const [steps, setSteps] = useState([]);
  const [search, setSearch] = useState("");
  const [filter, setFilter] = useState("ALL");
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [refreshCount, setRefreshCount] = useState(0);

  useEffect(() => {
    const controller = new AbortController();

    async function loadManagement() {
      try {
        setLoading(true);
        setError("");

        const [memberData, stepData] = await Promise.all([
          request(`${PATH_API}/management/participants`, {
            signal: controller.signal,
          }),
          request(`${PATH_API}/steps`, {
            signal: controller.signal,
          }),
        ]);

        if (!controller.signal.aborted) {
          setParticipants(memberData);
          setSteps(stepData);
        }
      } catch (err) {
        if (!controller.signal.aborted) {
          setParticipants([]);
          setSteps([]);
          setError(err.message);
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadManagement();

    return () => controller.abort();
  }, [refreshCount]);

  const allMilestones = participants.flatMap(
    (member) => member.milestones
  );

  const pendingCount = allMilestones.filter(
    (milestone) => milestone.status === "PENDING_REVIEW"
  ).length;

  const completedCount = allMilestones.filter(
    (milestone) => milestone.status === "COMPLETED"
  ).length;

  const startedCount = participants.filter(
    (member) => member.milestones.some(
      (milestone) => milestone.status !== "NOT_STARTED"
    )
  ).length;

  const rows = participants.flatMap((member) =>
    member.milestones.map((milestone) => ({
      ...milestone,
      userId: member.userId,
      name: `${member.firstName} ${member.lastName}`,
      reviewable: member.reviewable,
      title:
        steps.find((step) => step.stepId === milestone.stepId)
          ?.title || `Step ${milestone.stepId}`,
    }))
  );

  const visibleRows = rows.filter((row) => {
    const matchesSearch =
      `${row.name} ${row.userId} #${row.userId}`
        .toLowerCase()
        .includes(search.trim().toLowerCase());

    const matchesStatus =
      filter === "ALL" || row.status === filter;

    return matchesSearch && matchesStatus;
  });

  async function reviewMilestone(row, decision) {
    if (!row.reviewable || busy) return;

    const action = {
      APPROVE: "Approve",
      RETURN: "Return",
      RECORD: "Record completion for",
    }[decision];

    if (!window.confirm(
      `${action} ${row.name} (Member #${row.userId})'s milestone "${row.title}"?`
    )) {
      return;
    }

    try {
      setBusy(true);
      setError("");
      setMessage("");

      const csrf = await request("/api/auth/csrf");

      const updated = await request(
        `${PATH_API}/management/${row.userId}/${row.stepId}/review`,
        {
          method: "PUT",
          headers: {
            "Content-Type": "application/json",
            [csrf.headerName]: csrf.token,
          },
          body: JSON.stringify({ decision }),
        }
      );

      setParticipants((current) =>
        current.map((member) =>
          member.userId !== row.userId
            ? member
            : {
                ...member,
                milestones: member.milestones.map(
                  (milestone) =>
                    milestone.stepId !== row.stepId
                      ? milestone
                      : {
                          ...milestone,
                          status: updated.status,
                          completedDate: updated.completedDate,
                        }
                ),
              }
        )
      );

      setMessage(
        decision === "RETURN"
          ? `${row.name}'s milestone was returned for resubmission.`
          : `${row.name}'s milestone was marked complete.`
      );
    } catch (err) {
      setError(err.message);

      if (err.status === 401 || err.status === 403) {
        setParticipants([]);
        setSteps([]);
      }
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="manage-events nlp-management">
      <header className="manage-events-header">
        <Link className="nlp-back" to="/new-life-path">
          ← My New Life Path
        </Link>

        <p className="manage-eyebrow">
          NLIC CONNECT • CHURCH LEADERSHIP
        </p>

        <h1>New Life Path Management</h1>

        <p>
          Monitor discipleship progress, review milestone
          submissions, and guide members through their
          spiritual journey.
        </p>

        <button
          type="button"
          disabled={loading || busy}
          onClick={() => {
            setMessage("");
            setRefreshCount((count) => count + 1);
          }}
        >
          Refresh Progress
        </button>
      </header>

      {error && (
        <p className="manage-notice manage-error" role="alert">
          {error}
        </p>
      )}

      {message && (
        <p className="manage-notice manage-success" role="status">
          {message}
        </p>
      )}

      {loading ? (
        <p role="status">Loading discipleship progress...</p>
      ) : (
        <>
          <section
            className="nlp-metrics"
            aria-label="Discipleship overview"
          >
            {[
              ["Active Accounts", participants.length],
              ["Participants Started", startedCount],
              ["Pending Reviews", pendingCount],
              ["Completed Milestones", completedCount],
            ].map(([label, value]) => (
              <div className="nlp-metric" key={label}>
                <span>{label}</span>
                <strong>{value}</strong>
              </div>
            ))}
          </section>

          <section className="manage-panel">
            <h2>Participant Progress</h2>

            <div className="nlp-filters">
              <label>
                Search participants
                <input
                  type="search"
                  placeholder="Search by member name or ID..."
                  value={search}
                  onChange={(event) =>
                    setSearch(event.target.value)
                  }
                />
              </label>

              <label>
                Milestone status
                <select
                  value={filter}
                  onChange={(event) =>
                    setFilter(event.target.value)
                  }
                >
                  <option value="ALL">All statuses</option>
                  {Object.entries(STATUS_LABELS).map(
                    ([value, label]) => (
                      <option key={value} value={value}>
                        {label}
                      </option>
                    )
                  )}
                </select>
              </label>
            </div>

            <p className="nlp-count">
              Showing {visibleRows.length} of {rows.length}
              {" "}milestones
            </p>

            <p className="nlp-mobile-hint">
              Swipe horizontally to view all milestone details
              and available actions.
            </p>

            <div
              className="manage-table-wrap"
              tabIndex={0}
              role="region"
              aria-label="Participant milestone table"
            >
              <table className="manage-table nlp-table">
                <thead>
                  <tr>
                    <th scope="col">Participant</th>
                    <th scope="col">Milestone</th>
                    <th scope="col">Status</th>
                    <th scope="col">Completed</th>
                    <th scope="col">Actions</th>
                  </tr>
                </thead>

                <tbody>
                  {visibleRows.map((row) => (
                    <tr key={`${row.userId}-${row.stepId}`}>
                      <td>
                        <strong>{row.name}</strong>
                        <span className="nlp-member-id">
                            Member #{row.userId}
                        </span>
                      </td>

                      <td>{row.title}</td>

                      <td>
                        <span
                          className={`nlp-status nlp-${row.status.toLowerCase()}`}
                        >
                          {STATUS_LABELS[row.status] ||
                            row.status}
                        </span>
                      </td>

                      <td>{row.completedDate || "—"}</td>

                      <td>
                        {!row.reviewable ? (
                          <span className="nlp-count">
                            Own milestone
                          </span>
                        ) : row.status === "COMPLETED" ? (
                          <span className="nlp-complete">
                            Completed
                          </span>
                        ) : (
                          <div className="manage-row-actions">
                            {row.status === "PENDING_REVIEW" ? (
                              <>
                                <button
                                  type="button"
                                  className="manage-primary"
                                  disabled={busy}
                                  onClick={() =>
                                    reviewMilestone(row, "APPROVE")
                                  }
                                  aria-label={`Approve ${row.name}: ${row.title}`}
                                >
                                  Approve
                                </button>

                                <button
                                  type="button"
                                  disabled={busy}
                                  onClick={() =>
                                    reviewMilestone(row, "RETURN")
                                  }
                                  aria-label={`Return ${row.name}: ${row.title}`}
                                >
                                  Return
                                </button>
                              </>
                            ) : (
                              <button
                                type="button"
                                disabled={busy}
                                onClick={() =>
                                  reviewMilestone(row, "RECORD")
                                }
                                aria-label={`Record completion for ${row.name}: ${row.title}`}
                              >
                                Record Completion
                              </button>
                            )}
                          </div>
                        )}
                      </td>
                    </tr>
                  ))}

                  {visibleRows.length === 0 && (
                    <tr>
                      <td colSpan={5}>
                        No matching milestones found.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>

            <p className="nlp-count">
              Leadership may review other members' milestones.
              Self-approval is not permitted.
            </p>
          </section>
        </>
      )}
    </div>
  );
}

export default ManageNewLifePath;
