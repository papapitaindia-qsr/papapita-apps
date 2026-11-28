// Papa Pita Event Billing — offline support. Version: 2026-11-28b
const CACHE="pp-events-2026-11-28b";
const SHELL=["./","./index.html","./manifest.webmanifest","/assets/icon-192.png","/assets/icon-512.png","/assets/apple-touch-icon.png","/assets/favicon.png"];
self.addEventListener("install",e=>{e.waitUntil(caches.open(CACHE).then(c=>c.addAll(SHELL)).then(()=>self.skipWaiting()));});
self.addEventListener("activate",e=>{e.waitUntil(caches.keys().then(ks=>Promise.all(ks.filter(k=>k.startsWith("pp-events-")&&k!==CACHE).map(k=>caches.delete(k)))).then(()=>self.clients.claim()));});
self.addEventListener("fetch",e=>{
  const r=e.request; if(r.method!=="GET") return;
  const u=new URL(r.url); if(u.origin!==location.origin) return;
  if(r.mode==="navigate"){ e.respondWith(fetch(r).then(res=>{const cp=res.clone(); caches.open(CACHE).then(c=>c.put("./index.html",cp)); return res;}).catch(()=>caches.match("./index.html"))); return; }
  e.respondWith(caches.match(r).then(hit=>hit||fetch(r).then(res=>{const cp=res.clone(); caches.open(CACHE).then(c=>c.put(r,cp)); return res;})));
});
