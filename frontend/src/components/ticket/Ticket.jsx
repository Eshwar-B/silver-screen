import React, { useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { Download, Printer } from 'lucide-react';
import { QRCodeCanvas, QRCodeSVG } from 'qrcode.react';
import ErrorMessage from '../common/ErrorMessage';
import { formatDate, formatMoney, formatTime, methodName, seatNames } from '../../utils/helpers';
import { downloadTicket } from './downloadTicket';

/** A paid booking. `justPaid` is true right after paying, and false when it is opened again later. */
export default function Ticket({ booking, payment, justPaid }) {
  const qrRef = useRef(null);
  const [error, setError] = useState('');
  const paidWith = methodName(payment.paymentMethod);

  const download = async () => {
    setError('');
    try { await downloadTicket({ booking, payment, paidWith, qr: qrRef.current }); }
    catch { setError('The ticket could not be made. Check your connection, or print it instead.'); }
  };

  return (
    <div className="page ticket-page">
      <div role="status">
        <h1 className="headline">{justPaid ? "You're booked" : 'Your ticket'}</h1>
        <p style={{ marginTop: 8 }}>This is a demo, so no theatre will accept this ticket. You can find it again under My bookings.</p>
      </div>

      <article className="ticket" aria-label="Your ticket">
        <div className="ticket-body on-leaf">
          <h2 className="ticket-title">{booking.movieTitle}</h2>
          <dl className="ticket-facts">
            <div className="big"><dt>{booking.seats?.length === 1 ? 'Seat' : 'Seats'}</dt><dd>{seatNames(booking.seats)}</dd></div>
            <div className="big"><dt>Time</dt><dd>{formatTime(booking.showStartTime)}</dd></div>
            <div><dt>Theatre</dt><dd>{booking.theatreName}<br />{booking.screenName}</dd></div>
            <div><dt>Date</dt><dd>{formatDate(booking.showStartTime, { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })}</dd></div>
          </dl>
        </div>
        <div className="ticket-stub">
          <div className="ticket-qr">
            <QRCodeSVG value={booking.bookingReference} size={148} fgColor="#0e3b2e" title={`Code for booking ${booking.bookingReference}`} />
            <QRCodeCanvas ref={qrRef} value={booking.bookingReference} size={300} marginSize={2} style={{ display: 'none' }} />
          </div>
          <dl>
            <dt>Booking reference</dt><dd>{booking.bookingReference}</dd>
            <dt>Paid with {paidWith} (simulated)</dt><dd>{formatMoney(payment.amount)}</dd>
            <dt>Payment reference</dt><dd>{payment.transactionReference}</dd>
          </dl>
        </div>
      </article>

      {error && <ErrorMessage>{error}</ErrorMessage>}
      <div className="actions no-print">
        <button type="button" className="btn btn-primary" onClick={download}><Download size={18} aria-hidden="true" /> Download PDF</button>
        <button type="button" className="btn btn-outline" onClick={() => window.print()}><Printer size={18} aria-hidden="true" /> Print ticket</button>
        <Link to="/my-bookings" className="btn">View my bookings</Link>
      </div>
    </div>
  );
}
