# Comportamiento Esperado — Sticker Sound Studio

## 1. Objetivo y Contexto
**Sticker Sound Studio** es una aplicación Android nativa, ligera y ágil diseñada específicamente para crear videos cortos con sonido optimizados para los nuevos **stickers con audio de WhatsApp**.

WhatsApp ofrece un recortador básico que únicamente permite seleccionar un video y acortar un intervalo fijo (aprox. 5 segundos) sin control de encuadre, velocidad, texto temporizado, capas visuales ni mezcla de audio. Esta app reemplaza esa fricción con un estudio móvil intuitivo que exporta un video MP4 listo en la galería para seleccionarlo directamente desde *WhatsApp → Crear sticker*.

---

## 2. Flujos Paso a Paso

### 2.1. Selección de Fuente Base y Multi-Origen
1. Al abrir la app, el usuario elige cómo iniciar su sticker:
   - **Desde Video**: selecciona un video desde **Galería / Google Fotos** (Photo Picker nativo con acceso a la nube), **Otras apps** (Google Fotos, Galería Huawei/Xiaomi, Google Drive), **Explorador de archivos** o **Cámara en vivo**.
   - **Imagen + Audio**: selecciona una imagen estática (JPG/PNG/WEBP) desde cualquiera de las fuentes anteriores o tomada con cámara, y añade una o varias pistas de sonido (archivo de audio, **audio extraído de un video** o **nota de voz grabada en vivo**).
   - **Atajo directo por Compartir (`ACTION_SEND`)**: el usuario puede abrir un video o imagen en Google Fotos, Galería o Telegram y pulsar *Compartir → Sticker Sound Studio* para cargarlo al instante.
2. El sistema carga la fuente en el lienzo de previsualización interactivo y calcula su duración original.

### 2.2. Encuadre y Recorte de Área (Crop & Zoom)
1. El usuario puede ajustar la relación de aspecto del sticker (`1:1 Cuadrado`, `4:5 Vertical`, `16:9 Horizontal` o `Altura libre` mediante deslizador de altura en tiempo real).
2. Sobre el lienzo, el usuario puede arrastrar (pan) y hacer zoom (pinch / slider) para encuadrar exactamente la zona deseada del video o imagen.
3. Opcionalmente puede activar la **guía visual de sticker** (esquinas redondeadas suaves) para previsualizar cómo se verá dentro del chat sin alterar los píxeles del video.

### 2.3. Duración Objetivo y Velocidad (Auto-Fit)
1. El usuario selecciona el **límite de duración objetivo** mediante chips rápidos (`3s`, `5s`, `6s`, `8s`, `10s`) o un deslizador personalizado (hasta `15s`), preparado por si WhatsApp cambia el límite oficial.
2. Puede recortar el intervalo de entrada (`Inicio` y `Fin`) del clip base.
3. Si el segmento seleccionado supera la duración objetivo, el usuario puede activar **"Ajustar al límite"** con un toque: la app calcula automáticamente el factor de aceleración exacto (ej. `2.4x`) para que todo el fragmento quepa dentro de la duración elegida. También soporta ajuste manual de velocidad (`0.5x` a `4.0x`).

### 2.4. Capas de Texto Temporizado
1. El usuario toca **"+ Texto"** para añadir una o varias capas de texto.
2. Para cada capa puede definir:
   - Contenido del texto.
   - Estilo visual: *Meme Clásico* (blanco con borde negro), *Etiqueta* (fondo píldora), *Neón* o *Limpio*.
   - Color y tamaño de fuente.
   - Posición en pantalla (arrastrando directamente sobre el lienzo o con controles precisos).
   - **Intervalo de aparición** (`Desde` – `Hasta` en segundos del video final).

### 2.5. Capas de Imagen / Overlay Simultáneas
1. El usuario toca **"+ Imagen"** para añadir una o varias imágenes superpuestas (memes, recortes PNG con transparencia, reacciones) que aparecerán en momentos específicos sobre el video base.
2. Para cada capa de imagen puede configurar:
   - Posición (arrastrando en el lienzo) y escala/tamaño.
   - Rotación y opacidad.
   - **Intervalo de aparición** (`Desde` – `Hasta` en segundos del video final).

### 2.6. Capas de Audio y Mezclador de Volumen Individual
1. El sonido original del video base (si tiene pista de audio) aparece como **Capa de Audio 1 (Original)**.
2. El usuario puede tocar **"+ Audio"** para agregar múltiples capas adicionales de audio (efectos de sonido, música, notas de voz).
3. Cada capa de audio tiene controles **completamente independientes**:
   - **Volumen individual** (`0%` a `200%`, permitiendo amplificar audios bajos).
   - **Silenciar (Mute)** rápido.
   - **Punto de inicio en la línea de tiempo** (`Offset` en segundos) y recorte interno del audio.
   - **Fade Out suave** opcional al final del sticker para evitar chasquidos en el bucle.

### 2.7. Previsualización y Exportación
1. El usuario reproduce el proyecto en tiempo real desde la barra de reproducción con sincronización de video/imagen, capas visuales, textos y volúmenes individuales de audio.
2. Al presionar **"Exportar"**, el motor Media3 Transformer renderiza el video final en MP4 (`H.264 + AAC`), aplicando recorte, velocidad, capas visuales, textos y mezcla multicanal de audio con volúmenes independientes.
3. El archivo se guarda automáticamente en la galería del teléfono (`Movies/StickerSoundStudio/`) con fecha actual para que aparezca de primero al abrir WhatsApp → Crear sticker.
4. Al finalizar, se muestra un resumen con duración, tamaño del archivo, vista previa y botón de **Compartir**.

---

## 3. Reglas de Negocio
- La duración final del video exportado nunca debe ser menor a `0.5s` ni mayor al límite configurado por el usuario (máximo `15s`).
- El volumen de cada capa de audio se aplica de forma aislada (`gain = volumePercent / 100f`, rango `0.0` a `2.0`), con limitación suave (soft-clipping / clamping en PCM 16-bit) para evitar distorsión severa al sumar varias pistas.
- Si una capa de texto o imagen tiene un intervalo fuera de la duración final, se recorta automáticamente al rango `[0, targetDuration]`.
- La exportación se realiza 100% en el dispositivo (offline), sin servidores externos ni marcas de agua.

---

## 4. Criterios de Aceptación
- [ ] Permite crear proyectos desde **Video** o desde **Imagen + Audio**.
- [ ] Permite recortar el área y ajustar la relación de aspecto / altura del lienzo.
- [ ] Permite seleccionar la duración límite objetivo (`3s`, `5s`, `6s`, `8s`, `10s`, personalizado) y acelerar automáticamente el video para ajustarlo a ese límite.
- [ ] Permite añadir múltiples capas de texto con intervalo de tiempo editable y arrastre en el lienzo.
- [ ] Permite añadir múltiples capas de imagen superpuestas con intervalo de tiempo, posición y escala editables.
- [ ] Permite añadir múltiples capas de audio y controlar el **volumen individual** de cada capa (incluyendo la pista del video base).
- [ ] Exporta un MP4 compatible con WhatsApp directamente a la galería (`Movies/StickerSoundStudio`) sin requerir permisos invasivos.
- [ ] Genera un APK funcional y ligero listo para instalar.
