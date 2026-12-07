import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'

function QrImage({ token, id }) {
  const [url, setUrl] = useState(null)
  useEffect(() => {
    let revoked = false, made
    api.qrBlobUrl(token, id).then((u) => { if (revoked) URL.revokeObjectURL(u); else { made = u; setUrl(u) } }).catch(() => {})
    return () => { revoked = true; if (made) URL.revokeObjectURL(made) }
  }, [token, id])
  return url ? <img src={url} alt="Package QR code" width="160" height="160" /> : <div className="qr-ph">QR…</div>
}

export default function SellerPanel({ token, onError }) {
  const [packages, setPackages] = useState([])
  const [form, setForm] = useState({ productName: '', batchNumber: '', manufacturer: '', quantity: 1 })
  const [error, setError] = useState('')

  const load = useCallback(() => api.listPackages(token).then(setPackages).catch((e) => { onError(e); setError(e.message) }), [token, onError])
  useEffect(() => { load() }, [load])

  async function create(e) {
    e.preventDefault(); setError('')
    try {
      await api.createPackage(token, { ...form, quantity: Number(form.quantity) })
      setForm({ productName: '', batchNumber: '', manufacturer: '', quantity: 1 })
      load()
    } catch (err) { onError(err); setError(err.message) }
  }
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })

  return (
    <>
      <section className="card">
        <h2>Sign a new package</h2>
        <form onSubmit={create} className="grid">
          <label>Product<input value={form.productName} onChange={set('productName')} required maxLength={120} /></label>
          <label>Batch no.<input value={form.batchNumber} onChange={set('batchNumber')} required maxLength={60} /></label>
          <label>Manufacturer<input value={form.manufacturer} onChange={set('manufacturer')} required maxLength={120} /></label>
          <label>Quantity<input type="number" min="1" max="100000" value={form.quantity} onChange={set('quantity')} required /></label>
          <button type="submit">Sign &amp; generate QR</button>
        </form>
        {error && <p className="error" role="alert">{error}</p>}
      </section>
      <section>
        <h2>Your packages</h2>
        {packages.length === 0 && <p className="muted">No packages yet.</p>}
        <div className="list">
          {packages.map((p) => (
            <article key={p.id} className="card pkg">
              <QrImage token={token} id={p.id} />
              <div>
                <h3>{p.productName}</h3>
                <p className="muted">Batch {p.batchNumber} · {p.manufacturer} · qty {p.quantity}</p>
                <span className={`badge status-${p.status}`}>{p.status.replace('_', ' ')}</span>
                <p className="mono">{p.id}</p>
                <details><summary>QR text (for testing)</summary><textarea readOnly value={p.qrPayload} rows={3} /></details>
              </div>
            </article>
          ))}
        </div>
      </section>
    </>
  )
}
