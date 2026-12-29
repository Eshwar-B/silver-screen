import { screen, waitFor, within } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { addMinutes } from '../components/admin/ShowsTab';
import { MOVIE, SHOW } from './data';
import { ADMIN, open } from './render';
import { server } from './server';

describe('The site', () => {
  it('has a page for wrong addresses', async () => {
    open('/no-such-page');
    expect(screen.getByRole('heading', { name: 'This page does not exist' })).toBeInTheDocument();
    await waitFor(() => expect(document.title).toContain('This page does not exist'));
  });

  it('shows a message instead of an empty page when something breaks', async () => {
    const quiet = (event) => event.preventDefault();
    window.addEventListener('error', quiet);
    const log = vi.spyOn(console, 'error').mockImplementation(() => {});
    server.on('GET /movies', [{ ...MOVIE, title: null }]); // the page expects a title
    open('/movies');
    expect(await screen.findByRole('heading', { name: 'Something went wrong on this page' })).toBeInTheDocument();
    log.mockRestore();
    window.removeEventListener('error', quiet);
  });

  it('remembers the city, and offers it only when there is a choice', async () => {
    server.on('GET /movies', [MOVIE, { ...MOVIE, id: 4, title: 'Kantara' }]);
    server.on('GET /shows', [SHOW, { ...SHOW, id: 12, movieId: 4, city: 'Bengaluru' }]);
    const { user } = open('/shows');
    await user.selectOptions(await screen.findByLabelText('City'), 'Bengaluru');
    expect(screen.getByRole('heading', { name: 'Kantara' })).toBeInTheDocument();
    expect(screen.queryByRole('heading', { name: 'Baahubali 2' })).not.toBeInTheDocument();
    expect(localStorage.getItem('city')).toBe('Bengaluru');
  });
});

describe('The admin page', () => {
  beforeEach(() => {
    server.on('GET /movies', [MOVIE]);
    server.on('GET /theatres', [{ id: 2, name: 'Prasads', city: 'Hyderabad', address: 'Necklace Road' }]);
    server.on('GET /shows', [SHOW]);
    server.on('GET /screens?theatreId=2', [{ id: 5, name: 'Screen 1', totalRows: 10, totalSeatsPerRow: 20 }]);
  });

  it('plans a show from lists and fills in the end', async () => {
    server.on('POST /shows', SHOW);
    const { user } = open('/admin', { as: ADMIN });
    await user.click(screen.getByRole('tab', { name: 'Shows' }));
    await user.selectOptions(await screen.findByLabelText('Movie'), await screen.findByRole('option', { name: 'Baahubali 2' }));
    await user.selectOptions(screen.getByLabelText('Theatre'), 'Prasads');
    await user.selectOptions(screen.getByLabelText('Screen'), await screen.findByRole('option', { name: 'Screen 1' }));
    await user.type(screen.getByLabelText('Starts at'), '2030-01-05T22:00');
    expect(screen.getByLabelText('Ends at')).toHaveValue('2030-01-06T01:06');
    await user.click(screen.getByRole('button', { name: 'Add show' }));
    await waitFor(() => expect(server.sent('POST /shows')[0]?.body).toEqual(
      { movieId: 3, screenId: 5, showStartTime: '2030-01-05T22:00', showEndTime: '2030-01-06T01:06', basePrice: 250 },
    ));
  });

  it('keeps everything about a movie when only one thing changes', async () => {
    const full = { ...MOVIE, description: 'A story', trailerUrl: 'https://example.com/t', details: { directors: ['Rajamouli'], cast: ['Prabhas'], music: ['Keeravani'] } };
    server.on('GET /movies/3', full);
    server.on('PUT /movies/3', full);
    const { user } = open('/admin', { as: ADMIN });
    await user.click(await screen.findByRole('button', { name: 'Change Baahubali 2' }));
    const rating = screen.getByLabelText(/Rating out of 10/);
    await waitFor(() => expect(rating).toHaveValue(8.2));
    await user.clear(rating);
    await user.type(rating, '9');
    await user.click(screen.getByRole('button', { name: 'Save the changes' }));
    await waitFor(() => expect(server.sent('PUT /movies/3')[0]?.body).toMatchObject({
      title: 'Baahubali 2', rating: 9, durationMinutes: 171, trailerUrl: 'https://example.com/t', status: 'NOW_SHOWING', details: full.details,
    }));
  });

  it('asks before removing, and shows why the server refused', async () => {
    server.on('DELETE /movies/3', () => [409, { message: 'This movie still has 2 planned shows. Cancel them first.' }]);
    const { user } = open('/admin', { as: ADMIN });
    const row = (await screen.findByRole('heading', { name: 'Baahubali 2' })).closest('li');
    await user.click(within(row).getByRole('button', { name: 'Remove Baahubali 2' }));
    expect(server.sent('DELETE /movies/3')).toHaveLength(0);
    await user.click(within(row).getByRole('button', { name: 'Yes, remove it' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('2 planned shows');
  });

  it('knows that shows can end after midnight', () => {
    expect(addMinutes('2028-02-28T23:00', 120)).toBe('2028-02-29T01:00');
    expect(addMinutes('', 120)).toBe('');
  });
});
