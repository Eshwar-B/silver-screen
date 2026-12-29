import React from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { useSelector, useDispatch } from 'react-redux';
import { logout } from '../../store/slices/authSlice';

export default function Navbar() {
  const { token, user } = useSelector(s => s.auth);
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const location = useLocation();

  const handleLogout = () => {
    dispatch(logout());
    navigate('/login');
  };

  const active = (path) => location.pathname === path ? 'nav-link active' : 'nav-link';

  return (
    <nav style={styles.nav}>
      <div style={styles.inner}>
        <Link to="/movies" style={styles.logo}>
          🎬 <span style={{ color: '#cc0000' }}>Book</span>MyShow
        </Link>
        <div style={styles.links}>
          <Link className={active('/movies')} to="/movies" style={styles.link}>Movies</Link>
          {token && (
            <Link className={active('/my-bookings')} to="/my-bookings" style={styles.link}>My Bookings</Link>
          )}
          {user?.role === 'ADMIN' && (
            <Link to="/admin" style={{ ...styles.link, color: '#f5a623' }}>Admin</Link>
          )}
        </div>
        <div style={styles.auth}>
          {token ? (
            <>
              <span style={styles.userInfo}>👤 {user?.email?.split('@')[0]}</span>
              <button onClick={handleLogout} style={styles.logoutBtn}>Logout</button>
            </>
          ) : (
            <>
              <Link to="/login" style={styles.loginBtn}>Login</Link>
              <Link to="/register" style={styles.registerBtn}>Register</Link>
            </>
          )}
        </div>
      </div>
    </nav>
  );
}

const styles = {
  nav: { background: '#111', borderBottom: '1px solid #2a2a2a', position: 'sticky', top: 0, zIndex: 100 },
  inner: { maxWidth: 1200, margin: '0 auto', padding: '0 20px', height: 60, display: 'flex', alignItems: 'center', gap: 32 },
  logo: { fontSize: 20, fontWeight: 800, color: '#f0f0f0', letterSpacing: '-0.5px', flexShrink: 0 },
  links: { display: 'flex', gap: 24, flex: 1 },
  link: { color: '#aaa', fontSize: 14, fontWeight: 500, transition: 'color 0.2s' },
  auth: { display: 'flex', alignItems: 'center', gap: 12, flexShrink: 0 },
  userInfo: { fontSize: 13, color: '#aaa' },
  loginBtn: { padding: '7px 16px', borderRadius: 6, border: '1.5px solid #333', color: '#f0f0f0', fontSize: 13, fontWeight: 600 },
  registerBtn: { padding: '7px 16px', borderRadius: 6, background: '#cc0000', color: '#fff', fontSize: 13, fontWeight: 600 },
  logoutBtn: { padding: '7px 16px', borderRadius: 6, border: '1.5px solid #333', background: 'transparent', color: '#888', fontSize: 13, cursor: 'pointer' },
};
