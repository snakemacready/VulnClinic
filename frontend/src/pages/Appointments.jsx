import React, { useEffect, useState } from 'react';
import { api } from '../api.js';
import { useUser, isStaff } from '../ctx.js';

export default function Appointments() {
  const { user } = useUser();
  const [rows, setRows] = useState([]);
  const [form, setForm] = useState({ patientId: '', doctorId: '', startTime: '', reason: '' });
  const [err, setErr] = useState('');

  function load() {
    api('/api/appointments')
      .then(setRows)
      .catch((ex) => setErr(ex.message));
  }

  useEffect(load, []);

  async function create(e) {
    e.preventDefault();
    setErr('');
    try {
      await api('/api/appointments', {
        method: 'POST',
        body: {
          patientId: form.patientId ? Number(form.patientId) : null,
          doctorId: form.doctorId ? Number(form.doctorId) : null,
          startTime: form.startTime,
          reason: form.reason,
        },
      });
      setForm({ patientId: '', doctorId: '', startTime: '', reason: '' });
      load();
    } catch (ex) {
      setErr(ex.message);
    }
  }

  async function reschedule(a) {
    const startTime = window.prompt('New start time (YYYY-MM-DDTHH:MM)', a.startTime);
    if (!startTime) return;
    try {
      await api(`/api/appointments/${a.id}`, { method: 'PUT', body: { startTime } });
      load();
    } catch (ex) {
      setErr(ex.message);
    }
  }

  async function cancel(a) {
    try {
      await api(`/api/appointments/${a.id}`, { method: 'DELETE' });
      load();
    } catch (ex) {
      setErr(ex.message);
    }
  }

  return (
    <section>
      <h2>Appointments</h2>
      <form onSubmit={create} className="card">
        <h3>Book an appointment</h3>
        {isStaff(user) && (
          <input name="patientId" placeholder="Patient id" value={form.patientId} onChange={(e) => setForm({ ...form, patientId: e.target.value })} />
        )}
        <input name="doctorId" placeholder="Doctor user id" value={form.doctorId} onChange={(e) => setForm({ ...form, doctorId: e.target.value })} />
        <input name="startTime" placeholder="2026-12-01T09:30" value={form.startTime} onChange={(e) => setForm({ ...form, startTime: e.target.value })} />
        <input name="reason" placeholder="Reason" value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} />
        <button type="submit">Book</button>
      </form>
      {err && <p className="error">{err}</p>}
      <table>
        <thead>
          <tr>
            <th>Id</th>
            <th>Patient</th>
            <th>Doctor</th>
            <th>Start</th>
            <th>Reason</th>
            <th>Status</th>
            <th />
          </tr>
        </thead>
        <tbody>
          {rows.map((a) => (
            <tr key={a.id}>
              <td>{a.id}</td>
              <td>{a.patientId}</td>
              <td>{a.doctorId}</td>
              <td>{a.startTime}</td>
              <td>{a.reason}</td>
              <td>{a.status}</td>
              <td>
                <button onClick={() => reschedule(a)}>Reschedule</button>
                <button onClick={() => cancel(a)}>Cancel</button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}
