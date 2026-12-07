// End-to-end smoke test against a RUNNING backend + MongoDB.  Usage: node scripts/smoke.mjs [baseUrl]
const BASE = process.argv[2] ?? 'http://localhost:8080'
const suffix = Date.now().toString(36)
let failures = 0

function check(name, cond, extra = '') {
  console.log(`${cond ? 'PASS' : 'FAIL'}  ${name}${cond ? '' : '  ' + extra}`)
  if (!cond) failures++
}
async function call(path, { method = 'GET', token, body } = {}) {
  const res = await fetch(BASE + path, {
    method,
    headers: { ...(token && { Authorization: `Bearer ${token}` }), ...(body && { 'Content-Type': 'application/json' }) },
    body: body && JSON.stringify(body),
  })
  return res
}
async function register(role) {
  const username = `${role.toLowerCase()}_${suffix}`
  const res = await call('/api/auth/register', { method: 'POST', body: { username, password: 'password123', role } })
  const data = await res.json()
  check(`register ${role}`, res.status === 201, JSON.stringify(data))
  return { username, token: data.token }
}

const seller = await register('SELLER')
const agent = await register('DELIVERY_AGENT')
const customer = await register('CUSTOMER')

const created = await call('/api/packages', { method: 'POST', token: seller.token,
  body: { productName: 'Insulin Pen', batchNumber: 'B-100', manufacturer: 'Acme Pharma', quantity: 12 } })
const pkg = await created.json()
check('seller creates signed package', created.status === 201 && pkg.qrPayload?.startsWith('DVS1.'))

const qr = await call(`/api/packages/${pkg.id}/qr`, { token: seller.token })
const png = new Uint8Array(await qr.arrayBuffer())
check('QR endpoint returns a PNG', qr.status === 200 && png[1] === 0x50 && png[2] === 0x4e && png[3] === 0x47)

check('unauthenticated request is 401', (await call('/api/packages')).status === 401)
check('customer cannot create packages (403)',
  (await call('/api/packages', { method: 'POST', token: customer.token, body: { productName: 'x', batchNumber: 'x', manufacturer: 'x', quantity: 1 } })).status === 403)
check('seller cannot scan (403)', (await call('/api/scans', { method: 'POST', token: seller.token, body: { qrPayload: pkg.qrPayload } })).status === 403)

const scan = async (who, payload) => (await call('/api/scans', { method: 'POST', token: who.token, body: { qrPayload: payload } })).json()

check('delivery agent scan is GENUINE', (await scan(agent, pkg.qrPayload)).verdict === 'GENUINE')
let list = await (await call('/api/packages', { token: seller.token })).json()
check('status becomes IN_TRANSIT', list[0].status === 'IN_TRANSIT', list[0].status)

check('customer scan is GENUINE', (await scan(customer, pkg.qrPayload)).verdict === 'GENUINE')
list = await (await call('/api/packages', { token: seller.token })).json()
check('status becomes DELIVERED', list[0].status === 'DELIVERED', list[0].status)

const [prefix, id, hash, sig] = pkg.qrPayload.split('.')
const forged = await scan(customer, [prefix, id, hash, sig.slice(0, -2) + (sig.endsWith('AA') ? 'BB' : 'AA')].join('.'))
check('edited signature is TAMPERED', forged.verdict === 'TAMPERED' && forged.reason === 'SIGNATURE_INVALID', JSON.stringify(forged))
const swapped = await scan(customer, [prefix, id, 'f'.repeat(64), sig].join('.'))
check('swapped hash is TAMPERED', swapped.verdict === 'TAMPERED', JSON.stringify(swapped))
check('garbage QR is TAMPERED', (await scan(customer, 'hello')).verdict === 'TAMPERED')

const sellerAudit = await (await call('/api/audit', { token: seller.token })).json()
check('seller audit shows the genuine scans of their package', sellerAudit.filter((e) => e.packageId === pkg.id).length >= 2, JSON.stringify(sellerAudit))
const custAudit = await (await call('/api/audit', { token: customer.token })).json()
check('customer audit logs every scan incl. failures', custAudit.length === 4 && custAudit.filter((e) => e.verdict === 'TAMPERED').length === 3, `got ${custAudit.length}`)

console.log(failures ? `\n${failures} check(s) FAILED` : '\nAll smoke checks passed')
process.exit(failures ? 1 : 0)
