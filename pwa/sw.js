const CACHE="ado-pets-pwa-v2";
const CORE=[
 "./","./index.html","./manifest.webmanifest","./icon.svg","./apple-touch-icon.png",
 "./assets/pets/cat/gato-parado-mirando-alfrente-1.png",
 "./assets/pets/cat/gato-parado-mirando-alfrente-2.png",
 "./assets/pets/cat/gato-acostado.png",
 "./assets/pets/cat/gato-acostado-ojos-cerrados.png",
 "./assets/pets/dog/perro1-frontal-sentado.png",
 "./assets/pets/dog/perro1-quieto-sentado.png",
 "./assets/pets/dog/perro1-corriendo-lateral.png",
 "./assets/pets/dragon/dragon-frontal-animaciones.png",
 "./assets/pets/dragon/dragon-frontal-salto-animaciones.png",
 "./assets/pets/dragon/dragon-vuela-hacia-derecha.png",
 "./assets/pets/dragon/dragon-vuela-hacia-izquierda.png"
];
self.addEventListener("install",event=>event.waitUntil(caches.open(CACHE).then(cache=>cache.addAll(CORE)).then(()=>self.skipWaiting())));
self.addEventListener("activate",event=>event.waitUntil(caches.keys().then(keys=>Promise.all(keys.filter(key=>key.startsWith("ado-pets-pwa-")&&key!==CACHE).map(key=>caches.delete(key)))).then(()=>self.clients.claim())));
self.addEventListener("fetch",event=>{
 if(event.request.method!=="GET"||new URL(event.request.url).origin!==self.location.origin)return;
 event.respondWith(caches.match(event.request).then(cached=>cached||fetch(event.request).then(response=>{
  if(response.ok){const copy=response.clone();caches.open(CACHE).then(cache=>cache.put(event.request,copy))}
  return response;
 }).catch(()=>caches.match("./index.html"))));
});