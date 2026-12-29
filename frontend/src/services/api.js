import axios from 'axios';

const API_BASE = import.meta.env.VITE_API_URL || '/api';

const api = axios.create({
  baseURL: API_BASE,
  headers: { 'Content-Type': 'application/json' },
  timeout: 15000,
});

// Request interceptor — attach JWT from localStorage
api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// Response interceptor — handle 401 globally
api.interceptors.response.use(
  (response) => response,
  (error) => {
    // A 401 from login itself means a wrong password: let the login page show the message
    const isAuthRequest = error.config?.url?.startsWith('/auth/');
    if (error.response?.status === 401 && !isAuthRequest) {
      localStorage.removeItem('token');
      localStorage.removeItem('user');
      window.location.href = '/login';
    }
    return Promise.reject(error);
  }
);

// ── Auth ──────────────────────────────────────────────────────────────────────
export const authApi = {
  register: (data) => api.post('/auth/register', data),
  login: (data) => api.post('/auth/login', data),
};

// ── Users ─────────────────────────────────────────────────────────────────────
export const userApi = {
  getProfile: () => api.get('/users/me'),
};

// ── Movies ────────────────────────────────────────────────────────────────────
export const movieApi = {
  getAll: () => api.get('/movies'),
  getById: (id) => api.get(`/movies/${id}`),
  create: (data) => api.post('/movies', data),
};

// ── Theatres ──────────────────────────────────────────────────────────────────
export const theatreApi = {
  getByCity: (city) => api.get(`/theatres?city=${city}`),
  getById: (id) => api.get(`/theatres/${id}`),
  create: (data) => api.post('/theatres', data),
};

// ── Shows ─────────────────────────────────────────────────────────────────────
export const showApi = {
  getByMovie: (movieId) => api.get(`/shows?movieId=${movieId}`),
  getById: (id) => api.get(`/shows/${id}`),
  create: (data) => api.post('/shows', data),
};

// ── Screens & Seats ───────────────────────────────────────────────────────────
export const screenApi = {
  getByTheatre: (theatreId) => api.get(`/screens?theatreId=${theatreId}`),
  getSeatAvailability: (screenId, showId) =>
    api.get(`/screens/${screenId}/shows/${showId}/seats`),
  create: (data) => api.post('/screens', data),
};

// ── Bookings ──────────────────────────────────────────────────────────────────
export const bookingApi = {
  initiate: (data) => api.post('/bookings', data),
  getMyBookings: () => api.get('/bookings'),
  getById: (id) => api.get(`/bookings/${id}`),
  cancel: (id) => api.delete(`/bookings/${id}/cancel`),
};

// ── Payments ──────────────────────────────────────────────────────────────────
export const paymentApi = {
  process: (data) => api.post('/payments', data),
  getByBooking: (bookingId) => api.get(`/payments/booking/${bookingId}`),
};

export default api;
