import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { useUser, isStaff } from '../ctx.js';

export default function Patients() {
  const { user } = useUser();
  const [rows, setRows] = useState([]);
  const [name, setName] = useState('');
  const [dob, setDob] = useState('');
  const [mrn, setMrn] = useState('');
  const [err, setErr] = useState('');

  function load(path) {
    setErr('');
    api(path).then(setRows).catch((ex) => setErr(ex.message));
  }

  useEffect(() => {
    if (isStaff(user)) load('/api/patients?page=0&size=20');
  }, []);

  if (!isStaff(user)) return <p>Staff only.</p>;

  function search(e) {
    e.preventDefault();
    const q = new URLSearchParams({ name });
    if (dob) q.set('dob', dob);
    load('/api/patients/search?' + q.toString());
  }

  function searchMrn(e) {
    e.preventDefault();
    load('/api/patients/search-by-mrn?mrn=' + encodeURIComponent(mrn));
  }

  return (
    <section>
      <h2>Patients</h2>
      <div className="row">
        <form onSubmit={search} className="card">
          <h3>Search by last name</h3>
          <input name="name" placeholder="Last name" value={name} onChange={(e) => setName(e.target.value)} />
          <input name="dob" placeholder="DOB (YYYY-MM-DD)" value={dob} onChange={(e) => setDob(e.target.value)} />
          <button type="submit">Search</button>
        </form>
        <form onSubmit={searchMrn} className="card">
          <h3>Search by MRN</h3>
          <input name="mrn" placeholder="MRN000000" value={mrn} onChange={(e) => setMrn(e.target.value)} />
          <button type="submit">Search</button>
        </form>
      </div>
      {err && <p className="error">{err}</p>}
      <table>
        <thead>
          <tr>
            <th>MRN</th>
            <th>Name</th>
            <th>DOB</th>
            <th>SSN</th>
            <th>Department</th>
            <th />
          </tr>
        </thead>
        <tbody>
          {rows.map((p) => (
            <tr key={p.id}>
              <td>{p.mrn}</td>
              <td>
                {p.firstName} {p.lastName}
              </td>
              <td>{p.dob}</td>
              <td>{p.ssn}</td>
              <td>{p.department}</td>
              <td>
                <Link to={`/patients/${p.id}`}>Open chart</Link>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}
