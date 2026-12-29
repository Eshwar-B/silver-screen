import React, { useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useSelector, useDispatch } from 'react-redux';
import { Menu, X } from 'lucide-react';
import { SITE_NAME } from '../../brand';
import { logout } from '../../store/slices/authSlice';
import AccountMenu from './AccountMenu';

export default function Navbar() {
  const { token, user } = useSelector(s => s.auth);
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const [phoneMenuOpen, setPhoneMenuOpen] = useState(false);

  const signOut = () => {
    dispatch(logout());
    navigate('/login');
    setPhoneMenuOpen(false);
  };

  const links = (
    <>
      <NavLink to="/movies" className="nav-link">Movies</NavLink>
      {token && <NavLink to="/my-bookings" className="nav-link">My bookings</NavLink>}
      {user?.role === 'ADMIN' && <NavLink to="/admin" className="nav-link">Admin</NavLink>}
    </>
  );

  return (
    <nav className="nav on-leaf" aria-label="Main">
      <div className="nav-inner">
        <Link to="/movies" className="wordmark">{SITE_NAME} <span className="demo-tag">Demo</span></Link>
        <div className="nav-links nav-wide">{links}</div>

        <div className="nav-end">
          {token ? (
            <>
              <AccountMenu user={user} />
              <button type="button" onClick={signOut} className="nav-link nav-wide">Sign out</button>
            </>
          ) : (
            <>
              <NavLink to="/login" className="nav-link nav-wide">Sign in</NavLink>
              <Link to="/register" className="btn btn-outline btn-sm nav-wide">Create account</Link>
            </>
          )}
          <button type="button" className="nav-burger" onClick={() => setPhoneMenuOpen(!phoneMenuOpen)}
                  aria-label="Menu" aria-expanded={phoneMenuOpen}>
            {phoneMenuOpen ? <X size={24} aria-hidden="true" /> : <Menu size={24} aria-hidden="true" />}
          </button>
        </div>
      </div>

      {phoneMenuOpen && (
        <div className="nav-phone-menu" onClick={(e) => { if (e.target.closest('a')) setPhoneMenuOpen(false); }}>
          {links}
          {token ? (
            <button type="button" onClick={signOut} className="nav-link">Sign out</button>
          ) : (
            <>
              <NavLink to="/login" className="nav-link">Sign in</NavLink>
              <NavLink to="/register" className="nav-link">Create account</NavLink>
            </>
          )}
        </div>
      )}
    </nav>
  );
}
