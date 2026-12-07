import { useEffect, useState } from 'react'
import { api, reasonText } from '../api.js'

export default function AuditLog({ token, onError }) {
  const [events, setEvents] = useState(null)
  const [error, setError] = useState('')
  useEffect(() => { api.audit(token).then(setEvents).catch((e) => { onError(e); setError(e.message) }) }, [token, onError])

  if (error) return <p className="error">{error}</p>
  if (!events) return <p className="muted">Loading…</p>
  return (
    <section>
      <h2>Audit log</h2>
      {events.length === 0 ? <p className="muted">No scans recorded yet.</p> : (
        <table>
          <thead><tr><th>Time</th><th>Package</th><th>Scanner</th><th>Stage</th><th>Result</th></tr></thead>
          <tbody>
            {events.map((e) => (
              <tr key={e.id}>
                <td>{new Date(e.timestamp).toLocaleString()}</td>
                <td className="mono">{e.packageId ? e.packageId.slice(0, 8) : '—'}</td>
                <td>{e.scannedBy} <span className="muted">({e.scannerRole.replace('_', ' ')})</span></td>
                <td>{e.stage.replace('_', ' ')}</td>
                <td><span className={`badge v-${e.verdict}`} title={reasonText(e.reason)}>{e.verdict}</span></td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  )
}
