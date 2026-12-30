export function allowed(req: any, res: any, method: string): boolean {
  const { RAZORPAY_KEY_ID: id, RAZORPAY_KEY_SECRET: secret, DEMO_PASSCODE: pass } = process.env
  const fail = (code: number, error: string) => { res.status(code).json({ error }); return false }
  if (req.method !== method) return fail(405, 'method')
  const missing = [!id?.startsWith('rzp_test_') && 'RAZORPAY_KEY_ID (rzp_test_...)', !secret && 'RAZORPAY_KEY_SECRET', !pass && 'DEMO_PASSCODE'].filter(Boolean)
  if (missing.length) { res.status(500).json({ error: 'setup', detail: missing.join(', ') }); return false }
  if (req.headers['x-demo-passcode'] !== pass) return fail(401, 'passcode')
  return true
}
export async function razorpay(path: string, body?: object): Promise<any> {
  const auth = Buffer.from(`${process.env.RAZORPAY_KEY_ID}:${process.env.RAZORPAY_KEY_SECRET}`).toString('base64')
  const r = await fetch('https://api.razorpay.com/v1/' + path, {
    method: body ? 'POST' : 'GET',
    headers: { authorization: 'Basic ' + auth, 'content-type': 'application/json' },
    body: body && JSON.stringify(body), signal: AbortSignal.timeout(8000)
  })
  if (!r.ok) {
    const info = await r.json().catch(() => null)
    throw new Error(`razorpay ${r.status}: ${info?.error?.description ?? 'no reason given'}`)
  }
  return r.json()
}
