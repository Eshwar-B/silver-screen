import React, { useEffect, useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { Link } from 'react-router-dom';
import { CircleCheck, CircleX, Clock } from 'lucide-react';
import ErrorMessage from '../components/common/ErrorMessage';
import { bookingApi } from '../services/api';
import { fetchMyBookings, cancelBooking } from '../store/slices/bookingSlice';
import { count, formatDate, formatMoney, formatTime, methodName, seatNames } from '../utils/helpers';

const STATUS = {
  CONFIRMED: { className: 'tag-good', label: 'Confirmed', Icon: CircleCheck },
  INITIATED: { className: '', label: 'Not paid yet', Icon: Clock },
  CANCELLED: { className: 'tag-quiet', label: 'Cancelled', Icon: CircleX },
  FAILED:    { className: 'tag-bad', label: 'Payment failed', Icon: CircleX },
  EXPIRED:   { className: 'tag-quiet', label: 'Not paid in time', Icon: Clock },
};

const REFUNDS = { REFUND_PENDING: 'Your money is on its way back', REFUNDED: 'Refunded (simulated)' };

export default function MyBookingsPage() {
  const dispatch = useDispatch();
  const { list, hasOlder } = useSelector(s => s.booking);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    dispatch(fetchMyBookings()).unwrap().catch(setError).finally(() => setLoading(false));
  }, [dispatch]);

  const [page, setPage] = useState(0);
  const showOlder = () => {
    setLoading(true);
    dispatch(fetchMyBookings(page + 1)).unwrap().then(() => setPage(page + 1), setError).finally(() => setLoading(false));
  };

  return (
    <div className="page">
      <div className="page-head">
        <h1 className="headline">My bookings</h1>
        {list.length > 0 && <Link to="/movies" className="btn btn-primary">Book another movie</Link>}
      </div>

      {loading && list.length === 0 ? (
        <p role="status">Loading your bookings…</p>
      ) : error ? (
        <ErrorMessage>{error}. Refresh the page to try again.</ErrorMessage>
      ) : list.length === 0 ? (
        <div className="empty">
          <h2 className="section-title">No bookings yet</h2>
          <p>Your tickets will be listed here, with the seats, the time and the booking reference.</p>
          <Link to="/movies" className="btn btn-primary">See all movies</Link>
        </div>
      ) : (
        <>
          <ul>{list.map(booking => <Booking key={booking.id} booking={booking} />)}</ul>
          {hasOlder && (
            <button type="button" className="btn btn-outline" style={{ marginTop: 20 }} onClick={showOlder} disabled={loading}>
              {loading ? 'Loading…' : 'Show older bookings'}
            </button>
          )}
        </>
      )}
    </div>
  );
}

function Booking({ booking }) {
  const dispatch = useDispatch();
  const [asking, setAsking] = useState(false);
  const [cancelling, setCancelling] = useState(false);
  const [showHistory, setShowHistory] = useState(false);
  const [error, setError] = useState('');
  const { className, label, Icon } = STATUS[booking.bookingStatus] || STATUS.FAILED;
  const canCancel = booking.bookingStatus === 'INITIATED' || booking.bookingStatus === 'CONFIRMED';

  const cancel = async () => {
    setCancelling(true);
    setError('');
    try { await dispatch(cancelBooking(booking.id)).unwrap(); }
    catch (message) { setError(message); }
    setCancelling(false);
    setAsking(false);
  };

  return (
    <li className={`booking ${canCancel ? '' : 'is-over'}`}>
      <div className="booking-date">
        <span>{formatDate(booking.showStartTime, { weekday: 'short' })}</span>
        <strong>{formatDate(booking.showStartTime, { day: 'numeric' })}</strong>
        <span>{formatDate(booking.showStartTime, { month: 'short', year: 'numeric' })}</span>
      </div>
      <div>
        <h2 className="title">{booking.movieTitle}</h2>
        <p>{formatTime(booking.showStartTime)}, {booking.theatreName}, {booking.screenName}</p>
        <p className="soft small">Reference {booking.bookingReference}</p>
        <button type="button" className="text-link small" aria-expanded={showHistory} onClick={() => setShowHistory(!showHistory)}>
          {showHistory ? 'Hide history' : 'Show history'}
        </button>
      </div>
      <div>
        <div className="title">{seatNames(booking.seats)}</div>
        <p className="soft">{count(booking.seats?.length || 0, 'seat')}, {formatMoney(booking.totalAmount)}</p>
      </div>
      <div>
        <span className={`tag ${className}`}><Icon size={18} aria-hidden="true" /> {label}</span>
        {REFUNDS[booking.paymentStatus] && <p className="soft small" style={{ marginTop: 6 }}>{REFUNDS[booking.paymentStatus]}</p>}
      </div>
      <div className="booking-end">
        {!asking && booking.bookingStatus === 'CONFIRMED' && <Link to={`/bookings/${booking.id}`} className="btn btn-outline btn-sm">View ticket</Link>}
        {!asking && booking.bookingStatus === 'INITIATED' && booking.secondsToPay > 0 && (
          <Link to={`/bookings/${booking.id}`} className="btn btn-primary btn-sm">Pay now</Link>
        )}
        {canCancel && !asking && (
          <button type="button" className="btn btn-outline btn-sm" onClick={() => setAsking(true)}>Cancel booking</button>
        )}
        {canCancel && asking && (
          <>
            <button type="button" className="btn btn-danger btn-sm" onClick={cancel} disabled={cancelling} autoFocus>
              {cancelling ? 'Cancelling…' : 'Yes, cancel it'}
            </button>
            <button type="button" className="btn btn-outline btn-sm" onClick={() => setAsking(false)} disabled={cancelling}>Keep it</button>
          </>
        )}
      </div>
      {/* The key loads it again after a cancellation */}
      {showHistory && <History key={booking.bookingStatus} bookingId={booking.id} />}
      {error && <ErrorMessage>{error}</ErrorMessage>}
    </li>
  );
}

function History({ bookingId }) {
  const [history, setHistory] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    bookingApi.getHistory(bookingId)
      .then(r => setHistory(r.data))
      .catch(err => setError(err.response?.data?.message || 'The history could not be loaded'));
  }, [bookingId]);

  if (error) return <ErrorMessage>{error}.</ErrorMessage>;
  if (!history) return <p className="booking-history" role="status">Loading the history…</p>;

  const steps = [
    ['Seats held', history.bookedAt],
    [`Paid by ${methodName(history.paymentMethod)}`, history.paidAt],
    ['Cancelled', history.cancelledAt],
  ].filter(([, time]) => time);
  if (steps.length === 0) return <p className="booking-history">This booking was made before the site kept a history.</p>;

  return (
    <ol className="booking-history">
      {steps.map(([label, time]) => <li key={label}><strong>{label}</strong> {formatDate(time)}, {formatTime(time)}</li>)}
    </ol>
  );
}
