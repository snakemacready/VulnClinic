import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api, setToken } from '../api.js';
import { useUser } from '../ctx.js';

export default function Login() {
  const { setUser } = useUser();
  const nav = useNavigate();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [mfaRequired, setMfaRequired] = useState(false);
  const [code, setCode] = useState('');
  const [err, setErr] = useState('');

  async function finish() {
    const me = await api('/api/users/me');
    setUser(me);
    nav('/');
  }

  async function submit(e) {
    e.preventDefault();
    setErr('');
    try {
      const r = await api('/api/auth/login', { method: 'POST', body: { username, password } });
      setToken(r.token);
      if (r.mfaRequired) setMfaRequired(true);
      else await finish();
    } catch (ex) {
      setErr(ex.message);
    }
  }

  async function verify(e) {
    e.preventDefault();
    setErr('');
    try {
      const r = await api('/api/auth/mfa/verify', { method: 'POST', body: { code } });
      setToken(r.token);
      await finish();
    } catch (ex) {
      setErr(ex.message);
    }
  }

  return (
    <section className="card narrow">
      <h2>Patient and staff sign in</h2>
      {!mfaRequired ? (
        <form onSubmit={submit}>
          <label>
            Username
            <input name="username" value={username} onChange={(e) => setUsername(e.target.value)} autoComplete="username" />
          </label>
          <label>
            Password
            <input name="password" type="password" value={password} onChange={(e) => setPassword(e.target.value)} autoComplete="current-password" />
          </label>
          <button type="submit">Sign in</button>
        </form>
      ) : (
        <form onSubmit={verify}>
          <p>Enter the 6-digit code from your authenticator app.</p>
          <label>
            Verification code
            <input name="code" value={code} onChange={(e) => setCode(e.target.value)} inputMode="numeric" maxLength={6} />
          </label>
          <button type="submit">Verify</button>
        </form>
      )}
      {err && <p className="error">{err}</p>}
      <p>
        <Link to="/forgot">Forgot your password?</Link>
      </p>
      <p>
        <a href="/public/find-clinic?zip=60601">Find a clinic near you</a> |{' '}
        <a href="/api/auth/redirect?next=https://example.test/">Visit our main website</a>
      </p>
    </section>
  );
}
