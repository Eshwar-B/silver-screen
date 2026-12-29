import React, { useState } from 'react';
import { useDispatch } from 'react-redux';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Answer, box, useSender } from '../components/admin/shared';
import ErrorMessage from '../components/common/ErrorMessage';
import Field from '../components/common/Field';
import { authApi } from '../services/api';
import { signedIn } from '../store/slices/authSlice';

/** Opened from the email. The secret part of the link is after the #, which browsers send to no server. */
export default function ResetPasswordPage() {
  const token = useLocation().hash.slice(1);
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const [form, setForm] = useState({ newPassword: '', repeated: '' });
  const { send, busy, ...answer } = useSender();
  const differs = form.repeated !== '' && form.repeated !== form.newPassword;

  const save = async (e) => {
    e.preventDefault();
    if (differs) return;
    const saved = await send(() => authApi.resetPassword({ token, newPassword: form.newPassword }), '');
    if (!saved) return;
    dispatch(signedIn(saved.data));
    navigate('/movies', { replace: true });
  };

  return (
    <div className="entry">
      <div className="entry-side"><h1 className="display">Choose a new password</h1></div>
      <div className="entry-form">
        {token ? (
          <form onSubmit={save} className="form">
            <Answer {...answer} />
            <Field label="New password" hint="At least 8 characters" type="password" autoComplete="new-password" minLength={8} maxLength={100}
                   {...box(form, setForm, 'newPassword')} required />
            <Field label="New password again" type="password" autoComplete="new-password" {...box(form, setForm, 'repeated')} required />
            {differs && <ErrorMessage>The two new passwords are not the same.</ErrorMessage>}
            <button type="submit" className="btn btn-primary btn-lg" disabled={busy || differs}>{busy ? 'Saving…' : 'Save and sign in'}</button>
          </form>
        ) : <ErrorMessage>This link is not complete. Open it from the email again.</ErrorMessage>}
        <p><Link to="/forgot-password" className="text-link">Ask for a new link</Link></p>
      </div>
    </div>
  );
}
