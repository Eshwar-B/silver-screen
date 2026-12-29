import React, { useRef, useState } from 'react';
import Field from '../common/Field';
import { theatreApi } from '../../services/api';
import { count } from '../../utils/helpers';
import { AdminRow, Answer, FormButtons, box, useSender } from './shared';

const EMPTY = { name: '', city: '', address: '' };

export default function TheatresTab({ theatres, reload }) {
  const [form, setForm] = useState(EMPTY);
  const [editing, setEditing] = useState(null);
  const [search, setSearch] = useState('');
  const { send, busy, ...answer } = useSender();
  const formRef = useRef(null);
  const field = (name) => box(form, setForm, name);
  const stop = () => { setEditing(null); setForm(EMPTY); };

  const edit = ({ id, name, city, address }) => {
    setEditing({ id, name });
    setForm({ name, city, address });
    formRef.current?.scrollIntoView({ behavior: 'smooth' });
  };

  const save = async (e) => {
    e.preventDefault();
    const saved = await send(() => (editing ? theatreApi.update(editing.id, form) : theatreApi.create(form)),
      data => (editing ? `${data.name} was changed.` : `${data.name} was added. Give it a screen next.`));
    if (!saved) return;
    stop();
    reload();
  };

  const remove = async (theatre) => {
    if (await send(() => theatreApi.remove(theatre.id), `${theatre.name} was removed.`)) {
      if (editing?.id === theatre.id) stop();
      reload();
    }
  };

  const text = search.trim().toLowerCase();
  const found = theatres.filter(t => `${t.name} ${t.city}`.toLowerCase().includes(text));

  return (
    <div className="admin-layout">
      <form className="form" onSubmit={save} ref={formRef}>
        <h2 className="section-title">{editing ? `Change ${editing.name}` : 'Add a theatre'}</h2>
        <Answer {...answer} />
        <Field label="Theatre name" {...field('name')} maxLength={150} required />
        <Field label="City" hint="Pick one from the list to keep the spelling the same" {...field('city')} maxLength={100}
               suggestions={[...new Set(theatres.map(t => t.city))]} required />
        <Field label="Address" {...field('address')} maxLength={255} required />
        <FormButtons busy={busy} label={editing ? 'Save the changes' : 'Add theatre'} onCancel={editing && stop} />
      </form>

      <section aria-label="All theatres">
        <h2 className="section-title">{count(found.length, 'theatre')}</h2>
        <input className="input admin-search" type="search" placeholder="Search by name or city" aria-label="Search by name or city"
               value={search} onChange={e => setSearch(e.target.value)} />
        <ul className="admin-list">
          {found.map(theatre => (
            <AdminRow key={theatre.id} title={theatre.name} name={theatre.name} busy={busy} onEdit={() => edit(theatre)} onRemove={() => remove(theatre)}>
              {theatre.address}, {theatre.city}
            </AdminRow>
          ))}
        </ul>
      </section>
    </div>
  );
}
