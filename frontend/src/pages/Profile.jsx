import React, { useState } from 'react';
import { api } from '../api.js';
import { useUser } from '../ctx.js';

export default function Profile() {
  const { user, setUser } = useUser();
  const [fullName, setFullName] = useState(user.fullName || '');
  const [email, setEmail] = useState(user.email || '');
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  async function saveProfile(e) {
    e.preventDefault();
    setMsg('');
    setErr('');
    try {
      setUser(await api('/api/users/me', { method: 'PUT', body: { fullName, email } }));
      setMsg('Profile saved');
    } catch (ex) {
      setErr(ex.message);
    }
  }

  async function changePassword(e) {
    e.preventDefault();
    setMsg('');
    setErr('');
    try {
      const r = await api('/api/auth/change-password', { method: 'POST', body: { currentPassword, newPassword } });
      setMsg(r.message);
      setCurrentPassword('');
      setNewPassword('');
    } catch (ex) {
      setErr(ex.message);
    }
  }

  return (
    <section>
      <h2>My profile</h2>
      <p>
        Username <code>{user.username}</code> | Role <code>{user.role}</code>
      </p>
      {msg && <p className="ok">{msg}</p>}
      {err && <p className="error">{err}</p>}
      <form onSubmit={saveProfile} className="card">
        <h3>Contact details</h3>
        <label>
          Full name
          <input name="fullName" value={fullName} onChange={(e) => setFullName(e.target.value)} />
        </label>
        <label>
          Email
          <input name="email" value={email} onChange={(e) => setEmail(e.target.value)} />
        </label>
        <button type="submit">Save</button>
      </form>
      <form onSubmit={changePassword} className="card">
        <h3>Change password</h3>
        <label>
          Current password
          <input name="currentPassword" type="password" value={currentPassword} onChange={(e) => setCurrentPassword(e.target.value)} />
        </label>
        <label>
          New password
          <input name="newPassword" type="password" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} />
        </label>
        <button type="submit">Change password</button>
      </form>
      <form method="post" action="/api/legacy/update-email" className="card">
        <h3>Legacy: update email address</h3>
        <input name="email" placeholder="new email" />
        <button type="submit">Update</button>
      </form>
    </section>
  );
}
