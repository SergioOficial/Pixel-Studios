# ADO Pets para iOS

Adaptación nativa e independiente de ADO Pets para iPhone. El proyecto Android permanece en `app/` y conserva su flujo de compilación.

## Estado

Esta es la primera base funcional de la interfaz iOS (0.1.0):
- Interfaz SwiftUI con tema oscuro violeta.
- Selector de gato, perro y dragón.
- Ilustraciones compartidas desde los recursos públicos del repositorio, con iconos de reserva si no hay conexión.
- Estados Explorar, Descansar y Jugar, con animación dentro de la app.
- Preferencia local de avisos y pantalla informativa.

## Diferencias de iOS

iOS no permite que una aplicación normal dibuje mascotas flotantes libremente sobre otras aplicaciones ni ofrece el mismo servicio global de Accesibilidad de Android. Por eso esta versión mantiene las mascotas dentro de su propia aplicación. Las funciones de visitas entre dispositivos, notificaciones push, sonidos y sincronización todavía no están implementadas en iOS.

## Compilar

Requiere macOS con Xcode 15 o posterior:

```bash
brew install xcodegen
cd ios
xcodegen generate
xcodebuild -project AdoPets.xcodeproj -scheme AdoPets -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build
```

Para instalar en un iPhone físico y distribuir por TestFlight/App Store se necesita firmar con una cuenta Apple Developer y configurar el identificador de equipo en Xcode.
