import React, { useState, useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { useLocation, useNavigate, Link } from 'react-router-dom';
import ErrorMessage from '../components/common/ErrorMessage';
import Field from '../components/common/Field';
import { authApi } from '../services/api';
import { loginUser, clearError } from '../store/slices/authSlice';

export default function LoginPage() {
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const { state } = useLocation(); // { from } when a page needed a login first
  const { loading, error, token } = useSelector(s => s.auth);
  const [form, setForm] = useState({ email: '', password: '' });
  const [canReset, setCanReset] = useState(false); // needs a server that can send emails
  const set = (name) => (value) => setForm({ ...form, [name]: value });

  useEffect(() => { if (token) navigate(state?.from || '/movies', { replace: true, state: state?.from?.state }); }, [token, navigate, state]);
  useEffect(() => { return () => dispatch(clearError()); }, [dispatch]);

  useEffect(() => { authApi.features().then(r => setCanReset(r.data.emails), () => {}); }, []);

  const handleSubmit = (e) => {
    e.preventDefault();
    dispatch(loginUser(form));
  };

  return (
    <div className="entry">
      <div className="entry-side"><h1 className="display">Sign in and take your seat</h1></div>
      <div className="entry-form">
        <form onSubmit={handleSubmit} className="form">
          {error && <ErrorMessage>{error}</ErrorMessage>}
          <Field label="Email" type="email" autoComplete="email" value={form.email} onChange={set('email')} required />
          <Field label="Password" type="password" autoComplete="current-password" value={form.password} onChange={set('password')} required />
          <button type="submit" className="btn btn-primary btn-lg" disabled={loading}>{loading ? 'Signing in…' : 'Sign in'}</button>
        </form>
        {canReset && <p><Link to="/forgot-password" className="text-link">Forgot your password?</Link></p>}
        <p>New here? <Link to="/register" state={state} className="text-link">Create an account</Link></p>
      </div>
    </div>
  );
}
