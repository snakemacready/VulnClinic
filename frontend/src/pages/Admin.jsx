import React, { useEffect, useState } from 'react';
import { api } from '../api.js';

export default function Admin() {
  const [users, setUsers] = useState([]);
  const [log, setLog] = useState([]);
  const [err, setErr] = useState('');

  useEffect(() => {
    api('/api/admin/users')
      .then(setUsers)
      .catch((ex) => setErr(ex.message));
    api('/api/admin/audit-log')
      .then(setLog)
      .catch((ex) => setErr(ex.message));
  }, []);

  return (
    <section>
      <h2>Administration</h2>
      {err && <p className="error">{err}</p>}
      <h3>Users</h3>
      <table>
        <thead>
          <tr>
            <th>Id</th>
            <th>Username</th>
            <th>Name</th>
            <th>Role</th>
            <th>MFA</th>
          </tr>
        </thead>
        <tbody>
          {users.map((u) => (
            <tr key={u.id}>
              <td>{u.id}</td>
              <td>{u.username}</td>
              <td>{u.fullName}</td>
              <td>{u.role}</td>
              <td>{String(u.mfaEnabled)}</td>
            </tr>
          ))}
        </tbody>
      </table>
      <h3>Audit log</h3>
      <pre className="card">{log.join('\n')}</pre>
    </section>
  );
}
