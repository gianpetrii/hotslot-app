# Slots — reglas del repositorio

Gestor de portapapeles con slots fijos. Un repo para todas las plataformas.

## Mapa
| Plataforma | Dónde vive hoy | Destino |
|------------|----------------|---------|
| macOS | raíz (`HotSlot/`, `project.yml`, `HotSlotTests/`) | `apps/mac/` (después de integrar la rama `ios-app`) |
| iOS | rama/worktree `ios-app` | `apps/ios/` |
| Windows, Android, Web | no existen aún | `apps/windows/`, `apps/android/`, `apps/web/` |
| Backend | `functions/`, `firebase.json`, `firestore.rules` | igual |
| Landing y legales | `docs/` (Vercel) | igual |
| Común | `shared/` | igual |

## Cómo trabajar
- Cada chat trabaja en **su plataforma**. No tocar la carpeta de otra plataforma; si hace falta algo allí, dejarlo como tarea en `BACKLOG.md › Pendientes por plataforma`.
- **`shared/` lo puede editar cualquier chat** siguiendo `shared/README.md` (changelog, cambios compatibles, avisar a las otras plataformas).
- Antes de decidir colores, textos de producto, precios o el contrato del backend, leer `shared/`.
- Cada plataforma tiene su propio `CLAUDE.md` con lo específico (build, firma, release) cuando exista su carpeta.
- Idioma de la persona: español rioplatense, directo y breve. Código y commits en español.
- Releases del Mac: `scripts/release-direct.sh` (ver BACKLOG/CHANGELOG).
