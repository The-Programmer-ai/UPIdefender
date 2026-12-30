import { useState } from 'react'
import type { Key } from '../i18n'
import { runChecks, type ScanResult } from './checks'
import { readText } from './ocr'
import { loadSeen, rememberRef } from './seen'

export default function ScanPanel({ saleId, amountPaise, t }: { saleId?: string; amountPaise: number | null; t: (k: Key) => string }) {
  const [busy, setBusy] = useState(false)
  const [result, setResult] = useState<ScanResult | null>(null)
  async function scan(file?: File) {
    if (!file) return
    setBusy(true); setResult(null)
    try {
      // Without a sale, the file identifies the check, so retrying the same image is not 'reused'.
      const id = saleId ?? `file-${file.name}-${file.size}-${file.lastModified}`
      const r = runChecks(await readText(file), { saleId: id, amountPaise, now: new Date(), seen: loadSeen() })
      if (r.ref) rememberRef(r.ref, id)
      setResult(r)
    } catch { setResult({ verdict: 'unreadable', failed: [], ref: null }) }
    setBusy(false)
  }
  return <div className="scan">
    {busy ? <div className="pin-note" role="status">{t('reading')}</div> : <div className="page-actions">
      {([['takePhoto', 'environment'], ['gallery', undefined]] as const).map(([key, capture]) =>
        <label className={'button ' + (capture ? 'dark' : 'outline')} key={key}>{t(key)}
          <input className="sr-only" type="file" accept="image/*" capture={capture} onChange={e => { scan(e.target.files?.[0]); e.target.value = '' }} />
        </label>)}
    </div>}
    {result && <div className={`pin-note verdict ${result.verdict}`} role="status"><div>
      <strong>{t(result.verdict)}</strong>
      {result.failed.map(f => <div key={f}>{t(`fail_${f}` as Key)}</div>)}
      {result.ref && <div>{t('findRef')} {result.ref}</div>}
    </div></div>}
  </div>
}
