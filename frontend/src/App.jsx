import React, { useEffect, useState } from 'react';
import { Link, Navigate, Route, Routes, useNavigate } from 'react-router-dom';
import { api, getToken, setToken } from './api.js';
import { UserCtx, isStaff } from './ctx.js';
import Login from './pages/Login.jsx';
import Forgot from './pages/Forgot.jsx';
import Home from './pages/Home.jsx';
import Patients from './pages/Patients.jsx';
import PatientDetail from './pages/PatientDetail.jsx';
import Appointments from './pages/Appointments.jsx';
import Messages from './pages/Messages.jsx';
import Billing from './pages/Billing.jsx';
import Documents from './pages/Documents.jsx';
import Admin from './pages/Admin.jsx';
import Profile from './pages/Profile.jsx';

export default function App() {
  const [user, setUser] = useState(null);
  const [ready, setReady] = useState(false);
  const nav = useNavigate();

  useEffect(() => {
    if (!getToken()) {
      setReady(true);
      return;
    }
    api('/api/users/me')
      .then(setUser)
      .catch(() => setToken(null))
      .finally(() => setReady(true));
  }, []);

  function logout() {
    setToken(null);
    setUser(null);
    nav('/login');
  }

  if (!ready) return <p className="pad">Loading...</p>;

  return (
    <UserCtx.Provider value={{ user, setUser }}>
      <div className="banner">INTENTIONALLY VULNERABLE TEST APPLICATION. SYNTHETIC DATA ONLY.</div>
      <header className="nav">
        <strong>VulnClinic</strong>
        {user && (
          <nav>
            <Link to="/">Home</Link>
            {isStaff(user) && <Link to="/patients">Patients</Link>}
            {user.role === 'PATIENT' && user.patientId && <Link to={`/patients/${user.patientId}`}>My record</Link>}
            <Link to="/appointments">Appointments</Link>
            <Link to="/messages">Messages</Link>
            <Link to="/billing">Billing</Link>
            <Link to="/documents">Documents</Link>
            {user.role === 'ADMIN' && <Link to="/admin">Admin</Link>}
            <Link to="/profile">Profile</Link>
          </nav>
        )}
        <span className="grow" />
        {user ? (
          <span>
            {user.fullName} ({user.role}) <button onClick={logout}>Log out</button>
          </span>
        ) : (
          <Link to="/login">Log in</Link>
        )}
      </header>
      <main className="pad">
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/forgot" element={<Forgot />} />
          <Route path="/" element={user ? <Home /> : <Navigate to="/login" />} />
          <Route path="/patients" element={user ? <Patients /> : <Navigate to="/login" />} />
          <Route path="/patients/:id" element={user ? <PatientDetail /> : <Navigate to="/login" />} />
          <Route path="/appointments" element={user ? <Appointments /> : <Navigate to="/login" />} />
          <Route path="/messages" element={user ? <Messages /> : <Navigate to="/login" />} />
          <Route path="/billing" element={user ? <Billing /> : <Navigate to="/login" />} />
          <Route path="/documents" element={user ? <Documents /> : <Navigate to="/login" />} />
          <Route path="/admin" element={user ? <Admin /> : <Navigate to="/login" />} />
          <Route path="/profile" element={user ? <Profile /> : <Navigate to="/login" />} />
        </Routes>
      </main>
    </UserCtx.Provider>
  );
}
