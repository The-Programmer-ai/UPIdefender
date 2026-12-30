import { useEffect, useRef, useState } from 'react'
import QRCode from 'qrcode'
import { locale, type Key, type Lang } from '../i18n'
import ScanPanel from '../scan/ScanPanel'
import { createPayment, toPaise, watchPayment, type Status } from './client'

type Sale = { id: string; amountPaise: number; qr: string; url: string }

export default function PayScreen({ t, lang }: { t: (k: Key) => string; lang: Lang }) {
  const [amount, setAmount] = useState('')
  const [pass, setPass] = useState('')
  const [sale, setSale] = useState<Sale | null>(null)
  const [status, setStatus] = useState<Status>('pending')
  const [problem, setProblem] = useState<Key | null>(null)
  const [detail, setDetail] = useState('')
  const [busy, setBusy] = useState(false)
  const alive = useRef(true)
  useEffect(() => { alive.current = true; return () => { alive.current = false } }, [])
  useEffect(() => sale ? watchPayment(sale.id, pass, setStatus) : undefined, [sale])
  useEffect(() => {
    if (status !== 'paid' || !('speechSynthesis' in window)) return
    const voice = speechSynthesis.getVoices().find(v => v.lang.startsWith(lang))
    if (!voice && lang !== 'en') return
    const u = new SpeechSynthesisUtterance(t('paid'))
    u.lang = locale[lang]; if (voice) u.voice = voice
    speechSynthesis.speak(u)
  }, [status])

  async function start() {
    const amountPaise = toPaise(amount)
    if (!amountPaise) return setProblem('badAmount')
    setProblem(null); setDetail(''); setBusy(true)
    try {
      const { id, url } = await createPayment(amountPaise, pass)
      const qr = await QRCode.toDataURL(url, { width: 260 })
      if (alive.current) { setStatus('pending'); setSale({ id, url, qr, amountPaise }) }
    } catch (e) {
      const message = (e as Error).message
      const code = message.split(' ')[0]
      setProblem(code === '401' ? 'badPass' : code === '404' ? 'noServer' : code === '500' ? 'setup' : 'gateway')
      if (code !== '401') setDetail(message)
    }
    setBusy(false)
  }

  if (!sale) return <div className="pay">
    <label>{t('amount')}<input inputMode="decimal" value={amount} onChange={e => setAmount(e.target.value)} /></label>
    <label>{t('passcode')}<input type="password" value={pass} onChange={e => setPass(e.target.value)} /></label>
    <button className="button dark" disabled={busy} onClick={start}>{t('showQr')}</button>
    {problem && <div className="pin-note" role="alert">{t(problem)}{detail && ` [${detail}]`}</div>}
  </div>

  return <div className="pay">
    <strong className="total">₹{(sale.amountPaise / 100).toFixed(2)} · {t('testMode')}</strong>
    {status === 'paid' ? <div className="paid" role="status">{t('paid')}</div> : <>
      {status !== 'expired' && <><img src={sale.qr} alt="QR" width={260} height={260} /><a href={sale.url} target="_blank" rel="noreferrer">{sale.url}</a></>}
      <div className="pin-note" role="status">{t(status === 'expired' ? 'expired' : status === 'error' ? 'gateway' : 'waiting')}</div>
      <ScanPanel saleId={sale.id} amountPaise={sale.amountPaise} t={t} />
    </>}
    <button className="button outline" onClick={() => setSale(null)}>{t('newSale')}</button>
  </div>
}
