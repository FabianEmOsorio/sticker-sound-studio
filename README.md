# Sticker Sound Studio

Editor móvil ligero y potente para crear videos cortos con sonido optimizados para los **stickers con audio de WhatsApp**.

## Características Principales
- **Dos modos de creación**: desde un **Video** existente o combinando **Imagen + Audio**.
- **Recorte y encuadre ágil**: presets `1:1` (WhatsApp), `4:5`, `16:9` y ajuste libre de altura, con gestos de zoom y paneo en el lienzo.
- **Selector de duración límite + Auto-Fit**: elige `3s`, `5s`, `6s`, `8s`, `10s` o personalizado (hasta `15s`) y acelera automáticamente el video para que quepa completo en el límite.
- **Texto temporizado**: múltiples capas de texto con estilos (Meme, Etiqueta, Neón, Limpio), arrastre directo en el lienzo e intervalo `[inicio, fin]` configurable.
- **Capas de imagen simultáneas**: superpone imágenes o memes en momentos específicos del video con posición, escala e intervalo de tiempo.
- **Mezclador de audio multicapa**: añade varias pistas de audio y controla el **volumen individual (`0%–200%`)**, silencio, desplazamiento temporal (*offset*) y *fade out* de cada capa por separado.
- **Exportación directa a Galería**: genera un MP4 (`H.264 + AAC`) en `Movies/StickerSoundStudio/` listo para seleccionar en *WhatsApp → Crear sticker*.

## Requisitos de Compilación
- JDK 17+
- Android SDK Platform 36 (`platforms/android-36`) & Build Tools 36.0.0

## Cómo compilar el APK
```powershell
.\gradlew.bat assembleDebug
```
El APK generado se encuentra en `app/build/outputs/apk/debug/app-debug.apk`.

## Documentación
- [Comportamiento Esperado](docs/comportamiento_esperado.md)
- [Glosario Técnico](docs/glosario.md)
