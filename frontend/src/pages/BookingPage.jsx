import React, { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import { Clock, CreditCard, Info, Landmark, Smartphone, Wallet } from 'lucide-react';
import ErrorMessage from '../components/common/ErrorMessage';
import Poster from '../components/common/Poster';
import Ticket from '../components/ticket/Ticket';
import { bookingApi, paymentApi } from '../services/api';
import { processPayment } from '../store/slices/bookingSlice';
import { count, formatDate, formatMoney, formatTime, methodName, seatNames } from '../utils/helpers';
import { clock, useCountdown } from '../utils/useCountdown';

const PAYMENT_METHODS = [['UPI', Smartphone], ['CARD', CreditCard], ['WALLET', Wallet], ['NET_BANKING', Landmark]];

/** One booking: the payment form while its seats are held, the ticket once it is paid. */
export default function BookingPage() {
  const { id } = useParams();
  const { state } = useLocation(); // { show, movie } when the visitor comes from the seat map
  const justPaid = useSelector(s => s.booking.payment);
  const [booking, setBooking] = useState(null);
  const [payment, setPayment] = useState(null);
  const [error, setError] = useState('');

  // Always from the server: after a reload the seats may be gone, or the booking paid
  useEffect(() => {
    let outdated = false;
    setBooking(null);
    setPayment(null);
    setError('');
    (async () => {
      try {
        const { data } = await bookingApi.getById(id);
        const paid = data.bookingStatus === 'CONFIRMED' ? (await paymentApi.getByBooking(id)).data : null;
        if (!outdated) { setPayment(paid); setBooking(data); }
      } catch (err) {
        if (!outdated) setError(err.response?.data?.message || 'The booking could not be loaded.');
      }
    })();
    return () => { outdated = true; };
  }, [id]);

  if (error) return (
    <div className="page empty">
      <h1 className="headline">This booking cannot be shown</h1>
      <ErrorMessage>{error}</ErrorMessage>
      <Link to="/my-bookings" className="btn btn-primary">View my bookings</Link>
    </div>
  );
  if (!booking) return <p className="page" role="status">Loading your booking…</p>;
  if (justPaid?.bookingId === booking.id && justPaid.paymentStatus === 'SUCCESS') return <Ticket booking={booking} payment={justPaid} justPaid />;
  if (payment) return <Ticket booking={booking} payment={payment} />;
  if (booking.bookingStatus !== 'INITIATED') return (
    <div className="page empty">
      <h1 className="headline">{booking.bookingStatus === 'CANCELLED' ? 'This booking was cancelled' : 'This booking was not paid'}</h1>
      <p>{booking.movieTitle}, {formatDate(booking.showStartTime)} at {formatTime(booking.showStartTime)}. Its seats are free for others again.</p>
      <Link to="/movies" className="btn btn-primary">See all movies</Link>
    </div>
  );
  return <Payment booking={booking} movie={state?.movie} />;
}

function Payment({ booking, movie }) {
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const { loading, error } = useSelector(s => s.booking);
  const [method, setMethod] = useState('UPI');
  const left = useCountdown(booking.secondsToPay || 0);
  const isOver = left === 0;

  const pay = (e) => {
    e.preventDefault();
    dispatch(processPayment({ bookingId: booking.id, paymentMethod: method })); // success shows the ticket
  };

  return (
    <div className="page checkout">
      <section aria-label="Your booking" className="checkout-booking">
        {movie && <Poster movie={movie} />}
        <h1 className="display">{booking.movieTitle}</h1>
        <dl className="checkout-facts">
          <div><dt>Date</dt><dd>{formatDate(booking.showStartTime, { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })}</dd></div>
          <div><dt>Time</dt><dd>{formatTime(booking.showStartTime)}</dd></div>
          <div><dt>Theatre</dt><dd>{booking.theatreName}, {booking.screenName}</dd></div>
          <div><dt>{booking.seats?.length === 1 ? 'Seat' : 'Seats'}</dt><dd>{seatNames(booking.seats)}</dd></div>
          <div><dt>Booking reference</dt><dd>{booking.bookingReference}</dd></div>
        </dl>
      </section>

      <form className="pay-panel" onSubmit={pay}>
        <div className="total-line">
          <span>Total for {count(booking.seats?.length || 0, 'seat')}</span>
          <span className="price">{formatMoney(booking.totalAmount)}</span>
        </div>

        {isOver ? <ErrorMessage>The time to pay is over, so your seats are free for others again. Nothing was charged.</ErrorMessage> : (
          <p className={`hold ${left <= 60 ? 'is-short' : ''}`}>
            <Clock size={20} aria-hidden="true" /> Your seats are held for <strong role="timer">{clock(left)}</strong>
          </p>
        )}
        {/* Read aloud once, not every second */}
        <p className="only-heard" role="status">{left > 0 && left <= 60 && 'Less than one minute left to pay'}</p>

        {!isOver && (
          <fieldset className="methods">
            <legend>How do you want to pay?</legend>
            {PAYMENT_METHODS.map(([key, Icon]) => (
              <label key={key} className="method">
                <Icon size={20} aria-hidden="true" /> <span className="method-name">{methodName(key)}</span>
                <input type="radio" name="method" value={key} checked={method === key} onChange={() => setMethod(key)} />
              </label>
            ))}
          </fieldset>
        )}

        {error && !isOver && <ErrorMessage>{error}</ErrorMessage>}
        {(error || isOver) && (
          <button type="button" className={`btn ${isOver ? 'btn-primary btn-lg btn-wide' : 'btn-outline'}`}
                  onClick={() => navigate(`/shows/${booking.showId}/seats`)}>
            Choose seats again
          </button>
        )}

        {!isOver && (
          <>
            <button type="submit" className="btn btn-primary btn-lg btn-wide" disabled={loading}>
              {loading ? 'Paying…' : `Pay ${formatMoney(booking.totalAmount)} with ${methodName(method)}`}
            </button>
            <p className="notice"><Info size={20} aria-hidden="true" /> Simulated payment. No real money will be charged.</p>
          </>
        )}
      </form>
    </div>
  );
}
