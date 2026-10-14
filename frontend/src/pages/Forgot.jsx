import React, { useState } from 'react';
import { api } from '../api.js';

export default function Forgot() {
  const [username, setUsername] = useState('');
  const [token, setToken] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  async function request(e) {
    e.preventDefault();
    setErr('');
    try {
      const r = await api('/api/auth/forgot-password', { method: 'POST', body: { username } });
      setMsg(r.message);
    } catch (ex) {
      setErr(ex.message);
    }
  }

  async function reset(e) {
    e.preventDefault();
    setErr('');
    try {
      const r = await api('/api/auth/reset-password', { method: 'POST', body: { token, newPassword } });
      setMsg(r.message);
    } catch (ex) {
      setErr(ex.message);
    }
  }

  return (
    <section className="card narrow">
      <h2>Reset your password</h2>
      <form onSubmit={request}>
        <label>
          Username
          <input name="username" value={username} onChange={(e) => setUsername(e.target.value)} />
        </label>
        <button type="submit">Send reset link</button>
      </form>
      <h3>Have a reset token?</h3>
      <form onSubmit={reset}>
        <label>
          Token
          <input name="token" value={token} onChange={(e) => setToken(e.target.value)} />
        </label>
        <label>
          New password
          <input name="newPassword" type="password" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} />
        </label>
        <button type="submit">Set new password</button>
      </form>
      {msg && <p className="ok">{msg}</p>}
      {err && <p className="error">{err}</p>}
    </section>
  );
}
