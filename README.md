# ADO Pets

<p align="center">
  <img src="assets/ado-pets-banner.svg" alt="ADO Pets — mascotas virtuales" width="100%">
</p>

<p align="center">
  <b>Cuatro mascotas virtuales que se mueven, descansan y conviven sobre tus aplicaciones.</b><br>
  <sub>Windows · Android · iOS · PWA · Mascotas 2.5D</sub>
</p>

<p align="center">
  <a href="https://github.com/SergioOficial/Pixel-Studios/releases/latest/download/ADO-Pets.apk">
    <img src="https://img.shields.io/badge/Descargar-ADO--Pets.apk-8B35FF?style=for-the-badge&logo=android&logoColor=white" alt="Descargar ADO Pets Android">
  </a>
  <a href="https://github.com/SergioOficial/Pixel-Studios/releases/latest/download/ADO-Pets-Windows-x64.zip">
    <img src="https://img.shields.io/badge/Descargar-Windows%20EXE-2563EB?style=for-the-badge&logo=windows&logoColor=white" alt="Descargar ADO Pets Windows">
  </a>
</p>

## Versión para Windows (EXE)

ADO Pets también se compila como aplicación de escritorio para Windows x64. El instalador crea accesos directos y permite elegir la carpeta de instalación; también se genera una versión portable que se ejecuta sin instalador.

- **Instalador:** `ADO-Pets-Setup-0.20.7-x64.exe`
- **Portable:** `ADO-Pets-Portable-0.20.7-x64.exe`
- **Descarga directa:** [ADO-Pets-Windows-x64.zip](https://github.com/SergioOficial/Pixel-Studios/releases/latest/download/ADO-Pets-Windows-x64.zip). El ZIP contiene el instalador y la versión portable.
- **Nota:** esta edición de escritorio empaqueta la experiencia visual de la PWA y sus cuatro mascotas. Las funciones exclusivas de Android —mascota superpuesta sobre otras aplicaciones y servicio de Accesibilidad— no están disponibles en Windows.

## Versión web para iPhone (PWA)

La versión web instalable está publicada en [GitHub Pages](https://sergiooficial.github.io/Pixel-Studios/). En iPhone se abre con Safari y se instala desde **Compartir → Añadir a pantalla de inicio**. No requiere Xcode ni firma de Apple. Esta versión web no sustituye las funciones nativas de Android ni ofrece mascota flotante sobre otras apps.

## ADO Pets 0.20.7

El APK firmado de esta versión se publica en [Releases](https://github.com/SergioOficial/Pixel-Studios/releases/tag/v0.20.7) y el botón de descarga obtiene la última versión estable.

Elige un gato, un perro, un dragón o un hámster, activa la mascota flotante y deja que explore la pantalla con movimientos y animaciones propios.

### Mascotas
- **Gato:** movimientos, saltos, descanso y animaciones de reposo.
- **Perro:** marcha lateral y vertical; cuando no hay un sprite específico para caminar hacia abajo, se adapta la animación vertical para mostrar la dirección correcta.
- **Dragón:** sprites frontales, traseros y laterales para sus animaciones y desplazamientos.
- **Hámster:** carrera animada en el sitio, caminata con desplazamiento, salto, caída únicamente después del despegue y aterrizaje, sueño, emociones y poses especiales. Las animaciones laterales se reflejan para mirar al lado contrario; se usan vistas verticales cuando existen. La tristeza y el enfado ya no aparecen sin motivo. Se puede arrastrar por la pantalla; la gravedad se pausa mientras lo mueves. Cuando pide una semilla de girasol o una galleta, al tocarlo aparece comiendo el alimento solicitado.

### Movimiento y comportamiento
- Movimiento autónomo por la pantalla.
- Saltos, marcha, desplazamiento, vuelo y aterrizaje según la mascota.
- Descanso y sueño; se conservan los controles y el horario automático.
- Perspectiva 2.5D con cambios de escala según la profundidad.
- Gravedad y velocidad configurables.

### Mascota flotante
- Se muestra sobre otras aplicaciones después de conceder el permiso de superposición.
- Se oculta al abrir ADO Pets y puede volver a mostrarse al salir si estaba activada.
- Puede dirigirse a elementos detectables mediante el servicio opcional de Accesibilidad de Android.

### Reconocimiento local de pantalla
- Función opcional que debe activarse manualmente desde los ajustes de Accesibilidad.
- Utiliza etiquetas y elementos accesibles del contenido mostrado para orientar a la mascota.
- El procesamiento se realiza localmente en el dispositivo; no se envían capturas ni textos de pantalla a GitHub.
- No puede reconocer elementos que las aplicaciones no expongan mediante Accesibilidad.

### Avisos de GitHub
- Incluye una bandeja para consultar mensajes publicados desde el repositorio.
- Los avisos se leen desde `notifications.json` en la rama principal de este proyecto.
- La bandeja consulta el contenido al abrirse; no es un sistema de notificaciones push en tiempo real.

### Actualizaciones
- Actualizador integrado para comprobar nuevas versiones y descargar el APK oficial.
- Android muestra su confirmación antes de instalar una actualización.

> Los sonidos naturales de las mascotas y el sonido de alas del dragón todavía están pendientes de incorporar con grabaciones adecuadas.

## Descargar e instalar en Android

<a href="https://github.com/SergioOficial/Pixel-Studios/releases/latest/download/ADO-Pets.apk">
  <img src="https://img.shields.io/badge/Descargar%20ADO%20Pets-APK%20directo-8B35FF?style=for-the-badge" alt="Descarga directa">
</a>

1. Descarga **ADO-Pets.apk**.
2. Abre el archivo descargado.
3. Si Android lo solicita, permite la instalación desde esa fuente.
4. Confirma la instalación o actualización.

## Ficha técnica
- **Versión:** 0.20.7
- **Paquete Android:** `com.sergiodev.adopets`
- **Windows:** x64, instalador NSIS y ejecutable portable
- **Android mínimo:** 8.0 (API 26)
- **Licencia:** MIT

---

**ADO Pets** — pequeños compañeros, grandes aventuras.
