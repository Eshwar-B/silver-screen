import React, { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import { CreditCard, Download, Info, Landmark, Printer, Smartphone, Wallet } from 'lucide-react';
import { QRCodeSVG } from 'qrcode.react';
import ErrorMessage from '../components/common/ErrorMessage';
import Poster from '../components/common/Poster';
import { SITE_NAME } from '../brand';
import { processPayment } from '../store/slices/bookingSlice';
import { count, formatDate, formatMoney, formatTime, seatNames } from '../utils/helpers';

const PAYMENT_METHODS = [
  { key: 'UPI', label: 'UPI', Icon: Smartphone },
  { key: 'CARD', label: 'Card', Icon: CreditCard },
  { key: 'WALLET', label: 'Wallet', Icon: Wallet },
  { key: 'NET_BANKING', label: 'Net banking', Icon: Landmark },
];
const methodName = (key) => PAYMENT_METHODS.find(m => m.key === key)?.label || key;

// How long the server keeps chosen seats for one visitor (SEAT_LOCK_MINUTES in bookingService.java)
const HOLD_MINUTES = 10;

const longDay = (dateTime) => formatDate(dateTime, { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });

export default function BookingConfirmPage() {
  const { state } = useLocation();
  const payment = useSelector(s => s.booking.payment);

  if (!state?.booking) return (
    <div className="page empty">
      <h1 className="headline">There is no booking to pay for</h1>
      <p>Choose a movie, a showtime and your seats. Then you can pay here.</p>
      <Link to="/movies" className="btn btn-primary">See all movies</Link>
    </div>
  );
  return payment?.paymentStatus === 'SUCCESS'
    ? <Ticket booking={state.booking} payment={payment} />
    : <Payment {...state} />;
}

function Payment({ booking, show, movie }) {
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const { loading, error } = useSelector(s => s.booking);
  const [method, setMethod] = useState('UPI');

  const heldUntil = new Date(new Date(booking.bookedAt).getTime() + HOLD_MINUTES * 60000);
  const pay = (e) => {
    e.preventDefault();
    dispatch(processPayment({ bookingId: booking.id, paymentMethod: method })); // success shows the ticket
  };

  return (
    <div className="page checkout">
      <section aria-label="Your booking" className="checkout-booking">
        {movie && <Poster movie={movie} />}
        <h1 className="display">{booking.movieTitle || movie?.title}</h1>
        <dl className="checkout-facts">
          <div><dt>Date</dt><dd>{longDay(booking.showStartTime)}</dd></div>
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

        <fieldset className="methods">
          <legend>How do you want to pay?</legend>
          {PAYMENT_METHODS.map(({ key, label, Icon }) => (
            <label key={key} className="method">
              <Icon size={20} aria-hidden="true" /> {label}
              <input type="radio" name="method" value={key} checked={method === key} onChange={() => setMethod(key)} />
            </label>
          ))}
        </fieldset>

        {error && (
          <>
            <ErrorMessage>{error}</ErrorMessage>
            {show && (
              <button type="button" className="btn btn-outline" onClick={() => navigate(`/shows/${show.id}/seats`, { state: { show, movie } })}>
                Choose seats again
              </button>
            )}
          </>
        )}

        <button type="submit" className="btn btn-primary btn-lg btn-wide" disabled={loading}>
          {loading ? 'Paying…' : `Pay ${formatMoney(booking.totalAmount)} with ${methodName(method)}`}
        </button>
        <p className="notice"><Info size={20} aria-hidden="true" /> Simulated payment. No real money will be charged.</p>
        <p className="soft">Your seats are held until {formatTime(heldUntil)}.</p>
      </form>
    </div>
  );
}

function Ticket({ booking, payment }) {
  const amount = formatMoney(payment.amount || booking.totalAmount);

  const download = () => {
    const text = [
      `${SITE_NAME} demo ticket, not valid at any theatre`,
      '',
      `Movie: ${booking.movieTitle}`,
      `Theatre: ${booking.theatreName}, ${booking.screenName}`,
      `Time: ${longDay(booking.showStartTime)}, ${formatTime(booking.showStartTime)}`,
      `Seats: ${seatNames(booking.seats)}`,
      `Booking reference: ${booking.bookingReference}`,
      `Paid: ${amount} with ${methodName(payment.paymentMethod)} (simulated)`,
      `Payment reference: ${payment.transactionReference}`,
    ].join('\n');
    const url = URL.createObjectURL(new Blob([text], { type: 'text/plain' }));
    const a = document.createElement('a');
    a.href = url;
    a.download = `ticket-${booking.bookingReference}.txt`;
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="page ticket-page">
      <div role="status">
        <h1 className="headline">You're booked</h1>
        <p style={{ marginTop: 8 }}>This is a demo, so no theatre will accept this ticket. You can find the booking again under My bookings.</p>
      </div>

      <article className="ticket" aria-label="Your ticket">
        <div className="ticket-body on-leaf">
          <h2 className="ticket-title">{booking.movieTitle}</h2>
          <dl className="ticket-facts">
            <div className="big"><dt>{booking.seats?.length === 1 ? 'Seat' : 'Seats'}</dt><dd>{seatNames(booking.seats)}</dd></div>
            <div className="big"><dt>Time</dt><dd>{formatTime(booking.showStartTime)}</dd></div>
            <div><dt>Theatre</dt><dd>{booking.theatreName}<br />{booking.screenName}</dd></div>
            <div><dt>Date</dt><dd>{longDay(booking.showStartTime)}</dd></div>
          </dl>
        </div>
        <div className="ticket-stub">
          <div className="ticket-qr">
            <QRCodeSVG value={booking.bookingReference} size={148} fgColor="#0e3b2e" title={`Code for booking ${booking.bookingReference}`} />
          </div>
          <dl>
            <dt>Booking reference</dt><dd>{booking.bookingReference}</dd>
            <dt>Paid with {methodName(payment.paymentMethod)} (simulated)</dt><dd>{amount}</dd>
            <dt>Payment reference</dt><dd>{payment.transactionReference}</dd>
          </dl>
        </div>
      </article>

      <div className="actions no-print">
        <button type="button" className="btn btn-primary" onClick={download}><Download size={18} aria-hidden="true" /> Download ticket</button>
        <button type="button" className="btn btn-outline" onClick={() => window.print()}><Printer size={18} aria-hidden="true" /> Print ticket</button>
        <Link to="/my-bookings" className="btn">View my bookings</Link>
      </div>
    </div>
  );
}
