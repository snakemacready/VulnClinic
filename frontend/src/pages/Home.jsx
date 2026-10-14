import React from 'react';
import { Link } from 'react-router-dom';
import { useUser, isStaff } from '../ctx.js';

export default function Home() {
  const { user } = useUser();
  return (
    <section className="card">
      <h2>Welcome, {user.fullName}</h2>
      <p>
        Signed in as <code>{user.username}</code> with role <code>{user.role}</code>.
        {user.mfaEnabled && !user.mfaVerified && <span className="error"> Second factor not completed.</span>}
      </p>
      <ul>
        {isStaff(user) && (
          <li>
            <Link to="/patients">Search patients</Link>
          </li>
        )}
        {user.role === 'PATIENT' && user.patientId && (
          <li>
            <Link to={`/patients/${user.patientId}`}>View my health record</Link>
          </li>
        )}
        <li>
          <Link to="/appointments">Appointments</Link>
        </li>
        <li>
          <Link to="/messages">Secure messages</Link>
        </li>
        <li>
          <Link to="/billing">Billing</Link>
        </li>
        <li>
          <Link to="/documents">Documents</Link>
        </li>
      </ul>
    </section>
  );
}
