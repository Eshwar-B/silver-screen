import React, { useEffect, useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { movieApi, showApi } from '../services/api';
import { getInitials, POSTER_GRADIENTS } from '../utils/helpers';

/**
 * Shows page — browse all movies and their available shows/theatres.
 * Alternative entry point from the Navbar or for users wanting to
 * see what's playing across all theatres.
 */
export default function ShowsPage() {
  const navigate = useNavigate();
  const [movies, setMovies] = useState([]);
  const [showsMap, setShowsMap] = useState({});
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [selectedLanguage, setSelectedLanguage] = useState('');

  useEffect(() => {
    const load = async () => {
      try {
        const movieRes = await movieApi.getAll();
        setMovies(movieRes.data);
        // Fetch shows for each movie
        const promises = movieRes.data.map(async (movie) => {
          try {
            const r = await showApi.getByMovie(movie.id);
            return { movieId: movie.id, shows: r.data };
          } catch {
            return { movieId: movie.id, shows: [] };
          }
        });
        const results = await Promise.all(promises);
        const map = {};
        results.forEach(r => { map[r.movieId] = r.shows; });
        setShowsMap(map);
      } catch (err) {
        console.error('Failed to load shows:', err);
      } finally {
        setLoading(false);
      }
    };
    load();
  }, []);

  // Group shows by movie
  const moviesWithShows = movies
    .filter(m => (showsMap[m.id] || []).length > 0)
    .filter(m => {
      if (search && !m.title.toLowerCase().includes(search.toLowerCase())) return false;
      if (selectedLanguage && m.language !== selectedLanguage) return false;
      return true;
    });

  const languages = [...new Set(movies.map(m => m.language).filter(Boolean))];

  const formatTimeShort = (dt) => new Date(dt).toLocaleString('en-IN', { hour: '2-digit', minute: '2-digit', hour12: true });

  if (loading) return <div className="spinner" />;

  return (
    <div className="page-container">
      {/* Header */}
      <div style={styles.hero}>
        <h1 style={styles.heroTitle}>
          <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="var(--bms-red)" strokeWidth="2" style={{ marginRight: 10, verticalAlign: 'middle' }}>
            <rect x="2" y="3" width="20" height="14" rx="2"/>
            <path d="M8 21h8M12 17v4"/>
          </svg>
          Now Showing
        </h1>
        <p style={styles.heroSub}>Browse movies and view showtimes across Hyderabad theatres</p>
      </div>

      {/* Search & Filter */}
      <div style={styles.filterBar}>
        <div style={styles.searchWrapper}>
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#888" strokeWidth="2" style={{ flexShrink: 0 }}>
            <circle cx="11" cy="11" r="8"/><path d="M21 21l-4.35-4.35"/>
          </svg>
          <input style={styles.searchInput} placeholder="Search movies..." value={search}
                 onChange={e => setSearch(e.target.value)} />
        </div>
        {languages.length > 0 && (
          <select className="input" style={{ maxWidth: 160 }}
                  value={selectedLanguage} onChange={e => setSelectedLanguage(e.target.value)}>
            <option value="">All Languages</option>
            {languages.map(l => <option key={l} value={l}>{l}</option>)}
          </select>
        )}
      </div>

      {moviesWithShows.length === 0 ? (
        <div style={styles.empty}>
          <div style={{ fontSize: 48, marginBottom: 16 }}>🎥</div>
          <p style={{ color: '#666', fontSize: 16 }}>No shows available right now.</p>
          <Link to="/movies" className="btn btn-outline btn-sm" style={{ marginTop: 12 }}>Browse Movies</Link>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 24 }}>
          {moviesWithShows.map(movie => {
            const movieShows = showsMap[movie.id] || [];
            // Group by theatre
            const theatreMap = {};
            movieShows.forEach(show => {
              const key = show.theatreName;
              if (!theatreMap[key]) theatreMap[key] = { name: key, screen: show.screenName, shows: [] };
              theatreMap[key].shows.push(show);
            });

            return (
              <div key={movie.id} className="card" style={styles.movieShowCard}>
                <div style={styles.movieShowInner}>
                  {/* Movie Thumb */}
                  <div style={styles.thumb} onClick={() => navigate(`/movies/${movie.id}`)}>
                    {movie.posterUrl ? (
                      <img src={movie.posterUrl} alt={movie.title} style={styles.thumbImg}
                           onError={e => { e.target.style.display = 'none'; e.target.parentNode.querySelector('.fallback-initials').style.display = 'flex'; }}
                      />
                    ) : null}
                    <div className="fallback-initials" style={{ ...styles.thumbFallback, display: movie.posterUrl ? 'none' : 'flex', background: POSTER_GRADIENTS[(movie.id || 0) % POSTER_GRADIENTS.length] }}>
                      <div style={styles.initialsCircle}>{getInitials(movie.title)}</div>
                    </div>
                    {movie.rating && (
                      <div style={styles.ratingChip}>★ {movie.rating}</div>
                    )}
                  </div>
                  {/* Details */}
                  <div style={styles.movieDetails}>
                    <h3 style={styles.movieTitle}>{movie.title}</h3>
                    <div style={styles.movieTags}>
                      <span className="badge badge-gray">{movie.language}</span>
                      <span className="badge badge-yellow">{movie.genre}</span>
                      <span className="badge badge-gray">⏱ {movie.durationMinutes} min</span>
                    </div>
                    {/* Theatres */}
                    <div style={styles.theatreList}>
                      {Object.values(theatreMap).slice(0, 3).map(theatre => (
                        <div key={theatre.name} style={styles.theatreRow}>
                          <span style={styles.theatreName}>{theatre.name}</span>
                          <div style={styles.showTimes}>
                            {theatre.shows.slice(0, 4).map(s => (
                              <button key={s.id} className="btn btn-outline btn-sm"
                                      style={{ fontSize: 12, padding: '4px 10px' }}
                                      onClick={() => navigate(`/shows/${s.id}/seats`, { state: { show: s, movie } })}>
                                {formatTimeShort(s.showStartTime)}
                              </button>
                            ))}
                            {theatre.shows.length > 4 && (
                              <span style={{ color: '#666', fontSize: 12 }}>+{theatre.shows.length - 4} more</span>
                            )}
                          </div>
                        </div>
                      ))}
                      {Object.values(theatreMap).length > 3 && (
                        <Link to={`/movies/${movie.id}`} style={styles.viewAll}>
                          + {Object.values(theatreMap).length - 3} more theatres →
                        </Link>
                      )}
                    </div>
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
  hero: { marginBottom: 28 },
  heroTitle: { fontSize: 28, fontWeight: 800, marginBottom: 8 },
  heroSub: { color: '#666', fontSize: 14 },
  filterBar: { display: 'flex', gap: 12, marginBottom: 24, alignItems: 'center', flexWrap: 'wrap' },
  searchWrapper: {
    flex: 1, display: 'flex', alignItems: 'center', gap: 10,
    background: '#111', border: '1.5px solid #2e2e2e', borderRadius: 10,
    padding: '0 14px', maxWidth: 400,
  },
  searchInput: {
    flex: 1, background: 'none', border: 'none', outline: 'none',
    color: '#f0f0f0', fontSize: 14, padding: '10px 0',
  },
  empty: { textAlign: 'center', padding: '60px 20px' },
  movieShowCard: { padding: 20 },
  movieShowInner: { display: 'flex', gap: 20, flexWrap: 'wrap' },
  thumb: { width: 120, height: 160, borderRadius: 10, overflow: 'hidden', flexShrink: 0, position: 'relative', cursor: 'pointer', background: '#1a1a2e' },
  thumbImg: { width: '100%', height: '100%', objectFit: 'cover' },
  thumbFallback: { width: '100%', height: '100%', alignItems: 'center', justifyContent: 'center' },
  initialsCircle: {
    width: 40, height: 40, borderRadius: '50%',
    background: 'rgba(229,9,20,0.25)',
    border: '2px solid rgba(255,255,255,0.15)',
    display: 'flex', alignItems: 'center', justifyContent: 'center',
    fontSize: 14, fontWeight: 800, color: '#fff',
  },
  ratingChip: { position: 'absolute', bottom: 6, left: 6, background: 'rgba(0,0,0,0.8)', color: '#f5c518', padding: '2px 8px', borderRadius: 4, fontSize: 11, fontWeight: 700 },
  movieDetails: { flex: 1, minWidth: 240 },
  movieTitle: { fontSize: 18, fontWeight: 700, marginBottom: 8, cursor: 'pointer' },
  movieTags: { display: 'flex', gap: 6, marginBottom: 16, flexWrap: 'wrap' },
  theatreList: { display: 'flex', flexDirection: 'column', gap: 12 },
  theatreRow: { display: 'flex', flexDirection: 'column', gap: 6, padding: '8px 0', borderTop: '1px solid #1e1e1e' },
  theatreName: { fontSize: 13, fontWeight: 600, color: '#aaa' },
  showTimes: { display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' },
  viewAll: { color: 'var(--bms-red)', fontSize: 13, fontWeight: 600, marginTop: 4, textDecoration: 'none' },
};
