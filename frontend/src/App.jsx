
import {
  BrowserRouter,
  Routes,
  Route,
} from "react-router-dom";

import Layout from "./components/Layout";
import ProtectedRoute from "./components/ProtectedRoute";

import PublicWebsite from "./pages/PublicWebsite";
import Dashboard from "./pages/Dashboard";
import Events from "./pages/Events";
import ManageEvents from "./pages/ManageEvents";
import AdminDashboard from "./pages/AdminDashboard";
import AdminMembers from "./pages/AdminMembers";
import PrayerRequests from "./pages/PrayerRequests";
import Volunteer from "./pages/Volunteer";
import ManageVolunteer from "./pages/ManageVolunteer";
import NewLifePath from "./pages/NewLifePath";
import ManageNewLifePath from "./pages/ManageNewLifePath";
import AuthPortal from "./pages/AuthPortal";

import "./App.css";

const LEADERSHIP_ROLES = [
  "ROLE_ADMIN",
  "ROLE_LEADER",
];

/**
 * Defines the public website, authenticated member portal,
 * and role-restricted church administration routes.
 *
 * @author James Pinto
 */
function App() {
  return (
    <BrowserRouter>
      <Routes>

        {/* Public church website */}
        <Route
          path="/"
          element={<PublicWebsite />}
        />

        <Route
          path="/about"
          element={<PublicWebsite page="about" />}
        />

        <Route
          path="/watch"
          element={<PublicWebsite page="watch" />}
        />

        {/* Public account access */}
        <Route path="/login" element={<AuthPortal />} />
        <Route path="/register" element={<AuthPortal />} />

        {/* Authentication required */}
        <Route element={<ProtectedRoute />}>

          <Route element={<Layout />}>

            {/* Member portal */}
            <Route
              path="/dashboard"
              element={<Dashboard />}
            />

            <Route path="/events" element={<Events />} />

            <Route
              path="/prayer"
              element={<PrayerRequests />}
            />

            <Route
              path="/volunteer"
              element={<Volunteer />}
            />

            <Route
              path="/new-life-path"
              element={<NewLifePath />}
            />

            {/* Leadership-only management */}
            <Route
              element={
                <ProtectedRoute
                  requiredRole={LEADERSHIP_ROLES}
                />
              }
            >
              <Route
                path="/manage/events"
                element={<ManageEvents />}
              />

              <Route
                path="/manage/new-life-path"
                element={<ManageNewLifePath />}
              />

              <Route
                path="/manage/volunteer"
                element={<ManageVolunteer />}
              />
            </Route>

            {/* Administrator-only pages */}
            <Route
              element={
                <ProtectedRoute requiredRole="ROLE_ADMIN" />
              }
            >
              <Route
                path="/admin/dashboard"
                element={<AdminDashboard />}
              />

              <Route
                path="/admin/members"
                element={<AdminMembers />}
              />
            </Route>

          </Route>
        </Route>

        {/* Fallback for unknown URLs */}
        <Route path="*" element={<PublicWebsite />} />

      </Routes>
    </BrowserRouter>
  );
}

export default App;
