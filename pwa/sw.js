const CACHE="ado-pets-pwa-v3";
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
 "./assets/pets/dragon/dragon-vuela-hacia-izquierda.png",
 "./assets/pets/hamster/hamster-idle.png",
 "./assets/pets/hamster/hamster-happy-1.png",
 "./assets/pets/hamster/hamster-happy-2.png",
 "./assets/pets/hamster/hamster-run-1.png",
 "./assets/pets/hamster/hamster-run-2.png",
 "./assets/pets/hamster/hamster-run-3.png",
 "./assets/pets/hamster/hamster-sleep.png",
 "./assets/pets/hamster/hamster-eat-cookie.png",
 "./assets/pets/hamster/hamster-eat-sunflower.png",
 "./assets/pets/hamster/hamster-jump.png",
 "./assets/pets/hamster/hamster-angry.png",
 "./assets/pets/hamster/hamster-sad.png",
 "./assets/pets/hamster/hamster-box.png",
 "./assets/pets/hamster/hamster-coffee.png",
 "./assets/pets/hamster/hamster-fall.png",
 "./assets/pets/hamster/hamster-trip.png",
 "./assets/pets/hamster/hamster-side.png",
 "./assets/pets/hamster/hamster-back.png",
 "./assets/pets/hamster/hamster-happy-stars.png",
 "./assets/pets/hamster/hamster-gives-sunflower.png"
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