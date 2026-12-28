// Lets the app open without internet. It keeps the page and its scripts and styles; the app itself keeps the data.
// With internet, the page always comes from the server, so that a new version is used right away.
const CACHE_NAME = "app";
const PAGE = "/";
const PAGE_TIMEOUT_MS = 2500;

/** Keeps the page together with the files it needs, and removes the files of earlier versions. */
async function keepPage(response) {
    const html = await response.clone().text();
    const files = [...new Set(html.match(/\/assets\/[^"'\s]+\.(?:js|css)(?=["'])/g))];
    if (files.length === 0) return;
    const cache = await caches.open(CACHE_NAME);
    for (const file of files) {
        if (!(await cache.match(file))) await cache.add(file);
    }
    await cache.put(PAGE, response);
    for (const request of await cache.keys()) {
        const { pathname } = new URL(request.url);
        if (pathname !== PAGE && !files.includes(pathname)) await cache.delete(request);
    }
}

async function getKeptPage() {
    const page = await caches.match(PAGE);
    if (!page) throw new Error("The app has not been kept yet");
    return page;
}

async function openPage(loadedPage) {
    const timeout = new Promise((_, reject) => setTimeout(() => reject(new Error("Slow connection")), PAGE_TIMEOUT_MS));
    try {
        const response = await Promise.race([loadedPage, timeout]);
        return response.status >= 500 ? await getKeptPage().catch(() => response) : response;
    } catch {
        return getKeptPage().catch(() => loadedPage);
    }
}

self.addEventListener("install", (event) => {
    self.skipWaiting();
    event.waitUntil(fetch(PAGE, { cache: "no-cache" }).then(keepPage));
});

self.addEventListener("activate", (event) => event.waitUntil(self.clients.claim()));

self.addEventListener("fetch", (event) => {
    const { method, mode, url } = event.request;
    const { origin, pathname } = new URL(url);
    if (method !== "GET" || origin !== self.location.origin || pathname.startsWith("/api")) return;
    if (mode === "navigate") {
        const loadedPage = fetch(event.request);
        event.waitUntil(loadedPage.then((response) => response.ok && keepPage(response.clone())).catch(() => {}));
        event.respondWith(openPage(loadedPage));
    } else if (/\/assets\/.+\.(js|css)$/.test(pathname)) {
        // The page refers to its files relative to its own path.
        const file = pathname.slice(pathname.indexOf("/assets/"));
        event.respondWith(caches.match(file).then((keptFile) => keptFile ?? fetch(event.request)));
    }
});
