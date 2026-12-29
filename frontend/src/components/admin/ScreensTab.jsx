import React, { useCallback, useEffect, useRef, useState } from 'react';
import ErrorMessage from '../common/ErrorMessage';
import Field from '../common/Field';
import { screenApi } from '../../services/api';
import { AdminRow, Answer, FormButtons, box, theatreOptions, useSender } from './shared';

const EMPTY = { name: '', totalRows: '10', totalSeatsPerRow: '20' };

export default function ScreensTab({ theatres }) {
  const [theatreId, setTheatreId] = useState('');
  const [screens, setScreens] = useState([]);
  const [failed, setFailed] = useState(false);
  const [form, setForm] = useState(EMPTY);
  const [editing, setEditing] = useState(null);
  const { send, busy, ...answer } = useSender();
  const formRef = useRef(null);
  const field = (name) => box(form, setForm, name);
  const stop = () => { setEditing(null); setForm(EMPTY); };

  const load = useCallback(async () => {
    setFailed(false);
    try { setScreens(theatreId ? (await screenApi.getByTheatre(theatreId)).data : []); }
    catch { setFailed(true); }
  }, [theatreId]);
  useEffect(() => { load(); }, [load]);

  const choose = (id) => { setTheatreId(id); stop(); };

  const save = async (e) => {
    e.preventDefault();
    const saved = await send(() => (editing
      ? screenApi.rename(editing.id, form.name)
      : screenApi.create({ theatreId: +theatreId, name: form.name, totalRows: +form.totalRows, totalSeatsPerRow: +form.totalSeatsPerRow })),
    data => (editing ? `The screen is now called ${data.name}.` : `${data.name} was added with ${data.totalRows * data.totalSeatsPerRow} seats.`));
    if (!saved) return;
    stop();
    load();
  };

  const remove = async (screen) => {
    if (await send(() => screenApi.remove(screen.id), `${screen.name} was removed.`)) { stop(); load(); }
  };

  return (
    <div className="admin-layout">
      <form className="form" onSubmit={save} ref={formRef}>
        <h2 className="section-title">{editing ? `Rename ${editing.name}` : 'Add a screen'}</h2>
        <Answer {...answer} />
        <Field label="Theatre" value={theatreId} onChange={choose} options={theatreOptions(theatres)} placeholder="Choose a theatre" required />
        <Field label="Screen name" {...field('name')} maxLength={80} required />
        {editing ? <p className="soft">The seats stay as they are, because people may have booked them.</p> : (
          <>
            <div className="form-row">
              <Field label="Rows" {...field('totalRows')} type="number" min={1} max={26} required />
              <Field label="Seats in each row" {...field('totalSeatsPerRow')} type="number" min={1} max={40} required />
            </div>
            <p className="soft">Rows A and B are Recliner seats, the rows from there to the middle Premium, and the rest Regular.</p>
          </>
        )}
        <FormButtons busy={busy} label={editing ? 'Save the name' : 'Add screen and seats'} onCancel={editing && stop} />
      </form>

      <section aria-label="Screens of this theatre">
        <h2 className="section-title">Screens</h2>
        {failed ? <ErrorMessage>The screens could not be loaded. Choose the theatre again.</ErrorMessage>
          : !theatreId ? <p style={{ marginTop: 14 }}>Choose a theatre to see its screens.</p>
            : screens.length === 0 ? <p style={{ marginTop: 14 }}>This theatre has no screens yet.</p> : (
              <ul className="admin-list">
                {screens.map(screen => (
                  <AdminRow key={screen.id} title={screen.name} name={screen.name} busy={busy} onRemove={() => remove(screen)}
                            onEdit={() => { setEditing(screen); setForm({ ...EMPTY, name: screen.name }); formRef.current?.scrollIntoView({ behavior: 'smooth' }); }}>
                    {screen.totalRows} rows with {screen.totalSeatsPerRow} seats
                  </AdminRow>
                ))}
              </ul>
            )}
      </section>
    </div>
  );
}
