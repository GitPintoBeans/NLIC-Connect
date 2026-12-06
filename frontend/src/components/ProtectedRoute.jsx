
import { useEffect, useState } from "react";
import { Navigate, Outlet, Link } from "react-router-dom";

/**
 * Protects authenticated application routes and
 * optionally requires a specific authorization role.
 *
 * Backend authorization remains authoritative.
 *
 * @author James Pinto
 */
function ProtectedRoute({ requiredRole = null }) {
  const [authStatus, setAuthStatus] = useState("checking");

  useEffect(() => {
    const controller = new AbortController();

    async function checkAuthentication() {
      setAuthStatus("checking");

      try {
        const response = await fetch(
          "http://localhost:8080/api/auth/me",
          {
            method: "GET",
            credentials: "include",
            signal: controller.signal,
          }
        );

        if (!response.ok) {
          if (!controller.signal.aborted) {
            setAuthStatus("unauthenticated");
          }
          return;
        }

        const identity = await response.json();

        if (controller.signal.aborted) return;

        // Verify any role required by the route.
        if (
          requiredRole &&
          !(Array.isArray(requiredRole)
            ? requiredRole
            : [requiredRole]
          ).some((role) => identity.roles?.includes(role))
        ) {
          setAuthStatus("forbidden");
          return;
        }

        setAuthStatus("authenticated");

      } catch {
        if (!controller.signal.aborted) {
          setAuthStatus("unauthenticated");
        }
      }
    }

    checkAuthentication();

    return () => controller.abort();
  }, [requiredRole]);

  if (authStatus === "checking") {
    return (
      <div
        role="status"
        style={{
          textAlign: "center",
          padding: "80px 20px",
        }}
      >
        <h2>NLIC Connect</h2>
        <p>Verifying your session...</p>
      </div>
    );
  }

  if (authStatus === "unauthenticated") {
    return <Navigate to="/login" replace />;
  }

  if (authStatus === "forbidden") {
    return (
      <section
        style={{
          textAlign: "center",
          padding: "80px 20px",
        }}
      >
        <h1>Access Restricted</h1>

        <p role="alert">
          You do not have permission to access this page.
        </p>

        <Link
          to="/dashboard"
          style={{
            color: "#805811",
            fontWeight: 700,
            textDecoration: "underline",
          }}
        >
          Return to Member Dashboard
        </Link>
      </section>
    );
  }

  return <Outlet />;
}

export default ProtectedRoute;