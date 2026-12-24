# Estado del fork (unjordi/HeliBoard)

Fork personal de [HeliBorg/HeliBoard](https://github.com/HeliBorg/HeliBoard). `main` sigue al autor (`upstream`); `develop` lleva lo nuestro. Las ramas `keep/*` guardan commits limpios sobre el `main` del autor, listos para proponérselos.

## Lo nuestro en `develop`
- **"+ palabra" en la barra de sugerencias:** al teclear una palabra que no está en ningún diccionario, la barra ofrece "+ palabra"; tocarla la escribe tal cual y la guarda en el diccionario personal. También se ofrece al editar una palabra ya escrita.
- **Sugerencias al insertar en medio de una palabra:** tras insertar una letra con el cursor dentro de una palabra, el teclado la retoma (como ya hacía tras borrar). Commit limpio para el autor: `keep/upstream-resume-suggestions-after-insert`.

## Pendiente
1. **"+ palabra" al solo tocar una palabra desconocida, sin editarla.** Hoy no sale: `InputLogic.restartSuggestions` arma la barra con las sugerencias guardadas en el texto (SuggestionSpan) y no pasa por `Suggest.getSuggestedWords`, que es donde se agrega el "+". Es el terreno del issue #2213 del autor.
2. **Proponer al autor el arreglo de sugerencias al insertar** (`keep/upstream-resume-suggestions-after-insert`). Decirle que en una URL detectada, tras insertar una letra la URL sigue tomada como palabra (prueba `urlProperlySelectedWhenNotDeletingFullTld`).
3. **Proponer al autor el "+ palabra".** Ya lo piden los issues #2966 y #2198. Sus reglas piden que vaya opcional (ajuste, apagado por defecto), en pocos lugares, y comentar el enfoque en el issue antes del PR; toca `InputLogic` y `Suggest`, que son las zonas que más tarda en revisar.
4. **Dictado dentro del teclado** (confirmado, sin prisa y sin diseñar; es el trabajo grande que queda): que el micrófono no cambie de teclado; el teclado se queda visible, llama al servicio de reconocimiento de voz del sistema y escribe los resultados. Por medir: permiso de micrófono (hoy el teclado no lo pide, a propósito), resultados parciales y dictado continuo. Segunda parte: que lo dictado alimente el diccionario personal.

## Para proponer cambios al autor
- Hoy no acepta PRs mientras migra a Codeberg (issue #378); revisar su `CONTRIBUTING.md` ese día.
- Su `AI_USAGE.md` prohíbe PRs e issues generados por IA. Permite ayuda de IA declarada si quien contribuye entiende y explica el código; la descripción y la discusión las escribe la persona.

## Pruebas
- `./gradlew :app:testDebugUnitTest`. El `main` del autor trae 7 pruebas en rojo que no dependen de lo nuestro: `XLinkTest` (3, piden red), `CharacterIteratorTest` (2), `InputLogicTest.insertLetterIntoWordHangulFails` y `StringUtilsTest.detectEmojiAtStartFails`.
- En el `main` del autor el árbol de pruebas no compila por `InputTest.kt:101` (le falta `!!`); en `develop` está corregido, y en una rama `keep/*` se ajusta solo en local para correr.
- El "+ palabra" no aparece con texto inyectado como teclado físico (`adb shell input text`); se prueba tocando las teclas.
- APK: `./gradlew assembleDebug -Pandroid.injected.build.abi=arm64-v8a` (el debug es test-only: `adb install -r -t`).

## Mantenimiento
- Traer el `main` del autor a `develop` con frecuencia para no quedarse atrás.
- El generador del diccionario personal no vive aquí.
