const BASE = import.meta.env?.VITE_API_URL ?? 'http://localhost:8080'

export class ApiError extends Error {
  constructor(status, message) {
    super(message)
    this.status = status
  }
}

export async function request(path, { method = 'GET', token, body, raw = false } = {}, fetchImpl = fetch) {
  const headers = {}
  if (token) headers.Authorization = `Bearer ${token}`
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  const res = await fetchImpl(`${BASE}${path}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  })
  if (!res.ok) {
    let msg = `Request failed (${res.status})`
    try {
      const data = await res.json()
      if (data?.error) msg = data.error
    } catch { /* non-JSON error body */ }
    throw new ApiError(res.status, msg)
  }
  return raw ? res : res.json()
}

export const api = {
  register: (b) => request('/api/auth/register', { method: 'POST', body: b }),
  login: (b) => request('/api/auth/login', { method: 'POST', body: b }),
  createPackage: (token, b) => request('/api/packages', { method: 'POST', token, body: b }),
  listPackages: (token) => request('/api/packages', { token }),
  qrBlobUrl: async (token, id) => {
    const res = await request(`/api/packages/${id}/qr`, { token, raw: true })
    return URL.createObjectURL(await res.blob())
  },
  scan: (token, qrPayload) => request('/api/scans', { method: 'POST', token, body: { qrPayload } }),
  audit: (token) => request('/api/audit', { token }),
}

export const REASON_TEXT = {
  OK: 'Signature and package data match.',
  MALFORMED_QR: 'This is not a valid package QR code.',
  SIGNATURE_INVALID: 'The QR signature is forged or was altered.',
  PACKAGE_NOT_FOUND: 'No such package was ever issued.',
  HASH_MISMATCH: 'Package data no longer matches what was signed.',
}

export const reasonText = (r) => REASON_TEXT[r] ?? r
