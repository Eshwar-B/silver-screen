import React, { useId } from 'react';

/** A labelled text box. Everything besides label, hint and onChange goes to the box itself. */
export default function Field({ label, hint, onChange, textarea = false, ...box }) {
  const id = useId();
  const Box = textarea ? 'textarea' : 'input';
  return (
    <div className="field">
      <label htmlFor={id}>{label}{!box.required && <span className="soft"> (optional)</span>}</label>
      <Box id={id} className="input" onChange={e => onChange(e.target.value)} aria-describedby={hint ? `${id}-hint` : undefined} {...box} />
      {hint && <span id={`${id}-hint`} className="soft small">{hint}</span>}
    </div>
  );
}
