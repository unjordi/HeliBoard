# Avance — feat/agregar-palabra (HeliBoard v4.2 + botón «+» para el diccionario personal)

Rama `feat/agregar-palabra` sacada del tag `v4.2` (0c60dffb). Repo upstream: HeliBorg/HeliBoard (Helium314/HeliBoard redirige ahí).

## Sección 1 — ¿Ya existe una implementación?
No. Búsqueda en issues/PR de HeliBorg/HeliBoard (2026-12-16):
- Peticiones abiertas, sin código: #2966 (icono en la barra para agregar al diccionario personal, v4.2), #2304 («+» como en Swype), #1699 (agregar palabra desconocida al teclear; un colaborador pidió pistas, no hay PR), #771 (botón de diccionario), #2198, #2868 (mostrar la palabra tecleada en la barra).
- PR relacionados: ninguno implementa agregar desde la barra (#322 solo cambió a usar el diccionario personal de OpenBoard).
- En el código (v4.2) lo único que escribe al diccionario personal es `DictionaryFacilitatorImpl.addToPersonalDictionaryIfInvalidButInHistory` (agregado automático opcional, `UserDictionary.Words.addWord(ctx, word, 250, null, locale)`) y la pantalla de ajustes `PersonalDictionaryScreen`. El AOSP «Toca de nuevo para guardar» no sobrevive (solo queda un comentario en `InputLogic.onPickSuggestionManually`).
- Decisión: se escribe nuevo, reusando la misma llamada `UserDictionary.Words.addWord` con frecuencia 250.

## Sección 2 — Implementación (commit 7b1c88c7)
Al escribir con toques una palabra que no está en ningún diccionario, la barra muestra «+ palabra»; tocarla inserta la palabra tal cual y la guarda en el diccionario personal del dispositivo (`contentResolver.insert` en `content://user_dictionary/words` con los mismos valores que `UserDictionary.Words.addWord`: frecuencia 250, idioma de escritura; en un hilo de fondo). Avisa «Guardada: palabra» solo si el proveedor devuelve un Uri; si lo rechaza (null) o falla, «No se pudo guardar: palabra».
- Piezas: `Dictionary.DICTIONARY_ADD_TO_PERSONAL` (diccionario ficticio que marca la sugerencia), `Suggest.shouldOfferAddingToPersonalDictionary`, `InputLogic.onPickSuggestionManually` (guarda tras `commitChosenWord`), `utils/PersonalDictionaryUtils.kt`, `SuggestionStripLayoutHelper` (dibuja «+ »), `SuggestionStripView` (mantener pulsada la «+ palabra» no ofrece borrarla), strings en/es.
- Decisiones:
  - Idioma de la lista: el del diccionario activo (`DictionaryFacilitator.currentLocale`), el mismo criterio que el agregado automático.
  - Posición: si hay sugerencias, a la izquierda del centro (índice 2); si no, al centro (índice 1). Si la palabra tecleada ya se mostraba (autocorrección pendiente), esa copia se sustituye por «+ palabra» en vez de duplicarla.
  - Solo palabras de 2+ letras que empiezan con letra; se permiten `'` y `-`; con dígitos u otros símbolos no se ofrece.
  - No se ofrece: en deslizamiento (glide), en palabras retomadas (cursor dentro de una palabra ya escrita), en modo incógnito ni en campos de contraseña.
  - Mientras el diccionario principal está cargando no se ofrece nada (si no, toda palabra saldría como desconocida).
  - Una palabra se considera conocida si `isValidSpellingWord` la acepta tal cual o en minúsculas (así «Hello» al inicio de frase no se ofrece).

## Sección 3 — Prueba de la prueba y suite (primera ronda; las pruebas vigentes y sus contrapruebas están en la sección 5)
- 6 pruebas nuevas (4 en SuggestTest, 2 en InputLogicTest).
- Contra el código viejo (Suggest.kt e InputLogic.java de v4.2, con `DICTIONARY_ADD_TO_PERSONAL` presente): `6 tests completed, 3 failed` — fallan las positivas:
  - `InputLogicTest > picking the add-to-personal suggestion inserts the typed word and stores it in the personal dictionary FAILED (AssertionError at InputLogicTest.kt:276)`
  - `SuggestTest > unknown typed word is offered for adding to personal dictionary FAILED (SuggestTest.kt:326)`
  - `SuggestTest > adding to personal dictionary replaces the visible typed word if autocorrect is pending FAILED (SuggestTest.kt:353)`
- Las 3 negativas no pueden fallar contra v4.2 (nunca ofrece ni guarda); contra un mutante que ofrece siempre (`if (true) return true` tras el primer filtro) y guarda siempre (`if (true)` en InputLogic): `6 tests completed, 3 failed`:
  - `InputLogicTest > picking a normal suggestion does not touch the personal dictionary FAILED (InputLogicTest.kt:288)`
  - `SuggestTest > adding to personal dictionary is not offered in incognito mode, for glide typing, single letters or digits FAILED (SuggestTest.kt:360)`
  - `SuggestTest > known typed word is not offered for adding to personal dictionary FAILED (SuggestTest.kt:338)`
- Con el código restaurado: las 6 pasan (`BUILD SUCCESSFUL`).
- Suite completa `:app:testDebugUnitTest`: rama `187 tests completed, 5 failed`; tag v4.2 limpio (worktree aparte): `181 tests completed, 5 failed`. Los 5 rojos son los mismos en ambos: XLinkTest layoutsLinks/readmeLinks/knownDictionaries (red), InputLogicTest insertLetterIntoWordHangulFails, StringUtilsTest detectEmojisAtEndFails.

## Sección 4 — APK
- `./gradlew assembleDebug -Pandroid.injected.build.abi=arm64-v8a` (JDK 21). Con el ABI inyectado el APK sale en `app/build/intermediates/apk/debug/`.
- `out/HeliBoard_4.2-agregar-palabra-arm64-debug.apk` (out/ excluido de git en `.git/info/exclude`).
- sha256 (APK vigente, de fa73089b) `1814b80ccfe4e96cc81b4bb7320d7f332bde91598255e2c4455cd5beaafa40f5`
- package `helium314.keyboard.debug`, versionName 4.2, versionCode 4201; firma de depuración (CN=Android Debug). `libjni_latinime.so` solo arm64-v8a.
- Es `testOnly=true` (APK de depuración): se instala con `adb install -t`, junto al HeliBoard normal (package distinto). Sin probar en teléfono (fuera del mandato: sin adb).

## Sección 5 — Revisión de las pruebas con el estándar (R1–R11), commit fa73089b
Caso de uso: unjordi teclea letra por letra una palabra que HeliBoard no conoce, toca «+ palabra», la palabra queda escrita tal cual y guardada en su diccionario personal, y la siguiente vez que la escribe HeliBoard ya la conoce (no vuelve a ofrecer «+»).

### Lo que confirmé en el código antes de cambiar nada
- `UserDictionary.Words.addWord` (AOSP frameworks/base) hace `resolver.insert(...)` y descarta el resultado («It's ok if the insert doesn't succeed»). `UserDictionaryProvider.insert` (AOSP) devuelve `null` si quien llama no es un teclado o corrector habilitado, `notifyChange` + Uri si inserta, y lanza `SQLException` si falla; `query` da cursor vacío al que rechaza. Con `addWord` el aviso «Guardada» mentía cuando el proveedor rechazaba.
- HeliBoard lee el diccionario personal con `UserBinaryDictionary.loadInitialContentsLocked`: `(locale is NULL) or (locale=?)…` con el idioma del grupo; para el idioma «sin idioma» (`zz`) solo lee `locale is NULL`. Escribir `zz` (lo que hacía `addWord(…, locale)`) dejaba la palabra guardada pero nunca leída: error mío, corregido (se escribe NULL para `zz`).
- La recarga: el observador de `UserBinaryDictionary` sobre `Words.CONTENT_URI` marca `setNeedsToRecreate` y la siguiente búsqueda recarga en segundo plano.

### Cambios en el código
- `PersonalDictionaryUtils.kt`: `contentResolver.insert` con los mismos 5 valores de `addWord`; «Guardada» solo con Uri no nulo; `zz` → locale NULL.

### Cambios en las pruebas
- `FakeUserDictionaryProvider` (InputLogicTest): SQLite en memoria con el contrato del proveedor real (rechazo → `insert` null y `query` vacío; inserción → `notifyChange`; fallo → `SQLException`).
- `TestUserBinaryDictionary`: el `UserBinaryDictionary` real (su consulta al proveedor y su observador) con el diccionario binario nativo sustituido por un conjunto de palabras (la librería nativa no corre en la JVM).
- `ShadowFacilitator2`: `hasAtLeastOneInitializedMainDictionary` e `isValidSpellingWord` controlables; por omisión dan lo mismo que el facilitador real sin diccionarios (false / ninguna palabra). En las pruebas de «+» la validez sale de las palabras que cargó `TestUserBinaryDictionary`, así la segunda vuelta depende de lo que de verdad se guardó y se leyó.
- `ShadowKeyboardSwitcher`: `getKeyboard()` (null por omisión, como sin vista) y `showToast` que registra el texto del aviso.
- La barra se lee con `mSuggest.getSuggestedWords` sobre el composer real que dejaron las teclas (lo mismo que calcula `InputLogic.getSuggestedWords` para la barra, sin el salto de hilo de `MSG_UPDATE_SUGGESTION_STRIP`, que el arnés de InputLogicTest descarta). La «+» que se toca es la que salió de esa barra, no una armada a mano; se toca con `latinIME.pickSuggestionManually`, la misma llamada que hace `SuggestionStripView` al tocar.

### Veredicto por prueba
| Prueba (primera ronda) | Veredicto | Motivo |
|---|---|---|
| SuggestTest «unknown typed word is offered…» | ARREGLAR | Aseveraba el orden exacto de la lista (índice 2, R9: decisión propia). Ahora: «+» existe una vez, visible (índice ≥ 1, el 0 no se dibuja), con la palabra tecleada, y la sugerencia «hello» sigue ofrecida. Renombrada «…next to the suggestions». Pieza (R10), la unión la cubre la prueba de recorrido. |
| SuggestTest «known typed word is not offered…» | CONSERVAR | Dirección negativa del caso (incluye mayúscula inicial); falla contra el mutante que ofrece siempre. Pieza; unión en la prueba de recorrido (2.ª vuelta). |
| SuggestTest «replaces the visible typed word if autocorrect is pending» | ARREGLAR | Aseveraba lista exacta y la sustitución de la copia visible (R9). Lo que el usuario notaría es que la barra cambie a qué corrige el espacio: ahora asevera `INDEX_OF_AUTO_CORRECTION` = «hello» con «+» presente. Renombrada «does not change what space autocorrects to». |
| SuggestTest «not offered in incognito, glide, single letters or digits» | ARREGLAR | Le faltaba el caso «mientras carga el diccionario principal» (sin él, toda palabra saldría con «+»). Agregado con un interruptor en el shadow; falla contra el mutante que quita ese freno. Campos de contraseña no se prueban aparte (mismo `return false` que incógnito; R8). |
| InputLogicTest «picking the add-to-personal suggestion…» | RETIRAR (sustituida) | Sugerencia armada a mano (R5), proveedor falso que aceptaba todo (contrato falso, regla 4), y no probaba que HeliBoard la reconozca después (R10). La sustituye la prueba de recorrido. |
| InputLogicTest «picking a normal suggestion does not touch…» | ARREGLAR | Sugerencia armada a mano (R5). Ahora toca la palabra tecleada tal como sale de la barra; asevera texto, nada guardado y ningún aviso. |

Pruebas nuevas:
- «a word added with the plus suggestion is typed as is, saved, and known the next time» (prueba de unión del recorrido).
- «if the personal dictionary refuses the word, the user is told it was not saved and plus is offered again».
- «a word added while typing without language is known again» (cambia al subtipo `zz` y comprueba que el facilitador quedó en `zz` antes de aseverar).
- Zona gris anotada: en la prueba de recorrido, `reloadRequested` (el observador pidió recarga) es estado interno de la unión; se conserva porque es la entrega proveedor → teclado que haría fallar una escritura en otra URI.

### Contrapruebas (las 8 del módulo)
- (a) `PersonalDictionaryUtils.kt` de 7b1c88c7 (`addWord`): `8 tests completed, 2 failed` — «if the personal dictionary refuses the word…» y «a word added while typing without language…» (InputLogicTest.kt:346).
- (b) `Suggest.kt` e `InputLogic.java` de v4.2: `8 tests completed, 5 failed` — «a word added with the plus suggestion…» (NoSuchElementException :288), «refuses…» (:311), «without language…» (:343), SuggestTest «does not change what space autocorrects to» (:357), «offered … next to the suggestions» (:327).
- (c) Mutante que ofrece siempre y guarda siempre: `8 tests completed, 4 failed` — «a word added with the plus suggestion…» (:303, la 2.ª vuelta vuelve a ofrecer «+»), «picking the typed word without plus does not save it» (:333), SuggestTest «not offered in incognito…» (:364), «known typed word is not offered» (:341).
- (d) Mutante sin el freno de diccionario cargando: `4 tests completed, 1 failed` — «not offered … while the main dictionary loads» (SuggestTest.kt:368).
- Código vigente: las 8 pasan (`BUILD SUCCESSFUL`).
- Suite completa: `189 tests completed, 5 failed` (v4.2: 181 con los mismos 5 rojos: 3 XLinkTest de red, insertLetterIntoWordHangulFails, detectEmojisAtEndFails).

### Solo comprobable en el teléfono
- Que el proveedor del sistema acepte a HeliBoard debug como teclado habilitado (que salga «Guardada» y no «No se pudo guardar»).
- La búsqueda nativa: que tras guardar, el `BinaryDictionary` recargado reconozca la palabra (sin «+») y la proponga al teclear el prefijo; la recarga es asíncrona, así que la primera tecla justo después del aviso podría todavía ver el diccionario viejo.
- El dibujo «+ palabra» en la barra, su posición y el aviso flotante (QA visual).

### APK
- `out/HeliBoard_4.2-agregar-palabra-arm64-debug.apk`, sha256 `1814b80ccfe4e96cc81b4bb7320d7f332bde91598255e2c4455cd5beaafa40f5`, package `helium314.keyboard.debug`, `testOnly=true` (`adb install -t`).
