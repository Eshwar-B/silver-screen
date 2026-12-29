import React, { useState } from 'react';
import { movieApi, theatreApi, screenApi, showApi } from '../services/api';

const TABS = ['Movies', 'Theatres', 'Screens', 'Shows'];

export default function AdminPage() {
  const [tab, setTab] = useState('Movies');
  const [status, setStatus] = useState('');
  const [error, setError]   = useState('');
  const [loading, setLoading] = useState(false);

  // ── Movie form ──────────────────────────────────────────────────────
  const [movie, setMovie] = useState({ title:'', description:'', durationMinutes:'', language:'Hindi', genre:'Action', releaseDate:'', posterUrl:'' });

  // ── Theatre form ────────────────────────────────────────────────────
  const [theatre, setTheatre] = useState({ name:'', city:'', address:'' });

  // ── Screen form ─────────────────────────────────────────────────────
  const [screen, setScreen] = useState({ theatreId:'', name:'', totalRows:'10', totalSeatsPerRow:'20' });

  // ── Show form ───────────────────────────────────────────────────────
  const [show, setShow] = useState({ movieId:'', screenId:'', showStartTime:'', showEndTime:'', basePrice:'250' });

  const ok  = (msg) => { setStatus(msg); setError(''); };
  const err = (msg) => { setError(msg);  setStatus(''); };

  const submit = async (fn) => {
    setLoading(true); setStatus(''); setError('');
    try { const r = await fn(); ok(`✅ Created successfully! ID: ${r.data.id}`); }
    catch (e) { err(e.response?.data?.message || e.message || 'Request failed'); }
    finally { setLoading(false); }
  };

  return (
    <div className="page-container">
      <h1 className="page-title">⚙️ Admin Dashboard</h1>

      {/* Tabs */}
      <div style={styles.tabs}>
        {TABS.map(t => (
          <button key={t} onClick={() => { setTab(t); setStatus(''); setError(''); }}
                  style={{ ...styles.tab, ...(tab === t ? styles.tabActive : {}) }}>
            {t}
          </button>
        ))}
      </div>

      <div style={styles.panel}>
        {status && <div style={styles.success}>{status}</div>}
        {error  && <div className="error-msg" style={{ marginBottom: 20 }}>{error}</div>}

        {/* ── MOVIE ─────────────────────────────────────────────────── */}
        {tab === 'Movies' && (
          <form onSubmit={e => { e.preventDefault(); submit(() => movieApi.create({ ...movie, durationMinutes: +movie.durationMinutes })); }} style={styles.form}>
            <h2 style={styles.formTitle}>Add New Movie</h2>
            <Field label="Title" value={movie.title} onChange={v => setMovie({...movie, title:v})} required />
            <Field label="Description" value={movie.description} onChange={v => setMovie({...movie, description:v})} textarea />
            <div style={styles.row}>
              <Field label="Duration (min)" value={movie.durationMinutes} onChange={v => setMovie({...movie, durationMinutes:v})} type="number" required />
              <Field label="Language" value={movie.language} onChange={v => setMovie({...movie, language:v})} required />
            </div>
            <div style={styles.row}>
              <Field label="Genre" value={movie.genre} onChange={v => setMovie({...movie, genre:v})} required />
              <Field label="Release Date" value={movie.releaseDate} onChange={v => setMovie({...movie, releaseDate:v})} type="date" />
            </div>
            <Field label="Poster Image URL" value={movie.posterUrl} onChange={v => setMovie({...movie, posterUrl:v})} placeholder="https://image.tmdb.org/t/p/..." />
            <SubmitBtn loading={loading} label="Create Movie" />
          </form>
        )}

        {/* ── THEATRE ───────────────────────────────────────────────── */}
        {tab === 'Theatres' && (
          <form onSubmit={e => { e.preventDefault(); submit(() => theatreApi.create(theatre)); }} style={styles.form}>
            <h2 style={styles.formTitle}>Add New Theatre</h2>
            <Field label="Theatre Name" value={theatre.name} onChange={v => setTheatre({...theatre, name:v})} required />
            <div style={styles.row}>
              <Field label="City" value={theatre.city} onChange={v => setTheatre({...theatre, city:v})} required />
              <Field label="Address" value={theatre.address} onChange={v => setTheatre({...theatre, address:v})} required />
            </div>
            <SubmitBtn loading={loading} label="Create Theatre" />
          </form>
        )}

        {/* ── SCREEN ────────────────────────────────────────────────── */}
        {tab === 'Screens' && (
          <form onSubmit={e => { e.preventDefault(); submit(() => screenApi.create({ ...screen, theatreId:+screen.theatreId, totalRows:+screen.totalRows, totalSeatsPerRow:+screen.totalSeatsPerRow })); }} style={styles.form}>
            <h2 style={styles.formTitle}>Add Screen to Theatre</h2>
            <p style={styles.hint}>Seats are auto-generated: Rows A-B = Recliner, middle = Premium, rest = Regular</p>
            <div style={styles.row}>
              <Field label="Theatre ID" value={screen.theatreId} onChange={v => setScreen({...screen, theatreId:v})} type="number" required />
              <Field label="Screen Name" value={screen.name} onChange={v => setScreen({...screen, name:v})} required />
            </div>
            <div style={styles.row}>
              <Field label="Total Rows" value={screen.totalRows} onChange={v => setScreen({...screen, totalRows:v})} type="number" required />
              <Field label="Seats per Row" value={screen.totalSeatsPerRow} onChange={v => setScreen({...screen, totalSeatsPerRow:v})} type="number" required />
            </div>
            <SubmitBtn loading={loading} label="Create Screen + Auto-generate Seats" />
          </form>
        )}

        {/* ── SHOW ──────────────────────────────────────────────────── */}
        {tab === 'Shows' && (
          <form onSubmit={e => { e.preventDefault(); submit(() => showApi.create({ ...show, movieId:+show.movieId, screenId:+show.screenId, basePrice:+show.basePrice })); }} style={styles.form}>
            <h2 style={styles.formTitle}>Schedule a Show</h2>
            <div style={styles.row}>
              <Field label="Movie ID" value={show.movieId} onChange={v => setShow({...show, movieId:v})} type="number" required />
              <Field label="Screen ID" value={show.screenId} onChange={v => setShow({...show, screenId:v})} type="number" required />
            </div>
            <div style={styles.row}>
              <Field label="Start Time" value={show.showStartTime} onChange={v => setShow({...show, showStartTime:v})} type="datetime-local" required />
              <Field label="End Time" value={show.showEndTime} onChange={v => setShow({...show, showEndTime:v})} type="datetime-local" required />
            </div>
            <Field label="Base Price (₹)" value={show.basePrice} onChange={v => setShow({...show, basePrice:v})} type="number" required />
            <SubmitBtn loading={loading} label="Schedule Show" />
          </form>
        )}
      </div>

      {/* Quick API reference */}
      <div style={styles.apiRef}>
        <h3 style={{ marginBottom: 12, fontSize: 14, color: '#666' }}>Quick Setup Flow</h3>
        <div style={styles.steps}>
          {['1. Create a Movie','2. Create a Theatre','3. Create a Screen (auto-generates seats)','4. Schedule a Show','5. Users can now book tickets!'].map((s,i) => (
            <div key={i} style={styles.step}>{s}</div>
          ))}
        </div>
      </div>
    </div>
  );
}

function Field({ label, value, onChange, type='text', required=false, textarea=false, placeholder='' }) {
  return (
    <div className="form-group">
      <label>{label}{required && <span style={{ color:'#cc0000' }}> *</span>}</label>
      {textarea
        ? <textarea className="input" value={value} onChange={e => onChange(e.target.value)} rows={3} style={{ resize:'vertical' }} placeholder={placeholder} />
        : <input className="input" type={type} value={value} onChange={e => onChange(e.target.value)} required={required} placeholder={placeholder} />
      }
    </div>
  );
}

function SubmitBtn({ loading, label }) {
  return (
    <button type="submit" className="btn btn-primary" style={{ marginTop: 8, alignSelf: 'flex-start', padding: '11px 28px' }} disabled={loading}>
      {loading ? 'Saving...' : label}
    </button>
  );
}

const styles = {
  tabs: { display:'flex', gap:4, marginBottom:24, borderBottom:'1px solid #2a2a2a', paddingBottom:0 },
  tab: { padding:'10px 22px', background:'transparent', border:'none', color:'#888', cursor:'pointer', fontSize:14, fontWeight:600, borderBottom:'2px solid transparent', marginBottom:-1 },
  tabActive: { color:'#cc0000', borderBottomColor:'#cc0000' },
  panel: { background:'#1a1a1a', border:'1px solid #2a2a2a', borderRadius:10, padding:28, marginBottom:24 },
  form: { display:'flex', flexDirection:'column', gap:16, maxWidth:600 },
  formTitle: { fontSize:18, fontWeight:700, marginBottom:8 },
  row: { display:'grid', gridTemplateColumns:'1fr 1fr', gap:16 },
  success: { background:'rgba(34,197,94,0.12)', border:'1px solid rgba(34,197,94,0.3)', color:'#22c55e', padding:'10px 14px', borderRadius:6, fontSize:13, marginBottom:20 },
  hint: { color:'#666', fontSize:12, marginTop:-8 },
  apiRef: { background:'#111', border:'1px solid #2a2a2a', borderRadius:10, padding:20 },
  steps: { display:'flex', flexDirection:'column', gap:8 },
  step: { color:'#888', fontSize:13, padding:'6px 12px', background:'#1a1a1a', borderRadius:6, borderLeft:'3px solid #cc0000' },
};
