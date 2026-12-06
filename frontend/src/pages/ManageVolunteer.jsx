
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import "./ManageEvents.css";
import "./ManageVolunteer.css";

const API = "http://localhost:8080";
const MANAGEMENT = "/api/volunteer/management";

const EMPTY_FORM = {
  title: "",
  description: "",
  minAge: "",
  startDate: "",
  endDate: "",
  location: "",
  active: true,
};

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

  if (!response.ok) {
    const messages = {
      400: "Invalid information. Check the form and dates.",
      401: "Please sign in again.",
      403: "You do not have permission for this operation.",
      404: "The requested record was not found.",
      409: "This operation conflicts with the current record status or schedule.",
    };

    const error = new Error(
      messages[response.status] ||
      "Unable to complete the volunteer management request."
    );

    error.status = response.status;
    throw error;
  }

  return response.json();
}

async function writeRequest(path, method, body) {
  const csrf = await request("/api/auth/csrf");

  return request(path, {
    method,
    headers: {
      "Content-Type": "application/json",
      [csrf.headerName]: csrf.token,
    },
    body: JSON.stringify(body),
  });
}

function displayDate(value) {
  if (!value) return "—";

  return new Date(value).toLocaleString("en-US", {
    month: "short",
    day: "numeric",
    year: "numeric",
    hour: "numeric",
    minute: "2-digit",
  });
}

function opportunityStatus(opportunity, currentTime) {
  if (!opportunity.active) return "Inactive";

  if (
    new Date(opportunity.startDate).getTime() <= currentTime
  ) {
    return "Past / Started";
  }

  return "Open";
}

/**
 * Leadership interface for volunteer opportunity
 * administration and participation reporting.
 *
 * @author James Pinto
 */
export default function ManageVolunteer() {
  const [opportunities, setOpportunities] = useState([]);
  const [roster, setRoster] = useState([]);

  const [form, setForm] = useState({ ...EMPTY_FORM });
  const [editingId, setEditingId] = useState(null);
  const [selectedId, setSelectedId] = useState(null);

  const [loading, setLoading] = useState(true);
  const [rosterLoading, setRosterLoading] = useState(false);
  const [busy, setBusy] = useState(false);

  const [error, setError] = useState("");
  const [rosterError, setRosterError] = useState("");
  const [message, setMessage] = useState("");

  const [search, setSearch] = useState("");
  const [filter, setFilter] = useState("ALL");
  const [rosterSearch, setRosterSearch] = useState("");
  const [rosterFilter, setRosterFilter] = useState("ALL");

  const [refreshCount, setRefreshCount] = useState(0);
  const [rosterRefresh, setRosterRefresh] = useState(0);

  const [currentTime, setCurrentTime] = useState(
    () => Date.now()
  );

  useEffect(() => {
    const timer = window.setInterval(() => {
        setCurrentTime(Date.now());
    }, 30000);

    return () => window.clearInterval(timer);
  }, []);

  useEffect(() => {
    const controller = new AbortController();

    request(`${MANAGEMENT}/opportunities`, {
      signal: controller.signal,
    })
      .then((data) => {
        if (!controller.signal.aborted) {
          setOpportunities(data);
        }
      })
      .catch((err) => {
        if (!controller.signal.aborted) {
          setOpportunities([]);
          setError(err.message);
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      });

    return () => controller.abort();
  }, [refreshCount]);

  useEffect(() => {
    if (selectedId === null) return;

    const controller = new AbortController();

    request(
      `${MANAGEMENT}/opportunities/${selectedId}/roster`,
      { signal: controller.signal }
    )
      .then((data) => {
        if (!controller.signal.aborted) {
          setRoster(data);
        }
      })
      .catch((err) => {
        if (!controller.signal.aborted) {
          setRoster([]);
          setRosterError(err.message);
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setRosterLoading(false);
        }
      });

    return () => controller.abort();
  }, [selectedId, rosterRefresh]);

  const selectedOpportunity = opportunities.find(
    (item) => item.opportunityId === selectedId
  );

  const openCount = opportunities.filter(
    (item) => opportunityStatus(item, currentTime) === "Open"
  ).length;

  const inactiveCount = opportunities.filter(
    (item) => !item.active
  ).length;

  const pastCount = opportunities.filter(
    (item) => opportunityStatus(item, currentTime) === "Past / Started"
  ).length;

  const visibleOpportunities = opportunities.filter((item) => {
    const matchesSearch =
      `${item.title} ${item.location || ""} ${item.opportunityId}`
        .toLowerCase()
        .includes(search.trim().toLowerCase());

    const matchesFilter =
      filter === "ALL" ||
      opportunityStatus(item, currentTime) === filter;

    return matchesSearch && matchesFilter;
  });

  const visibleRoster = roster.filter((item) => {
    const matchesSearch =
      `${item.firstName} ${item.lastName} ${item.userId} #${item.userId}`
        .toLowerCase()
        .includes(rosterSearch.trim().toLowerCase());

    const matchesFilter =
      rosterFilter === "ALL" ||
      item.status === rosterFilter;

    return matchesSearch && matchesFilter;
  });

  const editingOpportunity = opportunities.find(
    (item) => item.opportunityId === editingId
  );

  const historicalEdit =
    editingOpportunity &&
    new Date(editingOpportunity.startDate).getTime() <= currentTime;

  function clearUnauthorizedData(err) {
    if (err.status === 401 || err.status === 403) {
      setOpportunities([]);
      setRoster([]);
      setSelectedId(null);
      setEditingId(null);
      setForm({ ...EMPTY_FORM });
    }
  }

  function changeField(event) {
    const { name, value, checked, type } = event.target;

    setForm((current) => ({
      ...current,
      [name]: type === "checkbox" ? checked : value,
    }));
  }

  function resetForm() {
    setForm({ ...EMPTY_FORM });
    setEditingId(null);
  }

  function startEdit(item) {
    setEditingId(item.opportunityId);

    setForm({
      title: item.title,
      description: item.description || "",
      minAge: item.minAge ?? "",
      startDate: item.startDate?.slice(0, 19) || "",
      endDate: item.endDate?.slice(0, 19) || "",
      location: item.location || "",
      active: Boolean(item.active),
    });

    setError("");
    setMessage("");

    document.getElementById("volunteer-title")?.focus();
  }

  function refreshOpportunities() {
    setLoading(true);
    setError("");
    setMessage("");
    setOpportunities([]);
    setSelectedId(null);
    setRoster([]);
    setRosterError("");
    resetForm();
    setRefreshCount((count) => count + 1);
  }

  function openRoster(item) {
    setRoster([]);
    setRosterError("");
    setRosterLoading(true);
    setRosterSearch("");
    setRosterFilter("ALL");
    setSelectedId(item.opportunityId);
    setRosterRefresh((count) => count + 1);
  }

  function refreshRoster() {
    setRosterLoading(true);
    setRoster([]);
    setRosterError("");
    setRosterRefresh((count) => count + 1);
  }

  function saveLocalOpportunity(updated) {
    setOpportunities((current) =>
      [
        ...current.filter(
          (item) =>
            item.opportunityId !== updated.opportunityId
        ),
        updated,
      ].sort((a, b) =>
        b.startDate.localeCompare(a.startDate)
      )
    );
  }

  async function saveOpportunity(event) {
    event.preventDefault();

    if (busy) return;

    setError("");
    setMessage("");

    const body = {
      ...form,
      title: form.title.trim(),
      minAge:
        form.minAge === "" ? null : Number(form.minAge),
      endDate: form.endDate || null,
    };

    if (
      body.endDate &&
      new Date(body.endDate) < new Date(body.startDate)
    ) {
      setError("End date cannot be before the start date.");
      return;
    }

    const isEditing = editingId !== null;

    const path = isEditing
      ? `${MANAGEMENT}/opportunities/${editingId}`
      : `${MANAGEMENT}/opportunities`;

    try {
      setBusy(true);

      const updated = await writeRequest(
        path,
        isEditing ? "PUT" : "POST",
        body
      );

      saveLocalOpportunity(updated);
      resetForm();

      setMessage(
        isEditing
          ? "Volunteer opportunity updated successfully."
          : "Volunteer opportunity created successfully."
      );
    } catch (err) {
      setError(err.message);
      clearUnauthorizedData(err);
    } finally {
      setBusy(false);
    }
  }

  async function toggleAvailability(item) {
    if (busy) return;

    const action = item.active ? "Deactivate" : "Activate";

    if (!window.confirm(`${action} "${item.title}"?`)) {
      return;
    }

    try {
      setBusy(true);
      setError("");
      setMessage("");

      const updated = await writeRequest(
        `${MANAGEMENT}/opportunities/${item.opportunityId}`,
        "PUT",
        {
          title: item.title,
          description: item.description,
          minAge: item.minAge,
          startDate: item.startDate,
          endDate: item.endDate,
          location: item.location,
          active: !item.active,
        }
      );

      saveLocalOpportunity(updated);

      if (editingId === item.opportunityId) {
        setForm((current) => ({
          ...current,
          active: updated.active,
        }));
      }

      setMessage(
        `Opportunity ${updated.active ? "activated" : "deactivated"}.`
      );
    } catch (err) {
      setError(err.message);
      clearUnauthorizedData(err);
    } finally {
      setBusy(false);
    }
  }

  async function updateParticipation(item, status) {
    if (busy || !selectedOpportunity) return;

    const name = `${item.firstName} ${item.lastName}`;

    const action = status === "COMPLETED"
      ? "Record completed service for"
      : "Cancel the signup for";

    if (!window.confirm(
      `${action} ${name} (Member #${item.userId})?`
    )) {
      return;
    }

    try {
      setBusy(true);
      setRosterError("");
      setMessage("");

      const updated = await writeRequest(
        `${MANAGEMENT}/opportunities/${selectedId}/signups/${item.signupId}/status`,
        "PUT",
        { status }
      );

      setRoster((current) =>
        current.map((record) =>
          record.signupId === updated.signupId
            ? updated
            : record
        )
      );

      setMessage(
        `Participation updated for ${name}.`
      );
    } catch (err) {
      setRosterError(err.message);
      clearUnauthorizedData(err);
    } finally {
      setBusy(false);
    }
  }

  const canComplete =
    selectedOpportunity &&
    new Date(
      selectedOpportunity.endDate ||
      selectedOpportunity.startDate
    ).getTime() <= currentTime;

  return (
    <main className="manage-events volunteer-management">
      <header className="manage-events-header">
        <Link className="vm-back" to="/volunteer">
          ← Volunteer Opportunities
        </Link>

        <p className="manage-eyebrow">
          NLIC CONNECT • CHURCH LEADERSHIP
        </p>

        <h1>Volunteer Management</h1>

        <p>
          Coordinate ministry opportunities, manage volunteer
          rosters, and record member participation.
        </p>

        <button
          type="button"
          onClick={refreshOpportunities}
          disabled={loading || busy || rosterLoading}
        >
          Refresh Opportunities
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
        <p role="status">Loading volunteer opportunities...</p>
      ) : (
        <>
          <section
            className="vm-metrics"
            aria-label="Volunteer opportunity overview"
          >
            {[
              ["Total Opportunities", opportunities.length],
              ["Open Opportunities", openCount],
              ["Past / Started", pastCount],
              ["Inactive", inactiveCount],
            ].map(([label, value]) => (
              <div className="vm-metric" key={label}>
                <span>{label}</span>
                <strong>{value}</strong>
              </div>
            ))}
          </section>

          <section className="manage-panel">
            <h2>
              {editingId === null
                ? "Create Volunteer Opportunity"
                : `Edit Opportunity #${editingId}`}
            </h2>

            <form
              className="manage-form"
              onSubmit={saveOpportunity}
            >
              <label>
                Opportunity title
                <input
                  id="volunteer-title"
                  name="title"
                  value={form.title}
                  onChange={changeField}
                  required
                  maxLength={100}
                  disabled={busy}
                />
              </label>

              <label>
                Location
                <input
                  name="location"
                  value={form.location}
                  onChange={changeField}
                  maxLength={255}
                  disabled={busy}
                />
              </label>

              <label>
                Start date and time
                <input
                  type="datetime-local"
                  name="startDate"
                  value={form.startDate}
                  onChange={changeField}
                  required
                  step="1"
                  disabled={busy || historicalEdit}
                />
              </label>

              <label>
                End date and time
                <input
                  type="datetime-local"
                  name="endDate"
                  value={form.endDate}
                  onChange={changeField}
                  step="1"
                  disabled={busy || historicalEdit}
                />
              </label>

              {historicalEdit && (
                <p className="manage-full-width vm-help">
                  Scheduling cannot be changed after an
                  opportunity has started.
                </p>
              )}

              <label>
                Minimum age (optional)
                <input
                  type="number"
                  name="minAge"
                  value={form.minAge}
                  onChange={changeField}
                  min="0"
                  step="1"
                  disabled={busy}
                />
              </label>

              <label className="manage-checkbox">
                <input
                  type="checkbox"
                  name="active"
                  checked={form.active}
                  onChange={changeField}
                  disabled={busy}
                />
                Active opportunity
              </label>

              <label className="manage-full-width">
                Description
                <textarea
                  name="description"
                  value={form.description}
                  onChange={changeField}
                  rows={4}
                  maxLength={5000}
                  disabled={busy}
                />
              </label>

              <div className="manage-actions">
                <button
                  className="manage-primary"
                  type="submit"
                  disabled={busy}
                >
                  {busy
                    ? "Processing..."
                    : editingId === null
                      ? "Create Opportunity"
                      : "Save Changes"}
                </button>

                <button
                  type="button"
                  onClick={resetForm}
                  disabled={busy}
                >
                  {editingId === null ? "Clear" : "Cancel Edit"}
                </button>
              </div>
            </form>
          </section>

          <section className="manage-panel">
            <h2>Volunteer Opportunities</h2>

            <div className="vm-filters">
              <label>
                Search opportunities
                <input
                  type="search"
                  value={search}
                  onChange={(event) =>
                    setSearch(event.target.value)
                  }
                  placeholder="Search by title, location or ID..."
                />
              </label>

              <label>
                Availability
                <select
                  value={filter}
                  onChange={(event) =>
                    setFilter(event.target.value)
                  }
                >
                  <option value="ALL">All opportunities</option>
                  <option value="Open">Open</option>
                  <option value="Past / Started">
                    Past / Started
                  </option>
                  <option value="Inactive">Inactive</option>
                </select>
              </label>
            </div>

            <p className="vm-help">
              Showing {visibleOpportunities.length} of{" "}
              {opportunities.length} opportunities
            </p>

            <p className="vm-mobile-hint">
              Swipe horizontally to view all details and actions.
            </p>

            <div
              className="manage-table-wrap"
              tabIndex={0}
              role="region"
              aria-label="Volunteer opportunities table"
            >
              <table className="manage-table vm-table">
                <thead>
                  <tr>
                    <th scope="col">Opportunity</th>
                    <th scope="col">Start</th>
                    <th scope="col">Location</th>
                    <th scope="col">Availability</th>
                    <th scope="col">Actions</th>
                  </tr>
                </thead>

                <tbody>
                  {visibleOpportunities.map((item) => (
                    <tr key={item.opportunityId}>
                      <td>
                        <strong>{item.title}</strong>
                        <span className="vm-secondary">
                          Opportunity #{item.opportunityId}
                        </span>
                      </td>

                      <td>{displayDate(item.startDate)}</td>

                      <td>{item.location || "—"}</td>

                      <td>
                        <span
                          className={`vm-status ${
                            opportunityStatus(item, currentTime) === "Open"
                              ? "vm-green"
                              : "vm-neutral"
                          }`}
                        >
                          {opportunityStatus(item, currentTime)}
                        </span>
                      </td>

                      <td>
                        <div className="manage-row-actions">
                          <button
                            type="button"
                            disabled={busy}
                            onClick={() => startEdit(item)}
                          >
                            Edit
                          </button>

                          <button
                            type="button"
                            disabled={busy}
                            onClick={() => toggleAvailability(item)}
                          >
                            {item.active ? "Deactivate" : "Activate"}
                          </button>

                          <button
                            className="manage-primary"
                            type="button"
                            disabled={busy}
                            onClick={() => openRoster(item)}
                          >
                            View Roster
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}

                  {visibleOpportunities.length === 0 && (
                    <tr>
                      <td colSpan={5}>
                        No matching opportunities found.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          </section>

          {selectedOpportunity && (
            <section className="manage-panel">
              <div className="vm-roster-heading">
                <div>
                  <p className="manage-eyebrow">
                    VOLUNTEER PARTICIPATION
                  </p>
                  <h2>{selectedOpportunity.title}</h2>
                  <p className="vm-help">
                    {displayDate(selectedOpportunity.startDate)}
                  </p>
                </div>

                <button
                  type="button"
                  onClick={refreshRoster}
                  disabled={busy || rosterLoading}
                >
                  Refresh Roster
                </button>
              </div>

              {rosterError && (
                <p
                  className="manage-notice manage-error"
                  role="alert"
                >
                  {rosterError}
                </p>
              )}

              {rosterLoading ? (
                <p role="status">Loading volunteer roster...</p>
              ) : (
                <>
                  <div className="vm-roster-summary">
                    <span>
                      Total: <strong>{roster.length}</strong>
                    </span>

                    {Object.entries(STATUS_LABELS).map(
                      ([status, label]) => (
                        <span key={status}>
                          {label}:{" "}
                          <strong>
                            {roster.filter(
                              (item) => item.status === status
                            ).length}
                          </strong>
                        </span>
                      )
                    )}
                  </div>

                  <div className="vm-filters">
                    <label>
                      Search members
                      <input
                        type="search"
                        value={rosterSearch}
                        onChange={(event) =>
                          setRosterSearch(event.target.value)
                        }
                        placeholder="Search by name or member ID..."
                      />
                    </label>

                    <label>
                      Participation status
                      <select
                        value={rosterFilter}
                        onChange={(event) =>
                          setRosterFilter(event.target.value)
                        }
                      >
                        <option value="ALL">All statuses</option>

                        {Object.entries(STATUS_LABELS).map(
                          ([status, label]) => (
                            <option key={status} value={status}>
                              {label}
                            </option>
                          )
                        )}
                      </select>
                    </label>
                  </div>

                  {!canComplete && (
                    <p className="vm-help">
                      Completion becomes available after the
                      scheduled opportunity has ended, or after
                      its start time if no end date is specified.
                    </p>
                  )}

                  <p className="vm-help">
                    Showing {visibleRoster.length} of{" "}
                    {roster.length} volunteer records
                  </p>

                  <p className="vm-mobile-hint">
                    Swipe horizontally to view all roster actions.
                  </p>

                  <div
                    className="manage-table-wrap"
                    tabIndex={0}
                    role="region"
                    aria-label="Volunteer participation roster"
                  >
                    <table className="manage-table vm-table">
                      <thead>
                        <tr>
                          <th scope="col">Member</th>
                          <th scope="col">Signup Date</th>
                          <th scope="col">Status</th>
                          <th scope="col">Actions</th>
                        </tr>
                      </thead>

                      <tbody>
                        {visibleRoster.map((item) => (
                          <tr key={item.signupId}>
                            <td>
                              <strong>
                                {item.firstName} {item.lastName}
                              </strong>

                              <span className="vm-secondary">
                                Member #{item.userId}
                              </span>
                            </td>

                            <td>
                              {displayDate(item.signupDate)}
                            </td>

                            <td>
                              <span
                                className={`vm-status vm-${item.status.toLowerCase()}`}
                              >
                                {STATUS_LABELS[item.status] ||
                                  item.status}
                              </span>
                            </td>

                            <td>
                              {item.status === "SIGNED_UP" ? (
                                <div className="manage-row-actions">
                                  <button
                                    className="manage-primary"
                                    type="button"
                                    disabled={busy || !canComplete}
                                    onClick={() =>
                                      updateParticipation(
                                        item,
                                        "COMPLETED"
                                      )
                                    }
                                  >
                                    Mark Completed
                                  </button>

                                  <button
                                    type="button"
                                    disabled={busy}
                                    onClick={() =>
                                      updateParticipation(
                                        item,
                                        "CANCELLED"
                                      )
                                    }
                                  >
                                    Cancel Signup
                                  </button>
                                </div>
                              ) : (
                                <span className="vm-help">
                                  No further action
                                </span>
                              )}
                            </td>
                          </tr>
                        ))}

                        {visibleRoster.length === 0 && (
                          <tr>
                            <td colSpan={4}>
                              No matching volunteer records found.
                            </td>
                          </tr>
                        )}
                      </tbody>
                    </table>
                  </div>
                </>
              )}
            </section>
          )}
        </>
      )}
    </main>
  );
}
