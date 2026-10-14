import React, { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { api } from '../api.js';
import { useUser } from '../ctx.js';

export default function PatientDetail() {
  const { id } = useParams();
  const { user } = useUser();
  const [patient, setPatient] = useState(null);
  const [labs, setLabs] = useState([]);
  const [rx, setRx] = useState([]);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  async function load() {
    setErr('');
    try {
      setPatient(await api(`/api/patients/${id}`));
      setLabs(await api(`/api/patients/${id}/lab-results`));
      setRx(await api(`/api/prescriptions?patientId=${id}`));
    } catch (ex) {
      setErr(ex.message);
    }
  }

  useEffect(() => {
    load();
  }, [id]);

  async function act(path) {
    setMsg('');
    setErr('');
    try {
      await api(path, { method: 'POST' });
      setMsg('Done');
      await load();
    } catch (ex) {
      setErr(ex.message);
    }
  }

  if (err && !patient) return <p className="error">{err}</p>;
  if (!patient) return <p>Loading...</p>;

  const isDoctor = user.role === 'DOCTOR';
  const canDispense = user.role === 'NURSE' || isDoctor;

  return (
    <section>
      <h2>
        {patient.firstName} {patient.lastName} <small>{patient.mrn}</small>
      </h2>
      <div className="card">
        <p>
          DOB {patient.dob} | SSN {patient.ssn} | {patient.phone} | {patient.email}
        </p>
        <p>{patient.address}</p>
        <p>
          Insurance {patient.insuranceId} | Department {patient.department} | Allergies: {patient.allergies}
        </p>
        <p>{patient.notes}</p>
      </div>
      {msg && <p className="ok">{msg}</p>}
      {err && <p className="error">{err}</p>}

      <h3>Prescriptions</h3>
      <table>
        <thead>
          <tr>
            <th>Drug</th>
            <th>Dosage</th>
            <th>Status</th>
            <th>Refills left</th>
            <th />
          </tr>
        </thead>
        <tbody>
          {rx.map((p) => (
            <tr key={p.id}>
              <td>{p.drug}</td>
              <td>{p.dosage}</td>
              <td>{p.status}</td>
              <td>{p.refillsRemaining}</td>
              <td>
                {user.role === 'PATIENT' && (
                  <button onClick={() => act(`/api/prescriptions/${p.id}/request-refill`)}>Request refill</button>
                )}
                {isDoctor && (
                  <>
                    <button onClick={() => act(`/api/prescriptions/${p.id}/approve`)}>Approve</button>
                    <button onClick={() => act(`/api/prescriptions/${p.id}/deny`)}>Deny</button>
                  </>
                )}
                {canDispense && <button onClick={() => act(`/api/prescriptions/${p.id}/dispense`)}>Dispense</button>}
              </td>
            </tr>
          ))}
        </tbody>
      </table>

      <h3>Lab results</h3>
      <table>
        <thead>
          <tr>
            <th>Test</th>
            <th>Result</th>
            <th>Status</th>
            <th />
          </tr>
        </thead>
        <tbody>
          {labs.map((l) => (
            <tr key={l.id}>
              <td>{l.testName}</td>
              <td>
                {l.resultValue} {l.units}
              </td>
              <td>{l.status}</td>
              <td>
                {isDoctor && l.status !== 'RELEASED' && (
                  <button onClick={() => act(`/api/lab-results/${l.id}/release`)}>Release to patient</button>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}
