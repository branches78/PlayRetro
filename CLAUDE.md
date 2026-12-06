# GameStation — instrucciones para Claude

GameStation es un fork independiente de [Lemuroid](https://github.com/Swordfish90/Lemuroid) (GPL-3.0),
un emulador para Android con interfaz para teléfono (Jetpack Compose) y para Android TV (Leanback).
No se sincroniza con Lemuroid: el código es propio y va por su cuenta.

## Reglas de trabajo (obligatorias)

1. **Idioma:** responde siempre en **español**, incluidos los mensajes cortos de progreso y los resúmenes.
   Los **comentarios dentro del código** van en **inglés**, como el resto del código.
2. **Autorización:** no corrijas, edites ni compiles nada hasta que el usuario lo autorice explícitamente.
   Investigar y leer código sí está permitido. Cada cambio o compilación necesita su propia autorización.
3. **Una corrección a la vez:** el usuario menciona las correcciones una por una; aplica solo la que pide.
4. **Revisiones de código muerto, bugs o seguridad:** empieza siempre por un **resumen de hallazgos**
   (cantidad por tipo y gravedad) y después el detalle. No corrijas nada hasta que el usuario lo apruebe.
   Ojo: `lemuroid-cores` (submódulo con los módulos de núcleos de Play) usa recursos de la app que no aparecen al buscar,
   como `res/values/core_names.xml` (`dist:title` de los módulos de núcleos de Play): no son código muerto.
5. **Diseño:** antes de cambios visuales grandes, ofrece un mockup.
6. **Commits:** no hagas commit ni push de nada hasta que el usuario lo diga, aunque un hook lo pida.
7. **Textos en todos los idiomas:** cualquier cambio de texto visible se aplica al español, al inglés por
   defecto (`values/`) y a **todos** los idiomas de `res/values-*/strings.xml`, con traducción propia.
   Si a un idioma le falta la cadena, se añade. Los saltos de línea dentro de un texto se escriben como `\n`:
   Android convierte en un espacio los saltos de línea escritos tal cual en `strings.xml`.

## Trabajo en la nube vs. local

- **En la nube** (claude.ai/code): solo se hacen **correcciones de código**, commit y push.
  **No compiles** ni intentes instalar el APK: la nube no tiene el SDK de Android configurado
  ni acceso a los dispositivos del usuario.
- **En local** (PC del usuario, Windows): se compila, se copia el APK y se instala en la TV.
  - Repositorio: `D:\Descargas\Proyectos\PlayRetro\Source-Code` (remoto `https://github.com/branches78/PlayRetro.git`)
  - Carpeta `D:\Descargas\Proyectos\PlayRetro\Releases\` (en cmd, cambiar de unidad con `cd /d`):
    - APK de depuración (`assembleFreeDynamicDebug`, sale de `lemuroid-app\build\outputs\apk\freeDynamic\debug\`):
      `APK-Debug-Releases\PlayRetro-debug-<versión>.apk` (p. ej. `PlayRetro-debug-1.0.0.apk`).
    - APK de GitHub (`:lemuroid-app:assembleFreeDynamicRelease`): `APK-Releases\PlayRetro-<versión>.apk`.
    - AAB de Play (`:lemuroid-app:bundlePlayDynamicRelease`, solo ARM):
      `AAB-Releases\PlayRetro-<versión>-vc<versionCode>.aab` (p. ej. `PlayRetro-1.0.0-vc5.aab`). Cada AAB nuevo para
      Play necesita un `versionCode` mayor que el último publicado.
    - Primero se compila el de depuración para probar; el APK de GitHub y el AAB, juntos, cuando el usuario lo diga.
  - Compilar con `JAVA_HOME=C:\Users\Ricardo\.jdks\jbr-21.0.11` (el JDK de Android Studio es Java 25, demasiado nuevo
    para Gradle 8.10.2): `./gradlew --no-daemon :lemuroid-app:assembleFreeDynamicDebug`
  - SDK en `D:\Aplicaciones\AndroidSDK` (`local.properties`, no se sube al repositorio).
  - Tras cada compilación autorizada, instalar **solo en la TV** (BuzzTV, modelo adb `G_Series`; su IP cambia con el router nuevo: buscarla con `..\Tools\find-tv.ps1 -LastIp <última>`, que la deja conectada e imprime `ip:5555`) con
    `adb install -r`, **sin abrir la app**. En el teléfono la instala el usuario.

## Datos del proyecto

- **Nombre visible:** **PlayRetro** ("GameStation" ya existía en Play Store y "RetroDeck" es un proyecto de PC conocido). Se define en
  `lemuroid-app/build.gradle.kts` (`lemuroid_name`), en los textos de `strings.xml` y en el banner de TV
  (`res/mipmap-xhdpi/ic_banner.png`). El repositorio, las carpetas y los nombres internos siguen como GameStation.
  **Logo:** el nombre en letras de píxeles (original en `..\Pictures\PlayRetro.jpg`), recortado en blanco sobre
  transparente en `res/drawable-nodpi/playretro_logo.png` y teñido con el verde fluorescente del icono
  (`playretro_brand_green`, #00C64E; en la barra de TV con `android:tint`, `app:tint` no se aplica). Va a la
  derecha de la barra de pestañas de TV (`tv_app_name`), en la barra superior de las pestañas del móvil (salvo Ajustes) y arriba de
  Ajustes del móvil (`shared/about/PlayRetroLogo.kt`, `AppLogoHeader`), y en el banner de TV, a la derecha del icono, sobre el fondo oscuro de la app.
  Imágenes para la Play Console en `D:\Descargas\Proyectos\PlayRetro\Play-Assets` (banner de TV 1280×720 y feature
  graphic 1024×500). **Icono del lanzador:** mando negro con botones blancos sobre verde #00C64E
  (`lemuroid_launcher_foreground.xml`, `lemuroid_launcher_background`, PNG de `mipmap-*` y canal de TV), el de la
  primera versión del fork.
- `applicationId`: `com.playretro.tv` (debug: `com.playretro.tv.debug`), versión `1.2.1` (`versionCode` 18; Play ya había usado el 1 en un borrador descartado). Los launchers muestran `launcher_name` (resValue por tipo de compilación: "PlayRetro Debug" en debug, "PlayRetro" en release) como nombre de la app y de `MainActivity` y `MainTVActivity` (el launcher de Google TV toma el de la app, no el de la actividad); el resto de la app usa `lemuroid_name`.
  Antes era `com.gamestation.tv`: es una app distinta para Android, así que la antigua hay que desinstalarla aparte
  y sus datos (partidas, ajustes, biblioteca) no pasan a la nueva.
- Variante que se compila: **freeDynamicDebug** (sin librerías de Google; los cores se descargan al usarlos).
  La sincronización con Google Drive solo existe en la variante `play`: Google Sign-In y carpeta privada (`drive.appdata`).
  Clientes Android en Google Cloud (proyecto PlayRetro, publicado el 2026-11-26: cualquier cuenta de Google puede entrar): `com.playretro.tv` con la SHA-1 de la firma
  de apps de Play y `com.playretro.tv.debug` con la de `debug.keystore` del repositorio. El método por código no sirve:
  Google rechaza `drive.appdata` con él (`invalid_scope`), aunque su documentación lo incluye.
- Tema fijo en teléfono y TV (sin Material You): blanco para textos de acento, iconos e interruptores; la lupa y la nube de TV usan el verde del logo (`playretro_brand_green`, icono oscuro; blancas con foco)
  (`primary`; solo el logo es verde) y verde oscuro #3A4B39 para rellenos (`primaryContainer`, `secondaryContainer`).
  Un tono casi gris del verde del logo (`playretro_soft_green`, #54635A, con contenido blanco) va en los interruptores
  (`BrandGreenFills` en `Components.kt`), en la pestaña seleccionada de TV cuando la barra no tiene el foco
  (`tv_tab_selected_background`) y en el botón seleccionado de la barra inferior del móvil (`MainNavigationBar.kt`). Colores en
  `lemuroid-app/src/main/java/.../mobile/shared/compose/ui/Color.kt` y `res/values/material-colors.xml` (deben coincidir). Solo hay tema oscuro (`AppTheme` siempre usa `DarkColorScheme`).
- **Idioma (solo debug):** Ajustes → Otros tiene "Idioma" solo en la versión debug y con Android 13+ (`DebugLanguageSetting.kt`, idioma por app de `LocaleManager`), para tomar las capturas de la Play Store en todos los idiomas; la lista está escrita a mano en `APP_LANGUAGES` y debe coincidir con las carpetas `res/values-*` (un idioma nuevo se añade ahí también).
- Base de datos de la app (Room): versión 11 (`fileSize` y `fileLastModified` para detectar archivos cambiados al re-escanear).

## Piezas importantes

- **Inicio (filas):** `app/shared/home/HomeDynamicRows.kt` (filas dinámicas compartidas por móvil y TV),
  `mobile/feature/home/HomeScreen.kt`, `tv/home/TVHomeFragment.kt`.
  Orden: Continuar jugando, Favoritos, Añadidos recientemente, Porque jugaste, Vuelve a jugar, Descubrir,
  Clásicos de…, Más de…. Las filas sin juegos se ocultan (Añadidos recientemente siempre tiene juegos);
  con la biblioteca vacía no hay filas. Descubrir (`shared/home/HomeDiscovery.kt`, móvil y TV) muestra juegos sin
  jugar de distintas consolas (una de cada en turno), en un orden que cambia cada día y cada vez que se juega; si no
  hay bastantes, completa con los jugados hace más tiempo (solo queda vacía sin juegos). En el móvil no se muestra hasta leer la biblioteca (`UIState.loaded`): su mensaje de fila vacía salía un instante al abrir. En la TV, Descubrir va siempre primero y sin título, como lista inmersiva
  (ver más abajo).
- **Descubrir inmersivo (TV):** al enfocar un juego de la primera fila se muestran arriba su título, consola ·
  desarrollador · región y descripción, en el mismo orden que en la ficha (`tv_home_immersive_info.xml`, `TVHomeFragment.showImmersiveGame`), y detrás de la barra
  de pestañas una captura del juego arriba a la derecha con degradado (en árabe y hebreo, arriba a la izquierda y con el
  degradado lateral del lado derecho, el de los textos; también en la ficha) (`tv/home/TVBackdropView.kt`, en el layout de
  `TVMainTabsFragment`, `setHomeBackdrop`; la barra se vuelve transparente mientras se ve). Captura: `Named_Snaps` del
  servidor de carátulas, si no `Named_Titles` y si no la carátula difuminada. Descripción: Wikipedia en el idioma del
  dispositivo (o inglés), buscando el juego en Wikidata por título y consola (`shared/details/GameDescriptionProvider.kt`,
  caché en las preferencias `game_descriptions`; si el título con dos puntos no da resultados, p. ej. "Pokemon: Red
  Version", se busca otra vez sin ellos; se aceptan videojuegos y recopilaciones, Q7889 y Q16070115, p. ej.
  "Street Fighter Collection"). Se elige el resultado con página en el idioma o en inglés (la versión de una consola
  suele ser un elemento sin página), preferido el de la consola; si no aparece por nombre, búsqueda de texto entre los
  juegos de la consola (`haswbstatement:P400`) con el mismo nombre o hasta 2 palabras más ("Disney's Aladdin"; nombres
  `mul` como "Contra") y, al final, la parte antes de los dos puntos, solo si es de la consola ("Galaga"). Se quita
  "Rev PRG1" fuera de paréntesis. Las consultas van de una en una (`Mutex`) y un 429 de Wikidata se reintenta. Si `thumbnails.libretro.com` no responde (en noviembre de 2026 dio 404 para
  todo), `ThumbnailFallbackInterceptor` pide la misma imagen a la copia de GitHub
  (`raw.githubusercontent.com/libretro-thumbnails/<Sistema_con_guiones_bajos>/master/...`) y recuerda la que funcionó
  (preferencias `thumbnail_fallbacks_v3`). Los juegos de varios discos (`.m3u`) se identifican sin "(Disc N)",
  pero sus carátulas lo llevan: también se prueba con "(Disc 1)" tras la región. Captura y descripción esperan 300 ms con el foco quieto. Al bajar a
  otras filas, los textos y la captura se ocultan. Medidas de la guía de Android TV (pantalla de 960×540 dp): captura 16:9 de 758×426 dp arriba a la derecha, recortada a su vista
  y con bordes difuminados (degradados suavizados a la izquierda, abajo y arriba, con un tramo opaco en el borde). Muchas
  capturas (p. ej. de N64) traen franjas negras a los lados: se recortan al cargarlas
  (`shared/covers/TrimBlackBordersTransformation.kt`).
  Los textos (título de 1 línea a 32 sp; debajo, sistema, desarrollador y región en pequeño; descripción de 2 líneas; 485 dp de
  ancho, `tv_home_immersive_info.xml`) acaban 30 dp por encima de las tarjetas (`tv_immersive_info_gap`), y las tarjetas
  de la fila inmersiva van a 267 dp del borde superior del contenido (347 dp de la pantalla, la fila siguiente asoma
  86 dp); las demás filas, al enfocarse, a 46 dp, para que se vea
  su título sin que asome el borde inferior de la fila anterior bajo la barra
  (`TVHomeFragment.updateRowsAlignment`; Leanback alinea por las tarjetas, no por el título, y la alineación se cambia
  al seleccionar fila). Tarjeta enfocada ampliada 1.1 (`ZOOM_FACTOR_SMALL`), como pide la guía.
- **TV:** pantalla de inicio con pestañas (Inicio, Consolas, Ajustes; Acerca de está dentro de Ajustes) en `tv/main/TVMainTabsFragment.kt`,
  todas con márgenes laterales de 58 dp, como pide la guía (`tv_content_side_margin`; el ancho del contenido es el de la
  pantalla menos ambos márgenes, `TVHomeFragment.contentWidth`; en Ajustes es el padding de Compose). La píldora de la pestaña es una vista
  aparte (`tv_tab_pill`) que se desliza a la pestaña elegida (blanca con texto oscuro si la barra tiene el foco, verde si
  no) y el contenido entra desde el lado de la pestaña nueva (`res/anim/tv_tab_*`, `tv_tab_animation_duration`).
  Medidas de la guía de pestañas de Android TV escaladas a texto de 16 sp (`res/values/tv-tabs.xml`, estilo
  `GameStationTVTab`): píldora de 36 dp, icono de 20 dp a la izquierda (los del móvil: relleno en la pestaña elegida,
  contorno en las demás, `ic_tv_tab_*`), márgenes 14/7/18 dp. La lupa y la nube son botones redondos del mismo alto
  (`tv_search_orb`, `tv_sync_orb`, `ImageView` con `tv_top_bar_button`). Una pestaña cambia de color e icono
  (`isSelected`) cuando la píldora que se desliza ya cubre su icono y su texto (`pillTab`, `coversLabel` en
  `TVMainTabsFragment.movePill`; al terminar la animación como respaldo), no antes. Las filas de Inicio avanzan de una tarjeta
  en una con la enfocada en la primera posición y se recortan en ese ancho (`HomeListRowPresenter` en `TVHomeFragment.kt`).
  Los juegos de una consola (`tv/games/TVGamesFragment.kt`) y "Mostrar todo" de Favoritos (`tv/favorites/TVFavoritesFragment.kt`)
  se abren dentro de su pestaña, sin ocultar la barra (`showSystemGames` / `showFavorites`; Atrás vuelve a la pestaña),
  con tarjetas cuadradas, 5 por fila en el ancho del contenido y alineadas a la izquierda (`TVTabGrids.setUpHomeCardsGrid`,
  también en Consolas). Al volver de la ficha, la rejilla de una consola vuelve al juego abierto
  (`TVGamesFragment.positionToRefocus`). El abecedario va dentro del margen derecho.
  Con más de 12 juegos (`tv_alphabet_min_games`), los de una consola tienen a la derecha un abecedario (`#`, A–Z;
  `tv/games/TVAlphabetBar.kt`): → desde la última columna entra en él, ↑ ↓ saltan al primer juego de cada letra
  (muestra la letra grande y marca con borde el juego de destino) y OK o ← vuelven a la rejilla. Las posiciones salen de
  `GameDao.selectNamesBySystems`, con el mismo orden que la rejilla.
  "Configurar núcleo" del menú de un juego muestra las opciones dentro de la misma ventana (`TVGameContextMenu.kt`).
  El título de esas rejillas va alineado a la izquierda sobre una franja opaca, y las carátulas pasan por debajo al
  hacer scroll (`TVTabGrids.addTitle`). La pestaña se llama "Consolas" también en el móvil (`title_consoles`). En el móvil, Consolas tiene el mismo botón de lista/cuadrícula que los juegos de una consola, con su propio modo guardado (`systems_grid_mode`, `MainViewModel`), y la cuadrícula es de 3 por fila (`MetaSystemScreen.kt`).
  El foco no sale del contenido de una pestaña con ←, → o ↓ (antes ← en la primera tarjeta saltaba a la lupa);
  con ↑ va a la pestaña seleccionada (`TVMainTabsFragment.onFocusSearch`). Las rejillas de TV no oscurecen las tarjetas sin foco (`VerticalGridPresenter(..., useFocusDimmer = false)`); Ajustes de TV reutilizan las
  pantallas Compose del móvil (`tv/settings/TVSettingsTabFragment.kt`, ver "Ajustes (TV)" más abajo; `SettingsViewModel` da sus valores reales desde el primer cuadro, sin estados vacíos, para que la pestaña no salte al entrar deslizándose). Armarla costaba ~300 ms, más que el deslizamiento (280 ms), así que aparecía de golpe: `TVMainTabsFragment` la crea una sola vez cuando el foco lleva 2 s quieto (cada movimiento reinicia la espera, para que la pausa de armarla no caiga sobre un cambio de pestaña) en su propio contenedor (`tv_settings_content`, invisible y no `gone` para que también quede medida) y solo la muestra u oculta con las mismas animaciones (si se elige antes de estar armada, el selector se mueve primero y se arma cuando terminó y el texto oscuro de la pestaña ya se dibujó —`awaitFrame`—, y aparece sin fundido); al ocultarse vuelve a la lista principal (`showMainScreen`); al abrir una sub-opción el foco va a su primera
  opción y al volver con Atrás a la que la abrió (`TVSettingsDestination` + `SettingsFocusMemory.kt`, que registra las
  filas de `Components.kt`; la primera es la que está más arriba en pantalla; como pantallas como Dispositivos externos
  cargan sus opciones en segundo plano, durante 3 s el foco sigue a la de más arriba mientras el usuario no lo mueva); estilo de tarjetas en `tv/shared/TVCardStyle.kt`.
- **Carátulas:** forma por sistema en `app/shared/covers/CoverAspectRatio.kt`, sustituida por la forma real de cada
  carátula una vez cargada (`CoverRatioCache.kt`). Cada tarjeta tiene la forma real de su carátula, sin franjas:
  en las filas de Inicio todas tienen el mismo alto y el ancho de su carátula (móvil: el alto de una caja vertical de
  un tercio de la fila, `homeCardWidth`; TV: el alto de una tarjeta 16:9 de las 5 del ancho del contenido, unos 86 dp,
  `tv_home_row_cards`, `tv_home_row_card_spacing`). En las rejillas cada juego ocupa una celda fija para que las
  columnas sigan alineadas y la tarjeta toma la forma de la carátula dentro: móvil `LemuroidGameGridCard` (celda con
  la forma del sistema en una consola y cuadrada en Favoritos; como en la TV, una tarjeta con la carátula y debajo nombre
  (1 línea) y subtítulo, del ancho de la carátula y arriba de la celda, centrada a lo ancho, para que todas las carátulas
  de una fila empiecen a la misma altura; en las filas de Inicio todas las celdas de una fila tienen la misma forma,
  la de su consola si todos los juegos son de una y cuadrada si hay varias, para que la fila no cambie de alto al desplazarla); TV
  `GamePresenter(fitInCell = true)` (celda cuadrada, 5 por fila, `tv_home_cards_per_row`, tarjeta arriba de la celda
  y centrada a lo ancho con márgenes, `placeInCell`, en las rejillas y en las filas de Inicio). Canal de la pantalla principal de la TV (`tv/channel/ChannelHandler.kt`): los juegos de "Continuar
  jugando" (misma consulta y orden), con un póster 16:9 hecho por la app con la carátula entera centrada
  (`ChannelPosterProvider`, archivos en `channel-posters`); se actualiza al abrir la app, al cerrar un juego, al
  marcar favoritos y tras una sincronización con cambios. El canal se busca por ser de la app, no por nombre: se
  conserva el que muestra el inicio (el creado cuando la app se llamaba GameStation), se renombra y se borran los
  sobrantes. En las filas de Inicio de la TV las carátulas van en celdas cuadradas de 5 por fila, sin la sombra de
  Leanback (`shadowEnabled = false`, pintaba la celda entera) ni sus esquinas (`enableChildRoundedCorners(false)`,
  reemplazaban el contorno redondeado de 12 dp de `TVCardStyle`); las filas sin foco no usan la capa oscura de Leanback
  (un rectángulo que tapaba las esquinas redondeadas) sino un filtro de color en la tarjeta misma
  (`HomeListRowPresenter.applySelectLevelToChild`). Las rejillas de juegos (consola y Favoritos) usan
  `TVTabGrids.gamesGridPresenter` (zoom 1.1 como las filas, sin sombra ni esquinas de Leanback) y `setUpGamesGrid`
  (`tv_games_grid_row_spacing`, 20 dp entre filas para que el zoom de una carátula alta no tape la fila de abajo; se alinean desde arriba de la
  tarjeta, `itemAlignmentOffset` = media celda, porque sin el contenedor de la sombra cada tarjeta mide lo que su carátula
  y alineando por su centro las filas subían y bajaban al ir a izquierda o derecha); la fila inmersiva está en `tv_immersive_row_top`
  (215 dp; los textos siguen terminando a 185 dp, solo se acortó el espacio entre la descripción y la fila; más arriba asoman cortadas las letras del título de "Seguir jugando") para que quepan las tarjetas con su nombre y el zoom aun con carátulas altas.
  `GamePresenter.placeInCell` compara los cuatro márgenes (el superior siempre es 0 y una
  tarjeta reciclada conservaba el inferior viejo: la fila cambiaba de alto al desplazarla). Alternativas de nombre y caché de
  resultados en `ThumbnailFallbackInterceptor.kt`. Reconocimiento de juegos (CRC, TOSEC → No-Intro, búsqueda por título)
  en `lemuroid-metadata-libretro-db/.../LibretroDBMetadataProvider.kt`.
- **Texto bajo las tarjetas de juegos** (`utils/games/GameCardSubtitle.kt`, móvil y TV): la consola en Inicio, Favoritos
  y Búsqueda; el desarrollador dentro de una consola (vacío si no hay). El cuadro de la biblioteca vacía lleva el
  borde fino de las tarjetas de Ajustes (`outlineVariant`, #424940).
- **Orientación de pantalla (móvil):** Ajustes → Pantalla, debajo de "Alineación de la imagen"
  (`pref_key_game_orientation`: Automática por defecto, horizontal, horizontal invertida, vertical, vertical
  invertida); `GameActivity` la aplica al abrir un juego.
- **Botones de diálogos y formularios** (`utils/android/PlayRetroButton.kt`): píldora verde oscuro con texto blanco,
  blanca con texto oscuro al enfocar, como los de la ficha. Tarjetas de Ajustes con fondo `surfaceContainer`
  (filas transparentes); las opciones de las secciones, y las tarjetas de Novedades y Acerca de, son tarjetas sueltas
  con ese relleno y sin borde, en el móvil y en la TV (`LocalSettingsItemCards`, `settingsItemCardModifier`). Las
  filas son `SettingsTile` (`Components.kt`, un `ListItem` de Material 3 en vez de las filas de compose-settings): con una
  descripción de dos líneas el `ListItem` sube el icono, la flecha y el interruptor arriba, así que la fila mide lo de sus
  textos (`IntrinsicSize.Min`) y esos elementos van centrados en ese alto. El interruptor solo muestra el valor: cambia
  la fila entera (`toggleable`).
- **Frecuencia de pantalla (móvil):** mientras hay un juego abierto se pide el modo de 60 Hz
  (`GameActivity.preferGameRefreshRate`): el emulador avanza un fotograma por refresco y en pantallas de 90/120 Hz
  adaptables el juego se aceleraba al tocar la pantalla.
- **Iconos de la interfaz:** Material Symbols Rounded (repositorio `google/material-design-icons`, Apache 2.0), en
  contorno salvo la pestaña o sección elegida, el favorito marcado y Jugar (relleno). En Compose,
  `shared/icons/PlayRetroIcons.kt` (rutas de los vectores, cuadrícula de 960); en vistas, los `ic_*` de `res/drawable`.
  Ya no se usa `material-icons-extended`. Para un icono nuevo, bajar su XML de
  `symbols/android/<nombre>/materialsymbolsrounded/<nombre>_24px.xml` (o `_fill1_24px.xml`).
- **Iconos de sistemas:** PNG del tema "FlatUI" de RetroArch (`retroarch-assets`, CC BY 4.0, crédito en `README.md`)
  en `retrograde-app-shared/src/main/res/drawable-nodpi/game_system_*.png`, sobre fondo oscuro de tarjeta.
- **Opciones de cores:** Ajustes → Otros → Cores lista todos los sistemas (`CoresSelectionScreen.kt`) y cada uno abre
  `CoreOptionsSettingsScreen.kt` (ruta `settings/cores/{systemId}`, también en la TV). Las opciones y sus valores los
  envía el core al jugar y se guardan en `lib/core/CoreOptionsCache.kt` (Harmony, el juego corre en el proceso `:game`).
  Las filas son las mismas que en el menú del juego (`shared/coreoptions/CoreOptionsItems.kt`) y comparten los valores.
  Valores por defecto de la app en `GameSystem.kt` (`defaultSettings`): Dynarec de PlayStation y JIT de DS activados.
  **Por juego:** en los juegos sin jugar cuya consola tiene más de un núcleo, la ficha y el menú de pulsación larga
  (móvil y TV) muestran "Seleccionar núcleo" (`canSelectCore` en `shared/details/GameDetailsActions.kt`), que abre la
  misma pantalla que "Configurar núcleo". Este solo aparece tras jugar y si hay algo que configurar
  (`canConfigureCore`: más de un núcleo en la consola, u opciones expuestas por la app que el núcleo informó; Snes9x,
  MAME 2003-Plus, ProSystem, Beetle PCE Fast, Beetle NGP y DOSBox Pure no tienen ninguna). "Configurar núcleo" de un juego y el menú
  dentro del juego tienen las pestañas "Solo este juego"
  (a la izquierda y elegida por defecto) y "Todos los juegos de [consola]" (`CoreOptionsScope`,
  `CoreOptionsScopeSelector.kt`). Los valores de un juego se guardan como `cvg_<gameId>_<opción>` y el core propio como
  `pref_key_game_core_selection_<gameId>`; al jugar mandan sobre los de la consola (`CoreVariablesManager`,
  `CoresSelection.getCoreConfigForGame`). Las opciones cambiadas llevan la marca "Este juego".
  **Relación de aspecto** (grupo "Pantalla"): Nintendo 64 (`mupen64plus-aspect`: 4:3 y 16:9 adjusted = pantalla ancha;
  el 16:9 estirado se ocultó porque no se ve bien) y SwanStation (`swanstation_Display_AspectRatio` + widescreen hack).
  mupen64plus-next solo lee el aspecto y la resolución al cargar el juego: si cambian en el menú del juego, la app guarda
  el punto actual, cierra el juego y lo vuelve a abrir desde ahí (`STARTUP_ONLY_OPTIONS` en
  `GameViewModelRetroGameView`, `RESULT_RELOAD` en `BaseGameActivity`, `GameLaunchTaskHandler.handleGameReload`).
  SwanStation aplica el aspecto al momento. PCSX ReARMed no la tiene:
  se indica que hay que elegir SwanStation para ese juego. LibretroDroid no permite forzar la proporción desde la app.
- **Cores (descarga):** la app los baja de `github.com/branches78/PlayRetroCores` (fork de LemuroidCores), etiqueta
  `pr-1.0.2`, ruta `lemuroid_core_<core>/src/main/jniLibs/<abi>/lib<core>_libretro_android.so`
  (`baseUri` en `lemuroid-app-ext-free/.../CoreUpdaterImpl.kt`; `CORES_VERSION` y las huellas de cada core en
  `CoreChecksums.kt`, junto a él). Para añadir o actualizar un core: subirlo a `master` de PlayRetroCores, crear una
  etiqueta nueva, cambiar `CORES_VERSION` y regenerar las huellas (si no coinciden, la app rechaza el core; son ids de
  blob de git, se pueden calcular antes de subir con `git hash-object`). Los cores se bajan del buildbot de libretro
  (`nightly/android/latest/<abi>/<core>_libretro_android.so.zip`, como `lemuroid-cores/update_cores.ipy`). En
  `pr-1.0.2` (2026-11-14) se actualizaron DOSBox Pure, FCEUmm, Gambatte, Genesis Plus GX, Handy, Beetle NGP/PCE
  Fast/WonderSwan, mGBA, ProSystem, Snes9x, DeSmuME, Citra (solo arm64; las demás ABIs son archivos vacíos) y PPSSPP
  (corrige el cierre al guardar/cargar estados), compilados con NDK r29: Play avisaba que estaban hechos con un NDK
  antiguo (página de 16 KB). melonDS (el core de DS que se usa; es melonDS DS 1.2.0) no cambió.
  La versión de Play no descarga cores (Play prohíbe bajar código nativo de fuera): van como módulos dinámicos
  desde el submódulo `lemuroid-cores`, que apunta a PlayRetroCores `pr-1.0.2`. Los `bundled-cores` son enlaces
  simbólicos a los de cada módulo. Se baja con `git submodule update --init --depth 1` (~820 MB).
  PlayStation tiene dos cores: PCSX ReARMed (por defecto) y SwanStation (necesita BIOS scph5500/5501/5502).
  SwanStation dibuja por software (`swanstation_GPU_Renderer` = Software en sus `defaultSettings`): con Auto/OpenGL
  pide un contexto de OpenGL de escritorio, LibretroDroid se lo da y sus shaders GLSL 130 no compilan en OpenGL ES
  (pantalla negra con sonido). Resolución interna y PGXP (solo OpenGL) se ocultaron; sus textos siguen en strings.
  Pendiente: rechazar OPENGL/OPENGL_CORE en LibretroDroid (ya se compila en el proyecto) para que pase a OpenGL ES.
  SwanStation tampoco da el disco actual: `getCurrentDisk` de LibretroDroid hacía caer el proceso del juego al abrir
  el menú (L3+R3) y al guardar el estado al salir. `SystemCoreConfig.supportsDiskControl = false`: no se consulta
  el disco y el menú no muestra "Cambiar disco" (para varios discos, PCSX ReARMed).
  Los archivos extra de PSP (`assets/ppsspp.zip`, versión 1.15) también se bajan de PlayRetroCores, por el commit
  de esa versión (`PPSSPPAssetsManager.kt`). Las descargas de cores se hacen a un `.part` y se renombran al terminar.
- **Carpeta de red (SMB):** "Directorio" en Ajustes (móvil y TV) abre "Origen de tus juegos"
  (`mobile/feature/settings/smb/LibrarySourceDialog.kt`): carpeta del dispositivo (el selector de siempre) o carpeta de
  red; solo una a la vez (`SmbConfigStore.librarySource`; los proveedores local y SAF no listan nada con SMB y al
  cambiar se re-escanea, así que desaparecen los juegos del otro origen). El formulario (`SmbSettingsScreen.kt`, ruta
  `settings/smb`) guarda servidor, ruta desde el recurso compartido, usuario y contraseña (cifrada con una clave del
  almacén de Android, `SmbConfigStore`); botones Probar, Guardar y Cancelar centrados (Probar no se desactiva mientras
  prueba, para no perder el foco). En la TV lleva el título arriba y los campos solo abren el teclado al pulsar OK
  (`SmbTextField`); la tecla del teclado es "siguiente". El campo se queda la tecla → para su cursor, así que el ojo de la contraseña se alcanza con → explícitamente (`trailingIconFocus`) y ← vuelve al campo. Botones de diálogos y formularios con borde blanco al
  enfocar (`utils/android/FocusBorder.kt`). Librería **smbj** 0.13.0 (SMB2/3, con
  BouncyCastle). `lib/storage/smb/`: `SmbShare` (conexión, listar, leer), `SmbStorageProvider` (URIs
  `smb://servidor/recurso/ruta`, una conexión reutilizada, lectura en bloques de 1 MB; los núcleos que leen por descriptor de archivo —PCSX
  ReARMed, PPSSPP, Citra— leen el juego directamente del NAS con `SmbProxyFile`, bloques de 1 MB y 8 en memoria, y
  si la conexión se cierra a mitad de partida vuelve a conectar y reintenta hasta 4 veces (sin timeout de socket,
  que cortaba conexiones solo por estar quietas, y cerrando las rotas en segundo plano para no esperar 30 s); los
  demás copian la ROM a la caché `smb-games` la primera vez, con `.part` mientras se copia). Los juegos dentro de un `.zip` (local, SAF y SMB) también se extraen a un `.part` (`extractEntryToFile` en `FileKt.kt`): una extracción cortada no deja un juego truncado en la caché. `DocumentFileParser` lee con la función de cada proveedor. Con la biblioteca vacía, "Elegir
  carpeta" (Inicio del móvil y tarjeta de Inicio/Consolas en TV) abre `shared/settings/LibrarySourceActivity.kt`:
  el mismo diálogo de origen y, si se elige SMB, el formulario en la misma actividad (en la TV, con `NoFocusFill` y
  `rememberEdgeBringIntoViewSpec` como en Ajustes, ver "Ajustes (TV)").
  Mientras se ve "Cargando tus juegos" en la TV no se muestran la captura ni los textos de la lista inmersiva.
  **Sincronización por SMB** (`lib/savesync/SmbSaveSync.kt`): en la variante sin Google es la única
  (`lemuroid-app-ext-free/.../SaveSyncManagerImpl.kt`); en la de Play se elige Google Drive o la carpeta de red
  (`pref_key_save_sync_provider`, "Sincronizar con" en Ajustes → Sincronización). Con la biblioteca en SMB o en el dispositivo: "Configurar"
  abre el formulario SMB dentro de Ajustes (ruta `MainRoute.SETTINGS_SMB_SYNC`, móvil y TV, con título y barra superior);
  con biblioteca local, guardarlo no cambia el origen de los juegos (`SmbSettingsViewModel.syncFolderFactory`). Con biblioteca local, las partidas de cada juego van a su
  carpeta en la red, que los dispositivos con la biblioteca en SMB escriben en `playretro-sync.json` (campo `folder`); si
  el juego no está en la red, a `<raíz>\<sistema>` (se crea al subir). Partidas
  (`.srm`) y estados (con el núcleo en el nombre: `Juego.cue.pcsx_rearmed.state`, `.slotN`, `.metadata` y la `.jpg` de
  cada ranura) van junto a la ROM en el NAS; si existe en un lado se copia, y si cambió en los dos gana el más reciente
  (lo sincronizado se recuerda en las preferencias `smb_save_sync`). Continuar jugando (la fecha más reciente) y
  Favoritos (gana el último cambio; en la primera sincronización de un dispositivo se suman los de los dos lados) en
  `playretro-sync.json` en la raíz de la biblioteca. Si ese archivo existe pero no se puede leer, no se escribe (para no
  borrar lo de otros dispositivos). Todo lo que se sube al NAS (partidas, estados y ese JSON) va por
  `SmbShare.replaceFile`: se escribe a un `.part` y se renombra al terminar, así un corte de red nunca deja un archivo a
  medias que los otros dispositivos descargarían. Las carpetas del campo `folder` se validan (`SyncMetadata.isSafeFolder`:
  sin `..`, `/` ni `:`), porque cualquiera con acceso al NAS puede editar el JSON. Solo se trabaja si hay cambios: huella local (archivos, favoritos, fechas, núcleos)
  y `revision` del JSON, que sube cada vez que un dispositivo sube algo; si ninguna cambió, termina enseguida. Se
  sincroniza al abrir la app (si la automática está activa, `SaveSyncWork.enqueueStartupWork`), al salir de un juego,
  con la nube del móvil (a la izquierda de la lupa), la nube junto a la lupa en la TV (`tv_sync_orb`) y con
  "Sincronización manual". Mientras corre se ve abajo "Sincronizando partidas, por favor espere"
  (`shared/savesync/SaveSyncBanner.kt`, `PendingOperationsMonitor.saveSyncRunning`; solo cuando hay algo que copiar: `sync(cores, onCopyStarted)` marca el progreso `PROGRESS_COPYING` del trabajo) y no se pueden
  abrir juegos; la notificación de Android solo sale si la app pasa a segundo plano. En la pantalla de sincronización
  las filas no se desactivan durante la sincronización (para no perder el foco en TV: se ignoran los clics), se
  actualiza sola al terminar y los núcleos de "Sincronizar estados" van en orden alfabético.
  El JSON lleva también `writer` (id de cada escritura): si otro dispositivo escribió la misma versión a la vez, el
  primero lo detecta y une favoritos como en una primera sincronización. El estado (favoritos sincronizados, versión,
  id, huella) se guarda solo después de escribir (`prepareWrite` / `commit`). Si el JSON está dañado, se siguen
  sincronizando partidas y estados, no se escribe y "Sincronización manual" muestra `sync_metadata_unreadable`.
  Favoritos, Continuar jugando, número de versión y huella van en `lib/savesync/SyncMetadata.kt`, compartido con
  Google Drive (variante `play`): ahí `playretro-sync.json` va en la carpeta privada de la app en Drive, con las
  mismas reglas y la misma comprobación rápida (registros en las preferencias `gdrive_save_sync`). Si falla la comprobación o
  la sincronización, "Sincronización manual" sigue activa y muestra el error (`gdrive_last_error`; la versión release no
  escribe registros). Las nubes del móvil y de la TV solo se
  muestran si hay cambios y no hay una sincronización en curso; "Sincronización manual" solo se activa si hay cambios:
  `SaveSyncManager.hasChanges`, comprobado por `shared/savesync/SaveSyncChanges.kt` al abrir o volver a la pantalla
  principal, cada minuto y al terminar una sincronización. Mientras una sincronización corre o espera (p. ej. la
  automática al abrir la app) cuenta como "sin cambios".
  Cuando hay cambios, cada carpeta de juegos del NAS se lista una sola vez (`RemoteFolders`) y solo se consulta
  aparte un archivo después de copiarlo; antes se preguntaba por cada archivo posible de cada juego.
  Todos los dispositivos deben usar la misma carpeta raíz de la biblioteca: `playretro-sync.json` va en esa raíz y
  con raíces distintas cada uno tendría su propio archivo (decisión del usuario: no se unifica por código).
  Las notificaciones de Android de escaneo, cores y sincronización solo salen si la app pasa a segundo plano
  (`utils/android/WorkManagerUtils.kt`, `withNotificationInBackground`). Nube de la TV: `ic_tv_sync_orb` (24 dp, sin
  color fijo, la tiñe el orbe). Sonido de navegación en las pantallas Compose de TV (Ajustes, ficha,
  menú contextual y menú de partida): `utils/android/TVNavigationSounds.kt`.
  **Consolas no soportadas:** el escaneo (local, SAF y SMB) no entra en carpetas como PS2, PS3, GCN/GameCube, Wii,
  WiiU, Switch, Xbox o Steam (`lib/storage/IgnoredFolders.kt`; "NGC" no, es Neo Geo Pocket Color). Además
  `SerialScanner.isPS2Disc` lee el SYSTEM.CNF de los discos con "PLAYSTATION" (sectores de 2048 o 2352 bytes, en los
  primeros 4 MB): si arranca con "BOOT2" es de PS2 y `DocumentFileParser` lanza `UnsupportedGameException`, así que
  no entra en la biblioteca.
  **Filtro del escaneo SMB:** solo se tienen en cuenta archivos con extensiones de ROMs de los sistemas, discos (`bin`,
  `cue`, `img`, `chd`, `m3u`…), BIOS y `zip`; el resto (p. ej. juegos de PC) se salta sin leerlo.
- **Juegos movidos de carpeta:** un archivo nuevo con el mismo nombre y tamaño que un juego cuyo archivo ya no está en
  la biblioteca se toma como ese juego movido (`LemuroidLibrary.findMovedGame`, `GameDao.selectByFileSize`): se
  conserva su fila con la ruta nueva, y con ella favorito, fecha de juego, nombre, carátula y núcleo propio (todo va
  por el id del juego). Con dos candidatos no se adivina: entra como juego nuevo. Si además se renombró ("Top Gear
  (USA).sfc" → "Top Gear.sfc"), se reconoce al identificarlo: misma consola, mismo título y mismo tamaño
  (`findRenamedGame`); se conserva la fila y se renombran en el dispositivo su partida `.srm`, sus estados y sus
  capturas (`renameLocalFiles`, sin sustituir nada). En `D:\Juegos` (la carpeta compartida
  `\\192.168.1.254\juegos`, este PC) los juegos de N64,
  NES y SNES están en una carpeta por juego, con sus partidas y estados.
- **Progreso del escaneo:** `LemuroidLibrary.indexLibrary` lista primero todos los archivos y después los procesa,
  avisando del progreso (`IndexProgress`, por cada archivo nuevo identificado, no solo por lote de 200); después `LibraryIndexWork` descarga los cores de los sistemas encontrados
  (antes lo hacía `CoreUpdateWork` aparte). Publica las dos etapas con `setProgress` (`LibraryLoadingProgress`:
  archivos hasta el 85 %, cores el resto) y `PendingOperationsMonitor.directoryScanProgress()` lo lee. Con la biblioteca vacía, Inicio (móvil y TV) y Consolas (TV)
  muestran "Cargando tus juegos" con barra y porcentaje en lugar del cuadro de la carpeta (`TVEmptyLibraryCard.kt`,
  `HomeLibraryLoading` en `HomeScreen.kt`); al re-escanear, la barra sale bajo "Directorio" en Ajustes
  (`LibraryScanProgress.kt`). Ya no hay línea de progreso en el móvil ni círculo de carga en la TV.
- **Re-escaneo sin leer de nuevo:** los juegos ya conocidos solo se vuelven a leer si cambió su tamaño o fecha
  (`LemuroidLibrary.updateGames`). Los archivos que no son un juego (pistas sueltas, BIOS…) se recuerdan con su tamaño,
  fecha y CRC en `filesDir/unrecognized-files.json` (`UnrecognizedFilesStore`, se reinicia con cada versión de la app):
  si no cambiaron no se leen otra vez. La comprobación de BIOS usa el CRC ya leído (`parsedFiles`) y solo abre el
  archivo para copiarlo; los de más de 4 MB no se comprueban (`BiosManager.MAX_BIOS_SIZE`). Antes, las 9 pistas de un
  juego con el `.cue` roto se leían enteras dos veces por la red en cada escaneo (unos 3 minutos). Un `.cue` que nombra
  archivos que no existen se descarta (`StorageFilesMerger.removeInvalidBinCuePairs`): sus pistas quedan sueltas.
- **Ficha del juego:** al elegir un juego se abre su ficha en lugar de jugarlo (ajuste "Mostrar ficha del juego",
  `pref_key_show_game_details`, activado por defecto, en Ajustes → Juegos; `GameInteractor.showDetailsOnClick`).
  Continuar jugando siempre juega directamente. La pulsación larga abre siempre el menú de opciones, en todas partes
  (móvil y TV), también con la ficha activada; su última opción es "Ir a descripción del juego"
  (`GameContextMenuContent(onOpenDetails)`; en TV la pasa cada pantalla a `GamePresenter(onOpenDetails)`). Datos compartidos en `shared/details/`
  (`GameDetailsViewModel`: juego observado con `GameDao.observeById`, descripción de Wikipedia y "Más de
  [consola]"; `GameActionsHost`: las mismas acciones del menú, con el diálogo de nombre y el selector de carátula).
  TV: `tv/details/TVGameDetailsFragment.kt` (destino `navigation_game_details` del grafo de TV, se abre y cierra
  con fundido `res/anim/tv_details_fade_*`, 300 ms; el cambio entre pestañas conserva su deslizamiento), captura con `TVBackdropView`, Jugar/Reanudar en píldora con nombre y el resto
  como iconos redondos cuyo nombre sale debajo al enfocarlos (la fila se desplaza hasta el enfocado si no cabe), Jugar/Continuar enfocado al abrir y al volver a la fila de botones desde la descripción o desde "Más de…" (`focusProperties { enter }` + `focusGroup`), "Configurar núcleo" abre el diálogo de opciones
  (`TVGameContextMenu.show(..., startWithCoreOptions = true)`). La ficha se muestra entera cuando están los datos
  locales (`State.isReady`); la descripción ocupa las líneas que necesita (hasta 4) y no se dibuja si no hay, así que lo
  demás sube; solo si no cabe se enfoca con ↑ desde los botones (sin borde ni "Leer más": solo se aclara su fondo) y con OK se abre completa en un
  diálogo (↑ ↓ la desplazan). Botones de 44 dp de alto. "Más de…" usa tarjetas como las de Inicio (celda cuadrada con la
  tarjeta arriba y con la forma real de la carátula, título y subtítulo sobre `tv_card_info_background`; con foco solo
  crecen, sin borde; en el móvil es `LemuroidGameGridCard` con la forma de la consola) con margen para el zoom; la ficha se mide con su alto completo (`wrapContentHeight(unbounded = true)`)
  para que esa fila no se recorte. Al volver de un juego abierto desde "Más de…", el foco va a su tarjeta y no a Jugar
  (`TVGameDetailsFragment.openedGameId`). Al volver, el foco regresa a la carátula abierta en Inicio
  (`TVHomeFragment.gameToRefocus`; Atrás desde las filas de Inicio sube a la pestaña sin mover las filas, y al bajar de
  nuevo vuelven rápido al primer juego de Descubrir: `homeStartsFromTop` en `TVMainTabsFragment`, `scrollToStart`; `TVMainTabsFragment` devuelve el foco al contenido si lo tenía en `onPause`).
  En la TV el borde de foco es blanco (tarjetas `tv_card_focus_foreground.xml`, botones y tarjetas de Ajustes). La parte de abajo
  de las tarjetas de juegos (nombre y subtítulo) usa el tono claro del fondo de las imágenes de las consolas
  (`surfaceContainerHigh`, #2C2F2A): TV `tv_card_info_background`, móvil `LemuroidGameGridCard`.
  Tamaños: títulos de fila 16 sp Medium en TV (`RowHeader` en `leanback-themes.xml`, como las pestañas) y `titleMedium` (16 sp Medium) en móvil, siempre mayores que los nombres de los juegos.
  Móvil: `mobile/feature/details/GameDetailsScreen.kt` (ruta `MainRoute.GAME_DETAILS`; bajo la captura solo el
  logo o nombre y `consola · compañía · país`, sin carátula). Es inmersiva: la captura sube hasta el borde superior,
  por detrás de la barra de estado, sin barra superior y con la flecha de volver y la lupa encima
  (`OverlayIconButton`); la descripción larga se recorta a 2 líneas más "Leer más" debajo; mantiene la barra inferior, que marca la pestaña desde la que se abrió
  (argumento `tab`, `navigateToGameDetails` / `mainTab`); sin la línea "Núcleo" (tampoco en la TV). La ficha de TV y la del móvil
  muestran los textos en el mismo orden: título, `consola · desarrollador · región`, descripción y "Última partida".
  En la ficha de TV la línea de consola va siempre pegada al título; el último texto antes de los botones (línea de consola, descripción o "Última vez")
  queda centrado entre el texto anterior y los botones, con `TEXTS_GAP` (28 dp, como el espacio bajo los botones) a
  cada lado; sin margen sobre el título "Más de…" (ya queda el espacio del nombre del botón enfocado). Al volver, Inicio, juegos de una consola, Favoritos y Búsqueda conservan su posición: Inicio lee su
  `StateFlow` sin estado vacío inicial, las listas paginadas van con `cachedIn`, su estado de desplazamiento se guarda
  fuera de la lista y no se muestra "vacío" mientras cargan; Búsqueda solo borra el texto al abrirla con la lupa.
  Mientras se abre otra pantalla encima, la de atrás mantiene sus márgenes (`stablePadding` en
  `MainNavigationRoutes.kt`) para no crecer y perder posición.
  Dispositivos externos no dibuja sus opciones hasta tener los mandos (`State.isLoaded`); sin mandos activados, las
  asignaciones y atajos emiten listas vacías (`InputDeviceManager`), antes no emitían nada. Capturas en `shared/covers/GameScreenshots.kt` y recorte de franjas en `TrimBlackBordersTransformation`; los logos (ficha y fila inmersiva) pasan por `TrimTransparentBordersTransformation`, porque algunos vienen centrados en un lienzo 16:9 con márgenes transparentes que separaban la línea de consola del logo.
  Logo del juego (`Named_Logos` del mismo servidor, `GameScreenshots.logoUrl`) en lugar del título en la lista
  inmersiva (`tv_immersive_logo`, hasta 360×72 dp), la ficha de TV (480×96 dp) y la del móvil (56 dp de alto)
  (`shared/covers/GameLogo.kt`, `GameLogoOrTitle`); mientras carga o si no hay logo (muchos juegos, y PSP y DS
  nunca lo tienen) se ve el título en texto.
- **Menú de partida (L3 + R3):** el mismo en el móvil y en la TV (`mobile/feature/gamemenu/GameMenuActivity.kt`;
  la TV ya no usa el menú de Leanback): ventana modal centrada sobre el juego (`CenteredMenu`, hasta 520 dp de ancho y
  560 dp de alto; aparece con su tamaño, sin `animateContentSize`, que lo desplegaba de arriba abajo; tocar fuera la cierra; se abre y cierra con fundido; sus subpantallas cambian sin fundido con una pila propia de pantallas (`GameMenuRoute` + `rememberSaveableStateHolder`, `MenuScreen`), no con `NavHost`: este dibujaba la primera pantalla después del título y, al cambiar, las dos encimadas durante un fotograma; el grupo "Mandos" de Configuración (`LemuroidSettingsGroup`) es transparente para que la ventana tenga un solo color; margen de 8 dp a los lados y abajo para que el borde de la fila enfocada no quede cortado por las esquinas), con el juego
  y `consola · núcleo` centrados arriba y sin botón de cerrar (solo la flecha en las subpantallas). Atrás vuelve o
  cierra con una pulsación (`dispatchKeyEvent`: Compose la usaba antes para sacar el foco de cada grupo). Orden: Salir del juego,
  Reiniciar, Guardar, Cargar, Silenciar audio, Avance rápido, Editar controles y Sensor de inclinación (no en la TV),
  Cambiar disco y Opciones (`GameMenuHomeScreen.kt`). Cada pantalla enfoca su primera opción al abrirse
  (`SettingsFocusDestination`, compartido con Ajustes de TV).
- **Acerca de y Novedades:** ya no son pestañas: son las dos últimas entradas de Ajustes (`SettingsSection.NEWS` y
  `ABOUT`, rutas `settings/news` y `settings/about`), en el móvil y en la TV. `shared/about/AboutContent.kt` (qué es
  PlayRetro, ayuda y licencia/créditos; `AppLogoHeader`: logo y versión, arriba de Ajustes) y `NewsContent.kt` (una
  tarjeta plegable por versión, de la más nueva a la más vieja; al abrir solo está desplegada la más nueva y tocarla, u OK
  en la TV, la abre o cierra; en la TV las versiones largas se parten en tarjetas de 6 puntos para poder leerlas con el
  mando). Las notas van en `res/values*/news.xml` (`news_<versión>`): **cada versión nueva
  se añade arriba en `NEWS_VERSIONS` y en el `news.xml` de todos los idiomas**. En la TV las tarjetas son elementos
  enfocables de Ajustes (`InfoCard`, con `SettingsFocusItem`).
- **Búsqueda (móvil):** ya no es pestaña; se abre con la lupa de la barra superior (donde estaba el botón de ayuda,
  que se quitó; no aparece en la pestaña Ajustes) o de la ficha. El cuadro de búsqueda, con "Buscar juegos" de texto de
  ayuda, aparece en la barra sobre la pantalla actual, que sigue visible (`searchOverEntryId` en `MainActivity`, también
  sobre la ficha); la pantalla de resultados (`MainRoute.SEARCH`) se abre cuando están los primeros resultados
  (`SearchViewModel` es de la actividad) y, si se vacía el cuadro, vuelve a la pantalla de abajo sin cerrar la búsqueda.
  La flecha o Atrás la cierran. Sin juegos para el texto dice "Sin resultados" (`search_no_results`), también en la
  TV (`tv/search/TVSearchFragment.kt`, mensaje centrado sobre la búsqueda de Leanback). En la TV el micrófono no se
  activa solo al abrir la búsqueda: `setSearchQuery("", false)` cancela el reconocimiento automático de Leanback. Como era ese
  reconocimiento el que enfocaba la barra, al abrir se enfoca el micrófono (`lb_search_bar_speech_orb`). La fila "Juegos"
  solo está en los resultados mientras hay juegos (`createRowsAdapter`): vacía, Leanback le mandaba el foco al abrir y al
  cerrar el teclado y el selector desaparecía. Al volver de la búsqueda, la lupa recupera el foco
  (`TVMainTabsFragment.keepFocusOnSearchOrb`: durante 600 ms lo devuelve si Inicio, que se arma de nuevo, se lo quita).
- **Favoritos (móvil):** ya no es pestaña. Con más de 10 favoritos, la fila de Inicio termina en una tarjeta
  "Mostrar todo" que abre `mobile/feature/favorites/FavoritesScreen.kt` (ruta `MainRoute.FAVORITES`), igual que en la TV.
  Cómo volver a hacerla pestaña: `saved-code/favorites-tab/RESTORE.md`.

- **Ajustes (móvil):** `mobile/feature/settings/general/SettingsScreen.kt`. La pantalla principal tiene arriba el logo y la
  versión (la barra superior no muestra el logo en esta pestaña) y una fila por sección con icono, nombre y descripción
  (`SettingsSection`: Juegos (`ROMS`, texto `roms`), Pantalla, Sonido, Entrada, Otros, Novedades, Acerca de); cada una abre su
  subpantalla (rutas `settings/roms`, `settings/display`… en `MainNavigationRoutes.kt`, `SettingsSectionScreen`).
  Las opciones de lista que antes abrían un diálogo abren una subpantalla de elección
  (`utils/android/settings/SettingsChoice.kt`: `SettingsChoiceHost`, ruta `settings/choice`; el título va en la barra
  superior con `MainTopBar(titleOverride)`; la elección única se cierra sola a los 200 ms, la múltiple al volver); el
  diálogo queda solo si no hay host. Las filas que abren otra pantalla llevan `SettingsOpenArrow`. En el móvil
  ninguna pantalla cambia con fundido (pestañas, ficha, búsqueda y Ajustes: `NavHost` de `MainActivity` sin transición;
  los resultados de la búsqueda tampoco se funden) y los destinos de Ajustes ocupan
  todo el alto (`Box(fillMaxSize)` en `composable()`), porque el cambio de tamaño de `AnimatedContent` parecía
  expandirse. "Directorio" abre la elección carpeta del dispositivo / carpeta de red con su descripción.
- **Ajustes (TV):** `tv/settings/TVSettingsHome.kt` y `TVSettingsTabFragment.kt`. Dos paneles: a la izquierda las secciones con su
  icono, centradas en el alto y con icono y nombre centrados en su píldora (blanca con foco, verde suave la elegida), y
  debajo la versión (`AppVersionText`; el logo ya está en la barra de pestañas); a la derecha una vista previa no enfocable de sus
  opciones. OK o → abren la sección como pantalla que entra deslizándose (`NavHost` con `slideInHorizontally`,
  280 ms, como la Play Store de TV), bajo la barra de pestañas. Las subpantallas (`TVSettingsSubScreen`) muestran una
  flecha ← a la izquierda, dibujada fija encima del `NavHost` y no dentro de la pantalla (`TVSettingsBackArrow`): aparece
  con un fundido cuando termina el deslizamiento, como en la Play Store, en lugar de moverse con la pantalla; ← (si el foco no puede ir más a la izquierda) o Atrás vuelven al nivel anterior
  (`LocalSettingsBack`); ↑ nunca sale a la barra de pestañas dentro de un nivel, solo desde el panel izquierdo. Las
  filas de las subpantallas son tarjetas (`LocalSettingsItemCards`) y con foco solo cambia el borde a blanco: sin
  relleno gris ni ripple (`utils/android/NoFocusFill.kt`). → sobre una fila con flecha la abre (`onRightKey`). Las
  elecciones de lista usan la misma `SettingsChoiceScreen` del móvil, con el foco en la opción elegida. En el
  formulario SMB, `LocalBringIntoViewSpec` = `rememberEdgeBringIntoViewSpec()` (desplaza solo lo necesario, con 32 dp
  de margen): el pivote de TV peleaba con el desplazamiento propio de los campos de texto y el formulario temblaba.
- **Código nativo propio:** LibretroDroid se compila desde el submódulo `libretrodroid` (etiqueta 0.14.0, con Oboe y
  libretro-common como submódulos; módulo `:libretrodroid` en `settings.gradle.kts`) con el NDK 29
  (`deps.android.ndkVersion`, aplicado en `build.gradle.kts` a todos los módulos Android) en lugar del de JitPack,
  hecho con NDK r26b. Su código usa `std::function` sin `#include <functional>`: se fuerza con
  `cppFlags("-include functional")`. No pasa por ktlint. Su `build.gradle` lee `kotlin_version` de `extra` de la
  raíz. La primera compilación tarda unos 10 minutos más. Compose trae `graphics-path` 1.0.1 (NDK r25c): se fija en
  1.1.0 (r27, `deps.libs.androidx.compose.graphicsPath`). Para revisar una librería: `llvm-readelf -lW` (segmentos
  LOAD con alineación `0x4000`) y `llvm-readelf -p .note.android.ident` (versión del NDK).

## Revisiones

- Ronda 1 (2026-10-21): corregidos todos los hallazgos (código muerto de Ajustes y asignación de mandos de TV,
  textos sin uso, descargas de cores atómicas y verificadas con `CoreChecksums.kt`, Zip Slip en ROM y en archivos
  de PSP, enlaces externos inválidos, BIOS de SwanStation, carátulas por HTTPS, firma fuera del código en
  `keystore.properties`). Al cambiar `CORES_VERSION` hay que regenerar `CoreChecksums.kt` con `git ls-tree -r <tag>`.
  La clave de firma existe desde 2026-11-01: `release.jks` (alias `playretro`) y `keystore.properties` (en la raíz del
  proyecto). Desde el 2026-11-30 la clave está fuera del repositorio, en
  `D:\Descargas\Proyectos\PlayRetro\Keystore\PlayRetro Release.jks` (`storeFile=../Keystore/PlayRetro Release.jks`,
  relativo a la raíz). Ambos ignorados por git; nunca leer ni mostrar las contraseñas. En *release* R8 está activo: las reglas de
  `lemuroid-app/proguard-rules.pro` conservan entero el cliente SMB (`com.hierynomus`, `net.engio.mbassy`,
  `org.bouncycastle`), que busca clases en tiempo de ejecución.
- Ronda 2 (2026-10-22): corregidos todos los hallazgos. La limpieza de la biblioteca solo se hace si el escaneo
  terminó bien (antes "Detener" o un error borraban juegos), la caché de opciones no guarda como valor de la consola
  el propio de un juego, descargas de cores de una en una (`Mutex` en `CoreUpdaterImpl`), progreso que no retrocede,
  "Cargando tus juegos" guardado fuera de la pantalla (`EmptyLibraryLoading`) y código muerto.

- Avisos de Play resueltos (2026-11-14): 16 KB desde la vc8 y APIs obsoletas de borde a borde desde la vc9
  (regla `-assumenosideeffects` de `EdgeToEdgeUtils` en `proguard-rules.pro`). La sugerencia de pantalla en pantalla
  (PiP) no aplica a un emulador: se ignora.

## Pendientes conocidos

- Confirmar con el uso que PPSSPP ya no se cierra al guardar o cargar partidas (núcleo de `pr-1.0.2`).
- Actualización automática de cores en `PlayRetroCores`: acción de GitHub que descargue periódicamente del buildbot
  de libretro los cores que usa la app y los suba a una rama aparte (`updates`) para probarlos antes de pasarlos
  a `master` y crear una etiqueta nueva. Acordado implementarlo más adelante.
