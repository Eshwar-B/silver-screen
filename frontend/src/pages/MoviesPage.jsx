import React, { useEffect, useState, useMemo } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { useNavigate } from 'react-router-dom';
import { fetchMovies } from '../store/slices/movieSlice';
import { getInitials, POSTER_GRADIENTS } from '../utils/helpers';

function MoviePoster({ movie }) {
  const [failed, setFailed] = useState(false);
  const PLACEHOLDER_URL = '/placeholder.png';
  const gradientIndex = (movie.id || 0) % POSTER_GRADIENTS.length;
  if (movie.posterUrl && !failed) {
    return (
      <img src={movie.posterUrl} alt={movie.title} style={styles.posterImg}
           loading="lazy"
           onError={() => setFailed(true)}
      />
    );
  }
  if (failed) {
    return (
      <img src={PLACEHOLDER_URL} alt="placeholder" style={styles.posterImg} loading="lazy" />
    );
  }
  return (
    <div style={{ ...styles.posterInner, background: POSTER_GRADIENTS[gradientIndex] }}>
      <div style={styles.initialsCircle}>{getInitials(movie.title)}</div>
      {movie.genre && <span style={styles.genreBadge}>{movie.genre}</span>}
    </div>
  );
}

function StarRating({ rating }) {
  if (!rating) return null;
  const stars = Math.round(rating / 2);
  return (
    <span style={{ color: '#f5c518', fontWeight: 700, fontSize: 13 }}>
      {'★'.repeat(stars)}{'☆'.repeat(5 - stars)} {rating.toFixed(1)}
    </span>
  );
}

function SkeletonCard() {
  return (
    <div className="card" style={{ cursor: 'pointer' }}>
      <div className="skeleton" style={{ height: 260, borderRadius: 0 }} />
      <div style={{ padding: 16 }}>
        <div className="skeleton" style={{ height: 20, width: '70%', marginBottom: 10 }} />
        <div className="skeleton" style={{ height: 14, width: '50%', marginBottom: 8 }} />
        <div className="skeleton" style={{ height: 36, width: '100%', borderRadius: 6 }} />
      </div>
    </div>
  );
}

export default function MoviesPage() {
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const { list, loading, error } = useSelector(s => s.movies);
  
  const [search, setSearch] = useState('');
  const [filterLanguage, setFilterLanguage] = useState('');
  const [filterGenre, setFilterGenre] = useState('');
  const [filterRating, setFilterRating] = useState('');
  const [showFilters, setShowFilters] = useState(false);

  useEffect(() => { dispatch(fetchMovies()); }, [dispatch]);

  // Extract unique languages and genres for filter dropdowns
  const languages = useMemo(() => [...new Set(list.map(m => m.language).filter(Boolean))], [list]);
  const genres = useMemo(() => [...new Set(list.map(m => m.genre).filter(Boolean))], [list]);

  // Filter and search
  const filtered = useMemo(() => {
    return list.filter(m => {
      if (search && !m.title.toLowerCase().includes(search.toLowerCase())) return false;
      if (filterLanguage && m.language !== filterLanguage) return false;
      if (filterGenre && m.genre !== filterGenre) return false;
      if (filterRating && m.rating) {
        const min = parseFloat(filterRating);
        if (m.rating < min) return false;
      }
      return true;
    });
  }, [list, search, filterLanguage, filterGenre, filterRating]);

  // Loading skeleton
  if (loading && list.length === 0) {
    return (
      <div className="page-container">
        <div className="skeleton" style={{ height: 36, width: 200, marginBottom: 24 }} />
        <div className="grid-3">
          {[1,2,3,4,5,6].map(i => <SkeletonCard key={i} />)}
        </div>
      </div>
    );
  }

  if (error) return (
    <div className="page-container">
      <div className="error-msg">{error}</div>
    </div>
  );

  return (
    <div className="page-container">
      {/* Hero Header */}
      <div style={styles.hero}>
        <h1 style={styles.heroTitle}>
          Discover <span style={{ color: 'var(--bms-red)' }}>Movies</span>
        </h1>
        <p style={styles.heroSub}>Browse trending movies in Hyderabad</p>
      </div>

      {/* Search & Filter Bar */}
      <div style={styles.filterBar}>
        <div style={styles.searchWrapper}>
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#888" strokeWidth="2" style={{ flexShrink: 0 }}>
            <circle cx="11" cy="11" r="8"/>
            <path d="M21 21l-4.35-4.35"/>
          </svg>
          <input
            style={styles.searchInput}
            placeholder="Search movies..."
            value={search}
            onChange={e => setSearch(e.target.value)}
          />
          {(search || filterLanguage || filterGenre || filterRating) && (
            <button style={styles.clearBtn} onClick={() => { setSearch(''); setFilterLanguage(''); setFilterGenre(''); setFilterRating(''); }}>
              ✕
            </button>
          )}
        </div>
        <button 
          className={`btn ${showFilters ? 'btn-primary' : 'btn-outline'} btn-sm`}
          onClick={() => setShowFilters(!showFilters)}
        >
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
            <path d="M22 3H2l8 9.46V19l4 2v-8.54L22 3z"/>
          </svg>
          Filters
          {(filterLanguage || filterGenre || filterRating) && <span style={styles.filterDot} />}
        </button>
      </div>

      {/* Filter Dropdowns */}
      {showFilters && (
        <div style={styles.filterDropdowns}>
          <select 
            className="input" style={{ flex: 1, minWidth: 140 }}
            value={filterLanguage} 
            onChange={e => setFilterLanguage(e.target.value)}
          >
            <option value="">All Languages</option>
            {languages.map(l => <option key={l} value={l}>{l}</option>)}
          </select>
          <select 
            className="input" style={{ flex: 1, minWidth: 140 }}
            value={filterGenre} 
            onChange={e => setFilterGenre(e.target.value)}
          >
            <option value="">All Genres</option>
            {genres.map(g => <option key={g} value={g}>{g}</option>)}
          </select>
          <select 
            className="input" style={{ flex: 1, minWidth: 140 }}
            value={filterRating} 
            onChange={e => setFilterRating(e.target.value)}
          >
            <option value="">Any Rating</option>
            <option value="8">8+ ★</option>
            <option value="7">7+ ★</option>
            <option value="6">6+ ★</option>
          </select>
        </div>
      )}

      {/* Results Count */}
      {!loading && (
        <p style={{ color: '#666', fontSize: 13, marginBottom: 16 }}>
          {filtered.length} movie{filtered.length !== 1 ? 's' : ''}
          {(search || filterLanguage || filterGenre || filterRating) ? ' found' : ' showing'}
        </p>
      )}

      {/* Movie Grid */}
      {filtered.length === 0 ? (
        <div style={styles.empty}>
          <div style={{ fontSize: 48, marginBottom: 16 }}>🎥</div>
          <p style={{ color: '#666', fontSize: 16 }}>No movies match your filters.</p>
          <button className="btn btn-outline btn-sm" style={{ marginTop: 12 }} onClick={() => { setSearch(''); setFilterLanguage(''); setFilterGenre(''); setFilterRating(''); }}>
            Clear Filters
          </button>
        </div>
      ) : (
        <div className="grid-3 animate-stagger">
          {filtered.map(movie => (
            <div key={movie.id} className="card" style={styles.movieCard}
                 onClick={() => navigate(`/movies/${movie.id}`)}>
              {/* Poster */}
              <div style={styles.poster}>
                {movie.status === 'COMING_SOON' && (
                  <div style={styles.comingSoon}>Coming Soon</div>
                )}
                <MoviePoster movie={movie} />
                {movie.rating && (
                  <div style={styles.ratingBadge}>
                    <StarRating rating={movie.rating} />
                  </div>
                )}
              </div>
              {/* Info */}
              <div style={styles.info}>
                <h3 style={styles.title}>{movie.title}</h3>
                <div style={styles.meta}>
                  <span style={styles.metaItem}>
                    <span style={{ color: '#888' }}>🌐</span> {movie.language}
                  </span>
                  <span style={styles.metaDivider}>|</span>
                  <span style={styles.metaItem}>{movie.genre}</span>
                </div>
                <div style={styles.meta}>
                  <span style={styles.metaItem}>⏱ {movie.durationMinutes} min</span>
                </div>
                <button 
                  className={`btn ${movie.status === 'COMING_SOON' ? 'btn-outline' : 'btn-primary'}`} 
                  style={{ width: '100%', marginTop: 12 }}
                >
                  {movie.status === 'COMING_SOON' ? 'Notify Me' : 'Book Tickets'}
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

const styles = {
  hero: { marginBottom: 28 },
  heroTitle: { fontSize: 32, fontWeight: 800, marginBottom: 8, lineHeight: 1.2 },
  heroSub: { color: '#666', fontSize: 15 },
  // Filter bar
  filterBar: { display: 'flex', gap: 12, marginBottom: 16, alignItems: 'center' },
  searchWrapper: {
    flex: 1, display: 'flex', alignItems: 'center', gap: 10,
    background: '#111', border: '1.5px solid #2e2e2e', borderRadius: 10,
    padding: '0 14px', maxWidth: 400,
  },
  searchInput: {
    flex: 1, background: 'none', border: 'none', outline: 'none',
    color: '#f0f0f0', fontSize: 14, padding: '10px 0',
  },
  clearBtn: {
    background: 'none', border: 'none', color: '#555', cursor: 'pointer',
    fontSize: 14, padding: 4,
  },
  filterDot: {
    width: 6, height: 6, borderRadius: '50%', background: 'var(--bms-red)',
    position: 'absolute', top: 2, right: 2,
  },
  filterDropdowns: {
    display: 'flex', gap: 12, marginBottom: 20, flexWrap: 'wrap',
  },
  // Movie card
  movieCard: { cursor: 'pointer' },
  poster: { 
    height: 280, 
    background: 'linear-gradient(135deg, #1a1a2e 0%, #16213e 50%, #0f3460 100%)', 
    display: 'flex', alignItems: 'center', justifyContent: 'center', 
    overflow: 'hidden', position: 'relative',
  },
  posterImg: { width: '100%', height: '100%', objectFit: 'cover' },
  posterInner: { display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', gap: 10, width: '100%', height: '100%' },
  initialsCircle: {
    width: 60, height: 60, borderRadius: '50%',
    background: 'rgba(229,9,20,0.25)',
    border: '2px solid rgba(255,255,255,0.15)',
    display: 'flex', alignItems: 'center', justifyContent: 'center',
    fontSize: 22, fontWeight: 800, color: '#fff',
    letterSpacing: 1,
  },
  genreBadge: { background: 'rgba(229,9,20,0.8)', color: '#fff', padding: '4px 14px', borderRadius: 20, fontSize: 11, fontWeight: 600 },
  ratingBadge: {
    position: 'absolute', top: 10, right: 10,
    background: 'rgba(0,0,0,0.8)', padding: '4px 10px', borderRadius: 6,
  },
  comingSoon: {
    position: 'absolute', top: 10, left: 10, zIndex: 2,
    background: 'rgba(245,197,24,0.9)', color: '#000',
    padding: '4px 12px', borderRadius: 6, fontSize: 11, fontWeight: 700,
  },
  info: { padding: '16px' },
  title: { fontSize: 17, fontWeight: 700, marginBottom: 8, lineHeight: 1.3 },
  meta: { display: 'flex', gap: 8, marginBottom: 6, alignItems: 'center' },
  metaItem: { fontSize: 12, color: '#888' },
  metaDivider: { color: '#333', fontSize: 12 },
  empty: { textAlign: 'center', padding: '60px 20px' },
};
