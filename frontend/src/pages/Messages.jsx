import React, { useEffect, useState } from 'react';
import { api } from '../api.js';
import { useUser, isStaff } from '../ctx.js';

export default function Messages() {
  const { user } = useUser();
  const [rows, setRows] = useState([]);
  const [form, setForm] = useState({ patientId: '', subject: '', body: '' });
  const [err, setErr] = useState('');

  function load() {
    api('/api/messages')
      .then(setRows)
      .catch((ex) => setErr(ex.message));
  }

  useEffect(load, []);

  async function send(e) {
    e.preventDefault();
    setErr('');
    try {
      await api('/api/messages', {
        method: 'POST',
        body: { patientId: form.patientId ? Number(form.patientId) : null, subject: form.subject, body: form.body },
      });
      setForm({ patientId: '', subject: '', body: '' });
      load();
    } catch (ex) {
      setErr(ex.message);
    }
  }

  return (
    <section>
      <h2>Secure messages</h2>
      <form onSubmit={send} className="card">
        <h3>New message</h3>
        {isStaff(user) && (
          <input name="patientId" placeholder="Patient id" value={form.patientId} onChange={(e) => setForm({ ...form, patientId: e.target.value })} />
        )}
        <input name="subject" placeholder="Subject" value={form.subject} onChange={(e) => setForm({ ...form, subject: e.target.value })} />
        <textarea name="body" rows={4} placeholder="Message (basic HTML formatting supported)" value={form.body} onChange={(e) => setForm({ ...form, body: e.target.value })} />
        <button type="submit">Send</button>
      </form>
      {err && <p className="error">{err}</p>}
      {rows.map((m) => (
        <article key={m.id} className="card">
          <h3>{m.subject}</h3>
          <small>
            #{m.id} | patient {m.patientId} | from user {m.senderId} | {m.createdAt}
          </small>
          <div dangerouslySetInnerHTML={{ __html: m.body }} />
        </article>
      ))}
    </section>
  );
}
