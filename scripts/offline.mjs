import { readdir, writeFile } from 'node:fs/promises'
import { join, relative, sep } from 'node:path'
async function files(dir) {
  const entries = await readdir(dir, { withFileTypes: true })
  const nested = await Promise.all(entries.map(e => e.isDirectory() ? files(join(dir,e.name)) : [join(dir,e.name)]))
  return nested.flat()
}
const paths = (await files('dist')).map(p => './' + relative('dist',p).split(sep).join('/'))
const version = 'upidefender-' + Date.now()
await writeFile('dist/sw.js', `const CACHE = ${JSON.stringify(version)};
const FILES = ${JSON.stringify(paths)};
self.addEventListener('install', e => e.waitUntil(caches.open(CACHE).then(c => c.addAll(FILES)).then(() => self.skipWaiting())));
self.addEventListener('activate', e => e.waitUntil(caches.keys().then(keys => Promise.all(keys.filter(k => k.startsWith('upidefender-') && k !== CACHE).map(k => caches.delete(k)))).then(() => self.clients.claim())));
self.addEventListener('fetch', e => { if(e.request.method !== 'GET' || new URL(e.request.url).origin !== self.location.origin) return; e.respondWith(caches.match(e.request).then(hit => hit || fetch(e.request).catch(() => e.request.mode === 'navigate' ? caches.match('./index.html') : Response.error()))); });
`)
