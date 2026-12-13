# Firma de ADO Pets para iPhone

No necesitas pagar para desarrollar ni compilar el simulador.

## Prueba personal gratuita
1. En un Mac instala Xcode desde App Store.
2. Inicia sesión en Xcode con tu Apple ID gratuito (puedes crear uno en https://account.apple.com/).
3. Ejecuta `xcodegen generate --spec ios/project.yml` y abre `ios/AdoPets.xcodeproj`.
4. En Signing & Capabilities, selecciona tu Personal Team para ambos targets y deja Automatically manage signing activado.
5. Conecta tu iPhone, selecciónalo como destino y pulsa Run.

La firma gratuita tiene límites y caduca; puede requerir volver a instalar la app. No permite publicar en TestFlight/App Store.

## Distribución oficial
TestFlight y App Store requieren Apple Developer Program de pago y perfiles de distribución. El script `ios/scripts/archive-ipa.sh` prepara el archivo firmado cuando tengas ese acceso. Define APPLE_TEAM_ID con el Team ID del equipo.

No subas contraseñas, certificados .p12 ni claves privadas al repositorio.

Live Activities requieren iOS 16.1 o posterior y permiso del usuario. Se muestran en pantalla bloqueada y Dynamic Island en modelos compatibles; no son ventanas flotantes libres.
