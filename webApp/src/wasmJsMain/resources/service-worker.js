/* Bump this version whenever a web deployment changes stable asset URLs. */
const CACHE_PREFIX = 'iride-pwa-';
const CACHE_VERSION = 'v3';
const SHELL_CACHE = `${CACHE_PREFIX}${CACHE_VERSION}-shell`;
const ASSET_CACHE = `${CACHE_PREFIX}${CACHE_VERSION}-assets`;
const SCOPE_URL = new URL('./', self.location.href).href;
const SHELL_FILES = [
    'index.html',
    'manifest.webmanifest',
    'icons/icon-192.png',
    'icons/icon-512.png',
    'icons/apple-touch-icon.png'
].map(path => new URL(path, SCOPE_URL).href);

self.addEventListener('install', event => {
    event.waitUntil(
        caches.open(SHELL_CACHE)
            .then(cache => cache.addAll(SHELL_FILES))
            .then(() => self.skipWaiting())
    );
});

self.addEventListener('activate', event => {
    event.waitUntil((async () => {
        const keep = new Set([SHELL_CACHE, ASSET_CACHE]);
        const names = await caches.keys();
        await Promise.all(names
            .filter(name => name.startsWith(CACHE_PREFIX) && !keep.has(name))
            .map(name => caches.delete(name)));
        await self.clients.claim();
    })());
});

self.addEventListener('fetch', event => {
    const request = event.request;
    if (request.method !== 'GET' || new URL(request.url).origin !== self.location.origin) return;

    if (request.mode === 'navigate') {
        event.respondWith((async () => {
            try {
                const response = await fetch(request);
                if (response.ok) {
                    try {
                        const cache = await caches.open(SHELL_CACHE);
                        await cache.put(request, response.clone());
                    } catch (_) {
                        // Return the online page even if the browser denies cache writes.
                    }
                }
                return response;
            } catch (_) {
                return await caches.match(request)
                    || await caches.match(new URL('index.html', SCOPE_URL).href)
                    || Response.error();
            }
        })());
        return;
    }

    event.respondWith((async () => {
        const cached = await caches.match(request);
        if (cached) return cached;

        const response = await fetch(request);
        if (response.ok && response.type === 'basic') {
            try {
                const cache = await caches.open(ASSET_CACHE);
                await cache.put(request, response.clone());
            } catch (_) {
                // Keep the online app usable if the asset cache is full or unavailable.
            }
        }
        return response;
    })());
});
