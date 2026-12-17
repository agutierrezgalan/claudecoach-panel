# INFORME · refactor de arquitectura (en curso)

Opción 1 elegida por el usuario: refactor de legibilidad y portabilidad **sin Compose** (la UI sigue en el DOM).
Rama `refactor/arquitectura`. Este informe se actualiza al terminar cada fase.

## Estado

| Fase | Estado | Commits |
|---|---|---|
| Paso 0 · ¿es Compose? | No: Kotlin/Wasm con DOM | `f4448a2` |
| Red de seguridad e2e | Hecha: `e2e/characterize.mjs`, 28 estados, determinista | `a237031` |
| Fase 1 · auditoría | Hecha: `AUDITORIA.md` | `a28c062` |
| Módulos `:shared` + `:webApp` | Hecha | `ae36d1d` |
| Lint + guarda de commonMain | Hecha | `fa088bb`, `4f9f72d` |
| Fase 2 · refactor de legibilidad | En curso | — |
| Fase 3 · verificación y documentación | Pendiente | — |

Cada paso se verifica igual: `gradle check wasmJsBrowserDistribution` (tests en Node, ktlint, detekt y la
guarda) y la caracterización e2e comparada con la base (DOM y peticiones idénticos).
