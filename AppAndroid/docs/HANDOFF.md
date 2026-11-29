# Traspaso — ESISCOM Music (Android)

Documento para quien continúe el trabajo. Resume el estado real, lo que está verificado, lo que
no, y los detalles del entorno que no se ven en el código.

Última actualización: 29 nov 2026 · commit `14b2371`

---

## 1. Qué es esto

App **nativa** de Android del reproductor de ESISCOM. Vive en `AppAndroid/` dentro del repo
`mamueljr/Aura-music`. El proyecto web (PWA, en la raíz del repo) es **independiente**: no
comparte código con la app Android y no hay migración de datos entre ambos.

| Dato | Valor |
| --- | --- |
| Nombre visible | ESISCOM Music |
| Package / applicationId | `com.esiscom.music` |
| minSdk / targetSdk / compileSdk | 26 / 35 / 35 |
| Lenguaje y UI | Kotlin 2.0.21 · Jetpack Compose · Material 3 |
| Build | AGP 8.7.3 · Gradle 8.11.1 (wrapper incluido) · JDK 17 (compila con JDK 21 del sistema) |
| Reproducción | Media3 1.5.1 (`MediaLibraryService`) |
| Datos locales | Room 2.6.1 (versión de esquema 2, migración `MIGRATION_1_2`) |
| Imágenes | Coil 2.7.0 |
| Idiomas | Español e inglés (por idioma del sistema) |

## 2. Cómo compilar e instalar

```bash
cd AppAndroid
./gradlew assembleDebug                 # APK en app/build/outputs/apk/debug/
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.esiscom.music/.MainActivity
```

También hay CI: `.github/workflows/android.yml` compila el APK en cada push a `main` que toque
`AppAndroid/` y lo deja como artefacto `esiscom-music-debug` en la pestaña **Actions**.

`AppAndroid/local.properties` apunta al SDK local y está en `.gitignore`; quien clone debe
crearlo o abrir el proyecto en Android Studio.

## 3. Mapa del código

```
app/src/main/java/com/esiscom/music/
├── EsiscomApp.kt              Application: player, library, userData, visualPrefs
├── MainActivity.kt
├── data/
│   ├── Track.kt               Modelo + URI de portada del MediaStore
│   ├── MediaStoreScanner.kt   Lectura de canciones del dispositivo
│   ├── LibraryRepository.kt   Estado de la biblioteca (StateFlow)
│   ├── VisualPrefs.kt         Estilo de animación elegido (SharedPreferences)
│   ├── local/UserData.kt      Room: playlists, favoritos, portadas + migración
│   ├── local/UserDataRepository.kt
│   └── covers/                CoverSearch (iTunes) y AutoCover
├── player/
│   ├── PlaybackService.kt     MediaLibraryService (app + Android Auto)
│   ├── PlayerController.kt    Puente UI ↔ MediaController, PlayerState
│   ├── MediaItems.kt          Track → MediaItem
│   ├── LevelsProcessor.kt     AudioProcessor que mide graves/medios/agudos
│   └── AudioAnalysis.kt       StateFlow con los niveles para las animaciones
└── ui/
    ├── EsiscomScaffold.kt     Pestañas, NavHost, mini reproductor, portada automática
    ├── PermissionGate.kt      Permiso de audio
    ├── home/ library/ search/ playlists/ settings/ about/ player/
    └── components/            Artwork, TrackList, CoverVisuals, PlayingBars,
                               CoverPicker, Dialogs, Common
```

## 4. Qué está hecho y verificado

Verificado en un **Xiaomi 2201116SC (veux)**, Android con HyperOS:

- Biblioteca desde MediaStore con permiso `READ_MEDIA_AUDIO` (y `READ_EXTERNAL_STORAGE` hasta API 32).
- Reproducción con Media3 y servicio en primer plano (sigue sonando con pantalla bloqueada).
- Mini reproductor, pantalla Now Playing con seek, shuffle, repeat, favoritos.
- Playlists (crear, borrar, añadir/quitar canciones) y favoritos, persistidos en Room.
- Búsqueda por título, artista y álbum.
- Pantalla "Acerca de" con el logo y el crédito a ESISCOM / Emmanuel Rojas.
- Animaciones sin portada: barras, ecualizador, pulso y vinilo; selector en Ajustes.
- Espectro de 18 barras bajo la portada alimentado por los niveles reales del audio.
- Portada automática (iTunes) y selector manual con "usar portada original".

Verificado con `adb shell dumpsys media_session` → `state=3` (`STATE_PLAYING`), posición avanzando
y sin errores en logcat.

## 5. Qué NO está verificado (importante)

1. **Sonido audible en el dispositivo tras el último arreglo.** El estado del reproductor es
   correcto y no hay errores, pero el último arreglo del `AudioProcessor` (ver postmortem) no fue
   confirmado escuchando. **Primera tarea: reproducir una canción y confirmar que se oye.**
2. **Android Auto.** El código está completo (`MediaLibraryService` con Biblioteca / Playlists /
   Favoritos, `automotive_app_desc.xml`, intent-filters de MediaLibraryService y MediaBrowserService)
   y el sistema reconoce el servicio, pero **no se pudo ver la app en el coche**:
   - Android Auto 18.3 del teléfono no tiene la opción "servidor de unidad principal".
   - El Desktop Head Unit (DHU) se conecta por ADB y se cierra con `Failed to start Google
     Automotive Link`.
   - La app tampoco aparecía en "Mostrar otras aplicaciones" de Android Auto.
   - Siguiente paso sugerido: probar con un coche real o con el emulador de Android Automotive de
     Android Studio, y revisar si Android Auto exige que la app esté instalada desde Play Store o
     con "fuentes desconocidas" activado en ajustes de desarrollador.
3. **Portadas online.** La búsqueda y descarga usan `HttpURLConnection` contra la API de iTunes.
   Compila y no lanza excepciones, pero no se comprobó que las portadas aparezcan realmente.
   Nota: iTunes puede no encontrar música regional o de catálogos pequeños.

## 6. Entorno de desarrollo (no está en el repo)

- Android SDK en `~/Android/Sdk`; `ANDROID_HOME` definido. Plataformas 35 y 36.1, build-tools 34–37.
- El **emulador no arranca**: no existe `/dev/kvm` (virtualización desactivada en BIOS). Todo se
  probó en el teléfono físico por USB.
- Para el DHU de Android Auto se instalaron `libc++1` y `libc++abi1` (paquete `extras;google;auto`).
  Se ejecuta con `LD_LIBRARY_PATH=$HOME/Android/Sdk/emulator/lib64 ./desktop-head-unit -c config/default_720p.ini -a localhost:5277`
  y requiere `adb forward tcp:5277 tcp:5277`.
- La PWA original se despliega en GitHub Pages; no tocar su configuración al trabajar en Android.

## 7. Riesgos y trampas conocidas

1. **`AudioProcessor` = punto frágil.** Un fallo ahí tumba toda la reproducción, no solo las
   animaciones. Ver `docs/POSTMORTEM-playback-error.md`. Regla: análisis envuelto en `try/catch`,
   nunca `output.put(inputBuffer)` sin duplicar, y probar reproducción real tras cada cambio.
2. **Migraciones de Room.** Cualquier campo nuevo en las entidades exige subir `version` y añadir
   un `Migration`; si no, la app falla al abrir la base de datos y se pierden playlists/favoritos.
3. **Permisos.** Android 13+ usa `READ_MEDIA_AUDIO`; versiones anteriores
   `READ_EXTERNAL_STORAGE`. `PermissionGate` decide según la API.
4. **Icono de la app.** El vector `ic_launcher_foreground.xml` es una aproximación de la "E" de
   ESISCOM dibujada a mano. Si existe el logo oficial en PNG/SVG, reemplazarlo y generar los
   mipmaps con Android Studio (Image Asset).
5. **Android Auto y Play Store.** Para publicar en Play, la app de música debe pasar la revisión de
   la categoría "Media" y declarar el servicio correctamente.

## 8. Siguientes pasos sugeridos (en orden)

1. Confirmar que se escucha audio en el teléfono.
2. Verificar portadas automáticas y manuales con canciones reales.
3. Resolver Android Auto (coche real o emulador Automotive).
4. Letras sincronizadas (la PWA ya usa LRCLIB; hay `services/lyrics` como referencia de la API).
5. Ecualizador de 10 bandas con `android.media.audiofx.Equalizer` sobre la sesión de audio.
6. Estadísticas de escucha (plays y tiempo) con Room.
7. Build de release firmado (`keystore` propio; no hay ninguno en el repo).

## 9. Historial reciente

```
14b2371 feat(android): animations, cover art, Android Auto and ESISCOM branding
        + fix del fallo de reproducción en dos pasos (ver postmortem)
e51cac0 fix(android): add missing rememberSaveable and Column imports
87931fe feat(android): add native ESISCOM Music app (library, player, playlists, now playing)
```

Documentos relacionados: `AppAndroid/README.md`, `AppAndroid/docs/POSTMORTEM-playback-error.md`,
`docs/ROADMAP.md` (sección Android).
