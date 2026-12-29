import React, { useEffect, useState, useMemo } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import { fetchMovieById } from '../store/slices/movieSlice';
import { showApi } from '../services/api';
import { getInitials, POSTER_GRADIENTS } from '../utils/helpers';

export default function MovieDetailPage() {
  const { id } = useParams();
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const { selected: movie, loading } = useSelector(s => s.movies);
  const [shows, setShows] = useState([]);
  const [showsLoading, setShowsLoading] = useState(false);
  const [selectedTheatre, setSelectedTheatre] = useState(null);
  const [theatreSearch, setTheatreSearch] = useState('');
  const [sortBy, setSortBy] = useState('time'); // time or price

  useEffect(() => {
    dispatch(fetchMovieById(id));
    setShowsLoading(true);
    showApi.getByMovie(id)
      .then(r => setShows(r.data))
      .catch(error => {
        console.error('Failed to fetch shows', error);
        // Optionally set an error state here if desired
      })
      .finally(() => setShowsLoading(false));
  }, [id, dispatch]);

  // Group shows by theatre
  const theatreMap = useMemo(() => shows.reduce((acc, show) => {
    const key = show.theatreName;
    if (!acc[key]) acc[key] = { theatreName: key, shows: [] };
    acc[key].shows.push(show);
    return acc;
  }, {}), [shows]);

  // Filter theatres by search
  const filteredTheatres = useMemo(() => {
    const entries = Object.values(theatreMap);
    if (!theatreSearch) return entries;
    return entries.filter(t => 
      t.theatreName.toLowerCase().includes(theatreSearch.toLowerCase())
    );
  }, [theatreMap, theatreSearch]);

  // Sort shows within a theatre
  const sortedShows = (shows) => {
    const sorted = [...shows];
    if (sortBy === 'time') {
      sorted.sort((a, b) => new Date(a.showStartTime) - new Date(b.showStartTime));
    } else if (sortBy === 'price') {
      sorted.sort((a, b) => a.basePrice - b.basePrice);
    }
    return sorted;
  };

  const formatTime = (dt) => new Date(dt).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' });
  const formatTimeShort = (dt) => new Date(dt).toLocaleString('en-IN', { hour: '2-digit', minute: '2-digit', hour12: true });

  if (loading) return <div className="spinner" />;
  if (!movie) return <div className="page-container"><p style={{ color: '#666' }}>Movie not found.</p></div>;

  return (
    <div className="page-container">
      {/* Back Button */}
      <button onClick={() => navigate(-1)} style={styles.back}>← Back</button>
      
      {/* Hero Section */}
      <div style={styles.hero}>
        <PosterSection movie={movie} />
        <div style={styles.heroInfo}>
          <h1 style={styles.title}>{movie.title}</h1>
          <div style={styles.tags}>
            <span className="badge badge-yellow">{movie.genre}</span>
            <span className="badge badge-gray">{movie.language}</span>
            <span className="badge badge-gray">⏱ {movie.durationMinutes} min</span>
            {movie.rating && (
              <span className="badge" style={{ background: 'rgba(245,197,24,0.15)', color: '#f5c518' }}>
                ★ {movie.rating}
              </span>
            )}
          </div>
          {movie.releaseDate && <p style={styles.release}>📅 Released: {movie.releaseDate}</p>}
          {movie.description && <p style={styles.desc}>{movie.description}</p>}
          {movie.trailerUrl && (
            <a href={movie.trailerUrl} target="_blank" rel="noopener noreferrer" style={styles.trailerBtn}>
              <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><path d="M8 5v14l11-7z"/></svg>
              Watch Trailer
            </a>
          )}
        </div>
      </div>

      {/* Shows Section */}
      {showsLoading ? (
        <div className="spinner" />
      ) : shows.length === 0 ? (
        <div style={styles.noShows}>
          <div style={{ fontSize: 48, marginBottom: 16 }}>🎟️</div>
          <p>No shows scheduled for this movie yet.</p>
        </div>
      ) : !selectedTheatre ? (
        <>
          <h2 style={styles.sectionTitle}>
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2"><rect x="2" y="3" width="20" height="14" rx="2"/><path d="M8 21h8M12 17v4"/></svg>
            Select a Theatre
          </h2>
          
          {/* Theatre Search */}
          <div style={styles.theatreSearchBar}>
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#888" strokeWidth="2">
              <circle cx="11" cy="11" r="8"/><path d="M21 21l-4.35-4.35"/>
            </svg>
            <input
              style={styles.theatreSearchInput}
              placeholder="Search theatres..."
              value={theatreSearch}
              onChange={e => setTheatreSearch(e.target.value)}
            />
          </div>

          {filteredTheatres.length === 0 ? (
            <p style={{ color: '#666', textAlign: 'center', padding: 40 }}>No theatres found</p>
          ) : (
            <div className="animate-stagger">
              {filteredTheatres.map(({ theatreName, shows: tShows }) => (
                <div key={theatreName} className="card" style={styles.theatreCard}
                     onClick={() => setSelectedTheatre(theatreName)}>
                  <div style={styles.theatreLeft}>
                    <div style={styles.theatreIcon}>
                      <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="var(--bms-red)" strokeWidth="1.5">
                        <rect x="2" y="3" width="20" height="14" rx="2"/>
                        <path d="M8 21h8M12 17v4"/>
                      </svg>
                    </div>
                    <div>
                      <h3 style={styles.theatreName}>{theatreName}</h3>
                      <div style={styles.theatreMeta}>
                        <span className="badge badge-blue">{tShows.length} show{tShows.length > 1 ? 's' : ''}</span>
                        <span style={{ color: '#555', fontSize: 12 }}>₹{Math.min(...tShows.map(s => s.basePrice))} - ₹{Math.max(...tShows.map(s => s.basePrice))}</span>
                      </div>
                    </div>
                  </div>
                  <span style={styles.arrow}>›</span>
                </div>
              ))}
            </div>
          )}
        </>
      ) : (
        <>
          <div style={styles.theatreHeader}>
            <button onClick={() => { setSelectedTheatre(null); setTheatreSearch(''); }} style={styles.backLink}>
              ← All Theatres
            </button>
            <h2 style={styles.sectionTitle}>{selectedTheatre}</h2>
            {/* Sort Controls */}
            <div style={styles.sortRow}>
              <span style={{ color: '#666', fontSize: 13 }}>Sort by:</span>
              <button 
                style={{ ...styles.sortBtn, ...(sortBy === 'time' ? styles.sortBtnActive : {}) }}
                onClick={() => setSortBy('time')}
              >
                Time
              </button>
              <button 
                style={{ ...styles.sortBtn, ...(sortBy === 'price' ? styles.sortBtnActive : {}) }}
                onClick={() => setSortBy('price')}
              >
                Price
              </button>
            </div>
          </div>
          
          <div className="grid-2 animate-stagger">
            {sortedShows(theatreMap[selectedTheatre]?.shows || []).map(show => (
              <div key={show.id} className="card" style={styles.showCard}>
                <div style={styles.showTimeBadge}>{formatTimeShort(show.showStartTime)}</div>
                <div style={styles.showDetail}>
                  <div>
                    <div style={styles.showScreen}>{show.screenName}</div>
                    <div style={styles.showDate}>{formatTime(show.showStartTime)}</div>
                  </div>
                  <div style={styles.showPrice}>₹{show.basePrice}</div>
                </div>
                <button className="btn btn-primary" style={{ width: '100%', marginTop: 4 }}
                        onClick={() => navigate(`/shows/${show.id}/seats`, { state: { show, movie } })}>
                  Select Seats
                </button>
              </div>
            ))}
          </div>
        </>
      )}
    </div>
  );
}

function PosterSection({ movie }) {
  const [failed, setFailed] = useState(false);
  const gradientIndex = (movie.id || 0) % POSTER_GRADIENTS.length;
  const PLACEHOLDER_URL = 'https://via.placeholder.com/300x450?text=No+Image';
  if (movie.posterUrl && !failed) {
    return (
      <img src={movie.posterUrl} alt={movie.title} style={styles.posterImg}
           onError={() => setFailed(true)}
      />
    );
  }
  if (failed || !movie.posterUrl) {
    return (
      <img src={PLACEHOLDER_URL} alt="placeholder" style={styles.posterImg} loading="lazy" />
    );
  }
  return (
    <div style={{ ...styles.posterBox, background: POSTER_GRADIENTS[gradientIndex] }}>
      <div style={styles.initialsCircle}>{getInitials(movie.title)}</div>
      {movie.genre && <span className="badge" style={{ background: 'rgba(229,9,20,0.8)', color: '#fff', fontSize: 11, position: 'absolute', bottom: 16 }}>{movie.genre}</span>}
    </div>
  );
}

const styles = {
  back: { background: 'transparent', border: 'none', color: '#888', cursor: 'pointer', fontSize: 14, marginBottom: 20, padding: 0 },
  backLink: { background: 'none', border: 'none', color: 'var(--bms-red)', cursor: 'pointer', fontSize: 13, fontWeight: 600, padding: 0 },
  hero: { display: 'flex', gap: 32, marginBottom: 40, flexWrap: 'wrap' },
  posterBox: { width: 220, height: 310, borderRadius: 12, display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', flexShrink: 0, overflow: 'hidden', boxShadow: '0 8px 32px rgba(0,0,0,0.4)', position: 'relative' },
  initialsCircle: {
    width: 70, height: 70, borderRadius: '50%',
    background: 'rgba(229,9,20,0.25)',
    border: '2px solid rgba(255,255,255,0.15)',
    display: 'flex', alignItems: 'center', justifyContent: 'center',
    fontSize: 28, fontWeight: 800, color: '#fff',
    letterSpacing: 1, marginBottom: 12,
  },
  posterImg: { width: '100%', height: '100%', objectFit: 'cover', borderRadius: 12 },
  heroInfo: { flex: 1, minWidth: 260 },
  title: { fontSize: 36, fontWeight: 800, marginBottom: 16, lineHeight: 1.15 },
  tags: { display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 14 },
  release: { color: '#888', fontSize: 13, marginBottom: 12 },
  desc: { color: '#aaa', fontSize: 14, lineHeight: 1.7, maxWidth: 600, marginBottom: 16 },
  trailerBtn: {
    display: 'inline-flex', alignItems: 'center', gap: 8,
    background: 'rgba(229,9,20,0.15)', color: 'var(--bms-red)',
    padding: '8px 18px', borderRadius: 8, fontSize: 13, fontWeight: 600,
    textDecoration: 'none', transition: 'all 0.2s',
  },
  sectionTitle: { fontSize: 24, fontWeight: 700, marginBottom: 20, display: 'flex', alignItems: 'center', gap: 10 },
  noShows: { color: '#666', padding: '60px 0', textAlign: 'center' },
  theatreHeader: { display: 'flex', flexDirection: 'column', gap: 8, marginBottom: 24 },
  // Theatre search
  theatreSearchBar: {
    display: 'flex', alignItems: 'center', gap: 10,
    background: '#111', border: '1.5px solid #2e2e2e', borderRadius: 10,
    padding: '0 14px', marginBottom: 20, maxWidth: 400,
  },
  theatreSearchInput: {
    flex: 1, background: 'none', border: 'none', outline: 'none',
    color: '#f0f0f0', fontSize: 14, padding: '10px 0',
  },
  // Theatre cards
  theatreCard: { 
    padding: 18, display: 'flex', alignItems: 'center', gap: 16, 
    cursor: 'pointer', transition: 'all 0.2s', marginBottom: 12,
    borderLeft: '3px solid var(--bms-red)',
  },
  theatreLeft: { display: 'flex', alignItems: 'center', gap: 16, flex: 1 },
  theatreIcon: { fontSize: 32, flexShrink: 0, color: 'var(--bms-red)' },
  theatreName: { fontSize: 17, fontWeight: 700, marginBottom: 6 },
  theatreMeta: { display: 'flex', gap: 12, alignItems: 'center', flexWrap: 'wrap' },
  arrow: { fontSize: 28, color: '#555', flexShrink: 0 },
  // Sort
  sortRow: { display: 'flex', alignItems: 'center', gap: 8 },
  sortBtn: {
    background: 'transparent', border: '1.5px solid #2e2e2e', borderRadius: 6,
    padding: '4px 14px', color: '#888', fontSize: 12, fontWeight: 600,
    cursor: 'pointer', transition: 'all 0.2s',
  },
  sortBtnActive: { borderColor: 'var(--bms-red)', color: 'var(--bms-red)', background: 'rgba(229,9,20,0.08)' },
  // Show cards
  showCard: { padding: 20, display: 'flex', flexDirection: 'column', gap: 12 },
  showTimeBadge: { 
    background: 'linear-gradient(135deg, #1a1a2e, #16213e)', 
    color: '#fff', padding: '8px 16px', borderRadius: 8, 
    fontSize: 18, fontWeight: 800, display: 'inline-block',
    textAlign: 'center', flex: 1,
  },
  showDetail: { display: 'flex', justifyContent: 'space-between', alignItems: 'center' },
  showScreen: { color: '#888', fontSize: 14, fontWeight: 600 },
  showPrice: { fontSize: 24, fontWeight: 800, color: 'var(--bms-red)' },
  showDate: { fontSize: 12, color: '#666', marginTop: 2 },
};
