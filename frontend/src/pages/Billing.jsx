import React, { useEffect, useState } from 'react';
import { api } from '../api.js';
import { useUser } from '../ctx.js';

const dollars = (cents) => (cents / 100).toFixed(2);

export default function Billing() {
  const { user } = useUser();
  const [invoices, setInvoices] = useState([]);
  const [refunds, setRefunds] = useState([]);
  const [pay, setPay] = useState({});
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const canApprove = user.role === 'BILLING' || user.role === 'ADMIN';

  async function load() {
    try {
      setInvoices(await api('/api/invoices'));
      if (canApprove) setRefunds(await api('/api/refunds'));
    } catch (ex) {
      setErr(ex.message);
    }
  }

  useEffect(() => {
    load();
  }, []);

  async function submitPay(inv) {
    setMsg('');
    setErr('');
    const f = pay[inv.id] || {};
    const codes = (f.codes || '').split(',').map((s) => s.trim()).filter(Boolean);
    const body = { discountCodes: codes };
    if (f.amount !== undefined && f.amount !== '') body.amountCents = Math.round(Number(f.amount) * 100);
    try {
      const r = await api(`/api/invoices/${inv.id}/pay`, { method: 'POST', body });
      setMsg(`Invoice ${inv.id}: due $${dollars(r.due)}, charged $${dollars(r.paid)}`);
      await load();
    } catch (ex) {
      setErr(ex.message);
    }
  }

  async function requestRefund(inv) {
    const amount = window.prompt('Refund amount in dollars', dollars(inv.paidCents));
    if (amount === null) return;
    try {
      await api(`/api/invoices/${inv.id}/refund-request`, {
        method: 'POST',
        body: { amountCents: Math.round(Number(amount) * 100), reason: 'Requested via portal' },
      });
      setMsg('Refund requested');
      await load();
    } catch (ex) {
      setErr(ex.message);
    }
  }

  async function approve(id) {
    try {
      await api(`/api/refunds/${id}/approve`, { method: 'POST' });
      await load();
    } catch (ex) {
      setErr(ex.message);
    }
  }

  const setField = (id, k, v) => setPay({ ...pay, [id]: { ...(pay[id] || {}), [k]: v } });

  return (
    <section>
      <h2>Billing</h2>
      {msg && <p className="ok">{msg}</p>}
      {err && <p className="error">{err}</p>}
      <table>
        <thead>
          <tr>
            <th>Id</th>
            <th>Patient</th>
            <th>Description</th>
            <th>Amount</th>
            <th>Paid</th>
            <th>Status</th>
            <th />
          </tr>
        </thead>
        <tbody>
          {invoices.map((i) => (
            <tr key={i.id}>
              <td>{i.id}</td>
              <td>{i.patientId}</td>
              <td>{i.description}</td>
              <td>${dollars(i.amountCents)}</td>
              <td>${dollars(i.paidCents)}</td>
              <td>{i.status}</td>
              <td>
                {i.status === 'UNPAID' ? (
                  <>
                    <input
                      name={`amount-${i.id}`}
                      placeholder={dollars(i.amountCents)}
                      size={8}
                      value={(pay[i.id] || {}).amount || ''}
                      onChange={(e) => setField(i.id, 'amount', e.target.value)}
                    />
                    <input
                      name={`codes-${i.id}`}
                      placeholder="discount codes"
                      size={14}
                      value={(pay[i.id] || {}).codes || ''}
                      onChange={(e) => setField(i.id, 'codes', e.target.value)}
                    />
                    <button onClick={() => submitPay(i)}>Pay</button>
                  </>
                ) : (
                  <button onClick={() => requestRefund(i)}>Request refund</button>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      {canApprove && (
        <>
          <h3>Refund requests</h3>
          <table>
            <thead>
              <tr>
                <th>Id</th>
                <th>Invoice</th>
                <th>Amount</th>
                <th>Requested by</th>
                <th>Approved by</th>
                <th>Status</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {refunds.map((r) => (
                <tr key={r.id}>
                  <td>{r.id}</td>
                  <td>{r.invoiceId}</td>
                  <td>${dollars(r.amountCents)}</td>
                  <td>{r.requestedBy}</td>
                  <td>{r.approvedBy}</td>
                  <td>{r.status}</td>
                  <td>{r.status === 'PENDING' && <button onClick={() => approve(r.id)}>Approve</button>}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </>
      )}
    </section>
  );
}
