import { screen, waitFor } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { MOVIE } from './data';
import { open, USER } from './render';
import { server } from './server';

const PROFILE = { name: 'Asha', email: USER.email, memberSince: '2026-01-01T00:00:00', confirmedBookings: 0, emailToConfirm: false };

describe('A forgotten password', () => {
  it('is only offered when the site can send emails', async () => {
    server.on('GET /auth/features', { emails: false });
    open('/login');
    await waitFor(() => expect(server.sent('GET /auth/features')).toHaveLength(1));
    expect(screen.queryByRole('link', { name: 'Forgot your password?' })).not.toBeInTheDocument();
  });

  it('gets a link by email', async () => {
    server.on('POST /auth/forgot-password', () => [202, '']);
    const { user } = open('/login');
    await user.click(await screen.findByRole('link', { name: 'Forgot your password?' }));
    await user.type(screen.getByLabelText('Email'), USER.email);
    await user.click(screen.getByRole('button', { name: 'Send the link' }));
    expect(await screen.findByText(/If there is an account with this address/)).toBeInTheDocument();
    expect(server.sent('POST /auth/forgot-password')[0].body).toEqual({ email: USER.email });
  });

  it('is replaced with the link, and the visitor is signed in', async () => {
    server.on('GET /movies', [MOVIE]);
    server.on('POST /auth/reset-password', USER);
    const { user } = open('/reset-password', { hash: '#secret' });
    await user.type(screen.getByLabelText('New password'), 'even-longer');
    await user.type(screen.getByLabelText('New password again'), 'even-longer');
    await user.click(screen.getByRole('button', { name: 'Save and sign in' }));
    expect(await screen.findByRole('heading', { name: 'Baahubali 2' })).toBeInTheDocument();
    expect(server.sent('POST /auth/reset-password')[0].body).toEqual({ token: 'secret', newPassword: 'even-longer' });
    expect(localStorage.getItem('token')).toBe('user-token');
  });

  it('says so when the link is too old', async () => {
    server.on('POST /auth/reset-password', () => [400, { message: 'This link is too old' }]);
    const { user } = open('/reset-password', { hash: '#old' });
    await user.type(screen.getByLabelText('New password'), 'even-longer');
    await user.type(screen.getByLabelText('New password again'), 'even-longer');
    await user.click(screen.getByRole('button', { name: 'Save and sign in' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('This link is too old');
    expect(localStorage.getItem('token')).toBeNull();
  });
});

describe('Confirming the email address', () => {
  it('works with the link from the email', async () => {
    server.on('POST /auth/confirm-email', () => [204, '']);
    open('/confirm-email', { hash: '#secret' });
    expect(await screen.findByRole('heading', { name: 'Your email address is confirmed' })).toBeInTheDocument();
    expect(server.sent('POST /auth/confirm-email')[0].body).toEqual({ token: 'secret' });
  });

  it('explains what to do when the link does not work', async () => {
    server.on('POST /auth/confirm-email', () => [400, { message: 'This link is too old' }]);
    open('/confirm-email', { hash: '#old' });
    expect(await screen.findByRole('alert')).toHaveTextContent('This link is too old');
  });

  it('can be asked for on the profile page', async () => {
    server.on('GET /users/me', { ...PROFILE, emailToConfirm: true });
    server.on('POST /users/me/confirm-email', () => [202, '']);
    const { user } = open('/profile', { as: USER });
    await user.click(await screen.findByRole('button', { name: 'Send me the link' }));
    expect(await screen.findByText(/The link is on its way/)).toBeInTheDocument();
  });

  it('is not mentioned once it is done', async () => {
    server.on('GET /users/me', PROFILE);
    open('/profile', { as: USER });
    expect(await screen.findByRole('button', { name: 'Change password' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Send me the link' })).not.toBeInTheDocument();
  });
});
