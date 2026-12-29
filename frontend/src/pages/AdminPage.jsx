import React, { useState } from 'react';
import { CircleCheck } from 'lucide-react';
import ErrorMessage from '../components/common/ErrorMessage';
import Field from '../components/common/Field';
import { movieApi, theatreApi, screenApi, showApi } from '../services/api';

const TABS = ['Movies', 'Theatres', 'Screens', 'Shows'];

/** "Prabhas,  Rana " → ["Prabhas", "Rana"] */
const names = (text) => text.split(',').map(name => name.trim()).filter(Boolean);

const addMovie = ({ directors, cast, ...movie }) => movieApi.create({
  ...movie, durationMinutes: +movie.durationMinutes, details: { directors: names(directors), cast: names(cast) },
});

export default function AdminPage() {
  const [tab, setTab] = useState('Movies');
  const [status, setStatus] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const [movie, setMovie] = useState({ title: '', description: '', durationMinutes: '', language: 'Hindi', genre: 'Action', releaseDate: '', posterUrl: '', directors: '', cast: '' });
  const [theatre, setTheatre] = useState({ name: '', city: '', address: '' });
  const [screen, setScreen] = useState({ theatreId: '', name: '', totalRows: '10', totalSeatsPerRow: '20' });
  const [show, setShow] = useState({ movieId: '', screenId: '', showStartTime: '', showEndTime: '', basePrice: '250' });

  /** The value and change handler of one box in a form */
  const box = (form, setForm, name) => ({ value: form[name], onChange: value => setForm({ ...form, [name]: value }) });

  const submit = (what, send) => async (e) => {
    e.preventDefault();
    setLoading(true); setStatus(''); setError('');
    try {
      const r = await send();
      setStatus(`${what} added. Its ID is ${r.data.id}.`);
      if (what === 'Movie' && !r.data.details && (movie.directors || movie.cast)) {
        setError('The directors and cast could not be saved, because the movie details database is not available.');
      }
    }
    catch (err) { setError(err.response?.data?.message || err.message || 'The request failed. Try again.'); }
    finally { setLoading(false); }
  };

  const button = (label) => (
    <button type="submit" className="btn btn-primary btn-lg" style={{ alignSelf: 'flex-start' }} disabled={loading}>{loading ? 'Saving…' : label}</button>
  );

  return (
    <div className="page">
      <h1 className="headline" style={{ marginBottom: 20 }}>Admin</h1>

      <div className="tabs" role="tablist" aria-label="What to add">
        {TABS.map(t => (
          <button key={t} type="button" role="tab" className="tab" aria-selected={tab === t}
                  onClick={() => { setTab(t); setStatus(''); setError(''); }}>
            {t}
          </button>
        ))}
      </div>

      <div className="admin-layout">
        <div className="form" role="tabpanel" aria-label={tab}>
          {status && <div className="ok-msg" role="status"><CircleCheck size={20} aria-hidden="true" /> {status}</div>}
          {error && <ErrorMessage>{error}</ErrorMessage>}

          {tab === 'Movies' && (
            <form className="form" onSubmit={submit('Movie', () => addMovie(movie))}>
              <h2 className="section-title">Add a movie</h2>
              <Field label="Title" {...box(movie, setMovie, 'title')} required />
              <Field label="Description" {...box(movie, setMovie, 'description')} textarea rows={3} />
              <div className="form-row">
                <Field label="Length in minutes" {...box(movie, setMovie, 'durationMinutes')} type="number" required />
                <Field label="Language" {...box(movie, setMovie, 'language')} required />
              </div>
              <div className="form-row">
                <Field label="Genre" {...box(movie, setMovie, 'genre')} required />
                <Field label="Release date" {...box(movie, setMovie, 'releaseDate')} type="date" />
              </div>
              <Field label="Directors" hint="Names with a comma between them" {...box(movie, setMovie, 'directors')} />
              <Field label="Cast" hint="Names with a comma between them, main actors first" {...box(movie, setMovie, 'cast')} />
              <Field label="Poster link" hint="A tall picture, two wide by three high" {...box(movie, setMovie, 'posterUrl')} />
              {button('Add movie')}
            </form>
          )}

          {tab === 'Theatres' && (
            <form className="form" onSubmit={submit('Theatre', () => theatreApi.create(theatre))}>
              <h2 className="section-title">Add a theatre</h2>
              <Field label="Theatre name" {...box(theatre, setTheatre, 'name')} required />
              <div className="form-row">
                <Field label="City" {...box(theatre, setTheatre, 'city')} required />
                <Field label="Address" {...box(theatre, setTheatre, 'address')} required />
              </div>
              {button('Add theatre')}
            </form>
          )}

          {tab === 'Screens' && (
            <form className="form" onSubmit={submit('Screen', () => screenApi.create({ ...screen, theatreId: +screen.theatreId, totalRows: +screen.totalRows, totalSeatsPerRow: +screen.totalSeatsPerRow }))}>
              <h2 className="section-title">Add a screen</h2>
              <p>The seats are made for you: rows A and B are Recliner, the rows from there to the middle Premium, and the rest Regular.</p>
              <div className="form-row">
                <Field label="Theatre ID" {...box(screen, setScreen, 'theatreId')} type="number" required />
                <Field label="Screen name" {...box(screen, setScreen, 'name')} required />
              </div>
              <div className="form-row">
                <Field label="Rows" {...box(screen, setScreen, 'totalRows')} type="number" required />
                <Field label="Seats in each row" {...box(screen, setScreen, 'totalSeatsPerRow')} type="number" required />
              </div>
              {button('Add screen and seats')}
            </form>
          )}

          {tab === 'Shows' && (
            <form className="form" onSubmit={submit('Show', () => showApi.create({ ...show, movieId: +show.movieId, screenId: +show.screenId, basePrice: +show.basePrice }))}>
              <h2 className="section-title">Add a show</h2>
              <div className="form-row">
                <Field label="Movie ID" {...box(show, setShow, 'movieId')} type="number" required />
                <Field label="Screen ID" {...box(show, setShow, 'screenId')} type="number" required />
              </div>
              <div className="form-row">
                <Field label="Starts at" {...box(show, setShow, 'showStartTime')} type="datetime-local" required />
                <Field label="Ends at" {...box(show, setShow, 'showEndTime')} type="datetime-local" required />
              </div>
              <Field label="Regular seat price in ₹" hint="Premium seats cost 1.5 times this, Recliner seats twice" {...box(show, setShow, 'basePrice')} type="number" required />
              {button('Add show')}
            </form>
          )}
        </div>

        <aside>
          <h2 className="title">Setting up something new</h2>
          <ol className="steps">
            <li>Add the movie.</li>
            <li>Add the theatre.</li>
            <li>Add a screen, using the theatre's ID.</li>
            <li>Add a show, using the IDs of the movie and the screen. People can book it straight away.</li>
          </ol>
        </aside>
      </div>
    </div>
  );
}
