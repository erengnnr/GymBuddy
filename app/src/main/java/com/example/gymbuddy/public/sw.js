const CACHE_NAME = 'gymbuddy-pwa-v29-disabled';

self.addEventListener('install', event => {
  self.skipWaiting();
});

self.addEventListener('activate', event => {
  event.waitUntil(
    caches.keys().then(keys => Promise.all(keys.map(key => caches.delete(key))))
      .then(() => self.clients.claim())
  );
});

// V29: fetch'e müdahale yok; dosyalar doğrudan Firebase Hosting'den gelsin.
