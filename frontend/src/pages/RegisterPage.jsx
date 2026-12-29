import React, { useState, useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { useLocation, useNavigate, Link } from 'react-router-dom';
import ErrorMessage from '../components/common/ErrorMessage';
import Field from '../components/common/Field';
import { registerUser, clearError } from '../store/slices/authSlice';

export default function RegisterPage() {
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const { state } = useLocation(); // { from } when a page needed a login first
  const { loading, error, token } = useSelector(s => s.auth);
  const [form, setForm] = useState({ name: '', email: '', password: '' });
  const set = (name) => (value) => setForm({ ...form, [name]: value });

  useEffect(() => { if (token) navigate(state?.from || '/movies', { replace: true, state: state?.from?.state }); }, [token, navigate, state]);
  useEffect(() => { return () => dispatch(clearError()); }, [dispatch]);

  const handleSubmit = (e) => {
    e.preventDefault();
    dispatch(registerUser(form));
  };

  return (
    <div className="entry">
      <div className="entry-side"><h1 className="display">Create an account to book seats</h1></div>
      <div className="entry-form">
        <form onSubmit={handleSubmit} className="form">
          {error && <ErrorMessage>{error}</ErrorMessage>}
          <Field label="Full name" autoComplete="name" value={form.name} onChange={set('name')} required />
          <Field label="Email" type="email" autoComplete="email" value={form.email} onChange={set('email')} required />
          <Field label="Password" hint="At least 8 characters. This is a demo, so use a password you use nowhere else." type="password" autoComplete="new-password" minLength={8}
                 value={form.password} onChange={set('password')} required />
          <button type="submit" className="btn btn-primary btn-lg" disabled={loading}>{loading ? 'Creating your account…' : 'Create account'}</button>
        </form>
        <p>Already have an account? <Link to="/login" state={state} className="text-link">Sign in</Link></p>
      </div>
    </div>
  );
}
