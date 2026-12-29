import { useState } from 'react';

const KEY = 'city';

/** The city the visitor chose, remembered for the next visit. '' means every city. */
export function useCity(shows) {
  const [chosen, setChosen] = useState(() => localStorage.getItem(KEY) || '');
  const cities = [...new Set(shows.map(s => s.city).filter(Boolean))].sort();
  // A remembered city without shows would leave the page empty
  const city = cities.includes(chosen) ? chosen : '';
  const setCity = (value) => {
    localStorage.setItem(KEY, value);
    setChosen(value);
  };
  return { city, cities, setCity };
}
