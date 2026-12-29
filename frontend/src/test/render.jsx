import React from 'react';
import { configureStore } from '@reduxjs/toolkit';
import { render } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Provider } from 'react-redux';
import { MemoryRouter } from 'react-router-dom';
import App from '../App';
import authReducer, { signedIn } from '../store/slices/authSlice';
import bookingReducer from '../store/slices/bookingSlice';
import movieReducer from '../store/slices/movieSlice';

export const USER = { token: 'user-token', userId: 7, email: 'asha@example.com', role: 'USER' };
export const ADMIN = { token: 'admin-token', userId: 1, email: 'admin@example.com', role: 'ADMIN' };

/** Opens the whole site at this address. */
export function open(path, { as, state, hash } = {}) {
  const store = configureStore({ reducer: { auth: authReducer, movies: movieReducer, booking: bookingReducer } });
  if (as) store.dispatch(signedIn(as));
  render(
    <Provider store={store}>
      <MemoryRouter initialEntries={[{ pathname: path, state, hash }]}><App /></MemoryRouter>
    </Provider>,
  );
  return { store, user: userEvent.setup() };
}
