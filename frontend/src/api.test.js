import { describe, expect, it, vi } from 'vitest'
import { ApiError, reasonText, request } from './api.js'

const fakeFetch = (status, body) =>
  vi.fn().mockResolvedValue({ ok: status < 400, status, json: async () => body })

describe('request', () => {
  it('sends bearer token and JSON body', async () => {
    const f = fakeFetch(200, { ok: 1 })
    await request('/x', { method: 'POST', token: 't', body: { a: 1 } }, f)
    const [, init] = f.mock.calls[0]
    expect(init.headers.Authorization).toBe('Bearer t')
    expect(init.headers['Content-Type']).toBe('application/json')
    expect(init.body).toBe('{"a":1}')
  })

  it('throws ApiError carrying the server message', async () => {
    const f = fakeFetch(409, { error: 'Username already taken' })
    await expect(request('/x', {}, f)).rejects.toMatchObject({ status: 409, message: 'Username already taken' })
    await expect(request('/x', {}, f)).rejects.toBeInstanceOf(ApiError)
  })

  it('falls back to a generic message for non-JSON errors', async () => {
    const f = vi.fn().mockResolvedValue({ ok: false, status: 500, json: async () => { throw new Error('x') } })
    await expect(request('/x', {}, f)).rejects.toMatchObject({ message: 'Request failed (500)' })
  })
})

describe('reasonText', () => {
  it('maps known codes and passes unknown through', () => {
    expect(reasonText('HASH_MISMATCH')).toMatch(/no longer matches/)
    expect(reasonText('SOMETHING_NEW')).toBe('SOMETHING_NEW')
  })
})
