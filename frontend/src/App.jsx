import React, { useEffect } from 'react';
import { Routes, Route, Navigate, useLocation } from 'react-router-dom';
import { useSelector } from 'react-redux';
import CrashScreen from './components/common/CrashScreen';
import Navbar from './components/common/Navbar';
import PageChange from './components/common/PageChange';
import ServerNotice from './components/common/ServerNotice';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import ForgotPasswordPage from './pages/ForgotPasswordPage';
import ResetPasswordPage from './pages/ResetPasswordPage';
import ConfirmEmailPage from './pages/ConfirmEmailPage';
import MoviesPage from './pages/MoviesPage';
import MovieDetailPage from './pages/MovieDetailPage';
import ShowsPage from './pages/ShowsPage';
import SeatSelectionPage from './pages/SeatSelectionPage';
import BookingPage from './pages/BookingPage';
import MyBookingsPage from './pages/MyBookingsPage';
import ProfilePage from './pages/ProfilePage';
import AdminPage from './pages/AdminPage';
import NotFoundPage from './pages/NotFoundPage';
import { SITE_NAME } from './brand';
import { wakeServer } from './services/api';

function ProtectedRoute({ children }) {
  const { token } = useSelector(s => s.auth);
  const location = useLocation();
  return token ? children : <Navigate to="/login" replace state={{ from: location }} />; // back here after signing in
}

function AdminRoute({ children }) {
  const { token, user } = useSelector(s => s.auth);
  if (!token) return <Navigate to="/login" replace />;
  if (user?.role !== 'ADMIN') return <Navigate to="/movies" replace />;
  return children;
}

export default function App() {
  const { pathname } = useLocation();
  useEffect(() => { wakeServer(); }, []);

  return (
    <>
      <a href="#main" className="skip-link">Skip to the page</a>
      <Navbar />
      <ServerNotice />
      <main id="main" tabIndex={-1}>
        <PageChange />
        <CrashScreen page={pathname}>
          <Routes>
            <Route path="/" element={<Navigate to="/movies" replace />} />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/forgot-password" element={<ForgotPasswordPage />} />
            <Route path="/reset-password" element={<ResetPasswordPage />} />
            <Route path="/confirm-email" element={<ConfirmEmailPage />} />
            <Route path="/movies" element={<MoviesPage />} />
            <Route path="/movies/:id" element={<MovieDetailPage />} />
            <Route path="/shows/:showId/seats" element={
              <ProtectedRoute><SeatSelectionPage /></ProtectedRoute>
            } />
            <Route path="/bookings/:id" element={
              <ProtectedRoute><BookingPage /></ProtectedRoute>
            } />
            <Route path="/my-bookings" element={
              <ProtectedRoute><MyBookingsPage /></ProtectedRoute>
            } />
            <Route path="/profile" element={
              <ProtectedRoute><ProfilePage /></ProtectedRoute>
            } />
            <Route path="/shows" element={<ShowsPage />} />
            <Route path="/admin" element={
              <AdminRoute><AdminPage /></AdminRoute>
            } />
            <Route path="*" element={<NotFoundPage />} />
          </Routes>
        </CrashScreen>
      </main>
      <footer className="page soft small no-print">
        {SITE_NAME} is a student project, not a ticket shop. Payments are simulated, and its tickets are not valid at any theatre.
      </footer>
    </>
  );
}
