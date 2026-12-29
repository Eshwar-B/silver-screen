import React, { useCallback, useEffect, useRef, useState } from 'react';
import ErrorMessage from '../common/ErrorMessage';
import Field from '../common/Field';
import { screenApi, showApi } from '../../services/api';
import { count, formatDate, formatMoney, formatTime } from '../../utils/helpers';
import { AdminRow, Answer, FormButtons, box, theatreOptions, useSender } from './shared';

const EMPTY = { movieId: '', theatreId: '', screenId: '', showStartTime: '', showEndTime: '', basePrice: '250' };
const CLEANING_MINUTES = 15;
const MOST_SHOWN = 50;

/** ("2026-12-30T21:30", 200) → "2026-12-31T00:50". Both are times at the theatre, whatever the admin's time zone. */
export function addMinutes(localTime, minutes) {
  const time = new Date(`${localTime}Z`);
  return Number.isNaN(time.getTime()) ? '' : new Date(time.getTime() + minutes * 60000).toISOString().slice(0, 16);
}

export default function ShowsTab({ movies, theatres }) {
  const [form, setForm] = useState(EMPTY);
  const [editing, setEditing] = useState(null);
  const [screens, setScreens] = useState([]);
  const [shows, setShows] = useState([]);
  const [failed, setFailed] = useState(false);
  const { send, busy, ...answer } = useSender();
  const formRef = useRef(null);
  const field = (name) => box(form, setForm, name);

  const load = useCallback(async () => {
    setFailed(false);
    try { setShows((await showApi.getAll()).data); } catch { setFailed(true); }
  }, []);
  useEffect(() => { load(); }, [load]);

  useEffect(() => {
    let outdated = false;
    setScreens([]);
    if (form.theatreId) {
      screenApi.getByTheatre(form.theatreId).then(r => { if (!outdated) setScreens(r.data); }, () => { if (!outdated) setFailed(true); });
    }
    return () => { outdated = true; };
  }, [form.theatreId]);

  // The end follows from the start and the movie's length, and can still be changed by hand
  const setWithEnd = (name) => (value) => setForm(f => {
    const next = { ...f, [name]: value };
    const movie = movies.find(m => m.id === +next.movieId);
    if (movie && next.showStartTime) next.showEndTime = addMinutes(next.showStartTime, movie.durationMinutes + CLEANING_MINUTES);
    return next;
  });

  const stop = () => { setEditing(null); setForm(f => ({ ...f, showStartTime: '', showEndTime: '' })); };

  const edit = (show) => {
    setEditing(show);
    setForm({
      movieId: String(show.movieId), theatreId: String(show.theatreId), screenId: String(show.screenId),
      showStartTime: show.showStartTime.slice(0, 16), showEndTime: show.showEndTime.slice(0, 16), basePrice: String(show.basePrice),
    });
    formRef.current?.scrollIntoView({ behavior: 'smooth' });
  };

  const save = async (e) => {
    e.preventDefault();
    const request = {
      movieId: +form.movieId, screenId: +form.screenId, showStartTime: form.showStartTime, showEndTime: form.showEndTime, basePrice: +form.basePrice,
    };
    const saved = await send(() => (editing ? showApi.update(editing.id, request) : showApi.create(request)),
      data => `${data.movieTitle} at ${data.theatreName} was ${editing ? 'changed' : 'added'}. People can book it now.`);
    if (!saved) return;
    stop();
    load();
  };

  const cancel = async (show) => {
    const answered = await send(() => showApi.cancel(show.id), ({ cancelledBookings }) => (cancelledBookings
      ? `The show was cancelled with ${count(cancelledBookings, 'booking')}. Payments go back within a minute.`
      : 'The show was cancelled. Nobody had booked it.'));
    if (answered) { if (editing?.id === show.id) stop(); load(); }
  };

  const found = shows.filter(s => (!form.movieId || s.movieId === +form.movieId) && (!form.theatreId || s.theatreId === +form.theatreId));

  return (
    <div className="admin-layout">
      <form className="form" onSubmit={save} ref={formRef}>
        <h2 className="section-title">{editing ? `Change this show of ${editing.movieTitle}` : 'Add a show'}</h2>
        <Answer {...answer} />
        <Field label="Movie" value={form.movieId} onChange={setWithEnd('movieId')} placeholder="Choose a movie" required
               options={[...movies].sort((a, b) => a.title.localeCompare(b.title)).map(m => ({ value: m.id, label: m.title }))} />
        <div className="form-row">
          <Field label="Theatre" value={form.theatreId} onChange={id => setForm(f => ({ ...f, theatreId: id, screenId: '' }))} disabled={Boolean(editing)}
                 placeholder="Choose a theatre" options={theatreOptions(theatres)} required />
          <Field label="Screen" {...field('screenId')} disabled={!form.theatreId || Boolean(editing)}
                 placeholder={form.theatreId ? 'Choose a screen' : 'Choose a theatre first'} options={screens.map(s => ({ value: s.id, label: s.name }))} required />
        </div>
        <div className="form-row">
          <Field label="Starts at" value={form.showStartTime} onChange={setWithEnd('showStartTime')} type="datetime-local" required />
          <Field label="Ends at" {...field('showEndTime')} type="datetime-local" min={form.showStartTime} required />
        </div>
        <Field label="Regular seat price in ₹" hint="Premium seats cost 1.5 times this, Recliner seats twice" {...field('basePrice')} type="number" min={1} step="0.01" required />
        <FormButtons busy={busy} label={editing ? 'Save the changes' : 'Add show'} onCancel={editing && stop} />
      </form>

      <section aria-label="Planned shows">
        <h2 className="section-title">{count(found.length, 'planned show')}</h2>
        <p className="soft" style={{ marginTop: 6 }}>Choose a movie or a theatre to see fewer. A show that people have booked cannot be changed, only cancelled.</p>
        {failed && <ErrorMessage>Some lists could not be loaded. Refresh the page to try again.</ErrorMessage>}
        <ul className="admin-list">
          {found.slice(0, MOST_SHOWN).map(show => (
            <AdminRow key={show.id} title={show.movieTitle} name={`${show.movieTitle}, ${formatDate(show.showStartTime)} at ${formatTime(show.showStartTime)}`}
                      busy={busy} onEdit={() => edit(show)} onRemove={() => cancel(show)} removeLabel="Cancel show" confirmLabel="Yes, cancel and refund">
              {formatDate(show.showStartTime, { weekday: 'short', day: 'numeric', month: 'short' })} at {formatTime(show.showStartTime)}, {show.theatreName}, {show.screenName}, {formatMoney(show.basePrice)}
            </AdminRow>
          ))}
        </ul>
        {found.length > MOST_SHOWN && <p style={{ marginTop: 14 }}>Only the next {MOST_SHOWN} are listed.</p>}
      </section>
    </div>
  );
}
