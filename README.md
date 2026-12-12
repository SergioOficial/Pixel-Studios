# ADO Pets 🐾

<p align="center">
  <img src="assets/ado-pets-banner.svg" alt="ADO Pets — tus mascotas en todas tus pantallas" width="100%">
</p>

<p align="center">
  <b>Mascotas virtuales para Android, con estilo propio.</b><br>
  <sub>Desarrollado por Sergio-Dev · Android · Kotlin</sub>
</p>

<p align="center">
  <a href="https://github.com/SergioOficial/Pixel-Studios/releases/latest">
    <img src="https://img.shields.io/badge/Descargar-ADO--Pets.apk-8B35FF?style=for-the-badge&logo=android&logoColor=white" alt="Descargar ADO Pets">
  </a>
</p>

## Qué incluye esta versión

- Mascota animada dentro de la aplicación.
- Mascota flotante sobre otras aplicaciones, con permiso explícito del usuario.
- Mascota flotante arrastrable por la pantalla.
- Búsqueda de dispositivos ADO Pets conectados a la misma red Wi-Fi.
- Icono propio y diseño visual morado.

## Estado del proyecto

**Versión 0.2.0 — prototipo en desarrollo.**

La búsqueda Wi-Fi permite detectar servicios ADO Pets anunciados en la red local. La transferencia real de una mascota de un teléfono a otro todavía no está implementada; no se presenta como una función terminada.

## Descargar

La descarga oficial está en [Releases](https://github.com/SergioOficial/Pixel-Studios/releases/latest). El archivo se publica como **ADO-Pets.apk** y el flujo de GitHub Actions comprueba su firma con `apksigner` antes de publicarlo.

## Compilar

Requisitos: Android Studio o JDK 17 y Gradle 8.9.

```bash
gradle --no-daemon assembleDebug
```

## Firma automática

El flujo de GitHub Actions utiliza estos secretos del repositorio:

- `PIXEL_KEYSTORE_BASE64`
- `PIXEL_KEYSTORE_PASSWORD`
- `PIXEL_KEY_ALIAS`
- `PIXEL_KEY_PASSWORD`

No se guarda ninguna clave privada en el código fuente.

## Datos

- **Paquete:** `com.sergiodev.adopets`
- **Versión:** `0.2.0`
- **Android mínimo:** 8.0 (API 26)
- **Licencia:** MIT

---

**ADO Pets** — pequeños compañeros, grandes aventuras. 💜
