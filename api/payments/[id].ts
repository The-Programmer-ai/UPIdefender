import { allowed, razorpay } from '../_razorpay.js'
export default async function handler(req: any, res: any) {
  if (!allowed(req, res, 'GET')) return
  const id = String(req.query.id)
  if (!/^plink_[A-Za-z0-9]+$/.test(id)) return res.status(400).json({ error: 'id' })
  try {
    const link = await razorpay('payment_links/' + id)
    const status = link.status === 'paid' ? 'paid' : ['expired', 'cancelled'].includes(link.status) ? 'expired' : 'pending'
    res.status(200).json({ status, amountPaise: link.amount })
  } catch { res.status(502).json({ error: 'gateway' }) }
}
