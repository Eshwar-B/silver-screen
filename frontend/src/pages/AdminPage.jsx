import React, { useCallback, useEffect, useRef, useState } from 'react';
import MoviesTab from '../components/admin/MoviesTab';
import SalesTab from '../components/admin/SalesTab';
import ScreensTab from '../components/admin/ScreensTab';
import ShowsTab from '../components/admin/ShowsTab';
import TheatresTab from '../components/admin/TheatresTab';
import ErrorMessage from '../components/common/ErrorMessage';
import { movieApi, theatreApi } from '../services/api';

const TABS = { Movies: MoviesTab, Theatres: TheatresTab, Screens: ScreensTab, Shows: ShowsTab, Sales: SalesTab };
const NAMES = Object.keys(TABS);

export default function AdminPage() {
  const [tab, setTab] = useState(NAMES[0]);
  const [movies, setMovies] = useState([]);
  const [theatres, setTheatres] = useState([]);
  const [failed, setFailed] = useState(false);
  const tabsRef = useRef(null);
  const Tab = TABS[tab];

  const reload = useCallback(async () => {
    setFailed(false);
    try {
      const [m, t] = await Promise.all([movieApi.getAll(), theatreApi.getAll()]);
      setMovies(m.data);
      setTheatres(t.data);
    } catch { setFailed(true); }
  }, []);
  useEffect(() => { reload(); }, [reload]);

  // The arrow keys move between tabs, as screen readers announce it
  const onKeyDown = (e) => {
    const step = { ArrowRight: 1, ArrowLeft: -1 }[e.key];
    if (!step) return;
    const next = (NAMES.indexOf(tab) + step + NAMES.length) % NAMES.length;
    setTab(NAMES[next]);
    tabsRef.current.children[next].focus();
  };

  return (
    <div className="page">
      <h1 className="headline" style={{ marginBottom: 20 }}>Admin</h1>

      <div className="tabs" role="tablist" aria-label="Parts of the admin page" ref={tabsRef} onKeyDown={onKeyDown}>
        {NAMES.map(name => (
          <button key={name} type="button" role="tab" id={`tab-${name}`} className="tab" aria-selected={tab === name} aria-controls="admin-panel"
                  tabIndex={tab === name ? 0 : -1} onClick={() => setTab(name)}>
            {name}
          </button>
        ))}
      </div>

      <div role="tabpanel" id="admin-panel" aria-labelledby={`tab-${tab}`}>
        {failed && <ErrorMessage>The movies and theatres could not be loaded. Refresh the page to try again.</ErrorMessage>}
        <Tab movies={movies} theatres={theatres} reload={reload} />
      </div>
    </div>
  );
}
