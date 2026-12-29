import React, { useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { useNavigate } from 'react-router-dom';
import { fetchMyBookings, cancelBooking } from '../store/slices/bookingSlice';

const STATUS_CONFIG = {
  CONFIRMED: { className: 'badge-green', label: 'Confirmed', icon: '✅' },
  INITIATED: { className: 'badge-yellow', label: 'In Progress', icon: '⏳' },
  CANCELLED: { className: 'badge-gray', label: 'Cancelled', icon: '❌' },
  FAILED:    { className: 'badge-red',   label: 'Failed',     icon: '⚠️' },
};

export default function MyBookingsPage() {
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const { list, loading } = useSelector(s => s.booking);

  useEffect(() => { dispatch(fetchMyBookings()); }, [dispatch]);

  const handleCancel = (id) => {
    if (window.confirm('Are you sure you want to cancel this booking?')) dispatch(cancelBooking(id));
  };

  const formatDateTime = (dt) => new Date(dt).toLocaleString('en-IN', {
    dateStyle: 'medium', timeStyle: 'short'
  });

  if (loading) return <div className="spinner" />;

  return (
    <div className="page-container" style={{ maxWidth: 800, margin: '0 auto' }}>
      <div style={styles.header}>
        <h1 style={styles.headerTitle}>
          <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="var(--bms-red)" strokeWidth="2" style={{ marginRight: 10, verticalAlign: 'middle' }}>
            <rect x="3" y="3" width="18" height="18" rx="2"/>
            <path d="M9 3v18M15 3v18M3 9h18M3 15h18"/>
          </svg>
          My Bookings
        </h1>
        <p style={{ color: '#666', fontSize: 14 }}>{list.length} booking{list.length !== 1 ? 's' : ''}</p>
      </div>

      {list.length === 0 ? (
        <div style={styles.empty}>
          <div style={{ fontSize: 64, marginBottom: 16 }}>🎫</div>
          <h3 style={{ fontSize: 20, fontWeight: 700, marginBottom: 8 }}>No bookings yet</h3>
          <p style={{ color: '#888', marginBottom: 20, fontSize: 14 }}>Browse movies and book your first ticket!</p>
          <button className="btn btn-primary" onClick={() => navigate('/movies')}>
            Browse Movies
          </button>
        </div>
      ) : (
        <div className="animate-stagger" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
          {list.map(booking => {
            const status = STATUS_CONFIG[booking.bookingStatus] || STATUS_CONFIG.FAILED;
            return (
              <div key={booking.id} className="card" style={styles.bookingCard}>
                {/* Status bar */}
                <div style={{ ...styles.statusBar, background: booking.bookingStatus === 'CANCELLED' ? 'rgba(136,136,136,0.08)' : 'transparent' }}>
                  <div style={styles.statusLeft}>
                    <span className={`badge ${status.className}`} style={{ fontSize: 11, padding: '4px 12px' }}>
                      {status.icon} {status.label}
                    </span>
                    {booking.movieTitle && (
                      <span style={styles.movieLabel}>{booking.movieTitle}</span>
                    )}
                  </div>
                  <div style={styles.amount}>₹{booking.totalAmount}</div>
                </div>

                {/* Details */}
                <div style={styles.details}>
                  <div style={styles.detailItem}>
                    <span style={styles.detailIcon}>🏢</span>
                    <div>
                      <div style={styles.detailLabel}>{booking.theatreName}</div>
                      <div style={styles.detailSub}>{booking.screenName}</div>
                    </div>
                  </div>
                  <div style={styles.detailItem}>
                    <span style={styles.detailIcon}>🕐</span>
                    <div>
                      <div style={styles.detailLabel}>{formatDateTime(booking.showStartTime)}</div>
                      <div style={styles.detailSub}>Show time</div>
                    </div>
                  </div>
                  {booking.seats?.length > 0 && (
                    <div style={styles.detailItem}>
                      <span style={styles.detailIcon}>💺</span>
                      <div>
                        <div style={styles.detailLabel}>
                          {booking.seats.map(s => `${s.seatRow}${s.seatNumber}`).join(', ')}
                        </div>
                        <div style={styles.detailSub}>{booking.seats.length} seat{booking.seats.length !== 1 ? 's' : ''}</div>
                      </div>
                    </div>
                  )}
                </div>

                {/* Footer */}
                <div style={styles.footer}>
                  <span style={styles.ref}>Ref: {booking.bookingReference}</span>
                  <div style={{ display: 'flex', gap: 8 }}>
                    {(booking.bookingStatus === 'INITIATED' || booking.bookingStatus === 'CONFIRMED') && (
                      <button className="btn btn-outline btn-sm" 
                              onClick={() => handleCancel(booking.id)}
                              style={{ borderColor: '#cc0000', color: '#cc0000', fontSize: 12 }}>
                        Cancel
                      </button>
                    )}
                    <button className="btn btn-ghost btn-sm" 
                            onClick={() => navigate('/movies')}>
                      Book More
                    </button>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}

const styles = {
  header: { marginBottom: 28 },
  headerTitle: { fontSize: 26, fontWeight: 800, marginBottom: 4 },
  empty: { textAlign: 'center', padding: '80px 20px' },
  bookingCard: { padding: 0, overflow: 'hidden' },
  statusBar: {
    padding: '14px 20px', display: 'flex', justifyContent: 'space-between',
    alignItems: 'center', borderBottom: '1px solid #1e1e1e',
  },
  statusLeft: { display: 'flex', alignItems: 'center', gap: 12 },
  movieLabel: { fontSize: 15, fontWeight: 700 },
  amount: { fontSize: 20, fontWeight: 800, color: 'var(--bms-red)' },
  details: { padding: '14px 20px', display: 'flex', flexDirection: 'column', gap: 10 },
  detailItem: { display: 'flex', gap: 10, alignItems: 'flex-start' },
  detailIcon: { fontSize: 16, flexShrink: 0, marginTop: 1 },
  detailLabel: { fontSize: 13, fontWeight: 600, color: '#ccc' },
  detailSub: { fontSize: 12, color: '#666' },
  footer: { padding: '10px 20px', borderTop: '1px solid #1e1e1e', display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 },
  ref: { fontSize: 11, color: '#555', fontFamily: 'monospace' },
};
