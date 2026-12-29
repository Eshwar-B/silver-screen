import React from 'react';

/** Only shown when there is something to choose. */
export default function CityPicker({ city, cities, setCity }) {
  if (cities.length < 2) return null;
  return (
    <select className="input" style={{ width: 'auto' }} aria-label="City" value={city} onChange={e => setCity(e.target.value)}>
      <option value="">All cities</option>
      {cities.map(c => <option key={c} value={c}>{c}</option>)}
    </select>
  );
}
