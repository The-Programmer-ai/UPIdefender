import React, { useEffect, useRef, useState } from 'react'
import { createRoot } from 'react-dom/client'
import { ArrowLeft, ArrowRight, Banknote, Check, CheckCheck, CircleHelp, ClipboardCheck, Clock3, Headphones, Home, Languages, Pause, ReceiptText, ScanLine, ShieldCheck, Store, TriangleAlert, Volume2, X } from 'lucide-react'
import { translations, locale, type Key, type Lang } from './i18n'
import './style.css'
import ScanPage from './scan/ScanPage'
import PayScreen from './pay/PayScreen'

type Page = 'scan'|'pay'|'home'|'checklist'|'details'|'help'|'confirmed'|'missing'
const langs: {id:Lang; name:string}[] = [{id:'en',name:'English'},{id:'bn',name:'বাংলা'},{id:'hi',name:'हिन्दी'}]
const checkKeys:Key[] = ['check1','check2','check3','check4']

function App() {
  const [lang,setLang] = useState<Lang>('en')
  const [page,setPage] = useState<Page>('home')
  const [checked,setChecked] = useState<boolean[]>([false,false,false,false])
  const [playing,setPlaying] = useState(false)
  const [audioError,setAudioError] = useState(false)
  const speechId = useRef(0)
  const t = (key:Key) => translations[lang][key]
  useEffect(()=>{document.documentElement.lang=lang},[lang])
  useEffect(()=>()=>{ if ('speechSynthesis' in window) window.speechSynthesis.cancel() },[])
  function stopAudio() {
    speechId.current++
    if ('speechSynthesis' in window) window.speechSynthesis.cancel()
    setPlaying(false)
  }
  function go(p:Page) {
    stopAudio(); setAudioError(false)
    if(p==='home' || p==='confirmed' || p==='missing') setChecked([false,false,false,false])
    setPage(p); window.scrollTo({top:0,behavior:'instant'})
  }
  function changeLang(l:Lang) { stopAudio(); setAudioError(false); setLang(l) }
  function speak(keys:Key[]) {
    if(playing) { stopAudio(); return }
    if(!('speechSynthesis' in window) || !('SpeechSynthesisUtterance' in window)) {setAudioError(true);return}
    const synth=window.speechSynthesis
    const voices=synth.getVoices()
    const voice=voices.find(v=>v.lang.toLowerCase()===locale[lang].toLowerCase()) || voices.find(v=>v.lang.toLowerCase().split('-')[0]===lang)
    if(!voice && lang!=='en') {setAudioError(true);return}
    setAudioError(false); synth.cancel()
    const u=new SpeechSynthesisUtterance(keys.map(t).join('. '))
    u.lang=locale[lang]; if(voice) u.voice=voice
    u.rate=.9
    const id=++speechId.current
    u.onend=()=>{if(id===speechId.current)setPlaying(false)}
    u.onerror=()=>{if(id===speechId.current){setPlaying(false);setAudioError(true)}}
    setPlaying(true); synth.speak(u)
  }
  const AudioButton=({keys,compact=false}:{keys:Key[];compact?:boolean})=><button className={compact?'audio-small':'button secondary'} onClick={()=>speak(keys)}>{playing?<Pause size={19}/>:<Volume2 size={19}/>} {t(playing?'stop':'read')}</button>
  const guideKeys:Key[]=['pin','step1','step1d','step2','step2d','step3','step3d']
  const nav: {page:Page;key:Key;Icon:typeof Home}[]=[{page:'home',key:'home',Icon:Home},{page:'pay',key:'tabPay',Icon:Banknote},{page:'scan',key:'tabScan',Icon:ScanLine},{page:'checklist',key:'tabCheck',Icon:ClipboardCheck},{page:'help',key:'tabHelp',Icon:CircleHelp}]
  const current = page==='home'||page==='pay'||page==='scan'?page:page==='help'||page==='missing'?'help':'checklist'
  const rows:{title:Key;desc:Key;Icon:typeof Home;action:()=>void}[]=[
    {title:'verifyTitle',desc:'verifyDesc',Icon:ShieldCheck,action:()=>go('checklist')},
    {title:'detailsTitle',desc:'detailsDesc',Icon:ReceiptText,action:()=>go('details')},
    {title:'listenTitle',desc:'listenDesc',Icon:Headphones,action:()=>speak(guideKeys)}
  ]
  return <div className="app">
      <header className="top">
        <div className="bar"><span className="brand"><ShieldCheck size={24}/>UPIdefender</span>
          <label className="lang"><Languages size={18}/><span className="sr-only">{t('language')}</span><select value={lang} onChange={e=>changeLang(e.target.value as Lang)}>{langs.map(l=><option key={l.id} value={l.id}>{l.name}</option>)}</select></label></div>
        <p className="warn">{t('reminder')}</p>
      </header>
      <main>
        {audioError&&<div className="notice" role="status"><span>{t('audioUnavailable')}</span><button onClick={()=>setAudioError(false)} aria-label={t('close')}><X size={18}/></button></div>}
        {page==='home'&&<div className="home"><div>
          <h1>{t('heroTitle')}</h1><p className="lead">{t('heroText')}</p>
          <button className="finder" onClick={()=>go('scan')}><ScanLine size={44}/><strong>{t('scan')}</strong><span>{t('scanDesc')}</span></button>
          <button className="button dark wide" onClick={()=>go('pay')}><Banknote size={20}/>{t('pay')}</button>
          </div><div>
          <h2>{t('actions')}</h2>
          <div className="list">{rows.map(({title,desc,Icon,action})=><button className="row" key={title} onClick={action}><Icon size={24}/><span><strong>{t(title)}</strong><small>{t(desc)}</small></span><ArrowRight size={18}/></button>)}</div>
          <div className="pin-note"><TriangleAlert size={20}/>{t('pin')}</div>
        </div></div>}
        {page==='scan'&&<section className="page-panel"><h1>{t('scan')}</h1><ScanPage t={t}/></section>}
        {page==='pay'&&<section className="page-panel pay-page"><h1>{t('pay')}</h1><PayScreen t={t} lang={lang}/></section>}
        {page==='checklist'&&<section className="page-panel">
          <button className="back" onClick={()=>go('home')}><ArrowLeft size={18}/>{t('back')}</button>
          <div className="page-title"><span className="page-icon"><ClipboardCheck size={25}/></span><h1>{t('checkTitle')}</h1></div>
          <p className="intro">{t('checkIntro')}</p><AudioButton keys={['checkTitle','checkIntro',...checkKeys,'pin']} compact/>
          <div className="progress-label">{t('progress')} <strong>{checked.filter(Boolean).length} / 4</strong></div>
          <div className="progress-track"><span style={{width:(checked.filter(Boolean).length*25)+'%'}}/></div>
          <div className="check-list">{checkKeys.map((k,i)=><label key={k} className={'check-row '+(checked[i]?'checked':'')}><input type="checkbox" checked={checked[i]} onChange={e=>setChecked(old=>old.map((v,j)=>i===j?e.target.checked:v))}/><span>{t(k)}</span></label>)}</div>
          <div className="pin-note"><TriangleAlert size={20}/>{t('pin')}</div>
          <div className="page-actions"><button className="button confirm" disabled={!checked.every(Boolean)} onClick={()=>go('confirmed')}><CheckCheck size={19}/>{t('confirm')}</button><button className="button outline" onClick={()=>go('missing')}>{t('missing')}</button></div>
        </section>}
        {page==='details'&&<section className="page-panel">
          <button className="back" onClick={()=>go('home')}><ArrowLeft size={18}/>{t('back')}</button>
          <div className="page-title"><span className="page-icon"><ReceiptText size={25}/></span><h1>{t('detailsTitle')}</h1></div>
          <p className="intro">{t('detailsIntro')}</p>
          <div className="detail-list">{([['detailAmount',Banknote],['detailSender',Store],['detailTime',Clock3]] as [Key,typeof Home][]).map(([k,Icon])=><div key={k}><Icon size={21}/><strong>{t(k)}</strong></div>)}</div>
          <p className="intro">{t('detailNote')}</p><AudioButton keys={['detailsIntro','detailAmount','detailSender','detailTime','detailNote']} compact/>
          <div className="page-actions"><button className="button dark" onClick={()=>go('checklist')}>{t('continue')}<ArrowRight size={19}/></button></div>
        </section>}
        {(page==='help'||page==='missing')&&<section className="page-panel">
          <button className="back" onClick={()=>go('home')}><ArrowLeft size={18}/>{t('back')}</button>
          <div className="page-title"><span className="page-icon sand"><CircleHelp size={25}/></span><h1>{t(page==='missing'?'missingTitle':'helpTitleFull')}</h1></div>
          {page==='missing'&&<blockquote>{t('missingText')}</blockquote>}
          <p className="intro">{t('helpIntro')}</p><AudioButton keys={[...(page==='missing'?['missingText' as Key]:[]),'helpIntro','help1','help1d','help2','help2d','help3','help3d','pin']} compact/>
          <div className="help-list">{([['help1','help1d'],['help2','help2d'],['help3','help3d']] as [Key,Key][]).map(([a,b],i)=><div className="step" key={a}><span className="step-number">{i+1}</span><div><strong>{t(a)}</strong><p>{t(b)}</p></div></div>)}</div>
          <div className="pin-note"><TriangleAlert size={20}/>{t('pin')}</div>
          <div className="page-actions"><button className="button dark" onClick={()=>go('checklist')}>{t('retry')}<ArrowRight size={19}/></button></div>
        </section>}
        {page==='confirmed'&&<section className="page-panel outcome">
          <span className="complete-icon"><Check size={30}/></span><h1>{t('confirmedTitle')}</h1><p className="intro">{t('confirmedText')}</p>
          <AudioButton keys={['confirmedTitle','confirmedText']} compact/>
          <div className="page-actions"><button className="button dark" onClick={()=>go('checklist')}>{t('newCheck')}<ArrowRight size={19}/></button><button className="button outline" onClick={()=>go('home')}>{t('back')}</button></div>
        </section>}
        <footer>{t('footer')}</footer>
      </main>
      <nav className="tabs" aria-label={t('workspace')}>{nav.map(({page:p,key,Icon})=><button key={p} className={(current===p?'selected ':'')+(p==='scan'?'scan-tab':'')} onClick={()=>go(p)} aria-current={current===p?'page':undefined}>{p==='scan'?<i><Icon size={28}/></i>:<Icon size={22}/>}<span>{t(key)}</span></button>)}</nav>
  </div>
}
createRoot(document.getElementById('root')!).render(<App/>)
if (import.meta.env.PROD && 'serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register(import.meta.env.BASE_URL + 'sw.js').catch(() => {
      // The manual checklist remains available while the page is open.
    })
  })
}

