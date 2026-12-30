import { useState } from 'react'
import type { Key } from '../i18n'
import { toPaise } from '../pay/client'
import ScanPanel from './ScanPanel'

export default function ScanPage({ t }: { t: (k: Key) => string }) {
  const [amount, setAmount] = useState('')
  const amountPaise = toPaise(amount)
  return <div className="pay">
    <p className="intro">{t('scanDesc')}</p>
    <label>{t('expected')}<input inputMode="decimal" value={amount} onChange={e => setAmount(e.target.value)} /></label>
    {amount && !amountPaise ? <div className="pin-note" role="alert">{t('badAmount')}</div>
      : <ScanPanel key={amount} amountPaise={amountPaise} t={t} />}
  </div>
}
