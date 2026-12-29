import React, { useCallback, useEffect, useState, useMemo } from 'react';
import { Link, useParams, useLocation, useNavigate } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import BackButton from '../components/common/BackButton';
import ErrorMessage from '../components/common/ErrorMessage';
import { toggleSeat, clearSelectedSeats, clearCurrent, initiateBooking } from '../store/slices/bookingSlice';
import { screenApi, showApi } from '../services/api';
import { count, formatDate, formatMoney, formatTime, seatNames } from '../utils/helpers';

const MAX_SEATS = 10; // the same limit as the server's
const REFRESH_EVERY = 8000; // the seat map shows what others take or give back

// The same price rule as the server's
const SEAT_TYPES = {
  REGULAR:  { label: 'Regular', multiplier: 1 },
  PREMIUM:  { label: 'Premium', multiplier: 1.5 },
  RECLINER: { label: 'Recliner', multiplier: 2 },
};

const SEAT_LOOKS = {
  AVAILABLE: { className: '', label: 'Available' },
  SELECTED:  { className: 'is-selected', label: 'Your choice' },
  LOCKED:    { className: 'is-held', label: 'On hold' },
  BOOKED:    { className: 'is-sold', label: 'Sold' },
};

export default function SeatSelectionPage() {
  const { showId } = useParams();
  const location = useLocation();
  const navigate = useNavigate();
  const dispatch = useDispatch();
  const { selectedSeats, loading, error } = useSelector(s => s.booking);
  const movie = location.state?.movie;
  const [show, setShow] = useState(location.state?.show);

  const [seats, setSeats] = useState([]);
  const [seatsLoading, setSeatsLoading] = useState(true);
  const [seatsFailed, setSeatsFailed] = useState(false);
  const [showFailed, setShowFailed] = useState(false);
  const [taken, setTaken] = useState([]); // seats the visitor chose, but someone else got

  useEffect(() => {
    dispatch(clearSelectedSeats());
    dispatch(clearCurrent()); // forget the previous booking and its ticket
  }, [showId, dispatch]);

  // Without a click on a showtime, for example after opening a shared link
  useEffect(() => {
    if (!show) showApi.getById(showId).then(r => setShow(r.data), () => setShowFailed(true));
  }, [show, showId]);

  const screenId = show?.screenId;
  const loadSeats = useCallback(() => screenApi.getSeatAvailability(screenId, showId), [screenId, showId]);

  useEffect(() => {
    if (!screenId) return undefined;
    let outdated = false;
    let timer;
    const refresh = async () => {
      if (!document.hidden) {
        try {
          const { data } = await loadSeats();
          if (outdated) return;
          setSeats(data);
          setSeatsFailed(false);
        } catch {
          // The seats on the screen stay; only the first load has nothing to show
          if (!outdated) setSeats(old => { if (old.length === 0) setSeatsFailed(true); return old; });
        }
        if (!outdated) setSeatsLoading(false);
      }
      if (!outdated) timer = setTimeout(refresh, REFRESH_EVERY);
    };
    refresh();
    return () => { outdated = true; clearTimeout(timer); };
  }, [screenId, loadSeats]);

  // Give up chosen seats that someone else got in the meantime
  useEffect(() => {
    const lost = seats.filter(s => s.status !== 'AVAILABLE' && selectedSeats.includes(s.seatId));
    if (lost.length === 0 || loading) return;
    lost.forEach(s => dispatch(toggleSeat(s.seatId)));
    setTaken(lost);
  }, [seats, selectedSeats, loading, dispatch]);

  // [['A', [seat, seat, …]], ['B', …], …]
  const rows = useMemo(() => {
    const byRow = {};
    seats.forEach(seat => { (byRow[seat.seatRow] ||= []).push(seat); });
    return Object.entries(byRow)
      .sort(([a], [b]) => a.localeCompare(b))
      .map(([row, rowSeats]) => [row, rowSeats.sort((a, b) => a.seatNumber - b.seatNumber)]);
  }, [seats]);

  const typeOf = (seat) => SEAT_TYPES[seat.seatType] || SEAT_TYPES.REGULAR;
  const priceOf = (seat) => (show?.basePrice || 0) * typeOf(seat).multiplier;
  const chosen = selectedSeats.map(id => seats.find(s => s.seatId === id)).filter(Boolean);
  const total = chosen.reduce((sum, seat) => sum + priceOf(seat), 0);
  const isFull = selectedSeats.length >= MAX_SEATS;
  const longestRow = Math.max(1, ...rows.map(([, rowSeats]) => rowSeats.length));

  if (!show && !showFailed) return <p className="page" role="status">Loading the show…</p>;
  if (!show) return (
    <div className="page empty">
      <h1 className="headline">This show cannot be booked</h1>
      <p>It may have started already, or it was cancelled. Choose another time for the movie.</p>
      <Link to="/movies" className="btn btn-primary">See all movies</Link>
    </div>
  );

  const handleBook = async () => {
    if (selectedSeats.length === 0) return;
    const result = await dispatch(initiateBooking({ showId: parseInt(showId), seatIds: selectedSeats }));
    if (initiateBooking.fulfilled.match(result)) {
      navigate(`/bookings/${result.payload.id}`, { state: { movie } });
    } else {
      loadSeats().then(r => setSeats(r.data), () => {}); // show who was faster
    }
  };

  return (
    <div className="page has-pay-bar">
      <BackButton />
      <h1 className="headline">{show.movieTitle}</h1>
      <p style={{ marginTop: 8 }}>
        {show.theatreName}, {show.screenName}
        <br />
        {formatDate(show.showStartTime, { weekday: 'long', day: 'numeric', month: 'long' })} at {formatTime(show.showStartTime)}
      </p>

      <div className="screen-line">
        <svg viewBox="0 0 720 34" aria-hidden="true">
          <path d="M6 30 Q360 -8 714 30" fill="none" stroke="var(--leaf)" strokeWidth="5" strokeLinecap="round" />
        </svg>
        <span className="soft">Screen this way</span>
      </div>

      <ul className="seat-key" aria-label="What the seat colours mean">
        {Object.values(SEAT_LOOKS).map(look => (
          <li key={look.label}><span className={`seat ${look.className}`} /> {look.label}</li>
        ))}
      </ul>

      {seatsLoading ? (
        <p role="status" style={{ textAlign: 'center' }}>Loading seats…</p>
      ) : seatsFailed ? (
        <ErrorMessage>The seats could not be loaded. Refresh the page to try again.</ErrorMessage>
      ) : (
        <div className="seat-map" style={{ '--seats': longestRow }}>
          <div className="seat-rows">
            {rows.map(([row, rowSeats], i) => {
              const newType = rowSeats[0].seatType !== rows[i - 1]?.[1][0].seatType;
              return (
                <React.Fragment key={row}>
                  {newType && <h2 className="seat-type">{typeOf(rowSeats[0]).label}, {formatMoney(priceOf(rowSeats[0]))}</h2>}
                  <div className="seat-row" role="group" aria-label={`Row ${row}`}>
                    <div className="seat-row-label" aria-hidden="true">{row}</div>
                    <div className="seat-row-seats">
                      {rowSeats.map((seat, idx) => (
                        <React.Fragment key={seat.seatId}>
                          {idx === Math.floor(rowSeats.length / 2) && <div className="seat-aisle" />}
                          <Seat seat={seat} price={priceOf(seat)} selected={selectedSeats.includes(seat.seatId)} isFull={isFull}
                                onToggle={() => { setTaken([]); dispatch(toggleSeat(seat.seatId)); }} />
                        </React.Fragment>
                      ))}
                    </div>
                    <div className="seat-row-label" aria-hidden="true">{row}</div>
                  </div>
                </React.Fragment>
              );
            })}
          </div>
        </div>
      )}

      <div className="pay-bar">
        <div className="pay-bar-seats" role="status">
          {chosen.length > 0
            ? <><div className="price">{formatMoney(total)}</div>{count(chosen.length, 'seat')}, {seatNames(chosen)}{isFull && '. This is the most for one booking.'}</>
            : 'Tap the seats you want'}
        </div>
        <button type="button" className="btn btn-primary btn-lg" onClick={handleBook} disabled={chosen.length === 0 || loading}>
          {loading ? 'Holding your seats…' : 'Continue to payment'}
        </button>
        {taken.length > 0 && (
          <div style={{ flexBasis: '100%' }}>
            <ErrorMessage>Someone else just took {seatNames(taken)}. Please choose {taken.length === 1 ? 'another seat' : 'other seats'}.</ErrorMessage>
          </div>
        )}
        {error && taken.length === 0 && <div style={{ flexBasis: '100%' }}><ErrorMessage>{error}</ErrorMessage></div>}
      </div>
    </div>
  );
}

function Seat({ seat, price, selected, isFull, onToggle }) {
  const look = SEAT_LOOKS[selected ? 'SELECTED' : seat.status] || SEAT_LOOKS.AVAILABLE;
  const free = seat.status === 'AVAILABLE';
  const name = `Seat ${seat.seatRow}${seat.seatNumber}, ${free ? formatMoney(price) : look.label.toLowerCase()}`;
  if (!free) return <span className={`seat ${look.className}`} role="img" aria-label={name} title={name}>{seat.status === 'LOCKED' && seat.seatNumber}</span>;
  return (
    <button type="button" className={`seat ${look.className}`} aria-pressed={selected} aria-label={name} title={name}
            disabled={isFull && !selected} onClick={onToggle}>
      {seat.seatNumber}
    </button>
  );
}
