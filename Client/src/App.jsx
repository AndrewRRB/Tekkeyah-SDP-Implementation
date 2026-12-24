import { useCallback, useState } from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import LandingPage from './pages/LandingPage';
import GivingHubPage from './pages/GivingHubPage';
import VolunteerHubPage from './pages/VolunteerHubPage';
import TaskBoardPage from './pages/TaskBoardPage';
import ProgramsPage from './pages/ProgramsPage';
import NotFoundPage from './pages/NotFoundPage';
import AccountSettingsPage from './pages/AccountSettingsPage';
import AdminPage from './pages/AdminPage';
import AdminUsersPage from './pages/AdminUsersPage';
import EventsPage from './pages/EventsPage';
import MyEventsPage from './pages/MyEventsPage';
import EventDetailsPage from './pages/EventDetailsPage';
import AdminEventsPage from './pages/AdminEventsPage';
import { RequireUser, SignInRoute } from './components/auth/RouteGuards';
import { authService } from './services/authService';

// Only sessions returned by the backend (numeric user id) with a login token are valid.
const loadSession = () => {
  const existing = authService.getCurrentUser();
  if (existing && Number.isInteger(existing.id) && authService.isSignedIn()) return existing;
  if (existing) authService.logout();
  return null;
};

export default function App() {
  const [user, setUser] = useState(loadSession);

  const handleAuthSuccess = (authenticatedUser) => {
    setUser(authenticatedUser);
  };

  // Stable so the settings page can use it in effects
  const handleUserUpdated = useCallback((freshUser) => {
    authService.setSession(freshUser);
    setUser(freshUser);
  }, []);

  const handleSignedOut = useCallback(() => {
    authService.logout();
    setUser(null);
  }, []);

  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<LandingPage user={user} />} />
        <Route path="/auth" element={<SignInRoute user={user} onAuthSuccess={handleAuthSuccess} />} />
        <Route path="/events" element={<EventsPage user={user} />} />
        <Route path="/events/:id" element={<EventDetailsPage user={user} />} />
        <Route
          path="/my-events"
          element={
            <RequireUser user={user}>
              <MyEventsPage user={user} />
            </RequireUser>
          }
        />
        <Route
          path="/giving-hub"
          element={
            <RequireUser user={user}>
              <GivingHubPage user={user} />
            </RequireUser>
          }
        />
        <Route
          path="/volunteer-hub"
          element={
            <RequireUser user={user}>
              <VolunteerHubPage user={user} />
            </RequireUser>
          }
        />
        <Route
          path="/volunteer-hub/tasks"
          element={
            <RequireUser user={user} adminOnly>
              <TaskBoardPage user={user} />
            </RequireUser>
          }
        />
        <Route
          path="/volunteer-hub/programs"
          element={
            <RequireUser user={user} adminOnly>
              <ProgramsPage user={user} />
            </RequireUser>
          }
        />
        <Route
          path="/account"
          element={
            <RequireUser user={user}>
              <AccountSettingsPage user={user} onUserUpdated={handleUserUpdated} onSignedOut={handleSignedOut} />
            </RequireUser>
          }
        />
        <Route path="/admin" element={<Navigate to="/admin/lookups" replace />} />
        <Route
          path="/admin/events"
          element={
            <RequireUser user={user} adminOnly>
              <AdminEventsPage user={user} />
            </RequireUser>
          }
        />
        <Route
          path="/admin/users"
          element={
            <RequireUser user={user} adminOnly>
              <AdminUsersPage user={user} />
            </RequireUser>
          }
        />
        <Route
          path="/admin/:section"
          element={
            <RequireUser user={user} adminOnly>
              <AdminPage user={user} />
            </RequireUser>
          }
        />
        <Route path="/login" element={<Navigate to="/auth" replace />} />
        <Route path="/signup" element={<Navigate to="/auth" replace />} />
        <Route path="*" element={<NotFoundPage />} />
      </Routes>
    </BrowserRouter>
  );
}
