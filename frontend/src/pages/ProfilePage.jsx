import React, { useEffect, useState } from 'react';
import { useDispatch } from 'react-redux';
import { useNavigate } from 'react-router-dom';
import { Answer, box, useSender } from '../components/admin/shared';
import ErrorMessage from '../components/common/ErrorMessage';
import Field from '../components/common/Field';
import { userApi } from '../services/api';
import { logout, signedIn } from '../store/slices/authSlice';
import { formatDate } from '../utils/helpers';

const NO_PASSWORDS = { currentPassword: '', newPassword: '', repeated: '' };

export default function ProfilePage() {
  const [profile, setProfile] = useState(null);
  const [failed, setFailed] = useState(false);

  useEffect(() => { userApi.getProfile().then(r => setProfile(r.data), () => setFailed(true)); }, []);

  return (
    <div className="page">
      <h1 className="headline" style={{ marginBottom: 8 }}>Your profile</h1>
      {failed ? <ErrorMessage>Your profile could not be loaded. Refresh the page to try again.</ErrorMessage>
        : !profile ? <p role="status">Loading your profile…</p> : (
          <>
            <p className="soft">{profile.email}, member since {formatDate(profile.memberSince, { day: 'numeric', month: 'long', year: 'numeric' })}</p>
            {profile.emailToConfirm && <ConfirmEmail />}
            <div className="admin-layout" style={{ marginTop: 28 }}>
              <div className="form" style={{ gap: 40 }}>
                <NameForm profile={profile} onSaved={setProfile} />
                <SignOutEverywhere />
              </div>
              <PasswordForm />
            </div>
          </>
        )}
    </div>
  );
}

function ConfirmEmail() {
  const { send, busy, ...answer } = useSender();
  return (
    <section className="form" aria-labelledby="confirm-heading" style={{ marginTop: 28 }}>
      <h2 className="section-title" id="confirm-heading">Get your tickets by email</h2>
      <p>First confirm that this address is yours: open the link in the email you get from us.</p>
      <Answer {...answer} />
      <button type="button" className="btn btn-outline" style={{ justifySelf: 'start', alignSelf: 'start' }} disabled={busy}
              onClick={() => send(() => userApi.sendConfirmLink(), 'The link is on its way. Look in your spam folder too.')}>
        {busy ? 'Sending…' : 'Send me the link'}
      </button>
    </section>
  );
}

function NameForm({ profile, onSaved }) {
  const [name, setName] = useState(profile.name);
  const { send, busy, ...answer } = useSender();
  const save = async (e) => {
    e.preventDefault();
    const saved = await send(() => userApi.rename(name), 'Your name was changed.');
    if (saved) { onSaved(saved.data); setName(saved.data.name); }
  };
  return (
    <form className="form" onSubmit={save}>
      <h2 className="section-title">Your name</h2>
      <Answer {...answer} />
      <Field label="Full name" autoComplete="name" maxLength={100} value={name} onChange={setName} required />
      <button type="submit" className="btn btn-primary" disabled={busy || name.trim() === profile.name}>{busy ? 'Saving…' : 'Save name'}</button>
    </form>
  );
}

function PasswordForm() {
  const dispatch = useDispatch();
  const [form, setForm] = useState(NO_PASSWORDS);
  const { send, busy, ...answer } = useSender();
  const field = (name) => box(form, setForm, name);
  const differs = form.repeated !== '' && form.repeated !== form.newPassword;

  const save = async (e) => {
    e.preventDefault();
    if (differs) return;
    const saved = await send(() => userApi.changePassword({ currentPassword: form.currentPassword, newPassword: form.newPassword }),
      'Your password was changed. Your other devices are signed out.');
    if (!saved) return;
    dispatch(signedIn(saved.data));
    setForm(NO_PASSWORDS);
  };

  return (
    <form className="form" onSubmit={save}>
      <h2 className="section-title">Change your password</h2>
      <Answer {...answer} />
      <Field label="Current password" type="password" autoComplete="current-password" {...field('currentPassword')} required />
      <Field label="New password" hint="At least 8 characters" type="password" autoComplete="new-password" minLength={8} maxLength={100} {...field('newPassword')} required />
      <Field label="New password again" type="password" autoComplete="new-password" {...field('repeated')} required />
      {differs && <ErrorMessage>The two new passwords are not the same.</ErrorMessage>}
      <button type="submit" className="btn btn-primary" disabled={busy || differs}>{busy ? 'Saving…' : 'Change password'}</button>
    </form>
  );
}

function SignOutEverywhere() {
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const { send, busy, ...answer } = useSender();
  const signOut = async () => {
    if (await send(() => userApi.signOutEverywhere(), '')) {
      dispatch(logout());
      navigate('/login');
    }
  };
  return (
    <section className="form" aria-labelledby="sign-out-heading">
      <h2 className="section-title" id="sign-out-heading">Signed in on a lost phone or a shared computer?</h2>
      <p>This ends every sign-in of your account, also the one you are using now.</p>
      <Answer {...answer} />
      <button type="button" className="btn btn-outline" onClick={signOut} disabled={busy}>{busy ? 'Signing out…' : 'Sign out on all devices'}</button>
    </section>
  );
}
