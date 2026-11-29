# ESISCOM Music (Android)

App nativa para Android del reproductor de música de ESISCOM. Está escrita en Kotlin con Jetpack Compose y Material 3.

Package: `com.esiscom.music` · minSdk 26 (Android 8.0) · compileSdk 35

## Requisitos

- Android Studio (Ladybug o más reciente) con Android SDK 35
- JDK 17 o 21

## Compilar y ejecutar

Desde Android Studio: **Open** → selecciona la carpeta `AppAndroid/` → Run.

Desde terminal:

```bash
cd AppAndroid
./gradlew assembleDebug        # APK en app/build/outputs/apk/debug/
./gradlew installDebug         # instala en el dispositivo o emulador conectado
```

## Estado

- [x] Proyecto base (Gradle, Compose, tema con los colores de la PWA)
- [x] Navegación inferior: Inicio, Biblioteca, Buscar, Favoritos, Ajustes
- [x] Textos en español e inglés
- [x] Permisos y escaneo de biblioteca con MediaStore (vista Biblioteca con todas las canciones)
- [x] Reproductor con Media3 y servicio en primer plano (`PlaybackService`), mini reproductor con play/pausa y siguiente
- [ ] Pantalla de reproducción completa (Now Playing) con seek, portada y shuffle/repeat
- [ ] Now Playing, cola y letras sincronizadas
- [ ] Playlists, favoritos, búsqueda y estadísticas
- [ ] Ecualizador y normalización
- [ ] Build de release firmado

La hoja de ruta completa está en la sección "Android" de `docs/ROADMAP.md` del proyecto web.
