# shared/ — lo común a todas las plataformas

Cualquier chat/sesión puede editar esta carpeta. Para que nadie se pise:

## Qué hay
| Ruta | Qué es |
|------|--------|
| `design/tokens.json` | Colores y valores de marca |
| `design/dark-theme.md` | Especificación del tema oscuro (comportamiento, roles, plan, guía por plataforma) |
| `api/license.md` | Contrato del backend de licencia |
| `product/decisions.md` | Precio, trial, idioma, reglas de producto |
| `CHANGELOG.md` | Registro de cambios de esta carpeta |

El backend vive en `functions/` (también compartido).

## Reglas para editar
1. **Un commit solo para `shared/`**, chico y claro. No mezclarlo con código de una app.
2. **Registrar el cambio** en `shared/CHANGELOG.md` indicando a qué plataformas afecta.
3. **Preferir cambios compatibles** (agregar, no quitar ni renombrar). Si el cambio rompe algo, mantener lo viejo hasta migrar y decirlo en el changelog.
4. **Avisar a las demás plataformas**: por cada una afectada, una tarea en `BACKLOG.md › Pendientes por plataforma`.
5. **Aplicar en tu plataforma en el mismo trabajo**, para que `shared/` y tu app no queden desfasadas.
6. **Llevar el cambio a `main` rápido** (merge/push apenas esté probado) y que las otras ramas traigan `main` seguido: así los conflictos son chicos.
7. Antes de editar, mirar `git log -- shared/` para ver si alguien cambió algo hace poco.
8. Decisiones de producto (precio, reglas) se cambian solo si Gian lo pidió en ese chat.
