import React, { useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import ErrorMessage from '../components/common/ErrorMessage';
import { authApi } from '../services/api';

/** Opened from the email that everyone gets after signing up. */
export default function ConfirmEmailPage() {
  const token = useLocation().hash.slice(1);
  const [result, setResult] = useState({ busy: true });

  useEffect(() => {
    authApi.confirmEmail(token || '-').then(() => setResult({}), err => setResult({ error: err.response.data.message }));
  }, [token]);

  return (
    <div className="page" role="status">
      {result.busy ? <h1 className="headline">Confirming your email address…</h1>
        : result.error ? (
          <>
            <h1 className="headline" style={{ marginBottom: 8 }}>Your email address is not confirmed yet</h1>
            <ErrorMessage>{result.error}</ErrorMessage>
            <p style={{ marginTop: 16 }}><Link to="/profile" className="text-link">Get a new link on your profile page</Link></p>
          </>
        ) : (
          <>
            <h1 className="headline" style={{ marginBottom: 8 }}>Your email address is confirmed</h1>
            <p>From now on you also get your tickets by email.</p>
            <p style={{ marginTop: 16 }}><Link to="/movies" className="btn btn-primary">Browse movies</Link></p>
          </>
        )}
    </div>
  );
}
