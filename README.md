# ADO Pets 🐾

<p align="center">
  <img src="assets/ado-pets-banner.svg" alt="ADO Pets — tus mascotas en todas tus pantallas" width="100%">
</p>

<p align="center">
  <b>Pequeños compañeros pixel art para Android.</b><br>
  <sub>Android · Kotlin · Mascotas virtuales animadas</sub>
</p>

<p align="center">
  <a href="https://github.com/SergioOficial/Pixel-Studios/releases/latest/download/ADO-Pets.apk">
    <img src="https://img.shields.io/badge/Descargar-ADO--Pets.apk-8B35FF?style=for-the-badge&logo=android&logoColor=white" alt="Descargar ADO Pets">
  </a>
</p>

## ADO Pets 0.8.0

- Gatito, zorrito y conejito rediseñados en 2.5D, con sombras, volumen, brillos y expresiones.
- Mascotas que pasean solas por la pantalla y reaccionan al tocarlas.
- Las peticiones aparecen en una burbuja separada sobre la mascota, sin taparle la cara.
- Toca la burbuja para cumplir la petición: darle comida, jugar, acariciar, dormir, ver un truco, acompañar o pasear.
- Elige entre gatito, zorrito y conejito.
- Personaliza el tamaño: pequeño, mediano o grande.
- Ajusta la animación: tranquila, normal o rápida.
- Coloca la mascota sobre otras aplicaciones y arrástrala por la pantalla.
- Busca otros dispositivos ADO Pets conectados a tu misma red Wi-Fi y envía invitaciones de visita.
- Recibe invitaciones con botones ✓ Aceptar y ✕ Rechazar.
- Sincroniza el estado de juego y devuelve la mascota a casa al finalizar la visita.
- Las mascotas generan pensamientos y peticiones en burbujas 💭: comida, juegos, caricias, descanso y compañía.
- Toca una burbuja para responder a tu mascota y ver su reacción.
- La mascota también muestra pensamientos al tocarla y vuelve a pedir atención después de un rato.
- Los pensamientos aparecen con pausas más largas para no interrumpir.
- El botón «Buscar / descargar e instalar» permite consultar, descargar el APK y abrir el instalador oficial de Android.

## Estado de conexión entre mascotas

La app anuncia su presencia en la red local y descubre otras mascotas ADO Pets. Puedes enviar una invitación; el otro teléfono recibe una notificación con ✓ Aceptar y ✕ Rechazar. Si acepta, ambas mascotas muestran el estado de juego compartido y vuelven a casa al terminar la visita. Ambos teléfonos deben tener ADO Pets abierto al menos una vez y estar conectados a la misma Wi-Fi.

## Descargar

Descarga directa: [**ADO-Pets.apk**](https://github.com/SergioOficial/Pixel-Studios/releases/latest/download/ADO-Pets.apk).

El APK se publica firmado y el flujo de GitHub Actions comprueba su firma con `apksigner`. Las actualizaciones se descargan desde el lanzamiento oficial y se instalan mediante el instalador de Android. Por seguridad, Android siempre solicita la confirmación del usuario; ADO Pets no puede instalarse silenciosamente como una app normal.

## Compilar

Requisitos: JDK 17 y Gradle 8.9.

```bash
gradle --no-daemon assembleDebug
```

## Firma automática

El flujo de GitHub Actions utiliza estos secretos:

- `PIXEL_KEYSTORE_BASE64`
- `PIXEL_KEYSTORE_PASSWORD`
- `PIXEL_KEY_ALIAS`
- `PIXEL_KEY_PASSWORD`

No se guarda ninguna clave privada en el código fuente.

## Datos

- **Paquete:** `com.sergiodev.adopets`
- **Versión:** `0.8.0`
- **Android mínimo:** 8.0 (API 26)
- **Licencia:** MIT

---

**ADO Pets** — pequeños compañeros, grandes aventuras. 💜
