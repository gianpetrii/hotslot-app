# Prompts para arrancar chats de plataforma

Pegar cada uno como primer mensaje en un chat nuevo abierto sobre este repo (idealmente en su propio worktree/rama).

## Windows

```
Vas a desarrollar la versión de Windows de Slots, un gestor de portapapeles con slots fijos (un slot es un lugar fijo para un contenido que pegás seguido), más historial, bibliotecas y búsqueda. Ya existe la app de macOS (carpeta raíz: HotSlot/) y la de iPhone (rama ios-app). Trabajá en español rioplatense, directo y breve; código y commits en español.

Antes de escribir código, leé en este orden: CLAUDE.md, shared/README.md, shared/product/decisions.md, shared/api/license.md, shared/design/tokens.json, BACKLOG.md (sección "Pendientes por plataforma") y la app de Mac (HotSlot/) como referencia de comportamiento y de textos. El backend (Firebase, proyecto slots-app-65932; functions/) ya está hecho: cuenta obligatoria después del onboarding, prueba de 30 días, USD 9,99 al año válido en todas las plataformas, máximo 3 dispositivos, revalidación cada 7 días y tolerancia offline de 14, huella de equipo hardwareId. El pago en Windows va por Polar (checkout web, ver BACKLOG).

Reglas: trabajás solo en apps/windows/ (créala con su propio CLAUDE.md). No toques la carpeta de otra plataforma; si necesitás algo del backend o de otra plataforma, dejalo como tarea en BACKLOG.md. shared/ lo podés editar siguiendo shared/README.md (changelog, cambios compatibles). No compartas código con las apps Apple: lo común es el contrato (shared/) y el diseño (tokens).

Puntos abiertos que tenés que resolver proponiendo, no asumiendo:
1. Stack (por ejemplo .NET + WinUI 3 vs Tauri vs Electron): compará con criterio de portapapeles global, atajos globales, pegado en la app activa, consumo de memoria, instalador firmado y actualizaciones automáticas.
2. Sincronización: en Mac/iPhone los slots se sincronizan por iCloud, que no existe en Windows. La política de privacidad dice que no guardamos slots en nuestros servidores. Para la v1 asumí almacenamiento local, sin sync, y dejá planteadas las opciones para decidir con Gian.
3. Distribución: instalador directo firmado con actualizaciones, o también Microsoft Store.

Primer entregable: un plan corto (stack elegido y por qué, arquitectura, alcance del MVP, hitos, riesgos) y lo que necesitás de Gian. Esperá su aprobación antes de codear.
```

## Android

```
Vas a desarrollar la versión de Android de Slots, un gestor de portapapeles con slots fijos (un slot es un lugar fijo para un contenido que pegás seguido), más historial, bibliotecas y búsqueda. Ya existe la app de macOS (carpeta raíz: HotSlot/) y la de iPhone (rama ios-app, la más parecida en espíritu porque tampoco puede leer el portapapeles en segundo plano). Trabajá en español rioplatense, directo y breve; código y commits en español.

Antes de escribir código, leé en este orden: CLAUDE.md, shared/README.md, shared/product/decisions.md, shared/api/license.md, shared/design/tokens.json, BACKLOG.md (sección "Pendientes por plataforma"), y las apps de Mac e iPhone como referencia de comportamiento y textos. El backend (Firebase, proyecto slots-app-65932; functions/) ya existe: cuenta obligatoria después del onboarding, prueba de 30 días, USD 9,99 al año válido en todas las plataformas, máximo 3 dispositivos, revalidación cada 7 días y tolerancia offline de 14.

Reglas: trabajás solo en apps/android/ (créala con su propio CLAUDE.md). No toques la carpeta de otra plataforma; lo que necesites del backend o de otra plataforma, dejalo como tarea en BACKLOG.md. shared/ lo podés editar siguiendo shared/README.md. No compartas código con las apps Apple: lo común es el contrato (shared/) y el diseño (tokens).

Puntos abiertos que tenés que resolver proponiendo, no asumiendo:
1. Portapapeles: desde Android 10 una app no puede leerlo en segundo plano. Compará las opciones (teclado propio/IME, botón flotante o tile de ajustes rápidos, compartir hacia la app, servicio de accesibilidad) por utilidad real, fricción y riesgo de rechazo en Google Play.
2. Cobro: Google Play exige su facturación para suscripciones dentro de la app distribuida en Play. Hoy el servidor reconoce Polar y App Store (ver shared/api/license.md, appleTransaction); hace falta definir con Gian cómo se integra Google Play (tarea para el backend en BACKLOG.md) y qué pasa con quien compra en otra plataforma.
3. Sincronización: en Apple los slots se sincronizan por iCloud, que no existe en Android, y la política de privacidad dice que no guardamos slots en nuestros servidores. Para la v1 asumí almacenamiento local, sin sync, y dejá planteadas las opciones.
4. Stack: se espera Kotlin + Jetpack Compose; justificá si proponés otro.

Primer entregable: un plan corto (enfoque de portapapeles elegido y por qué, arquitectura, alcance del MVP, hitos, riesgos) y lo que necesitás de Gian. Esperá su aprobación antes de codear.
```

## Chat de iOS (cambio de dominio)

```
Cambio de dominio: la landing y los legales ahora viven en https://getslots.app (www redirige; el dominio viejo hotslot-app-docs.vercel.app sigue funcionando). Pedidos:
1. En App Store Connect, poné como URL de privacidad https://getslots.app/privacy.html y como URL de soporte/marketing https://getslots.app. Si hay textos o links dentro de la app iOS que apunten al dominio viejo, pasalos a getslots.app (política: https://getslots.app/privacy.html, términos: https://getslots.app/terms.html).
2. Cuando exista el link público del App Store de Slots, pasámelo (o dejalo en shared/product/decisions.md) para ponerlo en la landing (variable IOS_URL en docs/index.html).
3. Traé main a ios-app (merge): main ya tiene la política y términos mezclados con lo de iPhone (commit 05646fa) y cambios en functions/ (hardwareId, prueba por dispositivo, polarWebhook, waitlist, cleanupDeletedUser). Resolvé functions/src/index.ts conservando ambos lados y avisale a Gian antes de desplegar functions/ con APPLE_APP_ID, porque lo que está desplegado hoy sale de main y no tiene appleTransaction.
```
