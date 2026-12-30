import { test, expect, vi, beforeEach } from 'vitest'
import create from '../api/payments/index'
import status from '../api/payments/[id]'
const call = async (h: any, req: any) => {
  const out: any = {}
  const res = { status(c: number) { out.code = c; return res }, json(b: unknown) { out.body = b } }
  await h({ headers: { 'x-demo-passcode': 'pw' }, ...req }, res)
  return out
}
const post = (amountPaise: number) => ({ method: 'POST', body: { amountPaise } })
const reply = (body: object) => vi.fn(async () => new Response(JSON.stringify(body)))
beforeEach(() => Object.assign(process.env, { RAZORPAY_KEY_ID: 'rzp_test_x', RAZORPAY_KEY_SECRET: 's', DEMO_PASSCODE: 'pw' }))
test('guards', async () => {
  const f = reply({}); vi.stubGlobal('fetch', f)
  expect((await call(create, { ...post(500), headers: {} })).code).toBe(401)
  process.env.RAZORPAY_KEY_ID = 'rzp_live_x'
  expect((await call(create, post(500))).code).toBe(500)
  expect(f).not.toHaveBeenCalled()
})
test('bad amounts and ids', async () => {
  for (const n of [0, -100, 99.5]) expect((await call(create, post(n))).code).toBe(400)
  expect((await call(status, { method: 'GET', query: { id: '../x' } })).code).toBe(400)
})
test('status mapping', async () => {
  for (const [from, to] of [['paid', 'paid'], ['expired', 'expired'], ['cancelled', 'expired'], ['created', 'pending']]) {
    vi.stubGlobal('fetch', reply({ status: from, amount: 500 }))
    expect((await call(status, { method: 'GET', query: { id: 'plink_A1' } })).body).toEqual({ status: to, amountPaise: 500 })
  }
})
test('unreachable', async () => {
  vi.stubGlobal('fetch', vi.fn(async () => { throw new Error('down') }))
  expect((await call(create, post(500))).code).toBe(502)
})
test('shows why Razorpay refused, and leaves room for a slow clock', async () => {
  const f = vi.fn(async (_url: string, _init: any) => new Response('{"error":{"description":"why it failed"}}', { status: 400 }))
  vi.stubGlobal('fetch', f)
  const out = await call(create, post(500))
  expect(out.body.detail).toBe('razorpay 400: why it failed')
  expect(JSON.parse(f.mock.calls[0][1].body).expire_by - Date.now() / 1000).toBeGreaterThan(25 * 60)
})
