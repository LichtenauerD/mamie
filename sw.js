// Réseau d'abord, copie locale si pas d'internet (utile à l'arrêt de bus)
const C='mamie-2';
self.addEventListener('install',e=>{self.skipWaiting();e.waitUntil(caches.open(C).then(c=>c.addAll(['./','horaires.json','jspdf.umd.min.js'])))});
self.addEventListener('activate',e=>e.waitUntil(clients.claim()));
self.addEventListener('fetch',e=>{
  const u=new URL(e.request.url);
  if(e.request.method!=='GET'||!(u.origin===location.origin||/fonts\.g/.test(u.host)))return;
  e.respondWith((async()=>{
    const c=await caches.open(C),k=e.request.mode==='navigate'?'./':e.request;
    try{const r=await fetch(e.request,{signal:AbortSignal.timeout(6000)});if(r.ok||r.type==='opaque')c.put(k,r.clone());return r}
    catch(x){const r=await c.match(k);if(r)return r;throw x}
  })());
});
