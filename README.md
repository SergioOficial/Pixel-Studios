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

## ADO Pets 0.11.0

- Gatito, zorrito y conejito con una apariencia 2.5D más volumétrica, cuatro patas visibles y zancada alternada al caminar.
- Animaciones más vivas: parpadeo, cola, orejas, patas y pequeños movimientos de cabeza.
- Las mascotas eligen por sí mismas a dónde ir y caminan con movimiento fluido por la pantalla.
- Toman decisiones autónomas: pasear, jugar, acicalarse y dormir.
- Tienen energía: la actividad la reduce y el descanso la recupera.
- Al dormir se acurrucan, recogen las patas, bajan las orejas y cierran los ojos.
- La mascota deja de caminar mientras duerme y despierta por sí sola.
- Gravedad opcional, desactivada por defecto; en modo caminante se desplazan por una zona segura para no tapar el teclado.
- Sonidos configurables; los efectos de animales reales aún requieren integrar grabaciones independientes por especie.
- Las peticiones aparecen en una burbuja separada que no tapa su cara.
- Toca una petición para darle comida, jugar, acariciar, dormir, ver un truco, acompañar o pasear.
- Elige entre gatito, zorrito y conejito, con variantes de pelaje y nombre personalizado.
- Personaliza tamaño y velocidad.
- Coloca la mascota sobre otras aplicaciones y arrástrala por la pantalla; la ventana flotante se oculta al abrir ADO Pets y vuelve al salir si estaba activada.
- Cuida a tu mascota desde apartados de comida, juego, caricias, aseo y descanso. Configura el horario de sueño y su casita.
- Actualizador integrado: descarga el APK y abre el instalador oficial de Android.

### Recursos de diseño y sonido

- Modelos 3D de referencia: [Vuena — animales low-poly rigged CC0](https://github.com/Vuena/free-low-poly-animals-cc0). Incluye gato, zorro y búho con 12 animaciones cada uno. Se investigó como base para la siguiente fase de modelos 3D; la vista actual de esta versión sigue siendo una representación 2.5D dibujada, no un modelo 3D GLB integrado.
- Maullido del gato: grabación CC0 de [CureJe/sedentary-reminder](https://github.com/CureJe/sedentary-reminder/blob/main/assets/audio/cat.wav), procedente de “Meow of a Siamese cat” de freemaster2.
- Zorro y conejo todavía usan efectos sintetizados; faltan grabaciones animales compatibles para esos dos diseños.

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
- **Versión:** `0.11.0`
- **Android mínimo:** 8.0 (API 26)
- **Licencia:** MIT

---

**ADO Pets** — pequeños compañeros, grandes aventuras. 💜
