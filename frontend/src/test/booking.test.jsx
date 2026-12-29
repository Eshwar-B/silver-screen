import { act, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { BOOKING, MOVIE, PAYMENT, SEATS, SHOW } from './data';
import { open, USER } from './render';
import { server } from './server';

const SEAT_MAP = 'GET /screens/5/shows/11/seats';
const openSeats = () => open('/shows/11/seats', { as: USER, state: { show: SHOW, movie: MOVIE } });

describe('Choosing seats', () => {
  beforeEach(() => { server.on(SEAT_MAP, SEATS); });

  it('adds up the price and only offers free seats', async () => {
    const { user } = openSeats();
    await user.click(await screen.findByRole('button', { name: 'Seat A1, ₹400' }));
    await user.click(screen.getByRole('button', { name: 'Seat B1, ₹200' }));
    expect(screen.getByText('₹600')).toBeInTheDocument();
    expect(screen.getByRole('img', { name: 'Seat A2, sold' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Seat A2/ })).not.toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Seat A1, ₹400' }));
    expect(screen.queryByText('₹600')).not.toBeInTheDocument();
  });

  it('gives up a chosen seat that someone else gets', async () => {
    const { user } = openSeats();
    await user.click(await screen.findByRole('button', { name: 'Seat A1, ₹400' }));
    server.on(SEAT_MAP, SEATS.map(s => (s.seatId === 101 ? { ...s, status: 'LOCKED' } : s)));
    server.on('POST /bookings', () => [409, { message: 'Seat A1 is not available' }]);
    await user.click(screen.getByRole('button', { name: 'Continue to payment' }));
    expect(await screen.findByText(/Someone else just took A1/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Continue to payment' })).toBeDisabled();
  });

  it('asks for the seat map again after a while', async () => {
    vi.useFakeTimers();
    openSeats();
    await act(() => vi.advanceTimersByTimeAsync(100));
    expect(server.sent(SEAT_MAP)).toHaveLength(1);
    await act(() => vi.advanceTimersByTimeAsync(8000));
    expect(server.sent(SEAT_MAP)).toHaveLength(2);
  });

  it('works from a link, without clicking a showtime first', async () => {
    server.on('GET /shows/11', SHOW);
    open('/shows/11/seats', { as: USER });
    expect(await screen.findByRole('button', { name: 'Seat A1, ₹400' })).toBeInTheDocument();
  });

  it('goes on to the payment', async () => {
    server.on('POST /bookings', () => [201, BOOKING]);
    server.on('GET /bookings/55', BOOKING);
    const { user } = openSeats();
    await user.click(await screen.findByRole('button', { name: 'Seat A1, ₹400' }));
    await user.click(screen.getByRole('button', { name: 'Continue to payment' }));
    expect(await screen.findByRole('button', { name: 'Pay ₹600 with UPI' })).toBeInTheDocument();
    expect(server.sent('POST /bookings')[0].body).toEqual({ showId: 11, seatIds: [101] });
  });
});

describe('Paying', () => {
  beforeEach(() => { server.on('GET /bookings/55', BOOKING); });

  it('shows the ticket after a payment', async () => {
    server.on('POST /payments', PAYMENT);
    const { user } = open('/bookings/55', { as: USER });
    await user.click(await screen.findByRole('button', { name: 'Pay ₹600 with UPI' }));
    expect(await screen.findByRole('heading', { name: "You're booked" })).toBeInTheDocument();
    expect(screen.getByText('TXN-1')).toBeInTheDocument();
  });

  it('says why a payment failed, and can try again', async () => {
    server.on('POST /payments', () => [503, { message: 'The payment service is not available. Nothing was charged.' }]);
    const { user } = open('/bookings/55', { as: USER });
    await user.click(await screen.findByRole('button', { name: 'Pay ₹600 with UPI' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Nothing was charged');
    expect(server.sent('POST /payments')).toHaveLength(1); // never sent twice by itself
    expect(screen.getByRole('button', { name: 'Pay ₹600 with UPI' })).toBeEnabled();
  });

  it('counts down, and stops taking payments when the time is over', async () => {
    vi.useFakeTimers();
    server.on('GET /bookings/55', { ...BOOKING, secondsToPay: 65 });
    open('/bookings/55', { as: USER });
    await act(() => vi.advanceTimersByTimeAsync(0));
    await act(() => vi.advanceTimersByTimeAsync(5000));
    expect(screen.getByRole('timer')).toHaveTextContent('1:00');
    await act(() => vi.advanceTimersByTimeAsync(61000));
    expect(screen.getByRole('alert')).toHaveTextContent('The time to pay is over');
    expect(screen.queryByRole('button', { name: /^Pay/ })).not.toBeInTheDocument();
  });

  it('opens the ticket of a booking that was paid earlier', async () => {
    server.on('GET /bookings/55', { ...BOOKING, bookingStatus: 'CONFIRMED', secondsToPay: null });
    server.on('GET /payments/booking/55', PAYMENT);
    open('/bookings/55', { as: USER });
    expect(await screen.findByRole('heading', { name: 'Your ticket' })).toBeInTheDocument();
  });

  it("does not show someone else's booking", async () => {
    server.on('GET /bookings/55', () => [403, { message: 'This is not your booking' }]);
    open('/bookings/55', { as: USER });
    await waitFor(() => expect(screen.getByRole('alert')).toHaveTextContent('This is not your booking'));
  });
});
