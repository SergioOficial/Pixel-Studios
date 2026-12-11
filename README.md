# Pixel-Studios

Editor Android de pixel art 2.5D para crear texturas, personajes y animaciones para videojuegos.

[![Descargar APK](https://img.shields.io/badge/Descargar-APK-7c3aed?style=for-the-badge&logo=android)](https://github.com/SergioOficial/Pixel-Studios/releases/latest/download/Pixel-Studios.apk)

> La descarga estará disponible cuando la primera compilación y publicación de GitHub Actions termine correctamente.

## Funciones
- Lienzo pixel-art con cuadrícula, zoom y desplazamiento.
- Pincel, borrador, cubo de pintura, cuentagotas y formas.
- Paleta editable y selector de color.
- Capas con visibilidad y opacidad.
- Fotogramas, FPS y reproducción de animaciones.
- Plantillas isométricas y dimensiones personalizadas.
- Guardado y apertura de proyectos **.a25d**.
- Exportación PNG y spritesheet.
- Interfaz adaptable para móvil y escritorio.

## Compilar
El APK se construye automáticamente con GitHub Actions al enviar cambios a `main` o publicar una etiqueta `v*`. La versión Android se firma con la clave debug de CI; no es una firma de distribución privada.

## Proyecto
- Android: Kotlin + WebView.
- Editor: HTML, CSS, JavaScript y Canvas 2D.
- Formato: JSON empaquetado con extensión `.a25d`.

## Licencia
MIT
