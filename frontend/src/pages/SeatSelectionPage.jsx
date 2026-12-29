import React, { useEffect, useState, useMemo } from 'react';
import { useParams, useLocation, useNavigate } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import { toggleSeat, clearSelectedSeats, clearCurrent, initiateBooking } from '../store/slices/bookingSlice';
import { screenApi } from '../services/api';

const SEAT_STATUS_STYLES = {
  AVAILABLE: { bg: '#0a2a1a', border: '#22c55e', text: '#22c55e' },
  LOCKED:    { bg: '#2a2000', border: '#f5a623', text: '#f5a623' },
  BOOKED:    { bg: '#1a1a1a', border: '#333', text: '#444' },
};

const SEAT_TYPE_CONFIG = {
  REGULAR:  { label: 'Regular', multiplier: 1, icon: '💺' },
  PREMIUM:  { label: 'Premium', multiplier: 1.5, icon: '⭐' },
  RECLINER: { label: 'Recliner', multiplier: 2, icon: '🛋️' },
};

export default function SeatSelectionPage() {
  const { showId } = useParams();
  const location = useLocation();
  const navigate = useNavigate();
  const dispatch = useDispatch();
  const { selectedSeats, loading, error } = useSelector(s => s.booking);
  const { show, movie } = location.state || {};

  const [seats, setSeats] = useState([]);
  const [seatsLoading, setSeatsLoading] = useState(true);

  useEffect(() => {
    dispatch(clearSelectedSeats());
    dispatch(clearCurrent()); // forget the previous booking and its ticket
    if (show?.screenId) {
      screenApi.getSeatAvailability(show.screenId, showId)
        .then(r => setSeats(r.data))
        .catch(console.error)
        .finally(() => setSeatsLoading(false));
    }
  }, [showId, show, dispatch]);

  // Group seats by row
  const rows = useMemo(() => {
    return seats.reduce((acc, seat) => {
      if (!acc[seat.seatRow]) acc[seat.seatRow] = [];
      acc[seat.seatRow].push(seat);
      return acc;
    }, {});
  }, [seats]);

  // Calculate total
  const { selectedTotal, seatCounts } = useMemo(() => {
    let total = 0;
    const counts = { REGULAR: 0, PREMIUM: 0, RECLINER: 0 };
    selectedSeats.forEach(seatId => {
      const seat = seats.find(s => s.seatId === seatId);
      if (!seat) return;
      const config = SEAT_TYPE_CONFIG[seat.seatType] || SEAT_TYPE_CONFIG.REGULAR;
      total += (show?.basePrice || 0) * config.multiplier;
      counts[seat.seatType]++;
    });
    return { selectedTotal: total, seatCounts: counts };
  }, [selectedSeats, seats, show]);

  if (!show) return <div className="page-container"><p style={{ color: '#888' }}>No show selected.</p></div>;

  const handleBook = async () => {
    if (selectedSeats.length === 0) return;
    const result = await dispatch(initiateBooking({ showId: parseInt(showId), seatIds: selectedSeats }));
    if (initiateBooking.fulfilled.match(result)) {
      navigate('/booking/confirm', { state: { booking: result.payload, show, movie } });
    }
  };

  const canClick = (seat) => seat.status === 'AVAILABLE';
  const sortedRows = Object.entries(rows).sort(([a], [b]) => a.localeCompare(b));

  return (
    <div className="page-container" style={{ maxWidth: 800, margin: '0 auto' }}>
      {/* Header */}
      <div style={styles.header}>
        <button onClick={() => navigate(-1)} style={styles.back}>← Back</button>
        <div>
          <h1 style={styles.title}>{movie?.title || 'Select Seats'}</h1>
          <p style={styles.sub}>
            {show.theatreName} — {show.screenName}
            <span style={{ margin: '0 8px', color: '#444' }}>|</span>
            {new Date(show.showStartTime).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' })}
          </p>
        </div>
      </div>

      {/* Screen */}
      <div style={styles.screenContainer}>
        <div style={styles.screenBezel}>
          <div style={styles.screenBg} />
          <div style={styles.screenText}>S C R E E N</div>
        </div>
      </div>

      {/* Seat Type Legend */}
      <div style={styles.typeLegend}>
        {Object.entries(SEAT_TYPE_CONFIG).map(([key, config]) => (
          <span key={key} style={styles.typeChip}>
            {config.icon} {config.label}
            {config.multiplier > 1 && (
              <span style={{ color: '#22c55e', fontSize: 10, marginLeft: 2 }}>×{config.multiplier}</span>
            )}
          </span>
        ))}
      </div>

      {/* Status Legend */}
      <div style={styles.legend}>
        {[
          { color: '#22c55e', bg: '#0a2a1a', label: 'Available' },
          { color: '#f5a623', bg: '#2a2000', label: 'Locked' },
          { color: '#444', bg: '#1a1a1a', label: 'Booked' },
          { color: 'var(--bms-red)', bg: 'var(--bms-red)', label: 'Selected' },
        ].map(item => (
          <div key={item.label} style={styles.legendItem}>
            <div style={{ ...styles.legendBox, borderColor: item.color, background: item.bg }} />
            <span>{item.label}</span>
          </div>
        ))}
      </div>

      {/* Seat Map */}
      {seatsLoading ? (
        <div className="spinner" />
      ) : (
        <div style={styles.seatMapContainer}>
          <div style={styles.seatMap}>
            {sortedRows.map(([row, rowSeats]) => (
              <div key={row} style={styles.row}>
                <div style={styles.rowLabel}>{row}</div>
                <div style={styles.seatsRow}>
                  {rowSeats
                    .sort((a, b) => a.seatNumber - b.seatNumber)
                    .map((seat, idx) => {
                      const selected = selectedSeats.includes(seat.seatId);
                      const clickable = canClick(seat);
                      const styles_e = SEAT_STATUS_STYLES[seat.status] || SEAT_STATUS_STYLES.AVAILABLE;
                      
                      // Add gap after aisle position
                      const isAisle = idx === Math.floor(rowSeats.length / 2);
                      
                      return (
                        <React.Fragment key={seat.seatId}>
                          {isAisle && <div style={{ width: 16 }} />}
                          <div
                            onClick={() => clickable && dispatch(toggleSeat(seat.seatId))}
                            style={{
                              ...styles.seat,
                              background: selected ? 'var(--bms-red)' : styles_e.bg,
                              borderColor: selected ? '#ff4444' : styles_e.border,
                              cursor: clickable ? 'pointer' : 'not-allowed',
                              opacity: seat.status === 'BOOKED' ? 0.3 : 1,
                              transform: selected ? 'scale(1.1)' : 'scale(1)',
                              boxShadow: selected 
                                ? '0 0 16px rgba(229,9,20,0.5), inset 0 0 8px rgba(255,255,255,0.1)' 
                                : 'none',
                            }}
                            title={`${seat.seatRow}${seat.seatNumber} - ${seat.seatType} - ${seat.status}`}
                          >
                            <span style={{
                              fontSize: 10, fontWeight: 700,
                              color: selected ? '#fff' : styles_e.text,
                            }}>
                              {seat.seatNumber}
                            </span>
                            {seat.seatType === 'RECLINER' && (
                              <span style={styles.reclinerDot} />
                            )}
                          </div>
                        </React.Fragment>
                      );
                    })}
                </div>
                <div style={styles.rowLabel}>{row}</div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Bottom Payment Bar */}
      <div style={styles.bottomBar}>
        <div style={styles.bottomLeft}>
          {selectedSeats.length > 0 ? (
            <>
              <div style={styles.selectedInfo}>
                <span style={styles.selectedCount}>{selectedSeats.length} Seats</span>
                <span style={styles.selectedSeatsList}>
                  {selectedSeats.map(id => {
                    const s = seats.find(se => se.seatId === id);
                    return s ? `${s.seatRow}${s.seatNumber}` : '';
                  }).join(', ')}
                </span>
              </div>
              <div style={styles.priceBreakdown}>
                {Object.entries(seatCounts).filter(([_, count]) => count > 0).map(([type, count]) => {
                  const config = SEAT_TYPE_CONFIG[type];
                  const price = (show?.basePrice || 0) * config.multiplier;
                  return (
                    <span key={type} style={styles.priceItem}>
                      {config.icon} {count}× ₹{price}
                    </span>
                  );
                })}
              </div>
            </>
          ) : (
            <span style={{ color: '#666', fontSize: 14 }}>Select your seats</span>
          )}
        </div>
        <div style={styles.bottomRight}>
          {error && <div className="error-msg" style={{ marginBottom: 0, fontSize: 12, padding: '6px 12px' }}>{error}</div>}
          <div style={styles.totalSection}>
            <div style={styles.totalLabel}>Total</div>
            <div style={styles.totalAmount}>₹{selectedTotal.toFixed(0)}</div>
          </div>
          <button 
            className="btn btn-primary btn-lg" 
            onClick={handleBook}
            disabled={selectedSeats.length === 0 || loading}
            style={{ padding: '12px 32px', fontSize: 15 }}
          >
            {loading ? (
              <><span className="spinner-sm" style={{ marginRight: 8 }} /> Booking...</>
            ) : (
              `Pay ₹${selectedTotal.toFixed(0)}`
            )}
          </button>
        </div>
      </div>
    </div>
  );
}

const styles = {
  header: { marginBottom: 24 },  
  back: { background: 'transparent', border: 'none', color: '#888', cursor: 'pointer', fontSize: 14, marginBottom: 8, padding: 0, display: 'block' },
  title: { fontSize: 24, fontWeight: 700, marginBottom: 4 },
  sub: { color: '#888', fontSize: 14 },
  
  // Screen
  screenContainer: { display: 'flex', justifyContent: 'center', marginBottom: 32 },
  screenBezel: {
    position: 'relative', width: '70%', maxWidth: 500,
    background: 'linear-gradient(180deg, #1e1e1e 0%, #0a0a0a 100%)',
    borderRadius: '12px 12px 0 0',
    padding: '20px 20px 12px',
    border: '1px solid #2e2e2e',
    borderBottom: 'none',
  },
  screenBg: {
    width: '100%', height: 18,
    background: 'linear-gradient(90deg, transparent 0%, rgba(200,200,200,0.3) 20%, rgba(255,255,255,0.5) 50%, rgba(200,200,200,0.3) 80%, transparent 100%)',
    borderRadius: '50%',
    marginBottom: 8,
    boxShadow: '0 -2px 20px rgba(255,255,255,0.05)',
  },
  screenText: { textAlign: 'center', color: '#555', fontSize: 10, fontWeight: 700, letterSpacing: 8 },
  
  // Type legend
  typeLegend: { display: 'flex', justifyContent: 'center', gap: 16, marginBottom: 20, flexWrap: 'wrap' },
  typeChip: { background: '#1a1a1a', border: '1px solid #2e2e2e', borderRadius: 8, padding: '6px 14px', fontSize: 12, color: '#aaa' },
  
  // Status legend
  legend: { display: 'flex', justifyContent: 'center', gap: 20, marginBottom: 28, flexWrap: 'wrap' },
  legendItem: { display: 'flex', alignItems: 'center', gap: 8, fontSize: 12, color: '#888' },
  legendBox: { width: 18, height: 18, borderRadius: 4, border: '2px solid', flexShrink: 0 },
  
  // Seat Map
  seatMapContainer: { 
    background: '#0f0f0f', 
    borderRadius: 16, 
    border: '1px solid #1e1e1e',
    padding: '24px 16px', 
    marginBottom: 120,
  },
  seatMap: { display: 'flex', flexDirection: 'column', gap: 10, alignItems: 'center' },
  row: { display: 'flex', alignItems: 'center', gap: 8, justifyContent: 'center', width: '100%' },
  rowLabel: { 
    width: 22, fontSize: 12, color: '#555', fontWeight: 700, 
    textAlign: 'center', flexShrink: 0,
  },
  seatsRow: { display: 'flex', gap: 6, justifyContent: 'center', alignItems: 'center' },
  seat: { 
    width: 34, height: 34, borderRadius: 8, 
    border: '2px solid', 
    display: 'flex', 
    alignItems: 'center', 
    justifyContent: 'center', 
    transition: 'all 0.2s cubic-bezier(0.4, 0, 0.2, 1)',
    position: 'relative',
  },
  reclinerDot: {
    position: 'absolute', top: -3, right: -3,
    width: 8, height: 8, borderRadius: '50%',
    background: '#f5c518', border: '2px solid #0a0a0a',
  },
  
  // Bottom bar
  bottomBar: {
    position: 'fixed', bottom: 0, left: 0, right: 0,
    background: 'rgba(15,15,15,0.95)',
    backdropFilter: 'blur(20px)',
    borderTop: '1px solid #2a2a2a',
    padding: '16px 24px',
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 20,
    zIndex: 100,
  },
  bottomLeft: { display: 'flex', flexDirection: 'column', gap: 6, flex: 1, minWidth: 0 },
  bottomRight: { display: 'flex', alignItems: 'center', gap: 16, flexShrink: 0 },
  
  selectedInfo: { display: 'flex', flexDirection: 'column', gap: 2 },
  selectedCount: { fontSize: 16, fontWeight: 700 },
  selectedSeatsList: { fontSize: 12, color: '#888' },
  
  priceBreakdown: { display: 'flex', gap: 10, flexWrap: 'wrap' },
  priceItem: { fontSize: 11, color: '#888', background: '#1a1a1a', padding: '2px 8px', borderRadius: 4 },
  
  totalSection: { display: 'flex', flexDirection: 'column', alignItems: 'flex-end' },
  totalLabel: { fontSize: 12, color: '#888' },
  totalAmount: { fontSize: 22, fontWeight: 800, color: 'var(--bms-red)' },
};
