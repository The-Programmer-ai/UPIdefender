const KEY = 'upidefender-refs'
export function loadSeen(): Record<string, string> {
  try { return JSON.parse(localStorage.getItem(KEY) || '{}') } catch { return {} }
}
export function rememberRef(ref: string, saleId: string) {
  const seen = loadSeen()
  if (seen[ref]) return
  try { localStorage.setItem(KEY, JSON.stringify({ ...seen, [ref]: saleId })) } catch { /* storage blocked */ }
}
