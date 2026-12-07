import { useEffect, useRef, useState } from 'react'
import { Html5Qrcode } from 'html5-qrcode'
import { api, reasonText } from '../api.js'

export default function ScanPanel({ token, role, onError }) {
  const [text, setText] = useState('')
  const [result, setResult] = useState(null)
  const [error, setError] = useState('')
  const [camera, setCamera] = useState(false)
  const scanner = useRef(null)
  const busy = useRef(false)

  async function verify(payload) {
    if (busy.current) return
    busy.current = true; setError('')
    try { setResult(await api.scan(token, payload)) }
    catch (e) { onError(e); setError(e.message) }
    finally { busy.current = false }
  }

  useEffect(() => {
    if (!camera) return
    const s = new Html5Qrcode('qr-reader')
    scanner.current = s
    s.start({ facingMode: 'environment' }, { fps: 10, qrbox: 240 },
      (decoded) => { setCamera(false); verify(decoded) }, () => {})
      .catch(() => { setError('Camera unavailable. Paste the QR text instead.'); setCamera(false) })
    return () => { s.isScanning ? s.stop().then(() => s.clear()).catch(() => {}) : s.clear() }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [camera])

  const stage = role === 'DELIVERY_AGENT' ? 'in transit' : 'on arrival'
  return (
    <section className="card">
      <h2>Verify a package ({stage})</h2>
      <p className="muted">Scan the QR code, or paste its text. Every scan is recorded in the audit log.</p>
      {camera ? <div id="qr-reader" /> : <button onClick={() => { setResult(null); setCamera(true) }}>Scan with camera</button>}
      <label>Or paste QR text
        <textarea rows={3} value={text} onChange={(e) => setText(e.target.value)} placeholder="DVS1...." />
      </label>
      <button disabled={!text.trim()} onClick={() => verify(text.trim())}>Verify</button>
      {error && <p className="error" role="alert">{error}</p>}
      {result && (
        <div className={`verdict ${result.verdict}`} role="status">
          <strong>{result.verdict === 'GENUINE' ? '✔ Genuine' : '✖ Tampered'}</strong>
          <span>{reasonText(result.reason)}</span>
        </div>
      )}
    </section>
  )
}
