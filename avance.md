# Avance — feat/agregar-palabra (HeliBoard v4.2 + botón «+» para el diccionario personal)

Rama `feat/agregar-palabra` sacada del tag `v4.2` (0c60dffb). Repo upstream: HeliBorg/HeliBoard (Helium314/HeliBoard redirige ahí).

## Sección 1 — ¿Ya existe una implementación?
No. Búsqueda en issues/PR de HeliBorg/HeliBoard (2026-12-16):
- Peticiones abiertas, sin código: #2966 (icono en la barra para agregar al diccionario personal, v4.2), #2304 («+» como en Swype), #1699 (agregar palabra desconocida al teclear; un colaborador pidió pistas, no hay PR), #771 (botón de diccionario), #2198, #2868 (mostrar la palabra tecleada en la barra).
- PR relacionados: ninguno implementa agregar desde la barra (#322 solo cambió a usar el diccionario personal de OpenBoard).
- En el código (v4.2) lo único que escribe al diccionario personal es `DictionaryFacilitatorImpl.addToPersonalDictionaryIfInvalidButInHistory` (agregado automático opcional, `UserDictionary.Words.addWord(ctx, word, 250, null, locale)`) y la pantalla de ajustes `PersonalDictionaryScreen`. El AOSP «Toca de nuevo para guardar» no sobrevive (solo queda un comentario en `InputLogic.onPickSuggestionManually`).
- Decisión: se escribe nuevo, reusando la misma llamada `UserDictionary.Words.addWord` con frecuencia 250.
