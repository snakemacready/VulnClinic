import React, { useEffect, useState } from 'react';
import { api, download } from '../api.js';
import { useUser } from '../ctx.js';

const SAMPLE_XML = `<?xml version="1.0" encoding="UTF-8"?>
<ClinicalDocument>
  <patient>
    <mrn>MRN100001</mrn>
    <name>Alice Hartwell</name>
  </patient>
  <note>Imported discharge summary (synthetic).</note>
</ClinicalDocument>`;

export default function Documents() {
  const { user } = useUser();
  const [docs, setDocs] = useState([]);
  const [url, setUrl] = useState('');
  const [file, setFile] = useState('welcome.txt');
  const [xml, setXml] = useState(SAMPLE_XML);
  const [result, setResult] = useState('');
  const [err, setErr] = useState('');
  const canImport = ['NURSE', 'DOCTOR', 'ADMIN'].includes(user.role);

  useEffect(() => {
    api('/api/documents')
      .then(setDocs)
      .catch((ex) => setErr(ex.message));
  }, []);

  async function run(fn) {
    setErr('');
    setResult('');
    try {
      const r = await fn();
      setResult(JSON.stringify(r, null, 2));
    } catch (ex) {
      setErr(ex.message);
    }
  }

  return (
    <section>
      <h2>Documents</h2>
      {err && <p className="error">{err}</p>}
      <table>
        <thead>
          <tr>
            <th>Id</th>
            <th>Patient</th>
            <th>Title</th>
            <th />
          </tr>
        </thead>
        <tbody>
          {docs.map((d) => (
            <tr key={d.id}>
              <td>{d.id}</td>
              <td>{d.patientId}</td>
              <td>{d.title}</td>
              <td>
                <button onClick={() => download(`/api/documents/${d.id}/download`, d.filename).catch((ex) => setErr(ex.message))}>
                  Download
                </button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>

      <div className="card">
        <h3>Download a file by name</h3>
        <input name="file" value={file} onChange={(e) => setFile(e.target.value)} />
        <button onClick={() => download(`/api/documents/download?file=${encodeURIComponent(file)}`, file).catch((ex) => setErr(ex.message))}>
          Download
        </button>
        <p>
          <a href="/files/">Browse public files</a>
        </p>
      </div>

      {canImport && (
        <>
          <div className="card">
            <h3>Import a document from a URL</h3>
            <input name="url" size={50} placeholder="https://records.partner.example.test/doc.pdf" value={url} onChange={(e) => setUrl(e.target.value)} />
            <button onClick={() => run(() => api('/api/documents/import-url', { method: 'POST', body: { url } }))}>Import</button>
            <button onClick={() => run(() => api('/api/documents/import-partner', { method: 'POST', body: { url } }))}>
              Partner import
            </button>
          </div>
          <div className="card">
            <h3>Import an HL7/CDA XML document</h3>
            <textarea name="xml" rows={10} value={xml} onChange={(e) => setXml(e.target.value)} />
            <button onClick={() => run(() => api('/api/documents/hl7-import', { method: 'POST', body: xml, raw: 'application/xml' }))}>Import</button>
            <button onClick={() => run(() => api('/api/documents/hl7-validate', { method: 'POST', body: xml, raw: 'application/xml' }))}>
              Validate
            </button>
          </div>
        </>
      )}
      {result && <pre className="card">{result}</pre>}
    </section>
  );
}
