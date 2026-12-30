import { allowed, razorpay } from '../_razorpay.js'
export default async function handler(req: any, res: any) {
  if (!allowed(req, res, 'POST')) return
  const amount = req.body?.amountPaise
  if (!Number.isInteger(amount) || amount < 100) return res.status(400).json({ error: 'amount' })
  try {
    const link = await razorpay('payment_links', { amount, currency: 'INR', expire_by: Math.floor(Date.now() / 1000) + 30 * 60, description: 'UPIdefender demo sale' })
    res.status(201).json({ id: link.id, url: link.short_url })
  } catch (e) { res.status(502).json({ error: 'gateway', detail: (e as Error).message }) }
}
