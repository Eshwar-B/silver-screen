import React, { useState } from 'react';
import { CircleCheck } from 'lucide-react';
import ErrorMessage from '../common/ErrorMessage';

/** The value and change handler of one box in a form. */
export const box = (form, setForm, name) => ({ value: form[name], onChange: value => setForm(f => ({ ...f, [name]: value })) });

/** Sends a change to the server and keeps what to tell the admin about it. */
export function useSender() {
  const [state, setState] = useState({ busy: false, done: '', error: '' });
  const send = async (request, done) => {
    setState({ busy: true, done: '', error: '' });
    try {
      const { data } = await request();
      setState({ busy: false, done: typeof done === 'function' ? done(data) : done, error: '' });
      return { data };
    } catch (err) {
      setState({ busy: false, done: '', error: err.response?.data?.message || 'The request failed. Try again.' });
      return null;
    }
  };
  return { ...state, send };
}

export function Answer({ done, error }) {
  return (
    <div role="status">
      {done && <div className="ok-msg"><CircleCheck size={20} aria-hidden="true" /> {done}</div>}
      {error && <ErrorMessage>{error}</ErrorMessage>}
    </div>
  );
}

/** The buttons under a form, which is used both to add something and to change it. */
export function FormButtons({ busy, label, onCancel }) {
  return (
    <div className="actions">
      <button type="submit" className="btn btn-primary btn-lg" disabled={busy}>{busy ? 'Saving…' : label}</button>
      {onCancel && <button type="button" className="btn btn-outline btn-lg" onClick={onCancel} disabled={busy}>Stop changing it</button>}
    </div>
  );
}

/** One line in a list, with buttons to change and remove it. Removing asks once more. */
export function AdminRow({ title, children, name, onEdit, onRemove, removeLabel = 'Remove', confirmLabel = 'Yes, remove it', busy }) {
  const [asking, setAsking] = useState(false);
  return (
    <li className="admin-row">
      <div>
        <h3 className="title">{title}</h3>
        <p className="soft">{children}</p>
      </div>
      <div className="actions">
        {asking ? (
          <>
            <button type="button" className="btn btn-danger btn-sm" autoFocus disabled={busy}
                    onClick={async () => { await onRemove(); setAsking(false); }}>{confirmLabel}</button>
            <button type="button" className="btn btn-outline btn-sm" onClick={() => setAsking(false)}>Keep it</button>
          </>
        ) : (
          <>
            {onEdit && <button type="button" className="btn btn-outline btn-sm" onClick={onEdit} aria-label={`Change ${name}`}>Change</button>}
            <button type="button" className="btn btn-outline btn-sm" onClick={() => setAsking(true)} aria-label={`${removeLabel} ${name}`}>{removeLabel}</button>
          </>
        )}
      </div>
    </li>
  );
}

/** Theatres for a pick list, in parts by city. */
export function theatreOptions(theatres) {
  const byCity = {};
  theatres.forEach(t => { (byCity[t.city] ||= []).push({ value: t.id, label: t.name }); });
  return Object.entries(byCity).map(([group, options]) => ({ group, options }));
}
