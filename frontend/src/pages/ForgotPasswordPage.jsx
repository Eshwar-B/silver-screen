import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { Answer, useSender } from '../components/admin/shared';
import Field from '../components/common/Field';
import { authApi } from '../services/api';

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState('');
  const { send, busy, ...answer } = useSender();
  const ask = (e) => {
    e.preventDefault();
    send(() => authApi.forgotPassword(email),
      'If there is an account with this address, the link is on its way. It works for 30 minutes. Look in your spam folder too.');
  };

  return (
    <div className="entry">
      <div className="entry-side"><h1 className="display">Forgot your password?</h1></div>
      <div className="entry-form">
        <form onSubmit={ask} className="form">
          <p>Enter the email address of your account. You get a link to choose a new password.</p>
          <Answer {...answer} />
          <Field label="Email" type="email" autoComplete="email" maxLength={150} value={email} onChange={setEmail} required />
          <button type="submit" className="btn btn-primary btn-lg" disabled={busy}>{busy ? 'Sending…' : 'Send the link'}</button>
        </form>
        <p><Link to="/login" className="text-link">Back to signing in</Link></p>
      </div>
    </div>
  );
}
