import { useState } from 'react'
import { api } from '../api.js'

export default function AuthForm({ onAuth }) {
  const [mode, setMode] = useState('login')
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [role, setRole] = useState('CUSTOMER')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(e) {
    e.preventDefault()
    setError(''); setBusy(true)
    try {
      const res = mode === 'login'
        ? await api.login({ username, password })
        : await api.register({ username, password, role })
      onAuth({ token: res.token, username: res.username, role: res.role })
    } catch (err) {
      setError(err.message)
    } finally { setBusy(false) }
  }

  return (
    <div className="card auth">
      <h1>Package Verify</h1>
      <p className="muted">Tamper-proof package verification</p>
      <form onSubmit={submit}>
        <label>Username<input value={username} onChange={(e) => setUsername(e.target.value)} required minLength={3} autoComplete="username" /></label>
        <label>Password<input type="password" value={password} onChange={(e) => setPassword(e.target.value)} required minLength={8}
          autoComplete={mode === 'login' ? 'current-password' : 'new-password'} /></label>
        {mode === 'register' && (
          <label>Role
            <select value={role} onChange={(e) => setRole(e.target.value)}>
              <option value="SELLER">Seller</option>
              <option value="DELIVERY_AGENT">Delivery agent</option>
              <option value="CUSTOMER">Customer</option>
            </select>
          </label>
        )}
        {error && <p className="error" role="alert">{error}</p>}
        <button type="submit" disabled={busy}>{mode === 'login' ? 'Sign in' : 'Create account'}</button>
      </form>
      <button className="link" onClick={() => { setMode(mode === 'login' ? 'register' : 'login'); setError('') }}>
        {mode === 'login' ? 'Need an account? Register' : 'Have an account? Sign in'}
      </button>
    </div>
  )
}
