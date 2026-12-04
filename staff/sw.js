// Papa Pita Staff: shift reminders. Pushes carry no text; the message is fetched from the script.
const API = "https://script.google.com/macros/s/AKfycbzc2FeH8yr0w9_CtOrNPAOY4_XSRx58sgM9qk58dT1yAv5lZbIxg8nEfQ5zmc_tsrZv/exec";
self.addEventListener("install", () => self.skipWaiting());
self.addEventListener("activate", e => e.waitUntil(self.clients.claim()));
self.addEventListener("push", e => {
  e.waitUntil((async () => {
    let m = { title: "Papa Pita", body: "Open the staff app." };
    try {
      const sub = await self.registration.pushManager.getSubscription();
      const api = /^(localhost|127\.)/.test(self.location.hostname) ? self.location.origin + "/exec" : API;
      const r = await fetch(api, { method: "POST", headers: { "Content-Type": "text/plain;charset=utf-8" }, body: JSON.stringify({ action: "notif", endpoint: sub && sub.endpoint }), redirect: "follow" });
      const d = await r.json(); if (d && d.title) m = d;
    } catch (err) {}
    await self.registration.showNotification(m.title, { body: m.body, icon: "/assets/icon-192.png", badge: "/assets/icon-192.png", vibrate: [300, 120, 300, 120, 300], tag: "pp-shift", renotify: true, requireInteraction: true });
  })());
});
self.addEventListener("notificationclick", e => {
  e.notification.close();
  e.waitUntil(self.clients.matchAll({ type: "window" }).then(cs => { for (const c of cs) if (c.url.includes("/staff/")) return c.focus(); return self.clients.openWindow("/staff/"); }));
});
