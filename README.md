# ADO Pets 🐾

Mascotas virtuales para Android, inspiradas en la idea de tener pequeños compañeros viviendo sobre la pantalla.

## Estado
**Prototipo inicial.** Incluye una aplicación Android nativa, una mascota animada dentro de la app, servicio de mascota flotante con permiso del usuario y descubrimiento de dispositivos ADO Pets mediante la red local (NSD/mDNS).

La transferencia completa de una mascota entre teléfonos está preparada como siguiente fase; el descubrimiento de dispositivos por sí solo no significa que la migración esté terminada.

## Funciones del prototipo
- Mascota animada en la aplicación.
- Activación voluntaria de una mascota flotante sobre otras aplicaciones.
- Servicio en primer plano para mantener visible la mascota mientras Android lo permita.
- Descubrimiento de otros dispositivos ADO Pets en la misma Wi-Fi mediante Android NSD.
- Solicitud explícita del permiso de superposición.

## Compilar
Abre el proyecto con Android Studio o ejecuta:

```bash
gradle assembleDebug
```

El APK de lanzamiento se compila y verifica mediante GitHub Actions cuando están configurados los secretos de firma.

## Firma del APK
El flujo utiliza los secretos existentes del repositorio:
- `PIXEL_KEYSTORE_BASE64`
- `PIXEL_KEYSTORE_PASSWORD`
- `PIXEL_KEY_ALIAS`
- `PIXEL_KEY_PASSWORD`

El flujo verifica el APK con `apksigner verify` antes de publicarlo. No se incluye ninguna clave privada en el código.

## Identificador
`com.sergiodev.adopets`

## Licencia
MIT
