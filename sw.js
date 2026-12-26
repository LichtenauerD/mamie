// Réseau d'abord, copie locale si pas d'internet (utile à l'arrêt de bus)
const C='mamie-10',LOURD='mamie-visages-1';
self.addEventListener('install',e=>{self.skipWaiting();e.waitUntil(caches.open(C).then(c=>c.addAll(['./','horaires.json','polices/titre.woff2','polices/texte.woff2'])))});
self.addEventListener('activate',e=>e.waitUntil(caches.keys().then(l=>Promise.all(l.filter(k=>k.startsWith('mamie-')&&k!==C&&k!==LOURD).map(k=>caches.delete(k)))).then(()=>clients.claim())));
self.addEventListener('fetch',e=>{
  const u=new URL(e.request.url);
  if(e.request.method!=='GET'||!(u.origin===location.origin||/fonts\.g/.test(u.host)))return;
  // Détection de visages (13 Mo) : téléchargée une seule fois, sans limite de temps
  if(u.pathname.includes('/visages/'))return e.respondWith((async()=>{const c=await caches.open(LOURD),m=await c.match(e.request);if(m)return m;const r=await fetch(e.request);if(r.ok)await c.put(e.request,r.clone());return r})());
  e.respondWith((async()=>{
    const c=await caches.open(C),k=e.request.mode==='navigate'?'./':e.request;
    try{const r=await fetch(e.request,{signal:AbortSignal.timeout(6000)});if(r.ok||r.type==='opaque')c.put(k,r.clone());return r}
    catch(x){const r=await c.match(k);if(r)return r;throw x}
  })());
});
