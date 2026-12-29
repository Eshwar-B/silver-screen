import React, { useEffect, useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { Search } from 'lucide-react';
import ErrorMessage from '../components/common/ErrorMessage';
import Poster from '../components/common/Poster';
import { movieApi, showApi } from '../services/api';
import { count, formatDate, formatDuration, formatTime } from '../utils/helpers';

const dayOf = (show) => show.showStartTime.slice(0, 10);

/** Every movie that has shows, with its next day of showtimes. */
export default function ShowsPage() {
  const [movies, setMovies] = useState([]);
  const [showsMap, setShowsMap] = useState({});
  const [loading, setLoading] = useState(true);
  const [failed, setFailed] = useState(false);
  const [search, setSearch] = useState('');
  const [language, setLanguage] = useState('');

  useEffect(() => {
    const load = async () => {
      try {
        const { data } = await movieApi.getAll();
        const entries = await Promise.all(data.map(async (movie) => {
          const shows = await showApi.getByMovie(movie.id).then(r => r.data, () => []);
          return [movie.id, shows.sort((a, b) => a.showStartTime.localeCompare(b.showStartTime))];
        }));
        setMovies(data);
        setShowsMap(Object.fromEntries(entries));
      } catch {
        setFailed(true);
      } finally {
        setLoading(false);
      }
    };
    load();
  }, []);

  const languages = [...new Set(movies.map(m => m.language).filter(Boolean))];
  const found = movies.filter(m => showsMap[m.id]?.length > 0
    && m.title.toLowerCase().includes(search.trim().toLowerCase())
    && (!language || m.language === language));

  return (
    <div className="page">
      <div className="page-head">
        <h1 className="headline">Now showing</h1>
        <div className="actions">
          <div className="search">
            <Search size={20} aria-hidden="true" />
            <input className="input" type="search" style={{ minHeight: 48, borderWidth: 1.5 }} placeholder="Search by movie name" aria-label="Search by movie name"
                   value={search} onChange={e => setSearch(e.target.value)} />
          </div>
          <select className="input" style={{ width: 'auto' }} aria-label="Language" value={language} onChange={e => setLanguage(e.target.value)}>
            <option value="">All languages</option>
            {languages.map(l => <option key={l} value={l}>{l}</option>)}
          </select>
        </div>
      </div>

      {loading ? (
        <p role="status">Loading showtimes…</p>
      ) : failed ? (
        <ErrorMessage>The showtimes could not be loaded. Refresh the page to try again.</ErrorMessage>
      ) : found.length === 0 ? (
        <div className="empty">
          <p>No shows match. Check the spelling, or choose another language.</p>
          <Link to="/movies" className="btn btn-primary">See all movies</Link>
        </div>
      ) : (
        <div className="show-list">{found.map(movie => <MovieShows key={movie.id} movie={movie} shows={showsMap[movie.id]} />)}</div>
      )}
    </div>
  );
}

function MovieShows({ movie, shows }) {
  const navigate = useNavigate();
  const day = dayOf(shows[0]);
  const byTheatre = {};
  shows.filter(s => dayOf(s) === day).forEach(s => { (byTheatre[s.theatreName] ||= []).push(s); });
  const theatres = Object.entries(byTheatre);

  return (
    <article className="show-item">
      <Link to={`/movies/${movie.id}`}><Poster movie={movie} alt={`Poster of ${movie.title}`} lazy /></Link>
      <div>
        <h2 className="title">{movie.title}</h2>
        <p className="soft">{[movie.language, movie.genre, formatDuration(movie.durationMinutes)].join(', ')}</p>
        <p style={{ marginTop: 6, fontWeight: 600 }}>{formatDate(day, { weekday: 'long', day: 'numeric', month: 'long' })}</p>
        {theatres.slice(0, 3).map(([name, theatreShows]) => (
          <div key={name} className="theatre-times">
            <h3 style={{ fontSize: '1rem', fontWeight: 550 }}>{name}</h3>
            <div className="times">
              {theatreShows.slice(0, 4).map(show => (
                <button key={show.id} type="button" className="showtime" onClick={() => navigate(`/shows/${show.id}/seats`, { state: { show, movie } })}>
                  <strong>{formatTime(show.showStartTime)}</strong>
                </button>
              ))}
              {theatreShows.length > 4 && <span className="soft">and {theatreShows.length - 4} more</span>}
            </div>
          </div>
        ))}
        <p style={{ marginTop: 14 }}>
          <Link to={`/movies/${movie.id}`} className="text-link">
            {theatres.length > 3 ? `${count(theatres.length - 3, 'more theatre')} and other days` : 'All theatres and days'}
          </Link>
        </p>
      </div>
    </article>
  );
}
