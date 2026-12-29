import React, { useState, useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { useNavigate, Link } from 'react-router-dom';
import ErrorMessage from '../components/common/ErrorMessage';
import Field from '../components/common/Field';
import { loginUser, clearError } from '../store/slices/authSlice';

export default function LoginPage() {
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const { loading, error, token } = useSelector(s => s.auth);
  const [form, setForm] = useState({ email: '', password: '' });
  const set = (name) => (value) => setForm({ ...form, [name]: value });

  useEffect(() => { if (token) navigate('/movies'); }, [token, navigate]);
  useEffect(() => { return () => dispatch(clearError()); }, [dispatch]);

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
        <p>New here? <Link to="/register" className="text-link">Create an account</Link></p>
      </div>
    </div>
  );
}
