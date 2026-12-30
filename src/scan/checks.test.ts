import { test, expect } from 'vitest'
import { runChecks } from './checks'
const good = '₹500\n27 Dec 2026, 4:05 PM\nUPI Ref 412345678901'
const run = (t: string, seen = {}) => runChecks(t, { saleId: 'a', amountPaise: 50000, now: new Date(2026, 11, 27, 16, 8), seen })
test('good is only not_confirmed', () => expect(run(good)).toMatchObject({ verdict: 'not_confirmed', failed: [] }))
test('misread rupee sign', () => expect(run(good.replace('₹500', '2500')).failed).toEqual(['amount']))
test('old time', () => expect(run(good.replace('4:05', '3:40')).failed).toEqual(['time']))
test('phone is not a reference', () => expect(run(good.replace('UPI Ref 412345678901', '919876543210')).failed).toEqual(['reference']))
test('reuse', () => {
  expect(run(good, { '412345678901': 'b' }).failed).toEqual(['reused'])
  expect(run(good, { '412345678901': 'a' }).failed).toEqual([])
})
test('empty', () => expect(run('').verdict).toBe('unreadable'))
test('no expected amount skips the amount check', () =>
  expect(runChecks(good, { saleId: 'a', amountPaise: null, now: new Date(2026, 11, 27, 16, 8), seen: {} }).failed).toEqual([]))
test('failed, pending or requested payments are flagged', () => {
  for (const word of ['Payment failed', 'Pending', 'Processing', 'Money requested']) expect(run(good + '\n' + word).failed).toEqual(['status'])
})
