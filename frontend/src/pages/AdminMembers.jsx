
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import "./AdminMembers.css";

const API = "http://localhost:8080";
const ROLES = ["MEMBER", "LEADER", "ADMIN"];

/**
 * Sends authenticated administrative API requests.
 * State-changing requests include CSRF protection.
 */
async function request(path, options = {}) {
  const response = await fetch(`${API}${path}`, {
    ...options,
    credentials: "include",
  });

  if (!response.ok) {
    const error = new Error(
      response.status === 403 || response.status === 401
        ? "Administrator access is required. Please sign in again."
        : response.status === 409
        ? "This account modification is not permitted."
        : "Unable to complete the request. Please try again."
    );

    error.status = response.status;
    throw error;
  }

  return response.json();
}

/**
 * Provides administrators with secure member
 * account and authorization management.
 *
 * @author James Pinto
 */
export default function AdminMembers() {
  const [members, setMembers] = useState([]);
  const [currentUser, setCurrentUser] = useState(null);
  const [search, setSearch] = useState("");
  const [roleFilter, setRoleFilter] = useState("ALL");

  const [selected, setSelected] = useState(null);
  const [role, setRole] = useState("");
  const [active, setActive] = useState(true);

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  // Verify administrator identity and load accounts.
  useEffect(() => {
    const controller = new AbortController();

    async function loadMembers() {
      try {
        const identity = await request("/api/auth/me", {
          signal: controller.signal,
        });

        if (!identity.roles.includes("ROLE_ADMIN")) {
          throw new Error("Administrator access is required.");
        }

        const accounts = await request("/api/admin/members", {
          signal: controller.signal,
        });

        if (!controller.signal.aborted) {
          setCurrentUser(identity);
          setMembers(accounts);
        }
      } catch (err) {
        if (!controller.signal.aborted) {
          setError(err.message);
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadMembers();

    return () => controller.abort();
  }, []);

  // Search and filter the loaded member directory.
  const filteredMembers = members.filter((member) => {
    const query = search.trim().toLowerCase();

    const matchesSearch =
      `${member.firstName} ${member.lastName} ${member.email}`
        .toLowerCase()
        .includes(query);

    const matchesRole =
      roleFilter === "ALL" ||
      member.roles.includes(roleFilter);

    return matchesSearch && matchesRole;
  });

  const activeCount = members.filter(
    (member) => member.active
  ).length;

  const leaderCount = members.filter(
    (member) => member.roles.includes("LEADER")
  ).length;

  const adminCount = members.filter(
    (member) => member.roles.includes("ADMIN")
  ).length;

  // Prepare a selected account for editing.
  function editMember(member) {
    setSelected(member);
    setRole(
      member.roles.length === 1
        ? member.roles[0]
        : ""
    );
    setActive(member.active);
    setError("");
    setSuccess("");
  }

  // Save account changes through the secured API.
  async function saveMember(event) {
    event.preventDefault();

    if (!selected || !ROLES.includes(role) || saving) {
      return;
    }

    const confirmed = window.confirm(
      `Update ${selected.firstName} ${selected.lastName}?\n\n` +
      `Role: ${role}\n` +
      `Status: ${active ? "Active" : "Inactive"}\n\n` +
      "Permission changes may require the member to sign in again."
    );

    if (!confirmed) return;

    setSaving(true);
    setError("");
    setSuccess("");

    try {
      // Retrieve a CSRF token for the current session.
      const csrf = await request("/api/auth/csrf");

      const updated = await request(
        `/api/admin/members/${selected.userId}`,
        {
          method: "PUT",
          headers: {
            "Content-Type": "application/json",
            [csrf.headerName]: csrf.token,
          },
          body: JSON.stringify({ role, active }),
        }
      );

      // Replace the updated account with the server response.
      setMembers((previous) =>
        previous.map((member) =>
          member.userId === updated.userId
            ? updated
            : member
        )
      );

      setSuccess(
        `${updated.firstName} ${updated.lastName}'s ` +
        "account was updated successfully."
      );

      setSelected(null);

    } catch (err) {
      setError(err.message);

      // Remove administrative data if access is revoked.
      if (err.status === 401 || err.status === 403) {
        setMembers([]);
        setCurrentUser(null);
        setSelected(null);
      }
    } finally {
      setSaving(false);
    }
  }

  return (
    <main className="admin-members">
      <div className="admin-members-shell">

        <Link
          className="members-back"
          to="/admin/dashboard"
        >
          ← Admin Dashboard
        </Link>

        <header className="members-header">
          <p className="members-eyebrow">
            NLIC CONNECT · CHURCH ADMINISTRATION
          </p>

          <h1>Member Management</h1>

          <p>
            Manage church accounts, authorization roles,
            and membership access.
          </p>
        </header>

        {loading && (
          <p role="status">Loading member accounts...</p>
        )}

        {error && (
          <p className="members-error" role="alert">
            {error}
          </p>
        )}

        {success && (
          <p className="members-success" role="status">
            {success}
          </p>
        )}

        {!loading && currentUser && (
          <>
            <section
              className="members-metrics"
              aria-label="Membership statistics"
            >
              {[
                ["Total Accounts", members.length],
                ["Active Accounts", activeCount],
                ["Ministry Leaders", leaderCount],
                ["Administrators", adminCount],
              ].map(([label, value]) => (
                <article
                  className="members-metric"
                  key={label}
                >
                  <span>{label}</span>
                  <strong>{value}</strong>
                </article>
              ))}
            </section>

            <section className="members-panel">
              <h2>Member Directory</h2>

              <div className="members-toolbar">
                <label>
                  Search members
                  <input
                    type="search"
                    placeholder="Search name or email..."
                    value={search}
                    onChange={(event) =>
                      setSearch(event.target.value)
                    }
                  />
                </label>

                <label>
                  Filter by role
                  <select
                    value={roleFilter}
                    onChange={(event) =>
                      setRoleFilter(event.target.value)
                    }
                  >
                    <option value="ALL">All roles</option>

                    {ROLES.map((item) => (
                      <option key={item} value={item}>
                        {item}
                      </option>
                    ))}
                  </select>
                </label>
              </div>

              <p className="members-count" role="status">
                Showing {filteredMembers.length} of{" "}
                {members.length} accounts
              </p>

              <div className="members-table-scroll">
                <table className="members-table">
                  <thead>
                    <tr>
                      <th scope="col">Member</th>
                      <th scope="col">Role</th>
                      <th scope="col">Status</th>
                      <th scope="col">Actions</th>
                    </tr>
                  </thead>

                  <tbody>
                    {filteredMembers.map((member) => {
                      const isSelf =
                        member.email.toLowerCase() ===
                        currentUser.email.toLowerCase();

                      return (
                        <tr key={member.userId}>
                          <td>
                            <strong>
                              {member.firstName}{" "}
                              {member.lastName}
                              {isSelf && " (You)"}
                            </strong>
                            <small>{member.email}</small>
                          </td>

                          <td>
                            <span className="members-role">
                              {member.roles.join(", ") ||
                                "Unassigned"}
                            </span>
                          </td>

                          <td>
                            <span
                              className={
                                member.active
                                  ? "members-status active"
                                  : "members-status inactive"
                              }
                            >
                              {member.active
                                ? "Active"
                                : "Inactive"}
                            </span>
                          </td>

                          <td>
                            <button
                              type="button"
                              className="members-button secondary"
                              disabled={isSelf || saving}
                              aria-label={
                                `Edit ${member.firstName} ` +
                                member.lastName
                              }
                              onClick={() => editMember(member)}
                            >
                              {isSelf ? "Protected" : "Edit"}
                            </button>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>

                {filteredMembers.length === 0 && (
                  <p>No matching accounts found.</p>
                )}
              </div>
            </section>

            {selected && (
              <section className="members-panel members-editor">
                <p className="members-eyebrow">
                  ACCOUNT SETTINGS
                </p>

                <h2>
                  Edit {selected.firstName}{" "}
                  {selected.lastName}
                </h2>

                <p>{selected.email}</p>

                <form onSubmit={saveMember}>
                  <label>
                    Authorization role

                    <select
                      required
                      value={role}
                      disabled={saving}
                      onChange={(event) =>
                        setRole(event.target.value)
                      }
                    >
                      <option value="">
                        Select a role
                      </option>

                      {ROLES.map((item) => (
                        <option key={item} value={item}>
                          {item}
                        </option>
                      ))}
                    </select>
                  </label>

                  <label>
                    Account status

                    <select
                      value={active ? "ACTIVE" : "INACTIVE"}
                      disabled={saving}
                      onChange={(event) =>
                        setActive(
                          event.target.value === "ACTIVE"
                        )
                      }
                    >
                      <option value="ACTIVE">Active</option>
                      <option value="INACTIVE">Inactive</option>
                    </select>
                  </label>

                  <p className="members-note">
                    Account deactivation prevents authentication
                    without deleting historical member records.
                    Role changes replace existing role assignments.
                  </p>

                  <div className="members-form-actions">
                    <button
                      type="submit"
                      className="members-button primary"
                      disabled={saving || !role}
                    >
                      {saving ? "Saving..." : "Save Changes"}
                    </button>

                    <button
                      type="button"
                      className="members-button secondary"
                      disabled={saving}
                      onClick={() => setSelected(null)}
                    >
                      Cancel
                    </button>
                  </div>
                </form>
              </section>
            )}

            <p className="members-note">
              For security, administrators cannot modify
              their own account through this page.
            </p>
          </>
        )}
      </div>
    </main>
  );
}