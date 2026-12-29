import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Link, useParams, useNavigate } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import { Play } from 'lucide-react';
import BackButton from '../components/common/BackButton';
import CityPicker from '../components/common/CityPicker';
import ErrorMessage from '../components/common/ErrorMessage';
import Poster from '../components/common/Poster';
import Rating from '../components/common/Rating';
import { fetchMovieById } from '../store/slices/movieSlice';
import { showApi } from '../services/api';
import { formatDate, formatDuration, formatMoney, formatTime } from '../utils/helpers';
import { useCity } from '../utils/useCity';

const dayOf = (show) => show.showStartTime.slice(0, 10);

export default function MovieDetailPage() {
  const { id } = useParams();
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const { selected: movie, loading } = useSelector(s => s.movies);
  const [allShows, setAllShows] = useState([]);
  const [showsLoading, setShowsLoading] = useState(false);
  const [showsFailed, setShowsFailed] = useState(false);
  const [chosenDay, setChosenDay] = useState(null);
  const [theatreSearch, setTheatreSearch] = useState('');
  const showtimesRef = useRef(null);

  useEffect(() => {
    dispatch(fetchMovieById(id));
    setShowsLoading(true);
    setShowsFailed(false);
    showApi.getByMovie(id)
      .then(r => setAllShows([...r.data].sort((a, b) => a.showStartTime.localeCompare(b.showStartTime))))
      .catch(() => setShowsFailed(true))
      .finally(() => setShowsLoading(false));
  }, [id, dispatch]);

  const { city, cities, setCity } = useCity(allShows);
  const shows = useMemo(() => allShows.filter(s => !city || s.city === city), [allShows, city]);

  const days = useMemo(() => [...new Set(shows.map(dayOf))], [shows]);
  const day = days.includes(chosenDay) ? chosenDay : days[0];

  // The chosen day's shows, one entry per theatre
  const theatres = useMemo(() => {
    const byName = {};
    shows.filter(s => dayOf(s) === day).forEach(s => { (byName[s.theatreName] ||= []).push(s); });
    return Object.entries(byName)
      .filter(([name]) => name.toLowerCase().includes(theatreSearch.trim().toLowerCase()));
  }, [shows, day, theatreSearch]);

  if (loading) return <p className="page" role="status">Loading the movie…</p>;
  if (!movie) return (
    <div className="page empty">
      <h1 className="headline">This movie could not be found</h1>
      <Link to="/movies" className="btn btn-primary">See all movies</Link>
    </div>
  );

  return (
    <>
      <div className="movie-top on-leaf">
        <div className="page">
          <BackButton />
          <div className="movie-body">
            <Poster key={movie.id} movie={movie} alt={`Poster of ${movie.title}`} />
            <div className="movie-info">
              <h1 className="display">{movie.title}</h1>
              <Rating value={movie.rating} />
              <p>
                {[movie.language, movie.genre, formatDuration(movie.durationMinutes)].filter(Boolean).join(', ')}
                {movie.releaseDate && <><br /><span className="soft">Released {formatDate(`${movie.releaseDate}T00:00:00`, { day: 'numeric', month: 'long', year: 'numeric' })}</span></>}
              </p>
              {movie.description && <p>{movie.description}</p>}
              <People details={movie.details} />
              <div className="actions">
                {shows.length > 0 && (
                  <button type="button" className="btn btn-primary btn-lg"
                          onClick={() => showtimesRef.current?.scrollIntoView({ behavior: 'smooth' })}>
                    See showtimes
                  </button>
                )}
                {movie.trailerUrl && (
                  <a href={movie.trailerUrl} target="_blank" rel="noopener noreferrer" className="btn btn-outline btn-lg">
                    <Play size={18} aria-hidden="true" /> Watch trailer
                  </a>
                )}
              </div>
            </div>
          </div>
        </div>
      </div>

      <section ref={showtimesRef} className="page" style={{ scrollMarginTop: 'var(--nav-height)' }}>
        <h2 className="section-title">Showtimes</h2>

        {showsLoading ? (
          <p role="status">Loading showtimes…</p>
        ) : showsFailed ? (
          <ErrorMessage>The showtimes could not be loaded. Refresh the page to try again.</ErrorMessage>
        ) : shows.length === 0 ? (
          <div className="empty">
            <p>No shows are planned for this movie yet.</p>
            <Link to="/movies" className="btn btn-primary">See other movies</Link>
          </div>
        ) : (
          <>
            <div className="showtimes-bar">
              <div className="chip-scroller" role="group" aria-label="Show date">
                {days.map(d => <DateButton key={d} day={d} selected={d === day} onClick={() => setChosenDay(d)} />)}
              </div>
              <span style={{ flex: 1 }} />
              <CityPicker city={city} cities={cities} setCity={setCity} />
              <input className="input showtimes-search" type="search" placeholder="Search theatres" aria-label="Search theatres"
                     value={theatreSearch} onChange={e => setTheatreSearch(e.target.value)} />
            </div>

            {theatres.map(([name, theatreShows]) => (
              <div key={name} className="theatre-row">
                <h3 className="title">{name}</h3>
                <div className="showtimes">
                  {theatreShows.map(show => (
                    <button key={show.id} type="button" className="showtime"
                            onClick={() => navigate(`/shows/${show.id}/seats`, { state: { show, movie } })}>
                      <strong>{formatTime(show.showStartTime)}</strong>
                      <span>{show.screenName}</span>
                      <span>from {formatMoney(show.basePrice)}</span>
                    </button>
                  ))}
                </div>
              </div>
            ))}
            {theatres.length === 0 && <p className="empty">No theatre with that name shows this movie on this day.</p>}
          </>
        )}
      </section>
    </>
  );
}

function People({ details }) {
  const groups = [['Director', details?.directors], ['Cast', details?.cast], ['Music', details?.music]]
    .filter(([, names]) => names?.length > 0);
  if (groups.length === 0) return null;
  return (
    <dl className="people">
      {groups.map(([label, names]) => <div key={label}><dt>{label}</dt><dd>{names.join(', ')}</dd></div>)}
    </dl>
  );
}

function DateButton({ day, selected, onClick }) {
  const date = `${day}T00:00:00`;
  const year = new Date(date).getFullYear();
  return (
    <button type="button" className="date-button" aria-pressed={selected} onClick={onClick}>
      <span>{formatDate(date, { weekday: 'short' })}</span>
      <strong>{formatDate(date, { day: 'numeric' })}</strong>
      {/* Dates in another year also show the year, so they are not mistaken for this year's */}
      <span>{formatDate(date, { month: 'short' })}{year !== new Date().getFullYear() && ` ${year}`}</span>
    </button>
  );
}
