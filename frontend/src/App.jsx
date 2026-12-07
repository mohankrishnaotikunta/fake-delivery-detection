import { useEffect, useState } from 'react'
import { api } from './api.js'
import AuthForm from './components/AuthForm.jsx'
import SellerPanel from './components/SellerPanel.jsx'
import ScanPanel from './components/ScanPanel.jsx'
import AuditLog from './components/AuditLog.jsx'

const KEY = 'pv-session'

export default function App() {
  const [session, setSession] = useState(() => {
    try { return JSON.parse(sessionStorage.getItem(KEY)) } catch { return null }
  })
  const [tab, setTab] = useState('main')

  useEffect(() => {
    if (session) sessionStorage.setItem(KEY, JSON.stringify(session))
    else sessionStorage.removeItem(KEY)
  }, [session])

  // Any 401 from the API means the token expired: drop the session.
  const onApiError = (e) => { if (e?.status === 401) setSession(null) }

  if (!session) return <AuthForm onAuth={setSession} />

  const { token, username, role } = session
  const mainLabel = role === 'SELLER' ? 'My packages' : 'Scan'
  return (
    <div className="app">
      <header>
        <h1>Package Verify</h1>
        <div className="who">
          <span className={`badge role-${role}`}>{role.replace('_', ' ')}</span> {username}
          <button className="link" onClick={() => setSession(null)}>Sign out</button>
        </div>
      </header>
      <nav>
        <button className={tab === 'main' ? 'active' : ''} onClick={() => setTab('main')}>{mainLabel}</button>
        <button className={tab === 'audit' ? 'active' : ''} onClick={() => setTab('audit')}>Audit log</button>
      </nav>
      <main>
        {tab === 'audit' ? <AuditLog token={token} onError={onApiError} />
          : role === 'SELLER' ? <SellerPanel token={token} onError={onApiError} />
          : <ScanPanel token={token} role={role} onError={onApiError} />}
      </main>
    </div>
  )
}
