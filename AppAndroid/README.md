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
- [x] Pantalla de reproducción completa (Now Playing) con seek, portada, shuffle y repeat
- [x] Playlists, favoritos y búsqueda
- [x] Portadas: automáticas desde iTunes cuando falta la imagen, y búsqueda manual con selector
- [x] Animaciones sin portada: barras, ecualizador, pulso y vinilo (selector en Ajustes)
- [x] Espectro de 18 barras bajo la portada, alimentado por los niveles reales del audio
- [x] Pantalla "Acerca de" con el logo de ESISCOM
- [ ] Android Auto (código listo; falta verificar en el coche)
- [ ] Letras sincronizadas
- [ ] Ecualizador y normalización
- [ ] Build de release firmado

> ⚠️ Si el audio deja de sonar, revisa [docs/POSTMORTEM-playback-error.md](docs/POSTMORTEM-playback-error.md):
> un fallo en el `AudioProcessor` de niveles puede tumbar toda la reproducción.

La hoja de ruta completa está en la sección "Android" de `docs/ROADMAP.md` del proyecto web.
Para retomar el trabajo, empieza por [docs/HANDOFF.md](docs/HANDOFF.md): estado real, qué está
verificado, qué no, y las trampas conocidas.
