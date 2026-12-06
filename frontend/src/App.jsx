
import { BrowserRouter, Routes, Route } from "react-router-dom";

import Layout from "./components/Layout";
import ProtectedRoute from "./components/ProtectedRoute";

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

const LEADERSHIP_ROLES = ["ROLE_ADMIN", "ROLE_LEADER"];

/**
 * Defines the main routing structure and authentication
 * protection for NLIC Connect.
 *
 * Includes public login and registration pages,
 * while protecting authenticated application pages.
 */
function App() {
  return (
    <BrowserRouter>
      <Routes>

        {/* Public authentication pages */}
        <Route path="/login" element={<AuthPortal />} />
        <Route path="/register" element={<AuthPortal />} />

        {/* Authentication required */}
        <Route element={<ProtectedRoute />}>

          {/* Shared application layout */}
          <Route element={<Layout />}>
            <Route path="/" element={<Dashboard />} />
            <Route path="/events" element={<Events />} />
            <Route path="/manage/events" element={<ManageEvents />} />
          {/* Leadership-only discipleship management */}
          <Route element={
            <ProtectedRoute requiredRole={LEADERSHIP_ROLES} />
          }>
            <Route
              path="/manage/new-life-path"
              element={<ManageNewLifePath />}
            />
            <Route
              path="/manage/volunteer"
              element={<ManageVolunteer />}
            />

          </Route>
          {/* Administrator-only application pages */}
          <Route element={
            <ProtectedRoute requiredRole="ROLE_ADMIN" />
          }>
            <Route
              path="/admin/dashboard"
              element={<AdminDashboard />}
            />

            <Route
              path="/admin/members"
              element={<AdminMembers />}
            />
          </Route>
            <Route path="/prayer" element={<PrayerRequests />} />
            <Route path="/volunteer" element={<Volunteer />} />
            <Route
              path="/new-life-path"
              element={<NewLifePath />}
            />
          </Route>

        </Route>

      </Routes>
    </BrowserRouter>
  );
}

export default App;