import axios from 'axios';
import { trackRequest } from './serverStatus';

const API_BASE = import.meta.env.VITE_API_URL || '/api';

// Free hosting stops the server when nobody visits, and it needs a few minutes to start again.
// Until then, requests that only read are repeated. Bookings and payments are never sent twice.
const START_UP_LIMIT = 10 * 60 * 1000;
const RETRY_DELAY = 3000;

function serverMayBeStarting({ config, response }) {
  return config?.method === 'get' && navigator.onLine
    // An answer with a message comes from our own server, so that one is awake
    && (!response || ([502, 503, 504].includes(response.status) && !response.data?.message))
    && Date.now() - config.startedAt < START_UP_LIMIT;
}

const api = axios.create({
  baseURL: API_BASE,
  headers: { 'Content-Type': 'application/json' },
  timeout: 120000,
});

// Request interceptor — attach JWT from localStorage
api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    if (!config.startedAt) { // not a repeat
      config.startedAt = Date.now();
      config.finish = trackRequest();
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// Response interceptor — wait for a starting server, and handle 401 globally
api.interceptors.response.use(
  (response) => {
    response.config.finish();
    return response;
  },
  async (error) => {
    if (serverMayBeStarting(error)) {
      await new Promise(resolve => setTimeout(resolve, RETRY_DELAY));
      return api(error.config);
    }
    error.config?.finish?.();
    // The pages show this message; without it they would only say "Login failed" or "Booking failed"
    if (!error.response) error.response = { data: { message: 'The server did not answer. Please try again in a minute.' } };

    // A 401 from login itself means a wrong password: let the login page show the message
    const isPublic = /^\/(auth|actuator)\//.test(error.config?.url);
    if (error.response?.status === 401 && !isPublic) {
      localStorage.removeItem('token');
      localStorage.removeItem('user');
      window.location.href = '/login';
    }
    return Promise.reject(error);
  }
);

/** Wakes the server as soon as the site opens, so signing in does not have to wait for it. */
export const wakeServer = () => api.get('/actuator/health/liveness').catch(() => {});

// ── Auth ──────────────────────────────────────────────────────────────────────
export const authApi = {
  register: (data) => api.post('/auth/register', data),
  login: (data) => api.post('/auth/login', data),
  features: () => api.get('/auth/features'),
  forgotPassword: (email) => api.post('/auth/forgot-password', { email }),
  resetPassword: (data) => api.post('/auth/reset-password', data),
  confirmEmail: (token) => api.post('/auth/confirm-email', { token }),
};

// ── Users ─────────────────────────────────────────────────────────────────────
export const userApi = {
  getProfile: () => api.get('/users/me'),
  rename: (name) => api.put('/users/me', { name }),
  changePassword: (data) => api.put('/users/me/password', data),
  sendConfirmLink: () => api.post('/users/me/confirm-email'),
  signOutEverywhere: () => api.post('/users/me/sign-out-everywhere'),
};

// ── Movies ────────────────────────────────────────────────────────────────────
export const movieApi = {
  getAll: () => api.get('/movies'),
  getById: (id) => api.get(`/movies/${id}`),
  search: (text) => api.get('/movies', { params: { search: text } }),
  create: (data) => api.post('/movies', data),
  update: (id, data) => api.put(`/movies/${id}`, data),
  remove: (id) => api.delete(`/movies/${id}`),
};

// ── Theatres ──────────────────────────────────────────────────────────────────
export const theatreApi = {
  getAll: () => api.get('/theatres'),
  create: (data) => api.post('/theatres', data),
  update: (id, data) => api.put(`/theatres/${id}`, data),
  remove: (id) => api.delete(`/theatres/${id}`),
};

// ── Shows ─────────────────────────────────────────────────────────────────────
export const showApi = {
  getAll: () => api.get('/shows'),
  getByMovie: (movieId) => api.get(`/shows?movieId=${movieId}`),
  getById: (id) => api.get(`/shows/${id}`),
  create: (data) => api.post('/shows', data),
  update: (id, data) => api.put(`/shows/${id}`, data),
  cancel: (id) => api.delete(`/shows/${id}`),
};

// ── Screens & Seats ───────────────────────────────────────────────────────────
export const screenApi = {
  getByTheatre: (theatreId) => api.get(`/screens?theatreId=${theatreId}`),
  getSeatAvailability: (screenId, showId) =>
    api.get(`/screens/${screenId}/shows/${showId}/seats`),
  create: (data) => api.post('/screens', data),
  rename: (id, name) => api.put(`/screens/${id}`, { name }),
  remove: (id) => api.delete(`/screens/${id}`),
};

// ── Reports ───────────────────────────────────────────────────────────────────
export const reportApi = {
  sales: (days) => api.get('/admin/sales', { params: days }),
};

// ── Bookings ──────────────────────────────────────────────────────────────────
export const BOOKINGS_PER_PAGE = 20;
export const bookingApi = {
  initiate: (data) => api.post('/bookings', data),
  getMyBookings: (page = 0) => api.get('/bookings', { params: { page, size: BOOKINGS_PER_PAGE } }),
  getById: (id) => api.get(`/bookings/${id}`),
  getHistory: (id) => api.get(`/bookings/${id}/history`),
  cancel: (id) => api.delete(`/bookings/${id}/cancel`),
};

// ── Payments ──────────────────────────────────────────────────────────────────
export const paymentApi = {
  process: (data) => api.post('/payments', data),
  getByBooking: (bookingId) => api.get(`/payments/booking/${bookingId}`),
};

export default api;
