import React, { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { userApi } from '../../services/api';

/** The round profile letter in the menu bar; clicking it opens a box with the user's details. */
export default function AccountMenu({ user }) {
  const [open, setOpen] = useState(false);
  const [profile, setProfile] = useState(null);
  const [failed, setFailed] = useState(false);
  const menuRef = useRef(null);
  const buttonRef = useRef(null);

  // Load again on every opening, so the booking count is up to date
  useEffect(() => {
    if (!open) return undefined;
    let ignore = false;
    setFailed(false);
    userApi.getProfile()
      .then(r => { if (!ignore) setProfile(r.data); })
      .catch(() => { if (!ignore) setFailed(true); });
    return () => { ignore = true; };
  }, [open]);

  // Close on a click outside the box or on Escape
  useEffect(() => {
    if (!open) return undefined;
    const onPointerDown = (e) => {
      if (!menuRef.current?.contains(e.target)) setOpen(false);
    };
    const onKeyDown = (e) => {
      if (e.key !== 'Escape') return;
      setOpen(false);
      buttonRef.current?.focus();
    };
    document.addEventListener('pointerdown', onPointerDown);
    document.addEventListener('keydown', onKeyDown);
    return () => {
      document.removeEventListener('pointerdown', onPointerDown);
      document.removeEventListener('keydown', onKeyDown);
    };
  }, [open]);

  const letter = user?.email?.charAt(0).toUpperCase() || 'U';
  const isAdmin = user?.role === 'ADMIN';
  const memberSince = profile && new Date(profile.memberSince)
    .toLocaleDateString('en-IN', { day: 'numeric', month: 'long', year: 'numeric' });
  const pending = failed ? '—' : '…';

  return (
    <div ref={menuRef} style={{ display: 'flex' }}>
      <button ref={buttonRef} type="button" onClick={() => setOpen(!open)} style={styles.avatar}
              aria-label="Your account" aria-haspopup="dialog" aria-expanded={open}>
        {letter}
      </button>

      {open && (
        <div role="dialog" aria-label="Your account" className="animate-fade-in" style={styles.box}>
          <div style={styles.header}>
            <div style={{ ...styles.avatar, ...styles.bigAvatar }}>{letter}</div>
            <div style={{ minWidth: 0 }}>
              {profile && <div style={styles.name}>{profile.name}</div>}
              <div style={styles.email}>{user?.email}</div>
            </div>
          </div>

          <dl style={styles.details}>
            <dt style={styles.label}>Account type</dt>
            <dd>
              <span className={`badge ${isAdmin ? 'badge-yellow' : 'badge-blue'}`}>{isAdmin ? 'Admin' : 'Customer'}</span>
            </dd>
            <dt style={styles.label}>Member since</dt>
            <dd>{memberSince || pending}</dd>
            <dt style={styles.label}>Confirmed bookings</dt>
            <dd>{profile ? profile.confirmedBookings : pending}</dd>
          </dl>

          {failed && <p role="alert" style={styles.error}>Some details could not be loaded. Please try again.</p>}

          <Link to="/my-bookings" className="btn btn-primary btn-sm" style={{ width: '100%' }} onClick={() => setOpen(false)}>
            View my bookings
          </Link>
        </div>
      )}
    </div>
  );
}

const styles = {
  avatar: {
    width: 34, height: 34, borderRadius: '50%', border: 'none', flexShrink: 0,
    background: 'linear-gradient(135deg, var(--bms-red), #ff6b6b)',
    color: '#fff', display: 'flex', alignItems: 'center', justifyContent: 'center',
    fontFamily: 'inherit', fontSize: 14, fontWeight: 700, cursor: 'pointer',
  },
  bigAvatar: { width: 44, height: 44, fontSize: 18, cursor: 'default' },
  // Placed against the right edge of the menu bar's button group
  box: {
    position: 'absolute', top: 'calc(100% + 12px)', right: 0,
    width: 300, maxWidth: 'calc(100vw - 40px)', padding: 18,
    background: 'var(--bms-card)', border: '1px solid var(--bms-border)', borderRadius: 'var(--radius)',
    boxShadow: '0 16px 48px rgba(0,0,0,0.6)', animationDuration: '0.15s',
  },
  header: { display: 'flex', alignItems: 'center', gap: 12, paddingBottom: 14, borderBottom: '1px solid var(--bms-border)' },
  name: { fontSize: 15, fontWeight: 700, color: 'var(--bms-text)', overflowWrap: 'anywhere' },
  email: { fontSize: 13, color: '#aaa', overflowWrap: 'anywhere' },
  details: {
    display: 'grid', gridTemplateColumns: '1fr auto', alignItems: 'center', rowGap: 12, columnGap: 12,
    margin: '16px 0', fontSize: 13, fontWeight: 600, color: 'var(--bms-text)', textAlign: 'right',
  },
  label: { color: '#aaa', fontWeight: 400, textAlign: 'left' },
  error: { fontSize: 12, color: '#ff6b6b', marginBottom: 12 },
};
