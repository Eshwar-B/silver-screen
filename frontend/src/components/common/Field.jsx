import React, { useId } from 'react';

/**
 * A labelled text box, or a list to pick from when it gets `options`:
 * [{ value, label }], or [{ group, options }] for a list in parts.
 * Everything besides these goes to the box itself.
 */
export default function Field({ label, hint, onChange, textarea = false, options, placeholder, suggestions, ...box }) {
  const id = useId();
  const shared = {
    id, className: 'input', onChange: e => onChange(e.target.value), 'aria-describedby': hint ? `${id}-hint` : undefined, ...box,
  };
  const Box = textarea ? 'textarea' : 'input';
  return (
    <div className="field">
      <label htmlFor={id}>{label}{!box.required && <span className="soft"> (optional)</span>}</label>
      {options ? (
        <select {...shared}>
          {placeholder && <option value="">{placeholder}</option>}
          {options.map(o => (o.options
            ? <optgroup key={o.group} label={o.group}><Options list={o.options} /></optgroup>
            : <Options key={o.value} list={[o]} />))}
        </select>
      ) : <Box {...shared} placeholder={placeholder} list={suggestions ? `${id}-list` : undefined} />}
      {suggestions && <datalist id={`${id}-list`}>{suggestions.map(s => <option key={s} value={s} />)}</datalist>}
      {hint && <span id={`${id}-hint`} className="soft small">{hint}</span>}
    </div>
  );
}

const Options = ({ list }) => list.map(o => <option key={o.value} value={o.value}>{o.label}</option>);
