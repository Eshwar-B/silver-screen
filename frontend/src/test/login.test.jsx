import { screen, waitFor } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { MOVIE } from './data';
import { open, USER } from './render';
import { server } from './server';

async function signIn(user) {
  await user.type(screen.getByLabelText('Email'), 'asha@example.com');
  await user.type(screen.getByLabelText('Password'), 'long-enough');
  await user.click(screen.getByRole('button', { name: 'Sign in' }));
}

describe('Signing in', () => {
  it('says so when the password is wrong, and stays on the page', async () => {
    server.on('POST /auth/login', () => [401, { message: 'Invalid email or password' }]);
    const { user } = open('/login');
    await signIn(user);
    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid email or password');
    expect(localStorage.getItem('token')).toBeNull();
  });

  it('opens the page that needed the login', async () => {
    server.on('GET /bookings', []);
    server.on('POST /auth/login', USER);
    const { user } = open('/my-bookings');
    await signIn(user);
    expect(await screen.findByRole('heading', { name: 'No bookings yet' })).toBeInTheDocument();
    expect(server.sent('GET /bookings')[0].token).toBe('Bearer user-token');
  });

  it('keeps ordinary users out of the admin page', async () => {
    server.on('GET /movies', [MOVIE]);
    open('/admin', { as: USER });
    expect(await screen.findByRole('heading', { name: 'Baahubali 2' })).toBeInTheDocument();
    expect(screen.queryByRole('tab')).not.toBeInTheDocument();
  });

  it('gets a new login after a password change', async () => {
    server.on('GET /users/me', { name: 'Asha', email: USER.email, memberSince: '2026-01-01T00:00:00', confirmedBookings: 0 });
    server.on('PUT /users/me/password', { ...USER, token: 'new-token' });
    const { user } = open('/profile', { as: USER });
    await user.type(await screen.findByLabelText('Current password'), 'long-enough');
    await user.type(screen.getByLabelText('New password'), 'even-longer');
    await user.type(screen.getByLabelText('New password again'), 'something-else');
    expect(screen.getByRole('button', { name: 'Change password' })).toBeDisabled();
    await user.clear(screen.getByLabelText('New password again'));
    await user.type(screen.getByLabelText('New password again'), 'even-longer');
    await user.click(screen.getByRole('button', { name: 'Change password' }));
    await waitFor(() => expect(localStorage.getItem('token')).toBe('new-token'));
  });
});
