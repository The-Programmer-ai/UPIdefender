export type Status = 'pending' | 'paid' | 'expired' | 'error'
export function toPaise(input: string): number | null {
  if (!/^\d{1,7}(\.\d{1,2})?$/.test(input.trim())) return null
  const paise = Math.round(Number(input) * 100)
  return paise >= 100 ? paise : null
}
export async function createPayment(amountPaise: number, pass: string): Promise<{ id: string; url: string }> {
  const r = await fetch('/api/payments', { method: 'POST', headers: { 'content-type': 'application/json', 'x-demo-passcode': pass }, body: JSON.stringify({ amountPaise }) })
  if (!r.ok) {
    const { detail = '' } = await r.json().catch(() => ({}))
    throw new Error(`${r.status} ${detail}`.trim())
  }
  return r.json()
}
export function watchPayment(id: string, pass: string, onStatus: (s: Status) => void): () => void {
  let stopped = false, timer: ReturnType<typeof setTimeout> | undefined
  async function check() {
    let status: Status = 'error'
    try {
      const r = await fetch('/api/payments/' + id, { headers: { 'x-demo-passcode': pass }, cache: 'no-store' })
      if (r.ok) status = (await r.json()).status
    } catch { /* stays error */ }
    if (stopped) return
    onStatus(status)
    if (status === 'pending' || status === 'error') timer = setTimeout(check, 3000)
  }
  check()
  return () => { stopped = true; clearTimeout(timer) }
}
