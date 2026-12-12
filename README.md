# ADO Pets 🐾

<p align="center">
  <img src="assets/ado-pets-banner.svg" alt="ADO Pets — tus mascotas en todas tus pantallas" width="100%">
</p>

<p align="center">
  <b>Pequeños compañeros virtuales para Android.</b><br>
  <sub>Android · Kotlin · Mascotas animadas 2.5D</sub>
</p>

<p align="center">
  <a href="https://github.com/SergioOficial/Pixel-Studios/releases/latest/download/ADO-Pets.apk">
    <img src="https://img.shields.io/badge/Descargar-ADO--Pets.apk-8B35FF?style=for-the-badge&logo=android&logoColor=white" alt="Descargar ADO Pets">
  </a>
</p>

## ADO Pets 0.10.0

- Gatito, zorrito y conejito rediseñados con volumen 2.5D, luces, sombras y formas redondeadas.
- Animaciones más vivas: parpadeo, cola, orejas, patas y pequeños movimientos de cabeza.
- Las mascotas eligen por sí mismas a dónde ir y caminan con movimiento fluido por la pantalla.
- Toman decisiones autónomas: pasear, jugar, acicalarse y dormir.
- Tienen energía: la actividad la reduce y el descanso la recupera.
- Al dormir se acurrucan, recogen las patas, bajan las orejas y cierran los ojos.
- La mascota deja de caminar mientras duerme y despierta por sí sola.
- Física sencilla de gravedad: caen, aterrizan con un rebote suave y pueden dar pequeños saltos.
- Efectos de sonido para saltos, aterrizajes, caricias y cambios de estado, con interruptor para silenciarlos.
- Las peticiones aparecen en una burbuja separada que no tapa su cara.
- Toca una petición para darle comida, jugar, acariciar, dormir, ver un truco, acompañar o pasear.
- Elige entre gatito, zorrito y conejito.
- Personaliza tamaño y velocidad.
- Coloca la mascota sobre otras aplicaciones y arrástrala por la pantalla.
- Descubre otros dispositivos ADO Pets conectados a la misma red Wi-Fi e invita a sus mascotas.
- Actualizador integrado: descarga el APK y abre el instalador oficial de Android.

## Descargar

Descarga directa: [**ADO-Pets.apk**](https://github.com/SergioOficial/Pixel-Studios/releases/latest/download/ADO-Pets.apk).

El APK se publica firmado y GitHub Actions verifica su firma con `apksigner`. Android siempre solicita confirmación antes de instalar una actualización; las apps normales no pueden instalarse silenciosamente.

## Compilar

Requisitos: JDK 17 y Gradle 8.9.

```bash
gradle --no-daemon assembleDebug
```

## Firma automática

GitHub Actions utiliza estos secretos:

- `PIXEL_KEYSTORE_BASE64`
- `PIXEL_KEYSTORE_PASSWORD`
- `PIXEL_KEY_ALIAS`
- `PIXEL_KEY_PASSWORD`

## Datos

- **Paquete:** `com.sergiodev.adopets`
- **Versión:** `0.10.0`
- **Android mínimo:** 8.0 (API 26)
- **Licencia:** MIT

---

**ADO Pets** — pequeños compañeros, grandes aventuras. 💜
