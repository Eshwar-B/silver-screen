import React, { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { userApi } from '../../services/api';
import { formatDate } from '../../utils/helpers';
import ErrorMessage from './ErrorMessage';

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
  const waiting = failed ? 'Not loaded' : 'Loading…';

  return (
    <div ref={menuRef}>
      <button ref={buttonRef} type="button" className="avatar" onClick={() => setOpen(!open)}
              aria-label="Your account" aria-haspopup="dialog" aria-expanded={open}>
        {letter}
      </button>

      {open && (
        <div role="dialog" aria-label="Your account" className="account-box">
          <div className="account-who">
            <div className="avatar" aria-hidden="true">{letter}</div>
            <div>
              {profile && <div className="title">{profile.name}</div>}
              <div className="soft">{user?.email}</div>
            </div>
          </div>

          <dl className="facts">
            <dt>Account type</dt>
            <dd>{user?.role === 'ADMIN' ? 'Admin' : 'Customer'}</dd>
            <dt>Member since</dt>
            <dd>{profile ? formatDate(profile.memberSince, { day: 'numeric', month: 'long', year: 'numeric' }) : waiting}</dd>
            <dt>Confirmed bookings</dt>
            <dd>{profile ? profile.confirmedBookings : waiting}</dd>
          </dl>

          {failed && <ErrorMessage>Some details could not be loaded. Close this box and open it again.</ErrorMessage>}

          <Link to="/my-bookings" className="btn btn-primary btn-wide" onClick={() => setOpen(false)}>
            View my bookings
          </Link>
          <Link to="/profile" className="btn btn-outline btn-wide" style={{ marginTop: 10 }} onClick={() => setOpen(false)}>
            Change name or password
          </Link>
        </div>
      )}
    </div>
  );
}
