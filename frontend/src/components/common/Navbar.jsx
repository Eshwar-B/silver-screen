import React, { useState } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { useSelector, useDispatch } from 'react-redux';
import { logout } from '../../store/slices/authSlice';

export default function Navbar() {
  const { token, user } = useSelector(s => s.auth);
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const location = useLocation();
  const [mobileOpen, setMobileOpen] = useState(false);

  const handleLogout = () => {
    dispatch(logout());
    navigate('/login');
    setMobileOpen(false);
  };

  const isActive = (path) => location.pathname === path;

  const linkStyle = (path) => ({
    ...styles.link,
    color: isActive(path) ? '#fff' : '#aaa',
    borderBottom: isActive(path) ? '2px solid var(--bms-red)' : '2px solid transparent',
    paddingBottom: 4,
  });

  return (
    <nav style={styles.nav}>
      <div style={styles.inner}>
        {/* Logo */}
        <Link to="/movies" style={styles.logo}>
          <svg width="28" height="28" viewBox="0 0 24 24" fill="none" style={{ marginRight: 6 }}>
            <rect x="2" y="2" width="20" height="20" rx="4" fill="var(--bms-red)"/>
            <path d="M8 7v10M16 7v10M7 8h10M7 12h10M7 16h10" stroke="#fff" strokeWidth="1.5" strokeLinecap="round"/>
          </svg>
          <span style={{ color: '#fff' }}>Book</span>
          <span style={{ color: 'var(--bms-red)' }}>MyShow</span>
        </Link>

        {/* Desktop Nav Links */}
        <div style={styles.links}>
          <Link to="/movies" style={linkStyle('/movies')}>Movies</Link>
          {token && (
            <Link to="/my-bookings" style={linkStyle('/my-bookings')}>My Bookings</Link>
          )}
        </div>

        {/* Desktop Auth */}
        <div style={styles.auth}>
          {user?.role === 'ADMIN' && (
            <Link to="/admin" className="btn btn-ghost btn-sm" style={{ color: '#f5c518' }}>
              ⚙️ Admin
            </Link>
          )}
          {token ? (
            <>
              <div style={styles.userAvatar} title={user?.email}>
                {user?.email?.charAt(0).toUpperCase() || 'U'}
              </div>
              <button onClick={handleLogout} className="btn btn-outline btn-sm">Logout</button>
            </>
          ) : (
            <>
              <Link to="/login" className="btn btn-ghost btn-sm">Login</Link>
              <Link to="/register" className="btn btn-primary btn-sm">Register</Link>
            </>
          )}
        </div>

        {/* Mobile hamburger */}
        <button onClick={() => setMobileOpen(!mobileOpen)} style={styles.hamburger}>
          <span style={{ ...styles.hamburgerLine, transform: mobileOpen ? 'rotate(45deg) translate(5px,5px)' : 'none' }} />
          <span style={{ ...styles.hamburgerLine, opacity: mobileOpen ? 0 : 1 }} />
          <span style={{ ...styles.hamburgerLine, transform: mobileOpen ? 'rotate(-45deg) translate(5px,-5px)' : 'none' }} />
        </button>
      </div>

      {/* Mobile Menu */}
      {mobileOpen && (
        <div style={styles.mobileMenu}>
          <Link to="/movies" style={styles.mobileLink} onClick={() => setMobileOpen(false)}>Movies</Link>
          {token && (
            <Link to="/my-bookings" style={styles.mobileLink} onClick={() => setMobileOpen(false)}>My Bookings</Link>
          )}
          {user?.role === 'ADMIN' && (
            <Link to="/admin" style={styles.mobileLink} onClick={() => setMobileOpen(false)}>Admin</Link>
          )}
          <hr style={styles.mobileDivider} />
          {token ? (
            <button onClick={handleLogout} style={{ ...styles.mobileLink, color: 'var(--bms-red)', border: 'none', textAlign: 'left', cursor: 'pointer' }}>Logout</button>
          ) : (
            <>
              <Link to="/login" style={styles.mobileLink} onClick={() => setMobileOpen(false)}>Login</Link>
              <Link to="/register" style={styles.mobileLink} onClick={() => setMobileOpen(false)}>Register</Link>
            </>
          )}
        </div>
      )}
    </nav>
  );
}

const styles = {
  nav: { 
    background: '#0f0f0f', borderBottom: '1px solid #1e1e1e', 
    position: 'sticky', top: 0, zIndex: 1000,
    backdropFilter: 'blur(20px)',
  },
  inner: { 
    maxWidth: 1200, margin: '0 auto', padding: '0 20px', 
    height: 64, display: 'flex', alignItems: 'center', gap: 32 
  },
  logo: { 
    fontSize: 22, fontWeight: 800, color: '#f0f0f0', 
    letterSpacing: '-0.5px', flexShrink: 0, 
    display: 'flex', alignItems: 'center',
  },
  links: { display: 'flex', gap: 24, flex: 1, '@media (max-width: 768px)': { display: 'none' } },
  link: { 
    fontSize: 14, fontWeight: 500, transition: 'all 0.2s',
    textDecoration: 'none', paddingBottom: 4,
  },
  auth: { 
    display: 'flex', alignItems: 'center', gap: 10, flexShrink: 0,
    '@media (max-width: 768px)': { display: 'none' } 
  },
  userAvatar: {
    width: 34, height: 34, borderRadius: '50%',
    background: 'linear-gradient(135deg, var(--bms-red), #ff6b6b)',
    color: '#fff', display: 'flex', alignItems: 'center', justifyContent: 'center',
    fontSize: 14, fontWeight: 700,
  },
  hamburger: {
    display: 'none', flexDirection: 'column', gap: 4,
    background: 'none', border: 'none', cursor: 'pointer',
    padding: 8, marginLeft: 'auto',
    '@media (max-width: 768px)': { display: 'flex' } 
  },
  hamburgerLine: {
    width: 22, height: 2, background: '#aaa', borderRadius: 2,
    transition: 'all 0.3s',
  },
  mobileMenu: {
    background: '#111', borderTop: '1px solid #1e1e1e',
    padding: '8px 20px', display: 'flex', flexDirection: 'column', gap: 2,
  },
  mobileLink: {
    padding: '12px 0', color: '#ccc', fontSize: 14, fontWeight: 500,
    textDecoration: 'none', display: 'block',
  },
  mobileDivider: { border: 'none', borderTop: '1px solid #1e1e1e', margin: '4px 0' },
};
