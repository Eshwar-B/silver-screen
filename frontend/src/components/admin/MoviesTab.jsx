import React, { useRef, useState } from 'react';
import Field from '../common/Field';
import { movieApi } from '../../services/api';
import { count, formatDuration } from '../../utils/helpers';
import { AdminRow, Answer, FormButtons, box, useSender } from './shared';

const EMPTY = {
  title: '', description: '', durationMinutes: '', language: 'Hindi', genre: 'Action', rating: '', releaseDate: '',
  status: 'NOW_SHOWING', posterUrl: '', trailerUrl: '', directors: '', cast: '', music: '',
};
const STATUS = [{ value: 'NOW_SHOWING', label: 'Now showing' }, { value: 'COMING_SOON', label: 'Coming soon' }];
const PEOPLE = ['directors', 'cast', 'music'];

/** "Prabhas,  Rana " → ["Prabhas", "Rana"] */
const names = (text) => text.split(',').map(name => name.trim()).filter(Boolean);

function toRequest(form, hadDetails) {
  const { directors, cast, music, ...movie } = form;
  const people = { directors: names(directors), cast: names(cast), music: names(music) };
  const hasPeople = PEOPLE.some(p => people[p].length > 0);
  return {
    ...movie, durationMinutes: +form.durationMinutes, rating: form.rating === '' ? null : +form.rating, releaseDate: form.releaseDate || null,
    // Left out when they could not be loaded, so that saving does not wipe them
    details: hasPeople || hadDetails ? people : undefined,
  };
}

export default function MoviesTab({ movies, reload }) {
  const [form, setForm] = useState(EMPTY);
  const [editing, setEditing] = useState(null); // { id, title, hadDetails }
  const [search, setSearch] = useState('');
  const { send, busy, ...answer } = useSender();
  const formRef = useRef(null);
  const field = (name) => box(form, setForm, name);

  const stop = () => { setEditing(null); setForm(EMPTY); };

  const edit = async (movie) => {
    const answered = await send(() => movieApi.getById(movie.id), '');
    if (!answered) return;
    const { details, ...full } = answered.data;
    const next = {};
    Object.keys(EMPTY).forEach(key => { next[key] = PEOPLE.includes(key) ? (details?.[key] || []).join(', ') : full[key] ?? ''; });
    setForm(next);
    setEditing({ id: movie.id, title: movie.title, hadDetails: Boolean(details) });
    formRef.current?.scrollIntoView({ behavior: 'smooth' });
  };

  const save = async (e) => {
    e.preventDefault();
    const request = toRequest(form, editing?.hadDetails);
    const lost = (saved) => (request.details && !saved.details
      ? ' The directors and cast could not be saved, because the movie details database is not available.' : '');
    const saved = await send(() => (editing ? movieApi.update(editing.id, request) : movieApi.create(request)),
      data => `${data.title} was ${editing ? 'changed' : 'added'}.${lost(data)}`);
    if (!saved) return;
    stop();
    reload();
  };

  const remove = async (movie) => {
    if (await send(() => movieApi.remove(movie.id), `${movie.title} was removed.`)) {
      if (editing?.id === movie.id) stop();
      reload();
    }
  };

  const text = search.trim().toLowerCase();
  const found = movies.filter(m => m.title.toLowerCase().includes(text));

  return (
    <div className="admin-layout">
      <form className="form" onSubmit={save} ref={formRef}>
        <h2 className="section-title">{editing ? `Change ${editing.title}` : 'Add a movie'}</h2>
        <Answer {...answer} />
        <Field label="Title" {...field('title')} maxLength={150} required />
        <Field label="Description" {...field('description')} textarea rows={3} maxLength={1000} />
        <div className="form-row">
          <Field label="Length in minutes" {...field('durationMinutes')} type="number" min={1} required />
          <Field label="Rating out of 10" {...field('rating')} type="number" min={0} max={10} step={0.1} />
        </div>
        <div className="form-row">
          <Field label="Language" {...field('language')} suggestions={[...new Set(movies.map(m => m.language))]} required />
          <Field label="Genre" {...field('genre')} suggestions={[...new Set(movies.map(m => m.genre))]} required />
        </div>
        <div className="form-row">
          <Field label="Release date" {...field('releaseDate')} type="date" />
          <Field label="Shown as" {...field('status')} options={STATUS} required />
        </div>
        <Field label="Directors" hint="Names with a comma between them" {...field('directors')} />
        <Field label="Cast" hint="Names with a comma between them, main actors first" {...field('cast')} />
        <Field label="Music" hint="Names with a comma between them" {...field('music')} />
        <Field label="Poster link" hint="A tall picture, two wide by three high" {...field('posterUrl')} type="url" />
        <Field label="Trailer link" {...field('trailerUrl')} type="url" />
        <FormButtons busy={busy} label={editing ? 'Save the changes' : 'Add movie'} onCancel={editing && stop} />
      </form>

      <section aria-label="All movies">
        <h2 className="section-title">{count(found.length, 'movie')}</h2>
        <input className="input admin-search" type="search" placeholder="Search by movie name" aria-label="Search by movie name"
               value={search} onChange={e => setSearch(e.target.value)} />
        <ul className="admin-list">
          {found.map(movie => (
            <AdminRow key={movie.id} title={movie.title} name={movie.title} busy={busy} onEdit={() => edit(movie)} onRemove={() => remove(movie)}>
              {[movie.language, movie.genre, formatDuration(movie.durationMinutes)].join(', ')}{movie.status === 'COMING_SOON' && ', coming soon'}
            </AdminRow>
          ))}
        </ul>
      </section>
    </div>
  );
}
