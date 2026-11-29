# NostagicClock

Recreación moderna para Android del reloj meteorológico clásico de TSF Launcher 3D.

## Objetivo

Preservar la identidad visual del reloj TSF —esfera, profundidad, materiales, sombras, iconografía y animaciones— mientras se reconstruye la aplicación con Kotlin y APIs Android actuales.

## Estado actual: base 0.1.0

- Proyecto Android nativo con Kotlin y Gradle.
- Actividad de demostración con esfera analógica dibujada en Canvas.
- Primer widget de pantalla de inicio con acabado circular metálico y reloj digital.
- Flujo de GitHub Actions para compilar un APK debug y publicarlo como artefacto descargable.

## Próximas etapas

1. Validar compilación automática y corregir cualquier error del primer build.
2. Integrar el diseño visual TSF con los recursos originales disponibles y preparar variantes de acabado.
3. Añadir ubicación manual/GPS, geocodificación y datos meteorológicos (Open-Meteo).
4. Incorporar ciclo solar/lunar, fases lunares y estados meteorológicos.
5. Añadir interacción de perspectiva/tilt, ajustes y selector radial de alarmas.
6. Probar instalación y comportamiento en Samsung Galaxy A05 5G y launcher TSF.

## Estructura

- `app/`: aplicación Android.
- `app/src/main/java/`: código Kotlin.
- `app/src/main/res/`: recursos, layouts y configuración del widget.
- `.github/workflows/android-build.yml`: compilación automática.

## Compilar

En GitHub, abrir **Actions → Android build**. El flujo se ejecuta automáticamente al actualizar `main` y también puede iniciarse manualmente. Al finalizar, descarga el artefacto `nostalgic-clock-debug`.

## Nota técnica

Los widgets Android clásicos usan `RemoteViews`, que limita las vistas personalizadas y las animaciones continuas. Por eso el proyecto separa la experiencia interactiva de la pantalla de inicio del widget ligero; la fidelidad visual completa se desarrollará también en la interfaz nativa de la aplicación.
