# Pixel-Studios

**Editor Android de pixel art 2.5D, texturas, personajes y animaciones.**

[![DESCARGAR APK](https://img.shields.io/badge/Descargar-APK-7c3aed?style=for-the-badge&logo=android)](https://github.com/SergioOficial/Pixel-Studios/releases/latest/download/Pixel-Studios.apk)
[![Release](https://img.shields.io/github/v/release/SergioOficial/Pixel-Studios?style=for-the-badge)](https://github.com/SergioOficial/Pixel-Studios/releases/latest)
[![Actions](https://github.com/SergioOficial/Pixel-Studios/actions/workflows/android.yml/badge.svg)](https://github.com/SergioOficial/Pixel-Studios/actions)

Pixel-Studios permite crear sprites y texturas para juegos con dibujo pixel a pixel, guía isométrica 2.5D, capas y animación por fotogramas. Guarda tus proyectos editables como **.a25d**.

## Características
- Lienzo configurable de 8 a 128 píxeles por lado.
- Lápiz, borrador, relleno, cuentagotas y línea.
- Cuadrícula y guía isométrica 2.5D activables.
- Paleta de colores y selector hexadecimal.
- Capas: añadir, seleccionar, ocultar y eliminar.
- Animaciones con fotogramas, duplicado, reproducción y FPS.
- Exportar PNG y spritesheet horizontal.
- Guardado local automático y proyectos .a25d importables/exportables.

## Descargar
Usa el botón **Descargar APK** o visita [GitHub Releases](https://github.com/SergioOficial/Pixel-Studios/releases/latest). El archivo publicado se llama `Pixel-Studios.apk`.

## Firma y compilación del APK
Aplicación Android nativa Java con editor HTML/CSS/JavaScript en WebView. El APK de distribución se firma con una clave permanente. En GitHub abre **Settings → Secrets and variables → Actions** y crea estos secretos:

- `PIXEL_KEYSTORE_BASE64`: contenido completo del archivo `PIXEL_STUDIOS_KEYSTORE_BASE64.txt`.
- `PIXEL_KEYSTORE_PASSWORD`: contenido de `PIXEL_STUDIOS_KEYSTORE_PASSWORD.txt`.
- `PIXEL_KEY_ALIAS`: `pixel-studios-release`.
- `PIXEL_KEY_PASSWORD`: el mismo valor de `PIXEL_KEYSTORE_PASSWORD`.

Después ejecuta **Actions → Android APK → Run workflow**. El flujo compila `assembleRelease`, verifica la firma y publica el APK como artefacto. Para crear una Release estable, publica una etiqueta `v1.0.0` después de configurar los secretos.

## Proyecto .a25d
Archivo JSON versionado que conserva dimensiones, fotogramas, capas, visibilidad, píxeles y FPS. Se puede abrir de nuevo para continuar trabajando.

## Licencia
MIT.
