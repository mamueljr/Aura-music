# Postmortem — fallo de reproducción (29 nov 2026)

## Síntoma

Tras la versión que añadió las animaciones, Android Auto y las portadas online, la app abría
pero **no reproducía ninguna canción**. La cola se cargaba (11 elementos) y al pulsar play el
reproductor pasaba inmediatamente a estado de error.

Evidencia recogida en el dispositivo:

```
adb shell dumpsys media_session
  state=PlaybackState {state=7, position=0, buffered position=0, speed=0.0,
                       active item id=4, error=Unexpected runtime error}
```

```
adb logcat
  E ExoPlayerImplInternal: Playback error
  androidx.media3.exoplayer.ExoPlaybackException: Unexpected runtime error
    Caused by: java.lang.IllegalArgumentException: The source buffer is this buffer
        at java.nio.ByteBuffer.put(ByteBuffer.java:1023)
        at com.esiscom.music.player.LevelsProcessor.queueInput(LevelsProcessor.kt:39)
        at androidx.media3.common.audio.AudioProcessingPipeline.processData(...)
        at androidx.media3.exoplayer.audio.DefaultAudioSink.processBuffers(...)
```

## Causa raíz

En `player/LevelsProcessor.kt`, el procesador de audio (que mide graves/medios/agudos para las
animaciones) copiaba el buffer así:

```kotlin
val output = replaceOutputBuffer(inputBuffer.remaining())
output.put(inputBuffer)   // ← rompía el audio
```

`AudioProcessingPipeline` puede entregar a `queueInput` **el mismo objeto `ByteBuffer`** que el
procesador devolvió como salida en la iteración anterior. `ByteBuffer.put(ByteBuffer src)`
lanza `IllegalArgumentException("The source buffer is this buffer")` cuando `src === this`, y
esa excepción la recoge ExoPlayer como error fatal de reproducción.

No era un problema de permisos, de la base de datos ni de las portadas: el fallo estaba en la
ruta de audio y afectaba a **todas** las canciones.

## Corrección aplicada

**Paso 1 — el error fatal.** Copiar desde un duplicado en lugar del buffer original:

```kotlin
output.put(inputBuffer.duplicate())
```

Esto quita la excepción, pero **dejó un segundo fallo**: `replaceOutputBuffer()` limpia el
buffer compartido *antes* de que se lea, así que el duplicado pasaba a tener `limit = capacity`
y se copiaban más bytes de los reales. El resultado: ExoPlayer reproducía (posición avanzando,
`STATE_PLAYING`, sin errores) pero **en silencio**, porque el relleno eran ceros.

**Paso 2 — copia sin recorte.** Tomar la instantánea del tamaño y del contenido antes de
reciclar el buffer. Esto eliminó el error de `limit = capacity`, pero aún faltaba consumir el
buffer de entrada.

**Paso 3 — consumir `inputBuffer` (definitivo).** En `logcat`, `AudioTrack` seguía reportando
`[audioTrackData][mute]` porque `source = inputBuffer.duplicate()` tiene su propio cursor y
`inputBuffer.position()` nunca avanzaba. Además, `AudioProcessingPipeline` puede pasar un buffer
vacío (`EMPTY_BUFFER`). La implementación final ignora buffers vacíos y avanza la posición de
entrada hasta el límite:

```kotlin
override fun queueInput(inputBuffer: ByteBuffer) {
    if (!inputBuffer.hasRemaining()) return
    val source = inputBuffer.duplicate()
    val size = source.remaining()
    try {
        analyze(source.asReadOnlyBuffer())
    } catch (e: Exception) {
        resetState()          // el análisis nunca puede romper el audio
    }
    val output = replaceOutputBuffer(size)
    output.put(source)
    output.flip()
    inputBuffer.position(inputBuffer.limit())
}
```

Así se copian exactamente `size` bytes, `Media3` recibe la confirmación de que el buffer fue
consumido y el audio se escucha en el dispositivo.

## Verificación

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.esiscom.music/.MainActivity
# tocar "Reproducir todo"
adb shell dumpsys media_session | grep state=PlaybackState
```

Resultado tras el arreglo:

```
state=PlaybackState {state=3, position=3129, buffered position=74208, speed=1.0, error=null}
```

`state=3` es `STATE_PLAYING`, con la posición avanzando y sin errores en logcat.

## Reglas para no repetir el fallo

1. **Un `AudioProcessor` nunca debe poder romper la reproducción.** Cualquier análisis de audio
   (niveles, visualizadores) debe ir envuelto en `try/catch` dentro de `queueInput` y
   `onConfigure`; si algo falla, el procesador debe comportarse como passthrough y seguir.
2. **No usar `output.put(inputBuffer)`** en un `BaseAudioProcessor`: usar siempre
   `inputBuffer.duplicate()` como origen.
3. **Probar la reproducción después de tocar la ruta de audio.** Los cambios en
   `DefaultRenderersFactory`, `AudioSink` o `AudioProcessor` no se detectan compilando: hay que
   reproducir una canción en un dispositivo y comprobar `dumpsys media_session`.
4. Considerar un ajuste en Ajustes para desactivar el analizador de audio si un dispositivo
   concreto falla, de modo que el usuario siempre pueda recuperar el sonido.
