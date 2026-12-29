import React, { useEffect, useState, useMemo } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { Link } from 'react-router-dom';
import { Search, SlidersHorizontal, X } from 'lucide-react';
import ErrorMessage from '../components/common/ErrorMessage';
import Poster from '../components/common/Poster';
import Rating from '../components/common/Rating';
import { movieApi } from '../services/api';
import { fetchMovies } from '../store/slices/movieSlice';
import { count, formatDuration } from '../utils/helpers';

const NO_FILTERS = { language: '', genre: '', rating: '' };

const NONE = [];

/** Ids of movies the server finds for this text: by actor, by director or with a small spelling mistake. */
function useServerSearch(text) {
  const [answer, setAnswer] = useState({ text: '', ids: NONE });
  const needed = text.length >= 3;
  useEffect(() => {
    if (!needed) return undefined;
    let outdated = false;
    const finish = (ids) => { if (!outdated) setAnswer({ text, ids }); };
    const timer = setTimeout(() => {
      movieApi.search(text)
        .then(r => finish(r.data.map(m => m.id)))
        .catch(() => finish(NONE)); // the titles on this page can still be searched
    }, 300);
    return () => { outdated = true; clearTimeout(timer); };
  }, [text, needed]);
  const answered = answer.text === text;
  return { ids: needed && answered ? answer.ids : NONE, searching: needed && !answered };
}

function MovieCard({ movie }) {
  return (
    <Link to={`/movies/${movie.id}`} className="movie-card">
      <Poster movie={movie} lazy>
        {movie.status === 'COMING_SOON' && <span className="coming-soon">Coming soon</span>}
      </Poster>
      <h3 className="title">{movie.title}</h3>
      <p className="soft">{movie.language}, {movie.genre}</p>
      <p className="soft">{formatDuration(movie.durationMinutes)}</p>
      <Rating value={movie.rating} />
    </Link>
  );
}

/** One group of filter buttons. Pressing the chosen button again clears it. */
function FilterGroup({ label, options, value, onChange }) {
  return (
    <div className="filter-group" role="group" aria-label={label}>
      <div className="filter-head">
        <h3 className="title">{label}</h3>
        {value && <button type="button" className="text-link small" onClick={() => onChange('')}>Clear</button>}
      </div>
      <div className="chips">
        <Chips options={options} value={value} onChange={onChange} />
      </div>
    </div>
  );
}

function Chips({ options, value, onChange }) {
  return options.map(o => (
    <button key={o.value} type="button" className="chip" aria-pressed={value === o.value}
            onClick={() => onChange(value === o.value ? '' : o.value)}>
      {o.label} <span>{o.count}</span>
    </button>
  ));
}

/** The different values of one movie field with how many movies have them, most common first. */
function optionsOf(list, field) {
  const counts = {};
  list.forEach(m => { if (m[field]) counts[m[field]] = (counts[m[field]] || 0) + 1; });
  return Object.keys(counts).sort((a, b) => counts[b] - counts[a]).map(v => ({ value: v, label: v, count: counts[v] }));
}

export default function MoviesPage() {
  const dispatch = useDispatch();
  const { list, loading, error } = useSelector(s => s.movies);

  const [search, setSearch] = useState('');
  const [filters, setFilters] = useState(NO_FILTERS);
  const [showFilters, setShowFilters] = useState(false); // only matters on small screens

  useEffect(() => { dispatch(fetchMovies()); }, [dispatch]);

  const languages = useMemo(() => optionsOf(list, 'language'), [list]);
  const genres = useMemo(() => optionsOf(list, 'genre'), [list]);
  const ratings = useMemo(() => ['8', '7', '6'].map(value => (
    { value, label: `${value} and up`, count: list.filter(m => m.rating >= Number(value)).length }
  )), [list]);
  const highestRated = useMemo(() => (
    list.filter(m => m.posterUrl && m.rating).sort((a, b) => b.rating - a.rating).slice(0, 3)
  ), [list]);

  const text = search.trim().toLowerCase();
  const { ids: alsoFound, searching } = useServerSearch(text);

  const filtered = useMemo(() => {
    const allowed = list.filter(m => (
      (!filters.language || m.language === filters.language)
      && (!filters.genre || m.genre === filters.genre)
      && (!filters.rating || m.rating >= Number(filters.rating))
    ));
    const hasTitle = m => m.title.toLowerCase().includes(text);
    return [...allowed.filter(hasTitle), ...allowed.filter(m => !hasTitle(m) && alsoFound.includes(m.id))];
  }, [list, text, alsoFound, filters]);

  const setFilter = (name) => (value) => setFilters(f => ({ ...f, [name]: value }));
  const activeFilters = Object.values(filters).filter(Boolean).length;
  const isFiltered = Boolean(search) || activeFilters > 0;
  const clearAll = () => { setSearch(''); setFilters(NO_FILTERS); };
  const firstLoad = loading && list.length === 0;
  const stillSearching = searching && filtered.length === 0;

  return (
    <>
      <header className="opening">
        <div className="opening-inner">
          <div className="opening-text">
            <h1 className="display">What are we watching?</h1>
            <p>
              {list.length > 0 ? `${count(list.length, 'movie')} to choose from` : 'Movies'} in Hyderabad theatres.
              Pick one, choose your seats and go.
            </p>
            <div className="search">
              <Search size={22} aria-hidden="true" />
              <input className="input" type="search" placeholder="Movie, actor or director" aria-label="Search by movie, actor or director"
                     value={search} onChange={e => setSearch(e.target.value)} />
              {search && (
                <button type="button" aria-label="Clear search" onClick={() => setSearch('')}><X size={22} aria-hidden="true" /></button>
              )}
            </div>
          </div>

          {highestRated.length === 3 && (
            <div className="standees" role="group" aria-label="Highest rated movies">
              {highestRated.map(movie => (
                <Link key={movie.id} to={`/movies/${movie.id}`} className="standee">
                  <Rating value={movie.rating} />
                  <Poster movie={movie} alt={movie.title} />
                </Link>
              ))}
            </div>
          )}
        </div>
      </header>

      <div className="page movies-layout">
        <aside className={`movies-filters ${showFilters ? 'is-open' : ''}`} id="movie-filters" aria-label="Filters">
          <FilterGroup label="Language" options={languages} value={filters.language} onChange={setFilter('language')} />
          <FilterGroup label="Rating" options={ratings} value={filters.rating} onChange={setFilter('rating')} />
          <FilterGroup label="Genre" options={genres} value={filters.genre} onChange={setFilter('genre')} />
        </aside>

        <section aria-label="Movies">
          <div className="small-screen-only small-screen-filters" style={{ marginBottom: 14 }}>
            <button type="button" className="chip" aria-expanded={showFilters} aria-controls="movie-filters" aria-pressed={showFilters}
                    onClick={() => setShowFilters(!showFilters)}>
              <SlidersHorizontal size={18} aria-hidden="true" /> Filters{activeFilters > 0 && ` (${activeFilters})`}
            </button>
            {!showFilters && (
              <div className="chip-scroller" role="group" aria-label="Language">
                <Chips options={languages} value={filters.language} onChange={setFilter('language')} />
              </div>
            )}
          </div>

          {error ? <ErrorMessage>{error}</ErrorMessage> : (
            <p className="movies-count" role="status">
              {firstLoad ? 'Loading movies…' : stillSearching ? 'Searching…' : isFiltered ? `${count(filtered.length, 'movie')} found` : 'Now showing'}
              {isFiltered && <button type="button" className="text-link" onClick={clearAll}>Show all movies</button>}
            </p>
          )}

          {!firstLoad && !stillSearching && !error && filtered.length === 0 ? (
            <div className="empty">
              <h2 className="section-title">{isFiltered ? 'No movie matches' : 'Nothing is showing right now'}</h2>
              <p>{isFiltered ? 'Check the spelling, or take away a filter.' : 'New movies appear here as soon as they are added.'}</p>
            </div>
          ) : (
            <div className="movie-grid">
              {firstLoad
                ? [1, 2, 3, 4, 5, 6, 7, 8].map(i => <div key={i} className="skeleton" style={{ aspectRatio: '1 / 2' }} />)
                : filtered.map(movie => <MovieCard key={movie.id} movie={movie} />)}
            </div>
          )}
        </section>
      </div>
    </>
  );
}
