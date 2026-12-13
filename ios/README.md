# ADO Pets para iOS

Adaptación independiente de ADO Pets para iPhone. Android permanece en `app/`.

## Funciones
- Selector de gato, perro y dragón.
- Estados Explorar, Descansar y Jugar.
- Live Activities: pantalla bloqueada y Dynamic Island en dispositivos compatibles.
- Control para iniciar, actualizar y finalizar la actividad en vivo.

## Compilar simulador
En macOS con Xcode: `brew install xcodegen`, `xcodegen generate --spec ios/project.yml` y `xcodebuild -project ios/AdoPets.xcodeproj -scheme AdoPets -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build`.

## Firma
Consulta [Signing/APPLE-SIGNING.md](Signing/APPLE-SIGNING.md). Un Apple ID gratuito permite pruebas personales desde Xcode en un iPhone; TestFlight/App Store requieren Apple Developer Program de pago. El workflow de GitHub solo compila el simulador y no genera IPA firmado.

Live Activities requieren iOS 16.1+ y autorización en Ajustes; no son superposiciones libres sobre otras apps.
