import { test, expect, vi } from 'vitest'
import { toPaise, watchPayment } from './client'
test('toPaise', () => {
  expect(toPaise('10.10')).toBe(1010)
  for (const bad of ['0', '-5', 'abc']) expect(toPaise(bad)).toBeNull()
})
test('late reply after stop is ignored; errors never say paid', async () => {
  vi.useFakeTimers()
  let done!: (r: Response) => void
  vi.stubGlobal('fetch', vi.fn(() => new Promise(r => { done = r })))
  const seen = vi.fn()
  const stop = watchPayment('plink_a', 'pw', seen)
  stop(); done(new Response('{"status":"paid"}'))
  await vi.advanceTimersByTimeAsync(10)
  expect(seen).not.toHaveBeenCalled()
  vi.stubGlobal('fetch', vi.fn(async () => { throw new Error('down') }))
  watchPayment('plink_a', 'pw', seen)()
  const stop2 = watchPayment('plink_a', 'pw', seen)
  await vi.advanceTimersByTimeAsync(10); stop2()
  expect(seen).not.toHaveBeenCalledWith('paid')
})
