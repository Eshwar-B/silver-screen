import React, { useState, useRef } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import { processPayment, clearCurrent } from '../store/slices/bookingSlice';

const PAYMENT_METHODS = [
  { key: 'UPI', label: 'UPI', desc: 'Google Pay, PhonePe, Paytm', icon: '📱' },
  { key: 'CARD', label: 'Card', desc: 'Credit / Debit Card', icon: '💳' },
  { key: 'WALLET', label: 'Wallet', desc: 'Paytm, Amazon Pay', icon: '👛' },
  { key: 'NET_BANKING', label: 'Net Banking', desc: 'All major banks', icon: '🏦' },
];

/** Generate a simple SVG QR-like code pattern based on a string hash */
function generateQRCodeSVG(text, size = 140) {
  let hash = 0;
  for (let i = 0; i < text.length; i++) {
    hash = ((hash << 5) - hash) + text.charCodeAt(i);
    hash |= 0;
  }
  const cells = 9; // 9x9 grid for clean aesthetic
  const cellSize = size / (cells + 2);
  const positions = [];
  const rng = (seed) => { let s = seed; return () => { s = (s * 1103515245 + 12345) | 0; return ((s >>> 16) & 0x7fff) / 0x7fff; }; };
  const rand = rng(Math.abs(hash));
  for (let r = 0; r < cells; r++) {
    for (let c = 0; c < cells; c++) {
      if (rand() > 0.45) positions.push({ r: r + 1, c: c + 1 });
    }
  }
  // Corner finder patterns
  const corners = [[1,1],[1,2],[2,1],[2,2], [1,cells],[1,cells-1],[2,cells],[2,cells-1], [cells,1],[cells,2],[cells-1,1],[cells-1,2], [cells,cells],[cells,cells-1],[cells-1,cells],[cells-1,cells-1]];
  corners.forEach(([r, c]) => { if (!positions.find(p => p.r === r && p.c === c)) positions.push({ r, c }); });

  const offset = cellSize;
  return (
    <svg width={size} height={size} viewBox={`0 0 ${size} ${size}`}>
      <rect width={size} height={size} rx={8} fill="#fff" />
      {positions.map((p, i) => (
        <rect key={i} x={offset + (p.c - 1) * cellSize} y={offset + (p.r - 1) * cellSize}
              width={cellSize - 1} height={cellSize - 1} rx={1.5} fill="#111" />
      ))}
      <rect x={size / 2 - 8} y={size / 2 - 8} width={16} height={16} rx={3} fill="var(--bms-red)" />
    </svg>
  );
}

function PaymentAnimation({ status }) {
  if (status === 'processing') {
    return (
      <div style={styles.paymentAnimOverlay}>
        <div style={styles.paymentAnim}>
          <div className="spinner" style={{ margin: '0 auto 20px' }} />
          <div style={{ fontSize: 18, fontWeight: 700, marginBottom: 8 }}>Processing Payment</div>
          <p style={{ color: '#888', fontSize: 13 }}>Please don't close this page...</p>
          <div style={styles.progressBar}>
            <div style={styles.progressFill} />
          </div>
        </div>
      </div>
    );
  }
  if (status === 'success') {
    return (
      <div style={styles.paymentAnimOverlay}>
        <div style={styles.paymentAnim}>
          <div style={styles.successCheckmark}>
            <svg width="64" height="64" viewBox="0 0 24 24" fill="none" stroke="#22c55e" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round">
              <circle cx="12" cy="12" r="10" />
              <path d="M8 12l3 3 5-5" />
            </svg>
          </div>
          <div style={{ fontSize: 22, fontWeight: 800, marginBottom: 8, color: '#22c55e' }}>Payment Successful!</div>
          <p style={{ color: '#888', fontSize: 13 }}>Your tickets are being confirmed...</p>
        </div>
      </div>
    );
  }
  return null;
}

export default function BookingConfirmPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const dispatch = useDispatch();
  const { loading, error, payment } = useSelector(s => s.booking);
  const { booking, show, movie } = location.state || {};
  const [selectedMethod, setSelectedMethod] = useState('UPI');
  const [paymentAnim, setPaymentAnim] = useState(null);
  const ticketRef = useRef(null);

  if (!booking) {
    return (
      <div className="page-container" style={{ textAlign: 'center', paddingTop: 80 }}>
        <div style={{ fontSize: 64, marginBottom: 20 }}>🎫</div>
        <h2 style={{ fontSize: 24, fontWeight: 700, marginBottom: 12 }}>No Booking Found</h2>
        <p style={{ color: '#666', marginBottom: 20 }}>Start by selecting a movie and seats.</p>
        <button className="btn btn-primary" onClick={() => navigate('/movies')}>Browse Movies</button>
      </div>
    );
  }

  // ✅ Success state
  if (payment && payment.paymentStatus === 'SUCCESS') {
    const qrCodeContent = `${booking.bookingReference}|${payment.transactionReference || 'TXN' + Date.now()}`;

    const handlePrint = () => {
      window.print();
    };

    const handleDownload = () => {
      const content = ticketRef.current;
      if (!content) return;
      // Simple text download
      const text = [
        '═══════════════════════════════════',
        '        BOOKMYSHOW TICKET',
        '═══════════════════════════════════',
        `Movie: ${booking.movieTitle}`,
        `Theatre: ${booking.theatreName}`,
        `Screen: ${booking.screenName}`,
        `Time: ${new Date(booking.showStartTime).toLocaleString('en-IN')}`,
        `Seats: ${booking.seats?.map(s => `${s.seatRow}${s.seatNumber}`).join(', ')}`,
        `Booking Ref: ${booking.bookingReference}`,
        `Amount: ₹${payment.amount || booking.totalAmount}`,
        `Payment: ${payment.paymentMethod}`,
        `Txn ID: ${payment.transactionReference || 'N/A'}`,
        '═══════════════════════════════════',
        '      Thank you for booking!',
        '═══════════════════════════════════',
      ].join('\n');
      const blob = new Blob([text], { type: 'text/plain' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `ticket-${booking.bookingReference}.txt`;
      a.click();
      URL.revokeObjectURL(url);
    };

    return (
      <>
        <style>{`
          @media print {
            body { background: #fff !important; color: #000 !important; }
            .no-print { display: none !important; }
            .card { break-inside: avoid; border: 2px solid #000 !important; }
          }
        `}</style>
        <div className="page-container" style={{ maxWidth: 520, margin: '20px auto' }}>
          {/* Nav buttons (hidden on print) */}
          <div className="no-print" style={{ display: 'flex', gap: 8, marginBottom: 16 }}>
            <button className="btn btn-ghost btn-sm" onClick={() => navigate('/movies')}>← Movies</button>
            <button className="btn btn-ghost btn-sm" onClick={() => navigate('/my-bookings')}>My Bookings</button>
          </div>

          {/* Success animation */}
          <div style={{ textAlign: 'center', marginBottom: 24 }} className="animate-scale-in">
            <svg width="60" height="60" viewBox="0 0 24 24" fill="none" stroke="#22c55e" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" style={{ display: 'block', margin: '0 auto 12px' }}>
              <circle cx="12" cy="12" r="10" /><path d="M8 12l3 3 5-5" />
            </svg>
            <h2 style={{ fontSize: 24, fontWeight: 800, color: '#22c55e', marginBottom: 4 }}>Booking Confirmed! 🎉</h2>
            <p style={{ color: '#888', fontSize: 13 }}>Your e-ticket is ready below</p>
          </div>

          {/* Premium Ticket Card */}
          <div ref={ticketRef} className="card animate-slide-up" style={styles.ticketCard}>
            {/* Header */}
            <div style={styles.ticketHeader}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none">
                  <rect x="2" y="2" width="20" height="20" rx="4" fill="var(--bms-red)"/>
                  <path d="M8 7v10M16 7v10M7 8h10M7 12h10M7 16h10" stroke="#fff" strokeWidth="1.5" strokeLinecap="round"/>
                </svg>
                <span style={{ fontSize: 18, fontWeight: 800 }}>BookMyShow</span>
              </div>
              <span className={`badge ${payment.paymentStatus === 'SUCCESS' ? 'badge-green' : 'badge-yellow'}`}
                    style={{ fontSize: 11 }}>
                {payment.paymentStatus === 'SUCCESS' ? 'Paid ✓' : 'Pending'}
              </span>
            </div>

            {/* Divider with dots */}
            <div style={styles.ticketDivider} />

            {/* Movie Info */}
            <div style={styles.ticketSection}>
              <div style={styles.ticketMovieTitle}>{booking.movieTitle}</div>
              <div style={styles.ticketDetails}>
                <div style={styles.ticketDetailRow}>
                  <span style={styles.detailIcon}>🏢</span>
                  <div>
                    <div style={styles.detailLabel}>{booking.theatreName}</div>
                    <div style={styles.detailSub}>{booking.screenName}</div>
                  </div>
                </div>
                <div style={styles.ticketDetailRow}>
                  <span style={styles.detailIcon}>🕐</span>
                  <div>
                    <div style={styles.detailLabel}>
                      {new Date(booking.showStartTime).toLocaleString('en-IN', { dateStyle: 'full' })}
                    </div>
                    <div style={styles.detailSub}>
                      {new Date(booking.showStartTime).toLocaleString('en-IN', { timeStyle: 'short' })}
                    </div>
                  </div>
                </div>
              </div>
            </div>

            {/* Divider */}
            <div style={styles.ticketDivider} />

            {/* Seats & Amount */}
            <div style={styles.ticketSection}>
              <div style={styles.seatsSection}>
                <div style={styles.seatsLabel}>Seats</div>
                <div style={styles.seatsValue}>
                  {booking.seats?.map(s => `${s.seatRow}${s.seatNumber}`).join(', ')}
                </div>
                <div style={styles.seatsPrice}>
                  {booking.seats?.length} {booking.seats?.length === 1 ? 'ticket' : 'tickets'}
                </div>
              </div>
              <div style={styles.amountSection}>
                <div style={styles.amountLabel}>Total</div>
                <div style={styles.amountValue}>₹{payment.amount || booking.totalAmount}</div>
                <div style={styles.amountMethod}>{payment.paymentMethod}</div>
              </div>
            </div>

            {/* Divider */}
            <div style={styles.ticketDivider} />

            {/* QR Code & Booking Ref */}
            <div style={styles.ticketFooter}>
              <div style={styles.qrContainer}>
                {generateQRCodeSVG(qrCodeContent, 130)}
              </div>
              <div style={styles.refSection}>
                <div style={styles.refLabel}>Booking Reference</div>
                <div style={styles.refValue}>{booking.bookingReference}</div>
                <div style={styles.refTxn}>Txn: {payment.transactionReference || 'N/A'}</div>
                <div style={styles.refDate}>
                  Booked: {new Date(booking.bookedAt || Date.now()).toLocaleString('en-IN')}
                </div>
              </div>
            </div>
          </div>

          {/* Actions (hidden on print) */}
          <div className="no-print" style={{ display: 'flex', gap: 12, marginTop: 24, justifyContent: 'center', flexWrap: 'wrap' }}>
            <button className="btn btn-primary" onClick={handleDownload}>
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                <path d="M21 15v4a2 2 0 01-2 2H5a2 2 0 01-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/>
              </svg>
              Download Ticket
            </button>
            <button className="btn btn-outline" onClick={handlePrint}>
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                <polyline points="6 9 6 2 18 2 18 9"/><path d="M6 18H4a2 2 0 01-2-2v-5a2 2 0 012-2h16a2 2 0 012 2v5a2 2 0 01-2 2h-2"/><rect x="6" y="14" width="12" height="8"/>
              </svg>
              Print Ticket
            </button>
            <button className="btn btn-ghost" onClick={() => { dispatch(clearCurrent()); navigate('/my-bookings'); }}>
              View My Bookings
            </button>
          </div>

          <p style={{ textAlign: 'center', fontSize: 12, color: '#555', marginTop: 20 }} className="no-print">
            Show this QR code at the counter for entry
          </p>
        </div>
      </>
    );
  }

  const formatTime = (dt) => new Date(dt).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' });

  const handlePayment = () => {
    setPaymentAnim('processing');
    // Simulate processing animation, then dispatch
    setTimeout(async () => {
      await dispatch(processPayment({ bookingId: booking.id, paymentMethod: selectedMethod }));
      setPaymentAnim(null); // success shows the ticket; failure shows the error and the pay button again
    }, 1500);
  };

  // Show processing animation while payment is in flight
  if (paymentAnim) {
    return <PaymentAnimation status={paymentAnim} />;
  }

  return (
    <div className="page-container" style={{ maxWidth: 680, margin: '0 auto' }}>
      <h1 style={{ fontSize: 24, fontWeight: 700, marginBottom: 24 }}>Confirm & Pay</h1>

      {/* Booking Summary */}
      <div className="card" style={styles.summaryCard}>
        <h3 style={styles.sectionTitle}>📋 Booking Summary</h3>
        <div style={styles.summaryGrid}>
          <div style={styles.summaryRow}>
            <span style={styles.label}>Movie</span>
            <span style={styles.value}>{booking.movieTitle || movie?.title}</span>
          </div>
          <div style={styles.summaryRow}>
            <span style={styles.label}>Theatre</span>
            <span style={styles.value}>{booking.theatreName || show?.theatreName}</span>
          </div>
          <div style={styles.summaryRow}>
            <span style={styles.label}>Screen</span>
            <span style={styles.value}>{booking.screenName || show?.screenName}</span>
          </div>
          <div style={styles.summaryRow}>
            <span style={styles.label}>Show Time</span>
            <span style={styles.value}>{formatTime(booking.showStartTime || show?.showStartTime)}</span>
          </div>
          <div style={styles.summaryRow}>
            <span style={styles.label}>Seats</span>
            <span style={{ ...styles.value, color: 'var(--bms-red)' }}>
              {booking.seats?.map(s => `${s.seatRow}${s.seatNumber}`).join(', ')}
            </span>
          </div>
          <div style={styles.summaryRow}>
            <span style={styles.label}>Booking Ref</span>
            <span style={{ ...styles.value, fontFamily: 'monospace', fontSize: 13 }}>{booking.bookingReference}</span>
          </div>
        </div>
        <div style={styles.totalRow}>
          <span>Total Amount</span>
          <div style={{ textAlign: 'right' }}>
            <div style={styles.totalAmount}>₹{booking.totalAmount}</div>
            <div style={{ fontSize: 11, color: '#555' }}>incl. all taxes</div>
          </div>
        </div>
      </div>

      {/* Payment Method Selection */}
      <div className="card" style={styles.paymentCard}>
        <h3 style={styles.sectionTitle}>💳 Choose Payment Method</h3>
        <div style={styles.methodGrid}>
          {PAYMENT_METHODS.map(m => (
            <div key={m.key}
                 onClick={() => setSelectedMethod(m.key)}
                 style={{
                   ...styles.method,
                   borderColor: selectedMethod === m.key ? 'var(--bms-red)' : '#2a2a2a',
                   background: selectedMethod === m.key ? 'rgba(229,9,20,0.08)' : 'transparent',
                   boxShadow: selectedMethod === m.key ? '0 0 0 2px rgba(229,9,20,0.2)' : 'none',
                 }}
            >
              <div style={styles.methodIcon}>{m.icon}</div>
              <div>
                <div style={styles.methodLabel}>{m.label}</div>
                <div style={styles.methodDesc}>{m.desc}</div>
              </div>
              {selectedMethod === m.key && <div style={styles.radioSelected} />}
            </div>
          ))}
        </div>
      </div>

      {error && (
        <div className="error-msg" style={{ marginBottom: 16, display: 'flex', alignItems: 'center', gap: 8 }}>
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
            <circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/>
          </svg>
          <span style={{ flex: 1 }}>{error}</span>
          {show && (
            <button className="btn btn-ghost btn-sm"
                    onClick={() => navigate(`/shows/${show.id}/seats`, { state: { show, movie } })}>
              Choose seats again
            </button>
          )}
        </div>
      )}

      <button className="btn btn-primary" style={styles.payBtn} onClick={handlePayment} disabled={loading}>
        {loading ? (
          <><span className="spinner-sm" style={{ marginRight: 8 }} /> Processing...</>
        ) : (
          <>Pay ₹{booking.totalAmount} via {PAYMENT_METHODS.find(m => m.key === selectedMethod)?.label}</>
        )}
      </button>

      <p style={{ textAlign: 'center', fontSize: 12, color: '#555' }}>
        🔒 Simulated payment — no real money will be charged
      </p>
    </div>
  );
}

const styles = {
  summaryCard: { padding: 24, marginBottom: 20 },
  paymentCard: { padding: 24, marginBottom: 20 },
  sectionTitle: { fontSize: 15, fontWeight: 700, marginBottom: 20, color: '#aaa', letterSpacing: '0.02em' },
  summaryGrid: { display: 'flex', flexDirection: 'column', gap: 14, marginBottom: 20 },
  summaryRow: { display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 16 },
  label: { color: '#666', fontSize: 13, flexShrink: 0 },
  value: { fontSize: 14, fontWeight: 600, textAlign: 'right' },
  totalRow: { borderTop: '1px solid #2a2a2a', paddingTop: 16, display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' },
  totalAmount: { fontSize: 24, fontWeight: 800, color: 'var(--bms-red)' },
  methodGrid: { display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 },
  method: { padding: '14px 16px', borderRadius: 8, border: '2px solid', cursor: 'pointer', transition: 'all 0.2s', display: 'flex', alignItems: 'center', gap: 12, position: 'relative' },
  methodIcon: { fontSize: 24, flexShrink: 0 },
  methodLabel: { fontSize: 14, fontWeight: 700, marginBottom: 2 },
  methodDesc: { fontSize: 11, color: '#666' },
  radioSelected: { width: 10, height: 10, borderRadius: '50%', background: 'var(--bms-red)', position: 'absolute', top: 8, right: 8, boxShadow: '0 0 8px rgba(229,9,20,0.5)' },
  payBtn: { width: '100%', padding: '14px', fontSize: 16, marginBottom: 16 },
  // Premium ticket styles
  ticketCard: { padding: 0, overflow: 'hidden', border: '2px solid #333', boxShadow: '0 16px 48px rgba(0,0,0,0.5)' },
  ticketHeader: { padding: '20px 24px', display: 'flex', justifyContent: 'space-between', alignItems: 'center' },
  ticketDivider: { border: 'none', borderTop: '1px dashed #333', margin: '0 24px' },
  ticketSection: { padding: '16px 24px' },
  ticketMovieTitle: { fontSize: 20, fontWeight: 800, marginBottom: 14, lineHeight: 1.2 },
  ticketDetails: { display: 'flex', flexDirection: 'column', gap: 12 },
  ticketDetailRow: { display: 'flex', gap: 10, alignItems: 'flex-start' },
  detailIcon: { fontSize: 16, flexShrink: 0, marginTop: 1 },
  detailLabel: { fontSize: 13, fontWeight: 600, color: '#ccc' },
  detailSub: { fontSize: 12, color: '#888' },
  seatsSection: { marginBottom: 12 },
  seatsLabel: { fontSize: 11, color: '#666', textTransform: 'uppercase', letterSpacing: '0.05em', marginBottom: 4 },
  seatsValue: { fontSize: 16, fontWeight: 700, marginBottom: 2 },
  seatsPrice: { fontSize: 12, color: '#888' },
  amountSection: { textAlign: 'right' },
  amountLabel: { fontSize: 11, color: '#666', textTransform: 'uppercase', letterSpacing: '0.05em', marginBottom: 2 },
  amountValue: { fontSize: 22, fontWeight: 800, color: 'var(--bms-red)' },
  amountMethod: { fontSize: 11, color: '#888' },
  ticketFooter: { padding: '16px 24px 24px', display: 'flex', gap: 20, alignItems: 'center' },
  qrContainer: { flexShrink: 0, background: '#fff', borderRadius: 8, padding: 8 },
  refSection: {},
  refLabel: { fontSize: 10, color: '#666', textTransform: 'uppercase', letterSpacing: '0.05em', marginBottom: 4 },
  refValue: { fontSize: 14, fontWeight: 700, fontFamily: 'monospace', color: 'var(--bms-red)', marginBottom: 6 },
  refTxn: { fontSize: 11, color: '#888', marginBottom: 2 },
  refDate: { fontSize: 11, color: '#555' },
  // Payment animation
  paymentAnimOverlay: { position: 'fixed', inset: 0, zIndex: 2000, background: 'rgba(0,0,0,0.8)', display: 'flex', alignItems: 'center', justifyContent: 'center', backdropFilter: 'blur(8px)' },
  paymentAnim: { background: '#1a1a1a', borderRadius: 16, padding: '40px 48px', textAlign: 'center', maxWidth: 380, border: '1px solid #333', boxShadow: '0 24px 80px rgba(0,0,0,0.6)' },
  progressBar: { width: '100%', height: 4, background: '#2a2a2a', borderRadius: 2, marginTop: 16, overflow: 'hidden' },
  progressFill: { width: '100%', height: '100%', background: 'linear-gradient(90deg, var(--bms-red), #ff6b6b)', borderRadius: 2, animation: 'shimmer 1.5s infinite' },
  successCheckmark: { margin: '0 auto 16px', animation: 'scaleIn 0.4s ease-out' },
};
