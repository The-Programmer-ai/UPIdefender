export type CheckId = 'amount' | 'time' | 'reference' | 'reused' | 'status'
export type ScanResult = { verdict: 'suspicious' | 'not_confirmed' | 'unreadable'; failed: CheckId[]; ref: string | null }
type Ctx = { saleId: string; amountPaise: number | null; now: Date; seen: Record<string, string> }
const months = 'jan feb mar apr may jun jul aug sep oct nov dec'.split(' ')

function dates(text: string): Date[] {
  const day = /(\d{1,2})\s+([A-Za-z]{3})[a-z]*,?\s+(\d{4})/.exec(text)
  const time = /(\d{1,2}):(\d{2})\s*([ap])\.?m/i.exec(text)
  if (!day || !time) return []
  const month = months.indexOf(day[2].toLowerCase())
  if (month < 0) return []
  const hour = (Number(time[1]) % 12) + (time[3].toLowerCase() === 'p' ? 12 : 0)
  return [new Date(Number(day[3]), month, Number(day[1]), hour, Number(time[2]))]
}

function amounts(text: string): number[] {
  const marked = [...text.matchAll(/(?:₹|\bRs\.?|\bINR)\s*([\d,]+(?:\.\d{1,2})?)/gi)]
  const alone = [...text.matchAll(/^\s*([\d,]{1,9}(?:\.\d{1,2})?)\s*$/gm)]
  return [...marked, ...alone].map(m => Math.round(Number(m[1].replace(/,/g, '')) * 100))
}

export function runChecks(text: string, { saleId, amountPaise, now, seen }: Ctx): ScanResult {
  if (text.trim().length < 20) return { verdict: 'unreadable', failed: [], ref: null }
  const ref = /(?:UTR|UPI\s*Ref|UPI\s*transaction\s*ID)[^\d]{0,20}(\d{12})(?!\d)/i.exec(text)?.[1] ?? null
  const failed: CheckId[] = []
  if (amountPaise !== null && !amounts(text).includes(amountPaise)) failed.push('amount')
  if (!dates(text).some(d => { const age = now.getTime() - d.getTime(); return age <= 600_000 && age >= -120_000 })) failed.push('time')
  if (!ref) failed.push('reference')
  else if (seen[ref] && seen[ref] !== saleId) failed.push('reused')
  if (/\b(failed|failure|declined|pending|processing|requested|scheduled)\b/i.test(text)) failed.push('status')
  return { verdict: failed.length ? 'suspicious' : 'not_confirmed', failed, ref }
}
